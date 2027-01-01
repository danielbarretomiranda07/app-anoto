package br.com.anoto.app.dados

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.anoto.app.dinheiro.MAIOR_VALOR_EM_CENTAVOS
import br.com.anoto.app.dinheiro.livreParaGastar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class AnotoBancoTest {
    private val inicio = LocalDate.of(2027, 1, 2)
    private val hoje = inicio.plusDays(1)
    private lateinit var banco: AnotoBanco
    private val dao get() = banco.dao()

    @Before
    fun abrir() {
        banco = AnotoBanco.abrir(InstrumentationRegistry.getInstrumentation().targetContext)
    }

    @After
    fun fechar() = banco.close()

    private suspend fun comecar() = dao.comecar(
        listOf(
            Conta(nome = "Banco A", inicialParaGastar = 15_000),
            Conta(nome = "Banco B", inicialParaGastar = -2_000, inicialGuardado = 5_000),
            Conta(nome = "Banco D", inicialParaGastar = null, inicialGuardado = 20_000)
        ),
        inicio
    )

    private suspend fun contaId(nome: String) = dao.contasComSaldo(hoje).first().first { it.nome == nome }.id
    private suspend fun paraGastar() = dao.contasComSaldo(hoje).first().map { it.saldo.paraGastar }
    private suspend fun livre() = livreParaGastar(dao.contasComSaldo(hoje).first().map { it.saldo })

    private suspend fun gasto(valor: Long, dia: LocalDate = inicio, conta: String = "Banco A") = Anotacao(
        tipo = Tipo.Gasto,
        valor = valor,
        categoriaId = dao.categorias(Tipo.Gasto).first().first().id,
        contaId = contaId(conta),
        dia = dia,
        necessidadeOuDesejo = NecessidadeOuDesejo.Desejo
    )

    private suspend fun renda(valor: Long) = gasto(valor).copy(
        tipo = Tipo.Renda,
        categoriaId = dao.categorias(Tipo.Renda).first().first().id,
        necessidadeOuDesejo = null
    )

    private suspend fun salvar(anotacao: Anotacao) = dao.salvar(anotacao)

    private suspend fun recusa(acao: suspend () -> Unit) {
        val erro = runCatching { acao() }.exceptionOrNull()
        assertTrue("Deveria recusar, mas veio $erro", erro is IllegalArgumentException)
    }

    private suspend fun escolhidos() = dao.escolhidosAgora().map { it.escolhido.descricao }

    @Test
    fun escolherETirarValeParaOGastoInteiro() = runBlocking {
        comecar()
        val agua = gasto(500).copy(id = 1, descricao = " Água ")
        dao.salvar(agua, sempreRepetir = true, aberta = null)
        assertEquals(listOf("Água"), escolhidos())
        val outra = gasto(700).copy(id = 2, descricao = "agua")
        assertTrue(dao.foiEscolhido(outra))
        // De novo não repete, e salvar sem mexer na caixa não tira.
        dao.salvar(outra, sempreRepetir = true, aberta = null)
        dao.salvar(outra, sempreRepetir = null, aberta = outra)
        assertEquals(listOf("Água"), escolhidos())
        // Mudar o nome e desmarcar tira o gasto que estava marcado.
        dao.salvar(outra.copy(descricao = "Suco"), sempreRepetir = false, aberta = outra)
        assertEquals(emptyList<String>(), escolhidos())
    }

    @Test
    fun semDescricaoValeONomeDaCategoriaAoEscolher() = runBlocking {
        comecar()
        dao.salvar(gasto(500), sempreRepetir = true, aberta = null)
        assertEquals(listOf(""), escolhidos())
        assertTrue(dao.foiEscolhido(gasto(500).copy(descricao = "alimentacao")))
    }

    @Test
    fun apagarNaoPerdeAEscolhaEDesfazerAEdicaoVoltaALista() = runBlocking {
        comecar()
        val lanche = gasto(500).copy(id = 1, descricao = "Lanche")
        dao.salvar(lanche, sempreRepetir = true, aberta = null)
        val antes = dao.escolhidosAgora().map { it.escolhido }
        dao.apagar(lanche)
        assertEquals(listOf("Lanche"), escolhidos())
        dao.devolver(lanche)
        assertEquals(listOf("Lanche"), escolhidos())
        dao.salvar(lanche.copy(descricao = "Jantar"), sempreRepetir = true, aberta = lanche)
        assertEquals(setOf("Lanche", "Jantar"), escolhidos().toSet())
        dao.devolver(lanche, antes)
        assertEquals(listOf("Lanche"), escolhidos())
        assertEquals("Lanche", dao.anotacao(1)!!.descricao)
        // Renda não entra, e nada fica salvo pela metade.
        val salario = renda(500).copy(id = 9)
        recusa { dao.salvar(salario, sempreRepetir = true, aberta = null) }
        assertNull(dao.anotacao(9))
    }

    @Test
    fun corrigirPorRepetirLevaOAlfineteParaONomeNovo() = runBlocking {
        comecar()
        val errado = gasto(500).copy(id = 1, descricao = "Pasagem")
        dao.salvar(errado.copy(id = 2))
        dao.salvar(errado, sempreRepetir = true, aberta = null)
        // Só o acento ou a maiúscula: é o mesmo gasto, e nada muda.
        dao.salvar(errado.copy(descricao = "PASÁGEM"), sempreRepetir = true, aberta = errado, mudarAlfinete = true)
        assertEquals(listOf("Pasagem"), escolhidos())
        dao.salvar(errado.copy(descricao = "Passagem"), sempreRepetir = true, aberta = errado, mudarAlfinete = true)
        assertEquals(listOf("Passagem"), escolhidos())
        // O nome novo já era escolhido: fica um só.
        val outro = errado.copy(id = 2)
        dao.salvar(outro, sempreRepetir = true, aberta = outro)
        dao.salvar(outro.copy(descricao = "passagem"), sempreRepetir = true, aberta = outro, mudarAlfinete = true)
        assertEquals(listOf("Passagem"), escolhidos())
    }

    @Test
    fun escolhidoAntigoContinuaNaConsultaDeRepetir() = runBlocking {
        comecar()
        val antigo = gasto(500, inicio).copy(id = 1, descricao = "Revisão")
        dao.salvar(antigo)
        val muitoDepois = inicio.plusDays(90)
        suspend fun nomes() = dao.gastosParaRepetir(muitoDepois.minusDays(29), muitoDepois).first().map { it.nome }
        assertEquals(emptyList<String>(), nomes())
        dao.salvar(antigo, sempreRepetir = true, aberta = antigo)
        assertEquals(listOf("Revisão"), nomes())
    }

    @Test
    fun agendadoSoEntraNaConsultaDeRepetirSeForEscolhido() = runBlocking {
        comecar()
        val agendado = gasto(500, hoje.plusDays(20)).copy(id = 1, descricao = "Internet")
        dao.salvar(agendado)
        suspend fun nomes() = dao.gastosParaRepetir(hoje.minusDays(29), hoje).first().map { it.nome }
        assertEquals(emptyList<String>(), nomes())
        dao.salvar(agendado, sempreRepetir = true, aberta = agendado)
        assertEquals(listOf("Internet"), nomes())
    }

    @Test
    fun categoriasProntasVemNaOrdemENaoSeRepetem() = runBlocking {
        dao.categorias(Tipo.Gasto).first()
        banco.close()
        abrir()
        assertEquals(
            listOf(
                "Alimentação", "Transporte", "Casa", "Saúde", "Educação", "Lazer",
                "Pessoal", "Compras", "Estética", "Financeiro", "Presente", "Outros"
            ),
            dao.categorias(Tipo.Gasto).first().map { it.nome }
        )
        assertEquals(
            listOf("Trabalho", "Extra", "Venda", "Investimento", "Governo", "Presente", "Reembolso", "Outros"),
            dao.categorias(Tipo.Renda).first().map { it.nome }
        )
    }

    @Test
    fun primeiroUsoDefineSaldosEContaPrincipal() = runBlocking {
        assertNull(dao.configuracao().first())
        comecar()
        val configuracao = dao.configuracao().first()!!
        assertEquals(contaId("Banco A"), configuracao.contaDeGastosId)
        assertEquals(contaId("Banco A"), configuracao.contaDeRendasId)
        assertEquals(inicio, configuracao.comecouEm)
        assertEquals(listOf(15_000L, -2_000L, null), paraGastar())
        assertEquals(listOf(null, 5_000L, 20_000L), dao.contasComSaldo(hoje).first().map { it.saldo.guardado })
        assertEquals(13_000L, livre())
    }

    @Test
    fun gastoDiminuiERendaAumentaSoAContaEscolhida() = runBlocking {
        comecar()
        salvar(gasto(1_050))
        salvar(renda(120_000))
        salvar(gasto(500, conta = "Banco B"))
        assertEquals(listOf(133_950L, -2_500L, null), paraGastar())
        assertEquals(131_450L, livre())
    }

    @Test
    fun gastosEntreDiasIncluiAsPontasDoMaisRecenteAoMaisAntigo() = runBlocking {
        comecar()
        listOf(0L, 1, 1, 2, 3).forEachIndexed { i, dias -> salvar(gasto(i + 1L, inicio.plusDays(dias))) }
        salvar(renda(900).copy(dia = inicio.plusDays(1)))
        val achados = dao.gastosParaRepetir(inicio.plusDays(1), inicio.plusDays(2)).first()
        assertEquals(listOf(4L, 3L, 2L), achados.map { it.anotacao.valor })
        assertEquals("Alimentação", achados.first().nome)
    }

    @Test
    fun editarApagarEDesfazerUmaRendaRefazemOSaldo() = runBlocking {
        comecar()
        salvar(renda(1_050))
        assertEquals(14_050L, livre())
        val salva = dao.anotacoes().first().single()
        salvar(salva.copy(valor = 25))
        assertEquals(13_025L, livre())
        dao.devolver(salva)
        assertEquals(14_050L, livre())
        dao.apagar(salva)
        assertEquals(13_000L, livre())
        dao.devolver(salva)
        assertEquals(14_050L, livre())
    }

    @Test
    fun corrigirParaGastarAceitaAteOLimiteNegativo() = runBlocking {
        comecar()
        val conta = contaId("Banco A")
        dao.corrigir(Comeco(conta, Parte.ParaGastar, -MAIOR_VALOR_EM_CENTAVOS))
        recusa { dao.corrigir(Comeco(conta, Parte.ParaGastar, -MAIOR_VALOR_EM_CENTAVOS - 1)) }
        assertEquals(-MAIOR_VALOR_EM_CENTAVOS, paraGastar().first())
    }

    @Test
    fun editarApagarEDesfazerRefazemOSaldo() = runBlocking {
        comecar()
        salvar(gasto(1_000))
        val salva = dao.anotacoes().first().single()

        salvar(salva.copy(valor = 3_000))
        assertEquals(1, dao.anotacoes().first().size)
        assertEquals(10_000L, livre())

        val editada = dao.anotacoes().first().single()
        dao.apagar(editada)
        assertEquals(13_000L, livre())

        salvar(editada)
        assertEquals(listOf(editada), dao.anotacoes().first())
        assertEquals(10_000L, livre())
    }

    @Test
    fun proximoIdNaoRepeteODeUmaApagada() = runBlocking {
        comecar()
        assertEquals(1L, dao.proximoId())
        val nova = gasto(1_000).copy(id = dao.proximoId())
        // Salvar a mesma de novo não cria outra.
        repeat(2) { salvar(nova) }
        assertEquals(listOf(nova), dao.anotacoes().first())
        dao.apagar(nova)
        assertEquals(null, dao.anotacao(nova.id))
        assertEquals(nova.id + 1, dao.proximoId())
    }

    @Test
    fun trocarODiaAoEditarEDesfazerRefazemOSaldo() = runBlocking {
        comecar()
        salvar(gasto(1_000, hoje))
        val salva = dao.anotacoes().first().single()
        assertEquals(12_000L, livre())

        // Agendada, só conta quando o dia chegar; ao voltar para hoje, conta de novo.
        salvar(salva.copy(dia = hoje.plusDays(1)))
        assertEquals(13_000L, livre())
        salvar(salva)
        assertEquals(12_000L, livre())

        val antiga = salva.copy(dia = inicio.minusDays(1), mudaSaldo = false)
        salvar(antiga)
        assertEquals(13_000L, livre())
        dao.apagar(antiga)
        salvar(antiga)
        assertEquals(listOf(antiga), dao.anotacoes().first())
        assertEquals(13_000L, livre())
    }

    @Test
    fun trocarContaOuTipoAoEditarRefazOSaldo() = runBlocking {
        comecar()
        salvar(gasto(1_000))
        val salva = dao.anotacoes().first().single()

        salvar(salva.copy(contaId = contaId("Banco B")))
        assertEquals(listOf(15_000L, -3_000L, null), paraGastar())

        salvar(renda(1_000).copy(id = salva.id))
        assertEquals(listOf(16_000L, -2_000L, null), paraGastar())
    }

    @Test
    fun dadosContinuamDepoisDeFechar() = runBlocking {
        comecar()
        salvar(gasto(1_000).copy(descricao = "  Lanche "))
        val antes = dao.anotacoes().first()
        banco.close()
        abrir()
        assertEquals(antes, dao.anotacoes().first())
        assertEquals("Lanche", antes.single().descricao)
        assertEquals(12_000L, livre())
    }

    @Test
    fun anotacoesVemDaMaisRecenteParaAMaisAntiga() = runBlocking {
        comecar()
        salvar(gasto(1, dia = inicio.plusDays(1)))
        salvar(gasto(2, dia = inicio))
        salvar(gasto(3, dia = inicio.plusDays(1)))
        assertEquals(listOf(3L, 1L, 2L), dao.anotacoes().first().map { it.valor })
        assertEquals(
            listOf(3L to "Alimentação", 1L to "Alimentação"),
            dao.ultimasAnotacoes(2, hoje).first().map { it.anotacao.valor to it.categoria }
        )
    }

    @Test
    fun antesDoPrimeiroUsoSoMudaOSaldoSeAPessoaQuiser() = runBlocking {
        comecar()
        salvar(gasto(1_000, dia = inicio.minusDays(1)).copy(mudaSaldo = false))
        assertEquals(13_000L, livre())
        salvar(gasto(500, dia = inicio.minusDays(1)))
        assertEquals(12_500L, livre())
        assertEquals(2, dao.ultimasAnotacoes(3, hoje).first().size)
    }

    @Test
    fun agendadaSoMudaOSaldoQuandoODiaChega() = runBlocking {
        comecar()
        val amanha = hoje.plusDays(1)
        salvar(gasto(700, dia = hoje.plusDays(2)))
        salvar(gasto(1_000, dia = amanha))
        assertEquals(13_000L, livre())
        assertTrue(dao.ultimasAnotacoes(3, hoje).first().isEmpty())
        assertEquals(listOf(1_000L, 700L), dao.agendadas(hoje).first().map { it.anotacao.valor })

        assertEquals(12_000L, livreParaGastar(dao.contasComSaldo(amanha).first().map { it.saldo }))
        assertEquals(listOf(1_000L), dao.ultimasAnotacoes(3, amanha).first().map { it.anotacao.valor })
        assertEquals(listOf(700L), dao.agendadas(amanha).first().map { it.anotacao.valor })
    }

    @Test
    fun recusaAnotacaoForaDasRegras() = runBlocking {
        comecar()
        val gasto = gasto(1_000)
        recusa { salvar(gasto.copy(valor = -1)) }
        recusa { salvar(gasto.copy(valor = 0)) }
        recusa { salvar(gasto.copy(valor = MAIOR_VALOR_EM_CENTAVOS + 1)) }
        recusa { salvar(gasto.copy(necessidadeOuDesejo = null)) }
        recusa { salvar(renda(1_000).copy(necessidadeOuDesejo = NecessidadeOuDesejo.Desejo)) }
        recusa { salvar(gasto.copy(categoriaId = renda(1).categoriaId)) }
        recusa { salvar(gasto.copy(contaId = contaId("Banco D"))) }
        recusa { salvar(gasto.copy(mudaSaldo = false)) }
        assertTrue(dao.anotacoes().first().isEmpty())
    }

    @Test
    fun recusaPrimeiroUsoForaDasRegras() = runBlocking {
        val conta = Conta(nome = "Banco A", inicialParaGastar = 0)
        recusa { dao.comecar(emptyList(), inicio) }
        recusa { dao.comecar(listOf(conta.copy(inicialParaGastar = null, inicialGuardado = 1)), inicio) }
        recusa { dao.comecar(listOf(conta, conta.copy(inicialParaGastar = null)), inicio) }
        recusa { dao.comecar(listOf(conta.copy(inicialGuardado = -1)), inicio) }
        recusa { dao.comecar(listOf(conta.copy(inicialGuardado = MAIOR_VALOR_EM_CENTAVOS + 1)), inicio) }
        recusa { dao.comecar(listOf(conta.copy(inicialParaGastar = MAIOR_VALOR_EM_CENTAVOS + 1)), inicio) }
        recusa { dao.comecar(listOf(conta.copy(inicialParaGastar = -MAIOR_VALOR_EM_CENTAVOS - 1)), inicio) }
        recusa { dao.comecar(listOf(conta.copy(nome = " ")), inicio) }
        recusa { dao.comecar(listOf(conta, conta.copy(nome = "banco a ")), inicio) }
        assertTrue(dao.contasComSaldo(hoje).first().isEmpty())
    }

    @Test
    fun primeiroUsoRepetidoNaoDeixaContasPelaMetade() = runBlocking {
        comecar()
        assertTrue(runCatching { comecar() }.isFailure)
        assertEquals(3, dao.contasComSaldo(hoje).first().size)
    }

    @Test
    fun corrigirOValorInicialRefazOSaldoEDesfazerDevolve() = runBlocking {
        comecar()
        salvar(gasto(1_000))
        val antes = dao.contas().first()
        val bancoB = antes[1]
        dao.corrigir(Comeco(antes[0].id, Parte.ParaGastar, 18_000))
        dao.corrigir(Comeco(bancoB.id, Parte.Guardado, 0))
        assertEquals(listOf(17_000L, -2_000L, null), paraGastar())
        assertEquals(listOf(null, 0L, 20_000L), dao.contasComSaldo(hoje).first().map { it.saldo.guardado })

        antes.flatMap { it.comecos }.forEach { dao.devolver(it) }
        assertEquals(antes, dao.contas().first())
        assertEquals(listOf(14_000L, -2_000L, null), paraGastar())
    }

    @Test
    fun valorInicialForaDaRegraERecusado() = runBlocking {
        comecar()
        val (a, b, d) = dao.contas().first().map { it.id }
        recusa { dao.corrigir(Comeco(b, Parte.Guardado, -1)) }
        recusa { dao.corrigir(Comeco(a, Parte.ParaGastar, MAIOR_VALOR_EM_CENTAVOS + 1)) }
        // A conta não ganha uma parte que não tinha.
        recusa { dao.corrigir(Comeco(a, Parte.Guardado, 100)) }
        recusa { dao.corrigir(Comeco(d, Parte.ParaGastar, 100)) }
    }

    @Test
    fun jaAconteceramTrazTodasMenosAsAgendadas() = runBlocking {
        comecar()
        (1L..5L).forEach { salvar(gasto(it * 100)) }
        salvar(gasto(900, dia = hoje.plusDays(1)))
        assertEquals(listOf(500L, 400L, 300L, 200L, 100L), dao.jaAconteceram(hoje).first().map { it.anotacao.valor })
    }
}

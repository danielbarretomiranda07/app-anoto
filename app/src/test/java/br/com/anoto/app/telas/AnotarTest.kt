package br.com.anoto.app.telas

import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.AnotacaoNaLista
import br.com.anoto.app.dados.Configuracao
import br.com.anoto.app.dados.NecessidadeOuDesejo
import br.com.anoto.app.dados.Tipo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AnotarTest {
    private val hoje = LocalDate.of(2027, 1, 16)
    private val configuracao = Configuracao(contaDeGastosId = 1, contaDeRendasId = 2, comecouEm = hoje.minusDays(30))
    private val gasto = AnotacaoDigitada(
        Tipo.Gasto, valor = "1250", descricao = " Lanche ", categoriaId = 3,
        necessidadeOuDesejo = NecessidadeOuDesejo.Desejo, contaId = 4, dia = hoje.minusDays(1)
    )

    private fun digitar(vararg teclas: String) =
        teclas.fold(AnotacaoDigitada(Tipo.Gasto)) { estado, tecla -> estado.digitar(tecla) }

    @Test
    fun numerosEntramPelaDireita() {
        assertEquals("1200", digitar("1", "2", "00").valor)
        assertEquals("5", digitar("00", "0", "5").valor)
        assertEquals("1", digitar("1", "2").apagarNumero().valor)
        assertEquals("", digitar().apagarNumero().valor)
    }

    @Test
    fun valorPrecisaSerMaiorQueZeroEDentroDoLimite() {
        assertEquals(ErroDeCampo.ValorVazio, digitar().erroNoValor)
        assertEquals(ErroDeCampo.ValorVazio, digitar("00").erroNoValor)
        assertNull(gasto.copy(valor = "1").erroNoValor)
        assertNull(gasto.copy(valor = "99999999999").erroNoValor)
        assertEquals(ErroDeCampo.ValorGrande, gasto.copy(valor = "99999999999").digitar("0").erroNoValor)
    }

    @Test
    fun repetirTrazTudoMenosODia() {
        val ultima = Anotacao(
            9, Tipo.Gasto, 1_250, 3, 4, configuracao.comecouEm.minusDays(1), "Lanche", NecessidadeOuDesejo.Desejo, mudaSaldo = false
        )
        val nova = repetida(ultima, configuracao)
        assertTrue(nova.pronta(configuracao))
        assertEquals(ultima.copy(id = 0, dia = hoje, mudaSaldo = true), nova.paraAnotacao(configuracao, hoje))
        assertEquals("", repetida(ultima.copy(descricao = null), configuracao).descricao)
    }

    @Test
    fun repetirSoPerguntaAoSairSeMudouOQueVeio() {
        val ultima = Anotacao(9, Tipo.Gasto, 1_250, 3, 4, hoje.minusDays(1), "Lanche", NecessidadeOuDesejo.Desejo)
        val nova = repetida(ultima, configuracao)
        listOf(
            nova, nova.copy(contaId = 1), nova.copy(dia = hoje.minusDays(2)), nova.copy(sempreRepetir = true),
            nova.digitar("5").apagarNumero(), nova.mostrarOQueFalta()
        ).forEach { assertFalse("$it", it.mudouOQueRepetiu(ultima)) }
        listOf(
            nova.digitar("0"), nova.copy(necessidadeOuDesejo = NecessidadeOuDesejo.Necessidade)
        ).forEach { assertTrue("$it", it.mudouOQueRepetiu(ultima)) }
    }

    @Test
    fun soGastoPedeNecessidadeOuDesejo() {
        assertTrue(gasto.pronta(configuracao))
        assertFalse(gasto.copy(categoriaId = null).pronta(configuracao))
        assertFalse(gasto.copy(necessidadeOuDesejo = null).pronta(configuracao))
        assertTrue(gasto.copy(tipo = Tipo.Renda, necessidadeOuDesejo = null).pronta(configuracao))
    }

    @Test
    fun antesDoPrimeiroUsoPerguntaSeMudaOValor() {
        val antiga = gasto.copy(dia = configuracao.comecouEm.minusDays(1))
        assertTrue(antiga.faltaMudaSaldo(configuracao))
        assertFalse(antiga.pronta(configuracao))
        assertFalse(antiga.copy(mudaSaldo = false).paraAnotacao(configuracao, hoje).mudaSaldo)
        assertTrue(antiga.copy(mudaSaldo = true).paraAnotacao(configuracao, hoje).mudaSaldo)
        // Ao voltar para um dia mais novo, a resposta deixa de valer.
        assertTrue(antiga.copy(mudaSaldo = false, dia = configuracao.comecouEm).paraAnotacao(configuracao, hoje).mudaSaldo)
        assertTrue(gasto.copy(dia = hoje.plusDays(5)).pronta(configuracao))
    }

    @Test
    fun trocarOTipoLembraOQueEstavaMarcadoEmCadaUm() {
        val renda = gasto.trocarTipo(Tipo.Renda)
        assertNull(renda.categoriaId)
        assertNull(renda.necessidadeOuDesejo)
        assertEquals(listOf(gasto.valor, gasto.descricao, gasto.contaId, gasto.dia), listOf(renda.valor, renda.descricao, renda.contaId, renda.dia))

        val comCategoria = renda.copy(categoriaId = 12)
        assertNull(comCategoria.paraAnotacao(configuracao, hoje).necessidadeOuDesejo)
        val deVolta = comCategoria.trocarTipo(Tipo.Gasto)
        assertEquals(gasto.paraAnotacao(configuracao, hoje), deVolta.paraAnotacao(configuracao, hoje))
        assertEquals(12L, deVolta.trocarTipo(Tipo.Renda).categoriaId)
        assertSame(gasto, gasto.trocarTipo(Tipo.Gasto))
    }

    @Test
    fun soPerguntaAoSairSeAlgoSePerder() {
        val nova = AnotacaoDigitada(Tipo.Gasto)
        assertFalse(nova.temAlgoPreenchido)
        assertFalse(nova.copy(valor = "0", descricao = " ", contaId = 2, dia = hoje).trocarTipo(Tipo.Renda).temAlgoPreenchido)
        assertTrue(nova.digitar("5").temAlgoPreenchido)
        assertTrue(nova.copy(descricao = "a").temAlgoPreenchido)
        assertTrue(nova.copy(categoriaId = 1).temAlgoPreenchido)
        assertTrue(nova.copy(categoriaId = 1).trocarTipo(Tipo.Renda).temAlgoPreenchido)
        assertTrue(nova.copy(necessidadeOuDesejo = NecessidadeOuDesejo.Desejo).temAlgoPreenchido)
    }

    @Test
    fun viraAnotacaoComContaPrincipalEHojeSeNaoTrocar() {
        assertEquals(
            Anotacao(0, Tipo.Gasto, 1250, 3, 4, hoje.minusDays(1), "Lanche", NecessidadeOuDesejo.Desejo),
            gasto.paraAnotacao(configuracao, hoje)
        )
        val simples = gasto.copy(descricao = " ", contaId = null, dia = null)
        assertEquals(
            Anotacao(0, Tipo.Gasto, 1250, 3, 1, hoje, null, NecessidadeOuDesejo.Desejo),
            simples.paraAnotacao(configuracao, hoje)
        )
        assertEquals(2L, simples.trocarTipo(Tipo.Renda).contaEscolhida(configuracao))
    }

    @Test
    fun editarAbreComOQueFoiSalvoESoMudaSeAPessoaMudar() {
        val salva = gasto.paraAnotacao(configuracao, hoje).copy(id = 7)
        val aberta = digitada(salva, configuracao)
        assertTrue(aberta.pronta(configuracao))
        assertEquals(salva, aberta.paraAnotacao(configuracao, hoje).copy(id = 7))
        assertFalse(aberta.mudou(salva, configuracao))
        assertFalse(aberta.copy(descricao = "Lanche ").mostrarOQueFalta().mudou(salva, configuracao))
        assertFalse(aberta.digitar("5").apagarNumero().mudou(salva, configuracao))
        assertTrue(aberta.digitar("5").mudou(salva, configuracao))
        assertTrue(aberta.copy(dia = hoje).mudou(salva, configuracao))
        assertTrue(aberta.copy(contaId = 1).mudou(salva, configuracao))
        assertTrue(aberta.trocarTipo(Tipo.Renda).mudou(salva, configuracao))
        assertFalse(aberta.trocarTipo(Tipo.Renda).trocarTipo(Tipo.Gasto).mudou(salva, configuracao))

        // A resposta sobre o saldo só conta em dias anteriores ao Primeiro uso.
        assertFalse(aberta.copy(mudaSaldo = false).mudou(salva, configuracao))
        val antiga = salva.copy(dia = configuracao.comecouEm.minusDays(1), mudaSaldo = false)
        assertFalse(digitada(antiga, configuracao).mudou(antiga, configuracao))
        assertTrue(digitada(antiga, configuracao).copy(mudaSaldo = true).mudou(antiga, configuracao))
    }

    @Test
    fun editarParaAntesDoPrimeiroUsoPedeAResposta() {
        val antes = configuracao.comecouEm.minusDays(1)
        val comum = gasto.paraAnotacao(configuracao, hoje)
        assertTrue(comum.mudaSaldo)
        val movida = digitada(comum, configuracao).copy(dia = antes)
        assertTrue(movida.faltaMudaSaldo(configuracao))
        assertFalse(movida.pronta(configuracao))
        // A que já era antiga abre com a resposta que a pessoa deu.
        listOf(true, false).forEach {
            assertEquals(it, digitada(comum.copy(dia = antes, mudaSaldo = it), configuracao).mudaSaldo)
        }
    }

    @Test
    fun nomesDosDias() {
        assertEquals("Hoje", nomeDoDia(hoje, hoje))
        assertEquals("Ontem", nomeDoDia(LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 1)))
        assertEquals("Amanhã", nomeDoDia(LocalDate.of(2027, 1, 1), LocalDate.of(2026, 12, 31)))
        assertEquals("14 de janeiro", nomeDoDia(LocalDate.of(2027, 1, 14), hoje))
        assertEquals("1º de janeiro", nomeDoDia(LocalDate.of(2027, 1, 1), hoje))
        assertEquals("30 de dezembro de 2026", nomeDoDia(LocalDate.of(2026, 12, 30), hoje))
    }

    @Test
    fun confereODiaLogoDepoisDaMeiaNoite() {
        assertEquals(60_000L, esperaParaConferirODia(hoje.atTime(12, 0)))
        assertEquals(10_001L, esperaParaConferirODia(hoje.atTime(23, 59, 50)))
        assertEquals(60_000L, esperaParaConferirODia(hoje.atStartOfDay()))
    }

    @Test
    fun mensagemDepoisDeSalvar() {
        assertEquals("Gasto anotado", mensagemDeAnotado(Tipo.Gasto, hoje, hoje))
        assertEquals("Gasto de ontem anotado", mensagemDeAnotado(Tipo.Gasto, hoje.minusDays(1), hoje))
        assertEquals("Renda de 14 de janeiro anotada", mensagemDeAnotado(Tipo.Renda, hoje.minusDays(2), hoje))
        assertEquals("Gasto agendado para 20 de janeiro", mensagemDeAnotado(Tipo.Gasto, hoje.plusDays(4), hoje))
        assertEquals("Renda agendada para amanhã", mensagemDeAnotado(Tipo.Renda, hoje.plusDays(1), hoje))
    }

    @Test
    fun semDescricaoACategoriaNaoSeRepete() {
        val anotacao = gasto.paraAnotacao(configuracao, hoje)
        assertEquals("Você está corrigindo a anotação de ontem, não criando uma nova.", avisoDeCorrecao(hoje.minusDays(1), hoje))
        assertEquals("Você está corrigindo a anotação agendada para 20 de janeiro, não criando uma nova.", avisoDeCorrecao(hoje.plusDays(4), hoje))
        assertEquals("de janeiro", diaSemNumero(hoje.plusDays(2), hoje))
        assertEquals("Amanhã", diaSemNumero(hoje.plusDays(1), hoje))
        assertEquals("de janeiro de 2028", diaSemNumero(LocalDate.of(2028, 1, 4), hoje))
        assertEquals("Lazer, desejo", detalhesDaAnotacao(AnotacaoNaLista(anotacao, "Lazer")))
        assertEquals("Desejo", detalhesDaAnotacao(AnotacaoNaLista(anotacao.copy(descricao = null), "Lazer")))
    }
}

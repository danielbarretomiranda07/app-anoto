package br.com.anoto.app.telas

import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.AnotacaoNaLista
import br.com.anoto.app.dados.GastoIgual
import br.com.anoto.app.dados.Tipo
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RepetirTest {
    private val hoje = LocalDate.of(2027, 1, 31)
    private var id = 100L

    /** Cada uma criada é mais antiga que a anterior, como na lista. */
    private fun anotacao(nome: String?, haDias: Long = 0, categoria: Long = 1, valor: Long = 1_000, tipo: Tipo = Tipo.Gasto) =
        AnotacaoNaLista(Anotacao(id--, tipo, valor, categoria, 1, hoje.minusDays(haDias), nome), "Alimentação")

    private fun nomes(vararg anotacoes: AnotacaoNaLista) = escolhidos(emptySet(), *anotacoes)

    private fun escolhidos(nomes: Set<String>, vararg anotacoes: AnotacaoNaLista) =
        gastosParaRepetir(anotacoes.toList(), nomes.map { GastoIgual(1, it, "Alimentação") }.toSet(), hoje).map { it.nome }

    @Test
    fun escolhidosVemPrimeiroSemRepetirEMesmoComUmaVez() {
        val lista = arrayOf(anotacao("A"), anotacao("B"), anotacao("C"), anotacao("A"), anotacao("A"), anotacao("C"))
        assertEquals(listOf("A"), escolhidos(emptySet(), *lista))
        // Entre os escolhidos, vale a mesma ordem: o mais anotado na frente.
        assertEquals(listOf("C", "B", "A"), escolhidos(setOf("b", "c"), *lista))
    }

    @Test
    fun escolhidoContinuaDepoisDe30Dias() {
        assertEquals(listOf("Novo", "Velho"), escolhidos(setOf("Velho", "Novo"), anotacao("Novo", 2), anotacao("Velho", 90)))
        // As antigas não contam para a regra das 3 vezes, nem para a ordem.
        assertEquals(
            listOf("B", "A"),
            escolhidos(setOf("A", "B"), anotacao("B", 1), anotacao("A", 40), anotacao("A", 50))
        )
        assertEquals(emptyList<String>(), escolhidos(setOf("Apagado"), anotacao("Outro")))
    }

    @Test
    fun escolhidoSoAgendadoApareceComAMaisProxima() {
        val escolhido = setOf(GastoIgual(1, "Internet", "Alimentação"))
        val longe = anotacao("Internet", -40, valor = 9_900)
        val perto = anotacao("Internet", -10, valor = 9_000)
        assertEquals(listOf(perto), gastosParaRepetir(listOf(longe, perto), escolhido, hoje))
        // Se já aconteceu, valem os dados da última vez, e não os da agendada.
        val passada = anotacao("Internet", 50, valor = 8_000)
        assertEquals(listOf(passada), gastosParaRepetir(listOf(longe, perto, passada), escolhido, hoje))
        // Sem escolher, a agendada continua fora.
        assertEquals(emptyList<AnotacaoNaLista>(), gastosParaRepetir(listOf(longe, perto), emptySet(), hoje))
    }

    @Test
    fun agendadaNaoContaNaOrdemDosEscolhidos() {
        // "B" aconteceu por último; a agendada de "A" não pode passar "A" na frente.
        assertEquals(
            listOf("B", "A", "Novo"),
            escolhidos(setOf("A", "B", "Novo"), anotacao("Novo", -5), anotacao("A", -3), anotacao("B", 1), anotacao("A", 2))
        )
    }

    @Test
    fun soAPartirDeTresVezes() {
        assertEquals(emptyList<String>(), nomes())
        assertEquals(emptyList<String>(), nomes(anotacao("Lanche"), anotacao("Lanche")))
        assertEquals(listOf("Lanche"), nomes(anotacao("Lanche"), anotacao("Passagem"), anotacao("Lanche"), anotacao("Passagem"), anotacao("Lanche")))
    }

    @Test
    fun todosOsRepetidosPrimeiroOsMaisAnotadosENoEmpateOMaisRecente() {
        assertEquals(
            listOf("C", "A", "B", "D"),
            nomes(*listOf("A", "B", "C", "D", "D", "B", "A", "C", "C", "D", "B", "A", "C").map { anotacao(it) }.toTypedArray())
        )
    }

    @Test
    fun trazAUltimaVezMesmoComOutroValor() {
        val ultima = anotacao("Lanche", valor = 1_550)
        assertEquals(listOf(ultima), gastosParaRepetir(listOf(ultima, anotacao("Lanche", 1, valor = 900), anotacao("Lanche", 2)), emptySet(), hoje))
    }

    @Test
    fun oNomeIgnoraMaiusculasEspacosEAcentos() {
        assertEquals(listOf("ÁGUA "), nomes(anotacao("ÁGUA "), anotacao("água"), anotacao("agua")))
        // Vale o jeito como foi escrito da última vez.
        assertEquals(listOf("Agua"), nomes(anotacao("Agua"), anotacao("Água"), anotacao("Água")))
        assertEquals(listOf("Pão de açúcar"), nomes(anotacao("Pão de açúcar"), anotacao("pao de acucar"), anotacao("Pao de açucar")))
        // Sem descrição, vale o nome da categoria.
        assertEquals(listOf("Alimentação"), nomes(anotacao(null), anotacao("alimentação"), anotacao(null)))
    }

    @Test
    fun outraCategoriaOuRendaNaoSeMistura() {
        assertEquals(emptyList<String>(), nomes(anotacao("Bolo"), anotacao("Bolo", categoria = 2), anotacao("Bolo")))
        assertEquals(emptyList<String>(), nomes(*Array(3) { anotacao("Bolo", tipo = Tipo.Renda) }))
    }

    @Test
    fun oQueNaoMudaOValorParaGastarTambemConta() {
        val antiga = anotacao("Lanche", 3).let { it.copy(anotacao = it.anotacao.copy(mudaSaldo = false)) }
        assertEquals(listOf("Lanche"), nomes(antiga, antiga, antiga))
    }

    @Test
    fun valemHojeEOs29DiasAnterioresSemAsAgendadas() {
        assertEquals(LocalDate.of(2027, 1, 2), primeiroDiaParaRepetir(hoje))
        assertEquals(listOf("Lanche"), nomes(anotacao("Lanche"), anotacao("Lanche"), anotacao("Lanche", 29)))
        assertEquals(emptyList<String>(), nomes(anotacao("Lanche"), anotacao("Lanche"), anotacao("Lanche", 30)))
        assertEquals(emptyList<String>(), nomes(anotacao("Lanche", -1), anotacao("Lanche"), anotacao("Lanche")))
    }
}

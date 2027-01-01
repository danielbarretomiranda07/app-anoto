package br.com.anoto.app.telas

import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.AnotacaoNaLista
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

    private fun nomes(vararg anotacoes: AnotacaoNaLista) = gastosParaRepetir(anotacoes.toList(), hoje).map { it.nome }

    @Test
    fun soAPartirDeDuasVezes() {
        assertEquals(emptyList<String>(), nomes())
        assertEquals(listOf("Lanche"), nomes(anotacao("Lanche"), anotacao("Passagem"), anotacao("Lanche")))
    }

    @Test
    fun todosOsRepetidosPrimeiroOsMaisAnotadosENoEmpateOMaisRecente() {
        assertEquals(
            listOf("C", "A", "B", "D"),
            nomes(*listOf("A", "B", "C", "D", "D", "B", "A", "C", "C").map { anotacao(it) }.toTypedArray())
        )
    }

    @Test
    fun trazAUltimaVezMesmoComOutroValor() {
        val ultima = anotacao("Lanche", valor = 1_550)
        assertEquals(listOf(ultima), gastosParaRepetir(listOf(ultima, anotacao("Lanche", 1, valor = 900)), hoje))
    }

    @Test
    fun oNomeIgnoraMaiusculasEspacosEAcentos() {
        assertEquals(listOf("ÁGUA "), nomes(anotacao("ÁGUA "), anotacao("água")))
        // Vale o jeito como foi escrito da última vez.
        assertEquals(listOf("Agua"), nomes(anotacao("Agua"), anotacao("Água")))
        assertEquals(listOf("Pão de açúcar"), nomes(anotacao("Pão de açúcar"), anotacao("pao de acucar")))
        // Sem descrição, vale o nome da categoria.
        assertEquals(listOf("Alimentação"), nomes(anotacao(null), anotacao("alimentação")))
    }

    @Test
    fun outraCategoriaOuRendaNaoSeMistura() {
        assertEquals(emptyList<String>(), nomes(anotacao("Bolo"), anotacao("Bolo", categoria = 2)))
        assertEquals(emptyList<String>(), nomes(anotacao("Bolo", tipo = Tipo.Renda), anotacao("Bolo", tipo = Tipo.Renda)))
    }

    @Test
    fun oQueNaoMudaOValorParaGastarTambemConta() {
        val antiga = anotacao("Lanche", 3).let { it.copy(anotacao = it.anotacao.copy(mudaSaldo = false)) }
        assertEquals(listOf("Lanche"), nomes(antiga, antiga))
    }

    @Test
    fun valemHojeEOs29DiasAnterioresSemAsAgendadas() {
        assertEquals(LocalDate.of(2027, 1, 2), primeiroDiaParaRepetir(hoje))
        assertEquals(listOf("Lanche"), nomes(anotacao("Lanche"), anotacao("Lanche", 29)))
        assertEquals(emptyList<String>(), nomes(anotacao("Lanche"), anotacao("Lanche", 30)))
        assertEquals(emptyList<String>(), nomes(anotacao("Lanche", -1), anotacao("Lanche")))
    }
}

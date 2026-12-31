package br.com.anoto.app.telas

import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.AnotacaoNaLista
import br.com.anoto.app.dados.Categoria
import br.com.anoto.app.dados.Tipo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FiltroTest {
    private val categorias = listOf(
        Categoria(1, "Alimentação", Tipo.Gasto, 0),
        Categoria(2, "Lazer", Tipo.Gasto, 1),
        Categoria(3, "Presente", Tipo.Gasto, 2),
        Categoria(4, "Presente", Tipo.Renda, 0)
    )

    private fun item(id: Long, valor: Long, categoria: Long): AnotacaoNaLista {
        val dela = categorias.first { it.id == categoria }
        return AnotacaoNaLista(Anotacao(id, dela.tipo, valor, categoria, 1, LocalDate.of(2027, 1, 2)), dela.nome)
    }

    private val lista = listOf(item(1, 3_000, 1), item(2, 1_000, 2), item(3, 5_000, 3), item(4, 1_000, 4), item(5, 5_001, 1))

    private fun ids(filtro: Filtro) = filtro.aplicar(lista).map { it.anotacao.id }

    @Test
    fun faixaIncluiOsDoisValoresEInverte() {
        val faixa = Filtro(de = "1000", ate = "5000")
        assertEquals(listOf(1L, 2L, 3L, 4L), ids(faixa))
        // Com valores iguais, a mais perto de hoje continua na frente.
        assertEquals(listOf(2L, 4L, 1L, 3L), ids(faixa.copy(ordem = Ordem.MenorValor)))
        assertEquals(listOf(3L, 1L, 2L, 4L), ids(faixa.copy(ordem = Ordem.MaiorValor)))
        assertEquals(listOf(4L, 3L, 2L, 1L), ids(faixa.copy(ordem = Ordem.LongeDeHoje)))
    }

    @Test
    fun soUmLimiteJaVale() {
        assertEquals(listOf(3L, 5L), ids(Filtro(de = "5000")))
        assertEquals(listOf(2L, 4L), ids(Filtro(ate = "1000")))
        assertEquals(5, ids(Filtro(de = "0", ate = "0")).size)
    }

    @Test
    fun variasCategoriasEOTipo() {
        assertEquals(listOf(2L, 4L), ids(Filtro(categorias = setOf(2, 4))))
        assertEquals(listOf(4L), ids(Filtro(tipo = Tipo.Renda)))
        // As marcadas do outro tipo não contam.
        val soGasto = Filtro(tipo = Tipo.Gasto, categorias = setOf(3, 4)).arrumado(categorias)
        assertEquals(setOf(3L), soGasto.categorias)
        assertEquals(listOf(3L), ids(soGasto))
        assertEquals(listOf(1L, 2L, 3L, 5L), ids(Filtro(tipo = Tipo.Gasto, categorias = setOf(4)).arrumado(categorias)))
    }

    @Test
    fun oQueImpedeDeMostrar() {
        assertTrue(Filtro().pronto)
        assertTrue(Filtro(de = "1000", ate = "1000").pronto)
        assertTrue(Filtro(de = "1000", ate = "0").pronto)
        assertFalse(Filtro(de = "1000", ate = "999").pronto)
        assertFalse(Filtro(de = "999999999999").pronto)
    }

    @Test
    fun ligadoSoQuandoMudaAlgo() {
        assertFalse(Filtro(de = "0", ate = "00").arrumado(categorias).ligado)
        val soOrdem = Filtro(ordem = Ordem.MenorValor)
        assertTrue(soOrdem.ligado)
        assertFalse(soOrdem.esconde)
        assertTrue(Filtro(tipo = Tipo.Renda).esconde)
    }

    @Test
    fun resumoDizOQueFoiEscolhido() {
        assertEquals(
            "Gastos, Alimentação e Lazer, de R$\u00A010,00 até R$\u00A050,00, menor valor primeiro",
            Filtro(Tipo.Gasto, setOf(1, 2), "1000", "5000", ordem = Ordem.MenorValor).resumo(categorias)
        )
        assertEquals("3 categorias, a partir de R$\u00A010,00", Filtro(categorias = setOf(1, 2, 3), de = "1000").resumo(categorias))
        assertEquals("Até R$\u00A010,00", Filtro(ate = "1000").resumo(categorias))
    }

    @Test
    fun nomeQueExisteNosDoisTiposDizQualE() {
        assertEquals("Presente (gasto) e Presente (renda)", Filtro(categorias = setOf(3, 4)).resumo(categorias))
        assertEquals(listOf("Lazer", "Presente (renda)"), Filtro(categorias = setOf(2, 4)).nomesEscolhidos(categorias))
        assertEquals("Gastos, Presente", Filtro(Tipo.Gasto, setOf(3)).resumo(categorias))
    }
}

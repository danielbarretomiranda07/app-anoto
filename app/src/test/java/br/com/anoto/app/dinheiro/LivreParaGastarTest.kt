package br.com.anoto.app.dinheiro

import org.junit.Assert.assertEquals
import org.junit.Test

class LivreParaGastarTest {
    @Test
    fun semContasFicaZerado() = assertEquals(0L, livreParaGastar(emptyList()))

    @Test
    fun somaVariasContasSemOGuardado() {
        val contas = listOf(
            SaldoDaConta(paraGastar = 10_050, guardado = 500_000),
            SaldoDaConta(paraGastar = 2_025)
        )
        assertEquals(12_075L, livreParaGastar(contas))
    }

    @Test
    fun contaSoComGuardadoNaoEntra() {
        val contas = listOf(SaldoDaConta(paraGastar = 0), SaldoDaConta(paraGastar = null, guardado = 80_000))
        assertEquals(0L, livreParaGastar(contas))
    }

    @Test
    fun contaDevendoDiminuiOLivre() {
        val contas = listOf(SaldoDaConta(paraGastar = -15_000), SaldoDaConta(paraGastar = 10_000))
        assertEquals(-5_000L, livreParaGastar(contas))
    }

    @Test
    fun guardadoSomaSoOGuardado() {
        val contas = listOf(
            SaldoDaConta(paraGastar = -15_000, guardado = 20_010),
            SaldoDaConta(paraGastar = null, guardado = 5_005),
            SaldoDaConta(paraGastar = 10_000)
        )
        assertEquals(25_015L, totalGuardado(contas))
        assertEquals(0L, totalGuardado(emptyList()))
    }

    @Test
    fun situacaoMudaNoZero() {
        assertEquals(SituacaoDoLivre.Positivo, situacaoDoLivre(1))
        assertEquals(SituacaoDoLivre.Zerado, situacaoDoLivre(0))
        assertEquals(SituacaoDoLivre.Negativo, situacaoDoLivre(-1))
    }
}

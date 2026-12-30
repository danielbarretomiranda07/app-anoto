package br.com.anoto.app.dinheiro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DinheiroTest {
    private fun confereFormato(esperado: String, centavos: Long) =
        assertEquals(esperado, formatarReais(centavos).replace('\u00A0', ' '))

    @Test
    fun formataCentavosEZero() {
        confereFormato("R$ 0,00", 0)
        confereFormato("R$ 0,05", 5)
        confereFormato("R$ 0,50", 50)
        confereFormato("R$ 12,50", 1250)
    }

    @Test
    fun formataMilhares() {
        confereFormato("R$ 999,99", 99_999)
        confereFormato("R$ 1.000,00", 100_000)
        confereFormato("R$ 1.234,56", 123_456)
        confereFormato("R$ 999.999.999,99", MAIOR_VALOR_EM_CENTAVOS)
    }

    @Test
    fun formataNegativos() {
        confereFormato("-R$ 0,05", -5)
        confereFormato("-R$ 1.234,56", -123_456)
        confereFormato("-R$ 92.233.720.368.547.758,08", Long.MIN_VALUE)
    }

    @Test
    fun digitosEntramPelaDireitaComoCentavos() {
        assertEquals(1L, lerCentavos(soDigitos("1")))
        assertEquals(12L, lerCentavos(soDigitos("12")))
        assertEquals(1200L, lerCentavos(soDigitos("1200")))
        assertEquals(123_456L, lerCentavos(soDigitos("R$ 1.234,56")))
        assertEquals("0,12", formatarSemSinal(12))
        assertEquals("1.234,56", formatarSemSinal(123_456))
    }

    @Test
    fun zerosNaFrenteNaoContam() {
        assertEquals("0", soDigitos("0"))
        assertEquals("0", soDigitos("000"))
        assertEquals("12", soDigitos("0012"))
        assertEquals(0L, lerCentavos("0"))
    }

    @Test
    fun semNumerosFicaVazio() {
        listOf("", " ", "abc", ",", "-").forEach { assertEquals("", soDigitos(it)) }
        assertNull(lerCentavos(""))
    }

    @Test
    fun recusaValorGrandeDemais() {
        assertEquals(MAIOR_VALOR_EM_CENTAVOS, lerCentavos("99999999999"))
        assertNull(lerCentavos("100000000000"))
        assertNull(lerCentavos(soDigitos("9".repeat(30))))
    }
}

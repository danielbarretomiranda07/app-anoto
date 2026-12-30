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
    fun leValoresDigitados() {
        assertEquals(1200L, lerReais("12"))
        assertEquals(1250L, lerReais("12,5"))
        assertEquals(1205L, lerReais("12,05"))
        assertEquals(123_456L, lerReais("1234,56"))
        assertEquals(123_456L, lerReais("1.234,56"))
        assertEquals(123_400L, lerReais("1.234"))
        assertEquals(0L, lerReais("0"))
        assertEquals(1200L, lerReais(" 12 "))
    }

    @Test
    fun recusaOQueNaoEntende() {
        listOf("", " ", "abc", "12,", ",50", "12,345", "12.50", "0.500", "000.123", "1.23,00", "1,2,3", "-5", "1 2").forEach {
            assertNull("Deveria recusar \"$it\"", lerReais(it))
        }
    }

    @Test
    fun recusaValorGrandeDemais() {
        assertEquals(MAIOR_VALOR_EM_CENTAVOS, lerReais("999.999.999,99"))
        assertNull(lerReais("1.000.000.000"))
        assertNull(lerReais("9".repeat(30)))
    }
}

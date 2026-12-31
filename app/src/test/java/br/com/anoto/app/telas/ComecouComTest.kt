package br.com.anoto.app.telas

import br.com.anoto.app.dados.Comeco
import br.com.anoto.app.dados.Parte
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ComecouComTest {
    private val devia = Comeco(1, Parte.ParaGastar, -3_500)

    @Test
    fun abreComOValorEACaixaDeAntes() {
        assertEquals(ComecoDigitado("3500", devendo = true), ComecoDigitado(devia))
        assertFalse(ComecoDigitado(devia).mudou(devia))
        assertEquals(3_500L, ComecoDigitado("3500", devendo = false).corrigido(devia)?.valor)
    }

    @Test
    fun vazioOuGrandeDemaisContaComoMudancaMasNaoSalva() {
        val vazio = ComecoDigitado("", devendo = true)
        assertEquals(ErroDeCampo.ValorVazio, vazio.erro)
        assertNull(vazio.corrigido(devia))
        assertTrue(vazio.mudou(devia))
        assertEquals(ErroDeCampo.ValorGrande, ComecoDigitado("999999999999", devendo = false).erro)
    }

    @Test
    fun zeroDevendoContinuaZero() {
        val zero = devia.copy(valor = 0)
        assertFalse(ComecoDigitado("0", devendo = true).mudou(zero))
    }
}

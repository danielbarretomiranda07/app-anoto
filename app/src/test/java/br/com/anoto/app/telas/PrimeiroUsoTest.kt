package br.com.anoto.app.telas

import br.com.anoto.app.dados.Conta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrimeiroUsoTest {
    private val bancoA = ContaDigitada(nome = " Banco A ", valor = "150,00")

    @Test
    fun contaSimples() =
        assertEquals(Conta(nome = "Banco A", inicialParaGastar = 15_000), bancoA.paraConta())

    @Test
    fun devendoFicaNegativoEGuardadoSeparado() {
        val conta = bancoA.copy(devendo = true, tambemGuardado = true, guardado = "200")
        assertEquals(Conta(nome = "Banco A", inicialParaGastar = -15_000, inicialGuardado = 20_000), conta.paraConta())
    }

    @Test
    fun soGuardadoIgnoraOValorParaGastar() {
        val conta = bancoA.copy(soGuardado = true, guardado = "200", devendo = true)
        assertTrue(conta.completa)
        assertEquals(Conta(nome = "Banco A", inicialParaGastar = null, inicialGuardado = 20_000), conta.paraConta())
    }

    @Test
    fun desistirDoGuardadoNaoGuardaOQueFoiDigitado() =
        assertNull(bancoA.copy(tambemGuardado = false, guardado = "200").paraConta().inicialGuardado)

    @Test
    fun apontaOQueFalta() {
        val vazia = ContaDigitada(tambemGuardado = true)
        assertEquals(ErroDeCampo.NomeVazio, vazia.erroNoNome)
        assertEquals(ErroDeCampo.ValorVazio, vazia.erroNoValor)
        assertEquals(ErroDeCampo.ValorVazio, vazia.erroNoGuardado)
        assertEquals(ErroDeCampo.ValorInvalido, bancoA.copy(valor = "12.50").erroNoValor)
        assertNull(bancoA.copy(valor = "0").erroNoValor)
    }

    @Test
    fun soAdicionaContaComAsOutrasPreenchidas() {
        val vazio = PrimeiroUso().adicionar()
        assertEquals(1, vazio.contas.size)
        assertTrue(vazio.mostrarErros)

        val duas = PrimeiroUso().mudar(bancoA).adicionar()
        assertEquals(2, duas.contas.size)
        assertEquals(1, duas.aberta)
        assertFalse(duas.mostrarErros)
    }

    @Test
    fun mostraAContaFechadaQueFicouIncompleta() {
        val estado = PrimeiroUso(contas = listOf(bancoA, ContaDigitada()), aberta = 0)
        assertFalse(estado.pronto)
        assertEquals(1, estado.mostrarOQueFalta().aberta)
    }

    @Test
    fun tirarNaoMexeNaPrimeira() {
        val duas = PrimeiroUso().mudar(bancoA).adicionar()
        assertEquals(listOf(bancoA), duas.tirarAberta().contas)
        assertEquals(duas.contas, duas.abrir(0).tirarAberta().contas)
    }
}

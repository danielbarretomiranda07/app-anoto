package br.com.anoto.app.telas

import br.com.anoto.app.dados.Conta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrimeiroUsoTest {
    private val bancoA = ContaDigitada(nome = " Banco A ", valor = "15000")

    @Test
    fun contaSimples() =
        assertEquals(Conta(nome = "Banco A", inicialParaGastar = 15_000), bancoA.paraConta())

    @Test
    fun devendoFicaNegativoEGuardadoSeparado() {
        val conta = bancoA.copy(devendo = true, tambemGuardado = true, guardado = "20000")
        assertEquals(Conta(nome = "Banco A", inicialParaGastar = -15_000, inicialGuardado = 20_000), conta.paraConta())
    }

    @Test
    fun soGuardadoIgnoraOValorParaGastar() {
        val conta = bancoA.copy(soGuardado = true, guardado = "20000", devendo = true)
        assertTrue(PrimeiroUso(listOf(conta)).pronto)
        assertEquals(Conta(nome = "Banco A", inicialParaGastar = null, inicialGuardado = 20_000), conta.paraConta())
    }

    @Test
    fun desistirDoGuardadoNaoGuardaOQueFoiDigitado() =
        assertNull(bancoA.copy(tambemGuardado = false, guardado = "20000").paraConta().inicialGuardado)

    @Test
    fun apontaOQueFalta() {
        val vazia = ContaDigitada(tambemGuardado = true)
        assertEquals(ErroDeCampo.NomeVazio, PrimeiroUso(listOf(vazia)).erroNoNome(0))
        assertEquals(ErroDeCampo.ValorVazio, vazia.erroNoValor)
        assertEquals(ErroDeCampo.ValorVazio, vazia.erroNoGuardado)
        assertEquals(ErroDeCampo.ValorGrande, bancoA.copy(valor = "100000000000").erroNoValor)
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
    fun recusaNomeRepetido() {
        val repetida = PrimeiroUso(listOf(bancoA, bancoA.copy(nome = "banco a")), aberta = 1)
        assertFalse(repetida.pronto)
        assertEquals(ErroDeCampo.NomeRepetido, repetida.erroNoNome(1))
        assertNull(repetida.erroNoNome(0))
        // Ao abrir a primeira, o aviso passa para ela.
        assertEquals(ErroDeCampo.NomeRepetido, repetida.abrir(0).erroNoNome(0))
        assertTrue(repetida.mudar(bancoA.copy(nome = "Banco B")).pronto)
    }

    @Test
    fun abrirContaIncompletaMostraOQueFalta() {
        val estado = PrimeiroUso(listOf(bancoA, ContaDigitada()))
        assertTrue(estado.abrir(1).mostrarErros)
        assertFalse(estado.abrir(1).abrir(0).mostrarErros)
    }

    @Test
    fun tiraAContaDoMeio() {
        val b = bancoA.copy(nome = "Banco B")
        val d = bancoA.copy(nome = "Banco D")
        val estado = PrimeiroUso(listOf(bancoA, b, d), aberta = 1).tirarAberta()
        assertEquals(listOf(bancoA, d), estado.contas)
        assertEquals(0, estado.aberta)
    }

    @Test
    fun tirarNaoMexeNaPrimeira() {
        val duas = PrimeiroUso().mudar(bancoA).adicionar()
        assertEquals(listOf(bancoA), duas.tirarAberta().contas)
        assertEquals(duas.contas, duas.abrir(0).tirarAberta().contas)
    }
}

package br.com.anoto.app.telas

import br.com.anoto.app.dados.Conta
import br.com.anoto.app.dinheiro.lerReais
import java.io.Serializable

enum class ErroDeCampo { NomeVazio, ValorVazio, ValorInvalido }

/** Uma conta como a pessoa digitou, antes de virar [Conta]. */
data class ContaDigitada(
    val nome: String = "",
    val valor: String = "",
    val devendo: Boolean = false,
    val tambemGuardado: Boolean = false,
    val guardado: String = "",
    val soGuardado: Boolean = false
) : Serializable {
    val pedeGuardado get() = soGuardado || tambemGuardado

    val erroNoNome get() = if (nome.isBlank()) ErroDeCampo.NomeVazio else null
    val erroNoValor get() = if (soGuardado) null else erroEm(valor)
    val erroNoGuardado get() = if (pedeGuardado) erroEm(guardado) else null
    val completa get() = erroNoNome == null && erroNoValor == null && erroNoGuardado == null

    /** Em centavos, já negativo se a pessoa estiver devendo. `null` quando não há essa parte ou falta o valor. */
    val paraGastar get() = if (soGuardado) null else lerReais(valor)?.let { if (devendo) -it else it }
    val valorGuardado get() = if (pedeGuardado) lerReais(guardado) else null

    fun paraConta() = Conta(nome = nome.trim(), inicialParaGastar = paraGastar, inicialGuardado = valorGuardado)

    private fun erroEm(texto: String) = when {
        texto.isBlank() -> ErroDeCampo.ValorVazio
        lerReais(texto) == null -> ErroDeCampo.ValorInvalido
        else -> null
    }
}

/** O que está preenchido no Primeiro uso. Só a conta [aberta] mostra os campos; as outras viram um resumo. */
data class PrimeiroUso(
    val contas: List<ContaDigitada> = listOf(ContaDigitada()),
    val aberta: Int = 0,
    val mostrarErros: Boolean = false,
    val tentativas: Int = 0
) : Serializable {
    val pronto get() = contas.all { it.completa }

    fun mudar(conta: ContaDigitada) =
        copy(contas = contas.mapIndexed { i, atual -> if (i == aberta) conta else atual })

    fun abrir(indice: Int) = copy(aberta = indice, mostrarErros = !contas[indice].completa)

    /** Só abre uma conta nova depois que as outras estiverem preenchidas. */
    fun adicionar() =
        if (pronto) copy(contas = contas + ContaDigitada(), aberta = contas.size, mostrarErros = false)
        else mostrarOQueFalta()

    /** A primeira conta não pode ser tirada. */
    fun tirarAberta() =
        if (aberta == 0) this
        else copy(contas = contas.filterIndexed { i, _ -> i != aberta }, aberta = aberta - 1, mostrarErros = false)

    fun mostrarOQueFalta(): PrimeiroUso {
        val falta = if (contas[aberta].completa) contas.indexOfFirst { !it.completa } else aberta
        return if (falta < 0) this else copy(aberta = falta, mostrarErros = true, tentativas = tentativas + 1)
    }
}

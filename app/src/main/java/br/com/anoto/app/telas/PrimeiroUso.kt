package br.com.anoto.app.telas

import br.com.anoto.app.dados.Conta
import br.com.anoto.app.dinheiro.lerCentavos
import java.io.Serializable

enum class ErroDeCampo { NomeVazio, NomeRepetido, ValorVazio, ValorGrande }

/** Uma conta como a pessoa digitou, antes de virar [Conta]. [valor] e [guardado] têm só dígitos, em centavos. */
data class ContaDigitada(
    val nome: String = "",
    val valor: String = "",
    val devendo: Boolean = false,
    val tambemGuardado: Boolean = false,
    val guardado: String = "",
    val soGuardado: Boolean = false
) : Serializable {
    val pedeGuardado get() = soGuardado || tambemGuardado

    val erroNoValor get() = if (soGuardado) null else erroEm(valor)
    val erroNoGuardado get() = if (pedeGuardado) erroEm(guardado) else null

    /** Em centavos, já negativo se a pessoa estiver devendo. `null` quando não há essa parte ou falta o valor. */
    val paraGastar get() = if (soGuardado) null else lerCentavos(valor)?.let { if (devendo) -it else it }
    val valorGuardado get() = if (pedeGuardado) lerCentavos(guardado) else null

    fun paraConta() = Conta(nome = nome.trim(), inicialParaGastar = paraGastar, inicialGuardado = valorGuardado)

    private fun erroEm(texto: String) = when {
        texto.isEmpty() -> ErroDeCampo.ValorVazio
        lerCentavos(texto) == null -> ErroDeCampo.ValorGrande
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
    val pronto get() = contas.indices.all(::completa)

    fun completa(indice: Int) =
        erroNoNome(indice) == null && contas[indice].erroNoValor == null && contas[indice].erroNoGuardado == null

    fun erroNoNome(indice: Int) = when {
        contas[indice].nome.isBlank() -> ErroDeCampo.NomeVazio
        nomeRepetido(indice) -> ErroDeCampo.NomeRepetido
        else -> null
    }

    /** Entre duas contas com o mesmo nome, o aviso fica na que está aberta ou, se nenhuma estiver, na segunda. */
    private fun nomeRepetido(indice: Int) = contas.indices.any { outra ->
        val mesmoNome = contas[outra].nome.trim().equals(contas[indice].nome.trim(), ignoreCase = true)
        outra != indice && mesmoNome && (indice == aberta || (outra != aberta && outra < indice))
    }

    fun mudar(conta: ContaDigitada) =
        copy(contas = contas.mapIndexed { i, atual -> if (i == aberta) conta else atual })

    fun abrir(indice: Int) = copy(aberta = indice).let { it.copy(mostrarErros = !it.completa(indice)) }

    /** Só abre uma conta nova depois que as outras estiverem preenchidas. */
    fun adicionar() =
        if (pronto) copy(contas = contas + ContaDigitada(), aberta = contas.size, mostrarErros = false)
        else mostrarOQueFalta()

    /** A primeira conta não pode ser tirada. */
    fun tirarAberta() =
        if (aberta == 0) this
        else copy(contas = contas.filterIndexed { i, _ -> i != aberta }, aberta = aberta - 1, mostrarErros = false)

    fun mostrarOQueFalta(): PrimeiroUso {
        val falta = if (completa(aberta)) contas.indices.firstOrNull { !completa(it) } else aberta
        return if (falta == null) this else copy(aberta = falta, mostrarErros = true, tentativas = tentativas + 1)
    }
}

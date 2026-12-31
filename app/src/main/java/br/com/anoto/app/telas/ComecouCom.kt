package br.com.anoto.app.telas

import br.com.anoto.app.dados.Comeco
import br.com.anoto.app.dinheiro.lerCentavos
import java.io.Serializable
import kotlin.math.abs

/** A correção de um [Comeco] como a pessoa digitou. [valor] tem só dígitos, em centavos. */
data class ComecoDigitado(val valor: String, val devendo: Boolean, val mostrarErros: Boolean = false) : Serializable {
    constructor(comeco: Comeco) : this(abs(comeco.valor).toString(), devendo = comeco.valor < 0)

    val erro get() = when {
        valor.isEmpty() -> ErroDeCampo.ValorVazio
        lerCentavos(valor) == null -> ErroDeCampo.ValorGrande
        else -> null
    }

    /** `null` enquanto houver [erro]. */
    fun corrigido(antes: Comeco): Comeco? =
        lerCentavos(valor)?.let { antes.copy(valor = if (devendo) -it else it) }

    fun mudou(antes: Comeco) = corrigido(antes) != antes
}

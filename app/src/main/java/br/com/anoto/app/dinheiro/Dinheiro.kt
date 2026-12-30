package br.com.anoto.app.dinheiro

import kotlin.math.abs

/** Maior valor aceito ao digitar: R$ 999.999.999,99. Evita que as somas passem do limite do `Long` (decisão 050). */
const val MAIOR_VALOR_EM_CENTAVOS = 99_999_999_999L

private val ValorDigitado = Regex("([0-9]+|[1-9][0-9]{0,2}(?:\\.[0-9]{3})+)(?:,([0-9]{1,2}))?")

/** Mostra centavos como "R$ 1.234,56". O espaço não quebra linha, para o valor não se separar do R$. */
fun formatarReais(centavos: Long): String {
    val reais = abs(centavos / 100).toString().reversed().chunked(3).joinToString(".").reversed()
    val resto = abs(centavos % 100).toString().padStart(2, '0')
    val sinal = if (centavos < 0) "-" else ""
    return "${sinal}R$\u00A0$reais,$resto"
}

/**
 * Transforma o que a pessoa digitou ("12", "12,5" ou "1.234,56") em centavos.
 * Devolve `null` quando não dá para entender o valor. "12.50" é recusado, porque o ponto separa milhares (decisão 051).
 */
fun lerReais(texto: String): Long? {
    val partes = ValorDigitado.matchEntire(texto.trim())?.groupValues ?: return null
    val reais = partes[1].replace(".", "").toLongOrNull() ?: return null
    if (reais > MAIOR_VALOR_EM_CENTAVOS / 100) return null
    return reais * 100 + partes[2].padEnd(2, '0').toLong()
}

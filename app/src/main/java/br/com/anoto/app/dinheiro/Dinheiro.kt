package br.com.anoto.app.dinheiro

import kotlin.math.abs

/** Maior valor aceito ao digitar: R$ 999.999.999,99. Evita que as somas passem do limite do `Long` (decisão 050). */
const val MAIOR_VALOR_EM_CENTAVOS = 99_999_999_999L

/** Mostra centavos como "R$ 1.234,56". O espaço não quebra linha, para o valor não se separar do R$. */
fun formatarReais(centavos: Long): String {
    val sinal = if (centavos < 0) "-" else ""
    return "${sinal}R$\u00A0${formatarSemSinal(centavos)}"
}

/** Só o número, como "1.234,56", para os campos que já mostram o R$ ao lado. */
fun formatarSemSinal(centavos: Long): String {
    val reais = abs(centavos / 100).toString().reversed().chunked(3).joinToString(".").reversed()
    val resto = abs(centavos % 100).toString().padStart(2, '0')
    return "$reais,$resto"
}

/** Dígitos guardados ao digitar: um a mais que o limite, para o aviso de valor máximo poder aparecer. */
private const val MAXIMO_DE_DIGITOS = 12

/**
 * Fica só com os números do que foi digitado. Eles são centavos e entram pela direita, como nos apps de banco:
 * "12" é R$ 0,12, e "1200" é R$ 12,00 (decisão 058).
 */
fun soDigitos(texto: String): String {
    val digitos = texto.filter { it in '0'..'9' }
    return digitos.trimStart('0').ifEmpty { digitos.take(1) }.take(MAXIMO_DE_DIGITOS)
}

/** Centavos do que [soDigitos] devolveu, ou `null` se estiver vazio ou passar do limite da decisão 050. */
fun lerCentavos(digitos: String): Long? = digitos.toLongOrNull()?.takeIf { it in 0..MAIOR_VALOR_EM_CENTAVOS }

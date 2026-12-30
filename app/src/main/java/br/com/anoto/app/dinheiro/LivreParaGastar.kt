package br.com.anoto.app.dinheiro

/** Saldo de cada parte de uma conta, em centavos. `null` quando a conta não tem aquela parte (decisão 041). */
data class SaldoDaConta(val paraGastar: Long?, val guardado: Long? = null)

/** Define a cor do topo do Início: azul com [Positivo], cinza-escuro com os outros (decisão 003). */
enum class SituacaoDoLivre { Positivo, Zerado, Negativo }

/** Soma só as partes "para gastar". A fatura do cartão entra na etapa 3 (decisão 009). */
fun livreParaGastar(contas: List<SaldoDaConta>): Long =
    contas.fold(0L) { soma, conta -> Math.addExact(soma, conta.paraGastar ?: 0L) }

fun situacaoDoLivre(livre: Long): SituacaoDoLivre = when {
    livre > 0 -> SituacaoDoLivre.Positivo
    livre == 0L -> SituacaoDoLivre.Zerado
    else -> SituacaoDoLivre.Negativo
}

/** Texto do valor no topo do Início: "R$ X" ou, se for negativo, "Passou R$ X". */
fun textoDoLivre(livre: Long): String =
    if (livre < 0) "Passou ${formatarReais(livre).removePrefix("-")}" else formatarReais(livre)

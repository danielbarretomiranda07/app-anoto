package br.com.anoto.app.telas

import br.com.anoto.app.dados.Tipo
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

/** Os textos ficam sempre em português, mesmo com o celular em outro idioma. */
val Portugues: Locale = Locale.forLanguageTag("pt-BR")

/** "Janeiro" */
fun nomeDoMes(dia: LocalDate): String = mes(dia).replaceFirstChar { it.uppercase() }

/** "Hoje", "Ontem", "Amanhã" ou "14 de janeiro" */
fun nomeDoDia(dia: LocalDate, hoje: LocalDate): String = when (dia) {
    hoje -> "Hoje"
    hoje.minusDays(1) -> "Ontem"
    hoje.plusDays(1) -> "Amanhã"
    else -> diaPorExtenso(dia, hoje)
}

/** "14 de janeiro", com o ano só quando não é o atual. */
fun diaPorExtenso(dia: LocalDate, hoje: LocalDate): String {
    val numero = if (dia.dayOfMonth == 1) "1º" else dia.dayOfMonth.toString()
    val ano = if (dia.year == hoje.year) "" else " de ${dia.year}"
    return "$numero de ${mes(dia)}$ano"
}

/** "Gasto anotado", "Renda de ontem anotada" ou "Gasto agendado para 5 de janeiro" (decisões 069 e 074). */
fun mensagemDeAnotado(tipo: Tipo, dia: LocalDate, hoje: LocalDate): String {
    if (dia > hoje) {
        val agendado = if (tipo == Tipo.Gasto) "Gasto agendado" else "Renda agendada"
        val quando = if (dia == hoje.plusDays(1)) "amanhã" else diaPorExtenso(dia, hoje)
        return "$agendado para $quando"
    }
    val quando = when (dia) {
        hoje -> ""
        hoje.minusDays(1) -> " de ontem"
        else -> " de ${diaPorExtenso(dia, hoje)}"
    }
    return if (tipo == Tipo.Gasto) "Gasto$quando anotado" else "Renda$quando anotada"
}

/**
 * Quanto esperar, em milissegundos, até conferir o dia de novo: até a meia-noite, mas no máximo um minuto,
 * porque a pessoa pode mudar o relógio ou o fuso do celular.
 */
fun esperaParaConferirODia(agora: LocalDateTime): Long {
    val meiaNoite = agora.toLocalDate().plusDays(1).atStartOfDay()
    return (Duration.between(agora, meiaNoite).toMillis() + 1).coerceAtMost(60_000)
}

private fun mes(dia: LocalDate) = dia.month.getDisplayName(TextStyle.FULL, Portugues)

package br.com.anoto.app.ui.theme

import androidx.compose.ui.graphics.Color

/** Cores do app, vindas das decisões 003, 039 e 066 e do rascunho das telas. */
object Cores {
    val Gastar = Color(0xFFA30000)
    val Receber = Color(0xFF073763)

    /** Topo do Início quando o valor para gastar está zerado. */
    val SemLivre = Color(0xFF4A515B)

    /** Topo do Início quando o valor para gastar está negativo. */
    val Negativo = Color(0xFFB5483A)

    val Texto = Color(0xFF14171C)
    val TextoSuave = Color(0xFF5A616B)
    val EmBreve = Color(0xFF8B919B)

    /** "Em breve" em cima do topo do Início, que é escuro. */
    val EmBreveNoAzul = Color(0xFFB9C4D2)
    val EmBreveNoCinza = Color(0xFFC3C7CD)
    val EmBreveNoVermelho = Color(0xFFF3DCD7)

    val Fundo = Color.White
    val FundoSuave = Color(0xFFF3F4F6)
    val Borda = Color(0xFFC9CDD3)
    val BordaCampo = Color(0xFF8A9099)
}

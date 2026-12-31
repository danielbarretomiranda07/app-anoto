package br.com.anoto.app.telas

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo

/** Toca no campo de dinheiro, digita no teclado de números do app e fecha o teclado. */
fun ComposeTestRule.digitarValor(pergunta: String, digitos: String) {
    onNodeWithContentDescription(pergunta).performScrollTo().performClick()
    digitos.forEach { onNodeWithText(it.toString()).performClick() }
    onNodeWithContentDescription("Fechar teclado").performClick()
}

/** Com um teclado aberto, "Salvar" fica escondido (decisão 090): fecha, como a pessoa faria antes de salvar. */
fun ComposeTestRule.fecharTecladoParaSalvar() {
    val aberto = onAllNodes(hasText("OK")).fetchSemanticsNodes().isNotEmpty()
    if (aberto) onNodeWithContentDescription("Fechar teclado").performClick()
    esperarTecladoDoCelular()
}

/** Passa do tempo que Anotar espera pelo teclado do celular, que não abre no Robolectric. */
fun ComposeTestRule.esperarTecladoDoCelular() = mainClock.advanceTimeBy(2_000)

package br.com.anoto.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Abre o app de verdade, anota pelos botões do Início e confere o saldo e a lista. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class AnotarPeloInicioTest {
    @get:Rule
    val tela = createAndroidComposeRule<MainActivity>()

    private fun esperar(texto: String) = tela.waitUntil(10_000) {
        tela.onAllNodes(hasText(texto)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tocar(texto: String) = tela.onNodeWithText(texto).performClick()
    private fun rolarETocar(texto: String) = tela.onNodeWithText(texto).performScrollTo().performClick()

    @Test
    fun gastoERendaMudamOSaldoEAparecemNoInicio() {
        esperar("Começar")
        tela.onNodeWithContentDescription("Qual conta você mais usa?").performTextInput("Banco A")
        tela.onNodeWithContentDescription("Quanto você tem nela agora?").performTextInput("15000")
        tocar("Começar")

        esperar("Gastei")
        tocar("Gastei")
        listOf("1", "0", "00").forEach(::tocar)
        rolarETocar("Alimentação")

        // Girar o celular não perde o que foi preenchido.
        tela.activityRule.scenario.recreate()
        esperar("R$\u00A010,00")
        rolarETocar("Desejo")
        tocar("Salvar")

        esperar("R$\u00A0140,00")
        tela.onNodeWithText("Gasto anotado").assertIsDisplayed()
        tela.onNodeWithText("Alimentação").assertIsDisplayed()
        tela.onNodeWithText("Hoje, desejo").assertIsDisplayed()
        tela.onNodeWithText("\u2212\u00A0R$\u00A010,00").assertIsDisplayed()

        tocar("Recebi")
        tela.onNodeWithText("Entra em").assertExists()
        listOf("5", "00", "00").forEach(::tocar)
        tela.onNodeWithContentDescription("O que foi? (opcional)").performScrollTo().performTextInput("Bico")
        rolarETocar("Extra")
        tocar("Salvar")

        esperar("R$\u00A0640,00")
        tela.onNodeWithText("Renda anotada").assertIsDisplayed()
        tela.onNodeWithText("Hoje, Extra").assertIsDisplayed()
        tela.onNodeWithText("+\u00A0R$\u00A0500,00").assertIsDisplayed()

        tocar("Anotar")
        tela.onNodeWithText("Sai de").assertExists()
        tocar("Cancelar")
        tela.onNodeWithText("Gastei").assertIsDisplayed()
    }
}

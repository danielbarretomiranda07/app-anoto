package br.com.anoto.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.anoto.app.telas.digitarValor
import br.com.anoto.app.telas.fecharTecladoParaSalvar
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

    private fun tocar(texto: String) {
        if (texto == "Salvar") tela.fecharTecladoParaSalvar()
        tela.onNodeWithText(texto).performClick()
    }
    private fun rolarETocar(texto: String) = tela.onNodeWithText(texto).performScrollTo().performClick()

    private fun comecar() {
        esperar("Começar")
        tela.onNodeWithContentDescription("Qual conta você mais usa?").performTextInput("Banco A")
        tela.digitarValor("Quanto você tem nela agora?", "15000")
        tocar("Começar")
        esperar("Gastei")
    }

    @Test
    fun editarApagarEDesfazerPeloInicio() {
        comecar()
        tocar("Gastei")
        listOf("1", "0", "00").forEach(::tocar)
        rolarETocar("Alimentação")
        rolarETocar("Desejo")
        tocar("Salvar")
        esperar("R$\u00A0140,00")

        tocar("Alimentação")
        esperar("Editar anotação")
        // Girar o celular continua na edição da mesma anotação.
        tela.activityRule.scenario.recreate()
        esperar("Editar anotação")
        tocar("R$\u00A010,00")
        tocar("00")
        tocar("Salvar")
        esperar("-R$\u00A0850,00")
        tela.onNodeWithText("Anotação corrigida").assertIsDisplayed()
        tocar("Desfazer")
        esperar("R$\u00A0140,00")
        tela.onNodeWithText("Desfazer").assertDoesNotExist()

        tocar("Alimentação")
        esperar("Editar anotação")
        tocar("Apagar")
        tela.onNode(hasText("Apagar") and hasAnyAncestor(isDialog())).performClick()
        esperar("Anotação apagada")
        esperar("Começou com")
        // O "Desfazer" continua na tela ao girar o celular.
        tela.activityRule.scenario.recreate()
        esperar("Desfazer")
        tocar("Desfazer")
        esperar("R$\u00A0140,00")
        tela.onNodeWithText("Hoje, desejo").assertIsDisplayed()
    }

    @Test
    fun repetirComUmToqueAnotaDeNovo() {
        comecar()
        repeat(2) {
            tocar("Gastei")
            listOf("1", "0", "00").forEach(::tocar)
            tela.onNodeWithContentDescription("O que foi? (opcional)").performScrollTo().performTextInput("Lanche")
            rolarETocar("Alimentação")
            rolarETocar("Desejo")
            tela.onNodeWithText("Repetir com um toque").assertDoesNotExist()
            tocar("Salvar")
            esperar("Gastei")
        }
        esperar("R$\u00A0130,00")
        esperar("Repetir com um toque")

        val botao = hasText("Lanche") and hasText("R$\u00A010,00")
        // Cancelar não salva nada nem pergunta.
        tela.onNode(botao).performClick()
        tocar("Cancelar")
        esperar("R$\u00A0130,00")

        tela.onNode(botao).performClick()
        // Girar o celular continua com tudo preenchido.
        tela.activityRule.scenario.recreate()
        esperar("Salvar")
        tela.onNodeWithText("Lanche").assertExists()
        tela.onNodeWithText("Salvar").performClick()
        esperar("R$\u00A0120,00")
        tela.onNodeWithText("Gasto anotado").assertIsDisplayed()
        tela.onNode(botao).assertIsDisplayed()

        // A próxima anotação nova volta a abrir vazia.
        tocar("Gastei")
        tela.onNodeWithText("Lanche").assertDoesNotExist()
        tela.onNodeWithText("OK").assertExists()
    }

    @Test
    fun gastoERendaMudamOSaldoEAparecemNoInicio() {
        comecar()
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

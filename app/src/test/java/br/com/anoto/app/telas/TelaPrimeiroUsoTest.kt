package br.com.anoto.app.telas

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.anoto.app.MainActivity
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Abre o app de verdade, preenche o Primeiro uso e confere o que ficou salvo. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class TelaPrimeiroUsoTest {
    @get:Rule
    val tela = createAndroidComposeRule<MainActivity>()

    @Before
    fun esperarAbrir() = tela.waitUntil(10_000) {
        tela.onAllNodes(hasText("Começar")).fetchSemanticsNodes().isNotEmpty()
    }

    /** Ao girar, a tela é refeita e só aparece de novo depois que o banco responde. */
    private fun girar() {
        tela.activityRule.scenario.recreate()
        esperarAbrir()
    }

    private fun tocar(texto: String) = tela.onNodeWithText(texto).run {
        if (texto != "Começar") performScrollTo()
        performClick()
    }
    private fun digitar(pergunta: String, texto: String) =
        tela.onNodeWithContentDescription(pergunta).performScrollTo().performTextInput(texto)

    @Test
    fun semPreencherMostraOQueFalta() {
        tocar("Começar")
        tela.onNodeWithText("Digite o nome da conta").assertExists()
        tela.onNodeWithText("Digite o valor. Pode ser 0").assertExists()
    }

    @Test
    fun valorMaximoAvisaJaAoDigitar() {
        val aviso = "O valor máximo é R$\u00A0999.999.999,99"
        digitar("Quanto você tem nela agora?", "99999999999")
        tela.onNodeWithText(aviso).assertDoesNotExist()

        tela.onNodeWithText("999.999.999,99").performTextInput("9")
        tela.onNodeWithText(aviso).performScrollTo().assertIsDisplayed()
        // Só o valor avisa: o nome, ainda vazio, espera a pessoa tentar continuar.
        tela.onNodeWithText("Digite o nome da conta").assertDoesNotExist()

        tela.onNodeWithText("9.999.999.999,99").performTextReplacement("1200")
        tela.onNodeWithText(aviso).assertDoesNotExist()
    }

    @Test
    fun nomeRepetidoAvisaENaoComeca() {
        digitar("Qual conta você mais usa?", "Banco A")
        digitar("Quanto você tem nela agora?", "2000")
        tocar("+ Adicionar outra conta")
        digitar("Qual é a outra conta?", "banco a")
        digitar("Quanto você tem nela agora?", "0")
        tocar("Começar")

        tela.onNodeWithText("Você já tem uma conta com esse nome").performScrollTo().assertIsDisplayed()
        tela.onNodeWithText("Começar").assertIsDisplayed()

        tela.onNodeWithText("banco a").performTextReplacement("Banco B")
        tela.onNodeWithText("Você já tem uma conta com esse nome").assertDoesNotExist()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun valorEntraPelaDireita() {
        digitar("Quanto você tem nela agora?", "12")
        tela.onNodeWithText("0,12").performTextInput("00")
        tela.onNodeWithText("12,00").assertExists()

        // Depois de girar, o próximo número continua entrando no fim.
        girar()
        tela.onNodeWithText("12,00").performScrollTo().performTextInput("5")
        tela.onNodeWithText("120,05").performKeyInput { pressKey(Key.Backspace) }
        tela.onNodeWithText("12,00").assertExists()
    }

    @Test
    fun comecaDevendoComOutraContaGuardada() {
        digitar("Qual conta você mais usa?", "Banco A")
        digitar("Quanto você tem nela agora?", "2000")
        tocar("Estou devendo nesta conta")
        tela.onNodeWithText("Esta conta começa com -R$\u00A020,00.").assertExists()
        tocar("+ Adicionar outra conta")

        tela.onNodeWithContentDescription("Qual é a outra conta?").assertIsFocused()
        digitar("Qual é a outra conta?", "Banco D")
        tocar("Só tem dinheiro guardado")
        digitar("Quanto está guardado?", "20000")
        tela.onNodeWithText("Reserva, não é para gastar").assertDoesNotExist()

        // Girar o celular não apaga o que foi digitado.
        girar()
        tela.onNodeWithText("Banco D").assertExists()

        tocar("Começar")
        tela.waitUntil(10_000) {
            tela.onAllNodes(hasText("-R$\u00A020,00")).fetchSemanticsNodes().isNotEmpty()
        }
        tela.onNodeWithText("Você está devendo").assertIsDisplayed()
        tela.onNode(hasText("Qual conta você mais usa?")).assertDoesNotExist()
    }
}

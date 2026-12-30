package br.com.anoto.app.telas

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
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

    private fun tocar(texto: String) = tela.onNodeWithText(texto).let { if (texto != "Começar") it.performScrollTo(); it.performClick() }
    private fun digitar(pergunta: String, texto: String) =
        tela.onNodeWithContentDescription(pergunta).performScrollTo().performTextInput(texto)

    @Test
    fun semPreencherMostraOQueFalta() {
        tocar("Começar")
        tela.onNodeWithText("Digite o nome da conta").assertExists()
        tela.onNodeWithText("Digite o valor. Pode ser 0").assertExists()
    }

    @Test
    fun comecaDevendoComOutraContaGuardada() {
        digitar("Qual conta você mais usa?", "Banco A")
        digitar("Quanto você tem nela agora?", "20")
        tocar("Estou devendo nesta conta")
        tela.onNodeWithText("Esta conta começa com -R$\u00A020,00.").assertExists()
        tocar("Adicionar outra conta")

        digitar("Qual é a outra conta?", "Banco D")
        tocar("Só tem dinheiro guardado")
        digitar("Quanto está guardado?", "200")

        // Girar o celular não apaga o que foi digitado.
        tela.activityRule.scenario.recreate()
        tela.onNodeWithContentDescription("Qual é a outra conta?").assertTextContains("Banco D")

        tocar("Começar")
        tela.waitUntil(10_000) {
            tela.onAllNodes(hasText("Passou R$\u00A020,00")).fetchSemanticsNodes().isNotEmpty()
        }
        tela.onNodeWithText("Livre para gastar").assertIsDisplayed()
        tela.onNode(hasContentDescription("Qual conta você mais usa?")).assertDoesNotExist()
    }
}

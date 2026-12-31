package br.com.anoto.app.telas

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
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
        // "Começar" e o teclado ficam fixos embaixo, fora do que rola.
        if (texto != "Começar" && texto.toIntOrNull() == null) performScrollTo()
        performClick()
    }
    private fun digitar(pergunta: String, texto: String) =
        tela.onNodeWithContentDescription(pergunta).performScrollTo().performTextInput(texto)

    private fun abrirValor() =
        tela.onNodeWithContentDescription("Quanto você tem nela agora?").performScrollTo().performClick()
    private fun temValor(valor: String) = tela.onNodeWithText("R$\u00A0$valor").assertExists()
    private fun semTeclado() = tela.onNodeWithText("7").assertDoesNotExist()

    @Test
    fun semPreencherMostraOQueFalta() {
        tocar("Começar")
        tela.onNodeWithText("Digite o nome da conta").assertExists()
        tela.onNodeWithText("Digite o valor. Pode ser 0").assertExists()
    }

    @Test
    fun valorMaximoAvisaJaAoDigitar() {
        val aviso = "O valor máximo é R$\u00A0999.999.999,99"
        abrirValor()
        repeat(11) { tocar("9") }
        tela.onNodeWithText(aviso).assertDoesNotExist()

        tocar("9")
        tela.onNodeWithText(aviso).performScrollTo().assertIsDisplayed()
        // Só o valor avisa: o nome, ainda vazio, espera a pessoa tentar continuar.
        tela.onNodeWithText("Digite o nome da conta").assertDoesNotExist()

        tela.onNodeWithContentDescription("Apagar número").performClick()
        tela.onNodeWithText(aviso).assertDoesNotExist()
    }

    @Test
    fun nomeRepetidoAvisaENaoComeca() {
        digitar("Qual conta você mais usa?", "Banco A")
        tela.digitarValor("Quanto você tem nela agora?", "2000")
        tocar("+ Adicionar outra conta")
        digitar("Qual é a outra conta?", "banco a")
        tela.digitarValor("Quanto você tem nela agora?", "0")
        tocar("Começar")

        tela.onNodeWithText("Você já tem uma conta com esse nome").performScrollTo().assertIsDisplayed()
        tela.onNodeWithText("Começar").assertIsDisplayed()

        tela.onNodeWithText("banco a").performTextReplacement("Banco B")
        tela.onNodeWithText("Você já tem uma conta com esse nome").assertDoesNotExist()
    }

    @Test
    fun valorEntraPelaDireita() {
        abrirValor()
        tocar("1")
        tocar("2")
        temValor("0,12")
        tocar("00")
        temValor("12,00")

        // Girar mantém o valor e o teclado aberto no mesmo campo.
        girarComTecladoAberto()
        tocar("5")
        temValor("120,05")
        tela.onNodeWithContentDescription("Apagar número").performClick()
        temValor("12,00")
    }

    private fun girarComTecladoAberto() {
        tela.activityRule.scenario.recreate()
        tela.waitUntil(10_000) {
            tela.onAllNodes(hasText("R$\u00A0", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        tela.waitForIdle()
        tela.onNodeWithText("7").assertIsDisplayed()
    }

    @Test
    fun girarNaoTrocaDeCampoQuandoFaltaONome() {
        tocar("Começar")
        abrirValor()
        tocar("5")
        girarComTecladoAberto()
        tocar("5")
        temValor("0,55")
    }

    @Test
    fun girarNaoTrocaDeCampoNaOutraConta() {
        digitar("Qual conta você mais usa?", "Banco A")
        tela.digitarValor("Quanto você tem nela agora?", "2000")
        tocar("+ Adicionar outra conta")
        abrirValor()
        tocar("5")
        girarComTecladoAberto()
        tocar("5")
        temValor("0,55")
    }

    @Test
    fun tecladoSoAbreAoTocarNoDinheiro() {
        val comecar = tela.onNodeWithText("Começar")
        semTeclado()
        abrirValor()
        tela.onNodeWithText("7").assertIsDisplayed()
        tela.onNodeWithContentDescription("Quanto você tem nela agora?").assertIsDisplayed()
        comecar.assertDoesNotExist()

        tela.onNodeWithContentDescription("Fechar teclado").performClick()
        semTeclado()
        comecar.assertIsDisplayed()

        abrirValor()
        tela.onNodeWithText("7").assertIsDisplayed()
        tela.runOnUiThread { tela.activity.onBackPressedDispatcher.onBackPressed() }
        semTeclado()

        // Escrever o nome fecha.
        abrirValor()
        val nome = tela.onNodeWithContentDescription("Qual conta você mais usa?")
        nome.performScrollTo().performClick()
        semTeclado()

        // Faltar o valor só avisa: abrir continua sendo com o toque.
        tocar("Começar")
        tela.onNodeWithText("Digite o valor. Pode ser 0").assertExists()
        semTeclado()
    }

    @Test
    fun okLevaAoProximoCampoVazio() {
        tocar("Também tenho dinheiro guardado")
        val nome = tela.onNodeWithContentDescription("Qual conta você mais usa?")
        nome.performScrollTo().performTextInput("Banco A")
        tela.onNodeWithText("Banco A").performImeAction()

        tela.onNodeWithContentDescription("Quanto é para gastar?").assertIsDisplayed()
        tocar("5")
        temValor("0,05")
        tela.onNodeWithText("OK").performClick()

        tela.onNodeWithContentDescription("Quanto está guardado?").assertIsDisplayed()
        tocar("8")
        temValor("0,08")
        tela.onNodeWithText("OK").performClick()
        semTeclado()

        // Corrigir o primeiro com o segundo já preenchido só fecha, e o nome também.
        tela.onNodeWithContentDescription("Quanto é para gastar?").performScrollTo().performClick()
        tocar("5")
        temValor("0,55")
        tela.onNodeWithText("OK").performClick()
        semTeclado()
        tela.onNodeWithText("Banco A").performScrollTo().performClick()
        tela.onNodeWithText("Banco A").performImeAction()
        semTeclado()
    }

    @Test
    fun tecladoFechaQuandoOCampoSaiDaTela() {
        tocar("Também tenho dinheiro guardado")
        tela.onNodeWithContentDescription("Quanto está guardado?").performScrollTo().performClick()
        tocar("5")
        temValor("0,05")
        tela.onNodeWithContentDescription("Quanto está guardado?").assertIsDisplayed()
        tocar("Não tenho dinheiro guardado")
        semTeclado()
        tocar("Também tenho dinheiro guardado")
        semTeclado()
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-xhdpi")
    fun deitadoOTecladoRolaJuntoComATela() {
        abrirValor()
        tocar("7")
        temValor("0,07")
        tela.onNodeWithContentDescription("Fechar teclado").performScrollTo().performClick()
        semTeclado()
        tela.onNodeWithText("Começar").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-xhdpi")
    fun deitadoOkRolaAteOProximoCampo() {
        tocar("Também tenho dinheiro guardado")
        digitar("Qual conta você mais usa?", "Banco A")
        tela.onNodeWithText("Banco A").performImeAction()
        tela.onNodeWithContentDescription("Quanto é para gastar?").assertIsDisplayed()
        tela.onNodeWithText("5").performScrollTo().performClick()
        tela.onNodeWithText("OK").performScrollTo().performClick()
        tela.onNodeWithContentDescription("Quanto está guardado?").assertIsDisplayed()
        tela.onNodeWithText("8").performScrollTo().performClick()
        temValor("0,08")
    }

    @Test
    fun comecaDevendoComOutraContaGuardada() {
        digitar("Qual conta você mais usa?", "Banco A")
        tela.digitarValor("Quanto você tem nela agora?", "2000")
        tocar("Estou devendo nesta conta")
        tela.onNodeWithText("Esta conta começa com -R$\u00A020,00.").assertExists()
        tocar("+ Adicionar outra conta")

        tela.onNodeWithContentDescription("Qual é a outra conta?").assertIsFocused()
        digitar("Qual é a outra conta?", "Banco D")
        tocar("Só tem dinheiro guardado")
        tela.digitarValor("Quanto está guardado?", "20000")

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

    @Test
    fun tocarNoResumoDaContaAbreParaAlterar() {
        digitar("Qual conta você mais usa?", "Banco A")
        tela.digitarValor("Quanto você tem nela agora?", "2000")
        tocar("+ Adicionar outra conta")
        tela.onNodeWithText("Conta principal").assertDoesNotExist()
        tela.onNodeWithContentDescription("Alterar Banco A").assertHasClickAction()
        tocar("Banco A")
        tela.onNodeWithText("Conta principal").assertExists()
    }
}

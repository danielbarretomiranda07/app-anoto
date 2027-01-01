package br.com.anoto.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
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
        tela.onNodeWithText("Desejo").assertIsDisplayed()
    }

    @Test
    fun repetirComUmToqueAnotaDeNovo() {
        comecar()
        repeat(3) {
            tocar("Gastei")
            listOf("1", "0", "00").forEach(::tocar)
            tela.onNodeWithContentDescription("O que foi? (opcional)").performScrollTo().performTextInput("Lanche")
            rolarETocar("Alimentação")
            rolarETocar("Desejo")
            tela.onNodeWithText("Repetir com um toque").assertDoesNotExist()
            tocar("Salvar")
            esperar("Gastei")
        }
        esperar("R$\u00A0120,00")
        esperar("Repetir com um toque")

        val botao = hasText("Lanche") and hasText("R$\u00A010,00")
        // Cancelar não salva nada nem pergunta.
        tela.onNode(botao).performClick()
        tocar("Cancelar")
        esperar("R$\u00A0120,00")

        tela.onNode(botao).performClick()
        // Girar o celular continua com tudo preenchido.
        tela.activityRule.scenario.recreate()
        esperar("Salvar")
        tela.onNodeWithText("Lanche").assertExists()
        tela.onNodeWithText("Salvar").performClick()
        esperar("R$\u00A0110,00")
        tela.onNodeWithText("Gasto anotado").assertIsDisplayed()
        tela.onNode(botao).assertIsDisplayed()

        // A próxima anotação nova volta a abrir vazia.
        tocar("Gastei")
        tela.onNodeWithText("Lanche").assertDoesNotExist()
        tela.onNodeWithText("OK").assertExists()
    }

    @Test
    fun escolherUmGastoPoeEmRepetirEDesfazerVolta() {
        comecar()
        val sempre = "Sempre mostrar em Repetir com um toque"
        tocar("Gastei")
        listOf("1", "0", "00").forEach(::tocar)
        rolarETocar("Alimentação")
        rolarETocar("Desejo")
        tela.fecharTecladoParaSalvar()
        rolarETocar(sempre)
        tocar("Salvar")
        esperar("Repetir com um toque")

        // Desmarcar pela edição tira, e "Desfazer" traz de volta.
        tela.onNode(hasText("Desejo")).performClick()
        esperar("Editar anotação")
        tela.onNodeWithText(sempre).performScrollTo().assertIsOn().performClick()
        tocar("Salvar")
        tela.waitUntil(10_000) { tela.onAllNodes(hasText("Repetir com um toque")).fetchSemanticsNodes().isEmpty() }
        esperar("Desfazer")
        tocar("Desfazer")
        esperar("Repetir com um toque")

        // Pelo botão, a caixa também vem marcada.
        tela.onNode(hasText("Alimentação") and hasText("R$\u00A010,00")).performClick()
        tela.onNodeWithText(sempre).performScrollTo().assertIsOn()
    }

    @Test
    fun corrigirPorRepetirMudaAAnotacaoEOAlfinete() {
        comecar()
        tocar("Gastei")
        listOf("1", "0", "00").forEach(::tocar)
        tela.onNodeWithContentDescription("O que foi? (opcional)").performScrollTo().performTextInput("Pasagem")
        rolarETocar("Transporte")
        rolarETocar("Desejo")
        rolarETocar("Sempre mostrar em Repetir com um toque")
        tocar("Salvar")
        esperar("Repetir com um toque")

        val fixado = hasStateDescription("Escolhido por você")
        tela.onNode(fixado).performClick()
        tocar("Pasagem")
        esperar("Editar anotação")
        // Girar o celular continua na correção.
        tela.activityRule.scenario.recreate()
        esperar("Você está corrigindo a anotação de hoje, não criando uma nova.")
        tela.onNodeWithText("Pasagem").performScrollTo().performTextReplacement("Passagem")
        tocar("Salvar")
        esperar("Anotação corrigida")
        // Corrigiu a mesma: o saldo não muda, e só o nome certo fica fixado.
        esperar("R$\u00A0140,00")
        tela.waitUntil(10_000) { tela.onAllNodes(fixado and hasText("Passagem")).fetchSemanticsNodes().size == 1 }
        tela.onNodeWithText("Pasagem").assertDoesNotExist()
        tocar("Desfazer")
        tela.waitUntil(10_000) { tela.onAllNodes(fixado and hasText("Pasagem")).fetchSemanticsNodes().size == 1 }
    }

    @Test
    fun mudarONomePelaListaDeixaOAlfineteNosDois() {
        comecar()
        tocar("Gastei")
        listOf("1", "0", "00").forEach(::tocar)
        tela.onNodeWithContentDescription("O que foi? (opcional)").performScrollTo().performTextInput("Lanche")
        rolarETocar("Alimentação")
        rolarETocar("Desejo")
        rolarETocar("Sempre mostrar em Repetir com um toque")
        tocar("Salvar")
        esperar("Repetir com um toque")
        val fixado = hasStateDescription("Escolhido por você")
        tela.onNode(fixado).performClick()
        tocar("Salvar")
        esperar("R$\u00A0130,00")

        tela.onAllNodes(hasText("Lanche") and hasText("Alimentação, desejo"))[0].performScrollTo().performClick()
        esperar("Editar anotação")
        tela.onNodeWithText("Você está corrigindo", substring = true).assertDoesNotExist()
        tela.onNodeWithText("Lanche").performScrollTo().performTextReplacement("Bolo")
        tocar("Salvar")
        esperar("Anotação corrigida")
        tela.waitUntil(10_000) { tela.onAllNodes(fixado and hasText("Bolo")).fetchSemanticsNodes().size == 1 }
        tela.onNode(fixado and hasText("Lanche")).assertExists()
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
        tela.onNodeWithText("Desejo").assertIsDisplayed()
        tela.onNodeWithText("\u2212\u00A0R$\u00A010,00").assertIsDisplayed()

        tocar("Recebi")
        tela.onNodeWithText("Entra em").assertExists()
        listOf("5", "00", "00").forEach(::tocar)
        tela.onNodeWithContentDescription("O que foi? (opcional)").performScrollTo().performTextInput("Bico")
        rolarETocar("Extra")
        tocar("Salvar")

        esperar("R$\u00A0640,00")
        tela.onNodeWithText("Renda anotada").assertIsDisplayed()
        tela.onNodeWithText("Extra").assertIsDisplayed()
        tela.onNodeWithText("+\u00A0R$\u00A0500,00").assertIsDisplayed()

        tocar("Anotar")
        tela.onNodeWithText("Sai de").assertExists()
        tocar("Cancelar")
        tela.onNodeWithText("Gastei").assertIsDisplayed()
    }
}

package br.com.anoto.app.telas

import android.database.SQLException
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class SalvarPrimeiroUsoTest {
    @get:Rule
    val tela = createComposeRule()

    private var vezes = 0

    private fun abrirPreenchida(salvar: suspend () -> Unit) {
        tela.setContent { TelaPrimeiroUso { vezes++; salvar() } }
        tela.onNodeWithContentDescription("Qual conta você mais usa?").performTextInput("Banco A")
        tela.onNodeWithContentDescription("Quanto você tem nela agora?").performTextInput("15000")
    }

    private fun comecar() = tela.onNodeWithText("Começar").performClick()

    @Test
    fun tocarDuasVezesSalvaUmaSo() {
        abrirPreenchida { awaitCancellation() }
        comecar()
        comecar()
        tela.runOnIdle { assertEquals(1, vezes) }
    }

    @Test
    fun erroAoSalvarAvisaEPermiteTentarDeNovo() {
        abrirPreenchida { throw SQLException("sem espaço") }
        comecar()
        tela.onNodeWithText("Não foi possível salvar. Tente de novo").assertExists()
        tela.onNodeWithText("Banco A").assertExists()
        comecar()
        tela.runOnIdle { assertEquals(2, vezes) }
    }
}

package br.com.anoto.app.telas

import android.database.SQLException
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.anoto.app.dados.Comeco
import br.com.anoto.app.dados.Parte
import br.com.anoto.app.ui.theme.AnotoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class TelaComecouComTest {
    @get:Rule
    val tela = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun falhaAoSalvarAvisaEPermiteTentarDeNovo() {
        val dia = LocalDate.of(2027, 1, 2)
        val antes = Comeco(1, Parte.ParaGastar, 15_000)
        val gravados = mutableListOf<Comeco>()
        var falhar = true
        var salvou = 0
        val salvamento = Salvamento()
        tela.setContent {
            AnotoTheme {
                TelaComecouCom(
                    antes, "Banco A", dia, dia, salvamento,
                    gravar = { if (falhar) throw SQLException("sem espaço") else gravados += it },
                    aoSair = {}, aoSalvar = { salvou++ }
                )
            }
        }
        tela.onNodeWithText("Estou devendo nesta conta").performClick()
        tela.onNodeWithText("Salvar").performClick()
        tela.onNodeWithText("Não foi possível salvar. Tente de novo").assertIsDisplayed()
        assertEquals(0, salvou)

        falhar = false
        tela.onNodeWithText("Salvar").performClick()
        tela.waitUntil(5_000) { tela.waitForIdle(); salvou == 1 }
        assertEquals(listOf(antes.copy(valor = -15_000)), gravados)
    }
}

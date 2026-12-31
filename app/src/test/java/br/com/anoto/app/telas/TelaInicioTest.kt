package br.com.anoto.app.telas

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.anoto.app.dinheiro.SaldoDaConta
import br.com.anoto.app.ui.theme.AnotoTheme
import br.com.anoto.app.ui.theme.Cores
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class TelaInicioTest {
    @get:Rule
    val tela = createAndroidComposeRule<ComponentActivity>()

    private fun abrir(vararg contas: SaldoDaConta) =
        tela.setContent { AnotoTheme { TelaInicio(contas.toList(), LocalDate.of(2027, 1, 2)) } }

    private fun corDoTopo(): Int = tela.runOnIdle {
        val view = tela.activity.window.decorView
        val foto = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(foto))
        foto.getPixel(foto.width - 4, 100)
    }

    private fun mostra(texto: String) = tela.onNodeWithText(texto).performScrollTo().assertIsDisplayed()

    @Test
    fun comDinheiroLivreOTopoEAzul() {
        abrir(SaldoDaConta(15_000, 20_000), SaldoDaConta(2_000), SaldoDaConta(null, 5_000))
        mostra("Janeiro")
        mostra("Para gastar")
        mostra("R$\u00A0170,00")
        mostra("Soma das suas contas")
        mostra("Nada anotado ainda")
        tela.onNodeWithText("R$\u00A0250,00", substring = true).assertIsDisplayed()
        tela.onNodeWithText("Reserva, não é para gastar", substring = true).assertIsDisplayed()
        assertEquals(Cores.Receber.toArgb(), corDoTopo())
    }

    @Test
    fun zeradoOTopoECinza() {
        abrir(SaldoDaConta(0, 20_000))
        mostra("R$\u00A00,00")
        mostra("Suas contas estão zeradas")
        assertEquals(Cores.SemLivre.toArgb(), corDoTopo())
    }

    @Test
    fun negativoMostraQuantoDeve() {
        abrir(SaldoDaConta(-3_500))
        mostra("Você está devendo")
        mostra("-R$\u00A035,00")
        tela.onNodeWithContentDescription("menos R$\u00A035,00").assertExists()
        mostra("Suas contas estão no vermelho")
        assertEquals(Cores.Negativo.toArgb(), corDoTopo())
    }

    @Test
    fun oQueNaoExisteMostraEmBreve() {
        abrir(SaldoDaConta(17_000))
        val itens = listOf("Ver contas", "Gastei", "Recebi", "Anotar", "Cartão", "Mês").map { tela.onNodeWithText(it) } +
            tela.onNodeWithContentDescription("Menu")
        itens.forEach {
            tela.onNodeWithText("Em breve").assertDoesNotExist()
            it.performClick()
            tela.onNodeWithText("Em breve").assertIsDisplayed()
            tela.mainClock.advanceTimeBy(2_000)
        }
        tela.onNodeWithText("Em breve").assertDoesNotExist()
    }
}

package br.com.anoto.app.telas

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.AnotacaoNaLista
import br.com.anoto.app.dados.GastoIgual
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.dinheiro.SaldoDaConta
import br.com.anoto.app.ui.theme.AnotoTheme
import br.com.anoto.app.ui.theme.Cores
import java.time.LocalDate
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class TelaInicioTest {
    @get:Rule
    val tela = createAndroidComposeRule<ComponentActivity>()

    private var ultimas = emptyList<AnotacaoNaLista>()
    private var agendadas = emptyList<AnotacaoNaLista>()
    private var repetir = emptyList<AnotacaoNaLista>()
    private var escolhidos = emptySet<GastoIgual>()
    private val repetidos = mutableListOf<Anotacao>()
    private val abertos = mutableListOf<Tipo>()

    private val viuTodas = mutableListOf<Secao>()

    private fun abrir(vararg contas: SaldoDaConta) = tela.setContent {
        AnotoTheme {
            TelaInicio(
                contas.toList(), ultimas, agendadas, LocalDate.of(2027, 1, 2),
                repetir = repetir, escolhidos = escolhidos, aoRepetir = { repetidos += it }, aoVerTodas = { viuTodas += it }
            ) { abertos += it }
        }
    }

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
        mostra("Soma das suas contas")
        mostra("Começou com")
        tela.onAllNodesWithText("R$\u00A0170,00", substring = true).assertCountEquals(2)
        tela.onNodeWithText("R$\u00A0250,00", substring = true).assertIsDisplayed()
        tela.onNodeWithText("Reserva, não é para gastar", substring = true).assertIsDisplayed()
        assertEquals(Cores.Receber.toArgb(), corDoTopo())
    }

    @Test
    fun zeradoOTopoECinza() {
        abrir(SaldoDaConta(0, 20_000))
        tela.onAllNodesWithText("R$\u00A00,00").assertCountEquals(2)
        mostra("Suas contas estão zeradas")
        assertEquals(Cores.SemLivre.toArgb(), corDoTopo())
    }

    @Test
    fun negativoMostraQuantoDeve() {
        abrir(SaldoDaConta(-3_500))
        mostra("Você está devendo")
        tela.onAllNodesWithText("-R$\u00A035,00").assertCountEquals(2)
        tela.onAllNodesWithContentDescription("menos R$\u00A035,00").assertCountEquals(2)
        mostra("Suas contas estão no vermelho")
        assertEquals(Cores.Negativo.toArgb(), corDoTopo())
    }

    @Test
    fun oQueNaoExisteMostraEmBreve() {
        val anotacao = Anotacao(1, Tipo.Renda, 100, 1, 1, LocalDate.of(2027, 1, 2))
        ultimas = listOf(AnotacaoNaLista(anotacao, "Extra"))
        abrir(SaldoDaConta(17_000))
        val itens = listOf("Ver contas", "Cartão", "Mês").map { tela.onNodeWithText(it) } +
            tela.onNodeWithContentDescription("Menu")
        itens.forEach {
            tela.onNodeWithText("Em breve").assertDoesNotExist()
            it.performClick()
            tela.onNodeWithText("Em breve").assertIsDisplayed()
            tela.mainClock.advanceTimeBy(2_000)
        }
        tela.onNodeWithText("Em breve").assertDoesNotExist()
        tela.onNodeWithText("Começou com").assertDoesNotExist()
    }

    @Test
    fun agendadasFicamSeparadasDasUltimas() {
        val antiga = Anotacao(1, Tipo.Gasto, 100, 1, 1, LocalDate.of(2026, 12, 20), mudaSaldo = false)
        ultimas = listOf(AnotacaoNaLista(antiga, "Lazer"))
        agendadas = listOf(AnotacaoNaLista(antiga.copy(dia = LocalDate.of(2027, 1, 5), mudaSaldo = true), "Casa"))
        abrir(SaldoDaConta(17_000))
        mostra("Não muda o valor para gastar")
        mostra("Agendadas")
        tela.onNodeWithContentDescription("5 de janeiro").performScrollTo().assertIsDisplayed()
        tela.onNodeWithContentDescription("Ver todas as agendadas").assertDoesNotExist()
    }

    @Test
    fun comMaisDeTresAgendadasApareceVerTodas() {
        agendadas = (5..8).map { AnotacaoNaLista(Anotacao(1, Tipo.Renda, 100, 1, 1, LocalDate.of(2027, 1, it)), "Extra") }
        abrir(SaldoDaConta(17_000))
        tela.onNodeWithContentDescription("7 de janeiro").performScrollTo().assertIsDisplayed()
        tela.onNodeWithContentDescription("8 de janeiro").assertDoesNotExist()
        tela.onNodeWithContentDescription("Ver todas as agendadas").performScrollTo().performClick()
        tela.runOnIdle { assertEquals(listOf(Secao.Agendadas), viuTodas) }
    }

    @Test
    fun desfazerFicaCincoSegundos() {
        val antes = Anotacao(1, Tipo.Renda, 100, 1, 1, LocalDate.of(2027, 1, 2))
        var mudanca by mutableStateOf<Mudanca?>(Mudanca(antes, apagou = true))
        var desfez = 0
        tela.mainClock.autoAdvance = false
        tela.setContent {
            AnotoTheme {
                TelaInicio(
                    listOf(SaldoDaConta(100)), emptyList(), emptyList(), LocalDate.of(2027, 1, 2),
                    mudanca = mudanca, aoDesfazer = { desfez++ }, aoPassarOTempoDeDesfazer = { mudanca = null }
                ) {}
            }
        }
        tela.mainClock.advanceTimeBy(4_500)
        tela.onNodeWithText("Anotação apagada").assertIsDisplayed()
        tela.onNodeWithText("Desfazer").performClick()
        tela.mainClock.advanceTimeByFrame()
        assertEquals(1, desfez)
        tela.mainClock.advanceTimeBy(1_000)
        tela.onNodeWithText("Desfazer").assertDoesNotExist()
    }

    @Test
    fun aContagemDoDesfazerEsperaEmSegundoPlanoENaoRecomecaAoGirar() {
        val antes = Anotacao(1, Tipo.Renda, 100, 1, 1, LocalDate.of(2027, 1, 2))
        val mudanca = Mudanca(antes, apagou = true)
        var naTela by mutableStateOf(true)
        var passou = 0
        tela.mainClock.autoAdvance = false
        tela.setContent {
            AnotoTheme {
                if (naTela) TelaInicio(
                    listOf(SaldoDaConta(100)), emptyList(), emptyList(), LocalDate.of(2027, 1, 2),
                    mudanca = mudanca, aoPassarOTempoDeDesfazer = { passou++ }
                ) {}
            }
        }
        tela.mainClock.advanceTimeBy(3_000)
        tela.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        tela.mainClock.advanceTimeBy(20_000)
        assertEquals(0, passou)
        tela.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        // A tela é refeita, como ao girar: só falta o resto do tempo.
        naTela = false
        tela.mainClock.advanceTimeBy(100)
        naTela = true
        tela.mainClock.advanceTimeBy(1_000)
        assertEquals(0, passou)
        tela.mainClock.advanceTimeBy(1_500)
        assertEquals(1, passou)
    }

    private fun gasto(nome: String, valor: Long) =
        AnotacaoNaLista(Anotacao(1, Tipo.Gasto, valor, 1, 1, LocalDate.of(2027, 1, 1), nome), "Alimentação")

    private fun lugar(texto: String) = tela.onNodeWithText(texto).getUnclippedBoundsInRoot()

    @Test
    fun repetirFicaLadoALadoComAMesmaAltura() {
        repetir = listOf(gasto("Lanche da tarde no parque da cidade", 1_000), gasto("Passagem", 500))
        abrir(SaldoDaConta(17_000))
        mostra("Repetir com um toque")
        val lugares = listOf("Lanche da tarde no parque da cidade", "Passagem").map(::lugar)
        assertEquals(1, lugares.map { it.top }.distinct().size)
        assertEquals(1, lugares.map { it.bottom }.distinct().size)
        assertTrue(lugar("Gastei").bottom <= lugares[0].top && lugares[0].bottom <= lugar("Últimas anotações").top)
        tela.onNodeWithText("Passagem").performClick()
        assertEquals(listOf(repetir[1].anotacao), repetidos)
    }

    @Test
    @Config(qualifiers = "w360dp-h700dp-xhdpi")
    fun comTresOuMaisOTerceiroApareceMeioEDaParaDeslizar() {
        val nomes = listOf("Alimentação", "Transporte", "Financeiro", "Lanche", "Passagem")
        repetir = nomes.map { gasto(it, 12_345) }
        abrir(SaldoDaConta(17_000))
        val lugares = nomes.map(::lugar)
        assertEquals(1, lugares.map { it.top to it.bottom }.distinct().size)
        assertEquals(1, lugares.map { (it.right - it.left).value.roundToInt() }.distinct().size)
        // A borda da tela, em 360 dp, corta o terceiro no meio.
        assertEquals(360f, ((lugares[2].left + lugares[2].right) / 2).value, 1f)

        tela.onNodeWithText("Passagem").assertIsNotDisplayed()
        tela.onNodeWithText("Transporte").performTouchInput { swipeLeft(startX = right, endX = right - 2_000f) }
        // No fim, sobra a mesma margem do resto da tela.
        assertEquals(340f, lugar("Passagem").right.value, 1f)
        tela.onNodeWithText("Passagem").assertIsDisplayed().performClick()
        assertEquals(listOf(repetir[4].anotacao), repetidos)
    }

    @Test
    @Config(qualifiers = "w360dp-h700dp-xhdpi")
    fun aoDeslizarUmValorGrandeAlargaOsBotoes() {
        repetir = listOf(gasto("Lanche", 1_000), gasto("Passagem", 500), gasto("Eletrodomésticos importados", 99_999_999_999))
        abrir(SaldoDaConta(17_000))
        val lugares = listOf("Lanche", "Passagem", "Eletrodomésticos importados").map(::lugar)
        assertEquals(1, lugares.map { it.top }.distinct().size)
        assertTrue((lugares[0].right - lugares[0].left).value >= 137f)
    }

    @Test
    fun todasAsLinhasTemAMesmaAltura() {
        val lanche = gasto("Lanche", 1_000)
        val semDescricao = lanche.copy(anotacao = lanche.anotacao.copy(descricao = null), categoria = "Casa")
        val renda = AnotacaoNaLista(Anotacao(2, Tipo.Renda, 100, 1, 1, LocalDate.of(2027, 1, 2)), "Extra")
        ultimas = listOf(lanche, semDescricao, renda)
        agendadas = listOf(
            AnotacaoNaLista(lanche.anotacao.copy(descricao = "Internet", dia = LocalDate.of(2027, 1, 25)), "Alimentação")
        )
        abrir(SaldoDaConta(17_000))
        val alturas = listOf("Lanche", "Casa", "Extra", "Internet").map { lugar(it).run { (bottom - top).value } }
        assertEquals(alturas.toString(), 1, alturas.distinct().size)
    }

    @Test
    fun repetirMostraQuandoOGastoJaEstaAgendado() {
        val internet = gasto("Internet", 9_000)
        repetir = listOf(internet, gasto("Lanche", 1_000), gasto("Passagem", 500))
        escolhidos = setOf(internet.gasto)
        // Vale a mais próxima, e o nome não diferencia maiúsculas.
        agendadas = listOf(5, 25).map {
            AnotacaoNaLista(internet.anotacao.copy(descricao = "internet", dia = LocalDate.of(2027, 1, it)), "Alimentação")
        }
        abrir(SaldoDaConta(17_000))
        tela.onNode(hasStateDescription("Escolhido por você, Agendado para 5 de janeiro")).assert(hasText("Internet"))
        assertEquals(lugar("Lanche").top, lugar("Internet").top)
    }

    @Test
    fun soOsEscolhidosTemAlfineteETocarNeleAbreOGasto() {
        repetir = listOf(gasto("Praia", 3_000), gasto("Lanche", 1_000), gasto("Passagem", 500))
        escolhidos = setOf(repetir[0].gasto)
        abrir(SaldoDaConta(17_000))
        val comAlfinete = tela.onNode(hasStateDescription("Escolhido por você"))
        comAlfinete.assert(hasText("Praia"))
        // O alfinete não muda o tamanho do botão.
        assertEquals(lugar("Lanche").top, lugar("Praia").top)
        comAlfinete.performTouchInput { click(topRight + Offset(-4f, 12f)) }
        assertEquals(listOf(repetir[0].anotacao), repetidos)
    }

    @Test
    fun repetirComPalavraCompridaFicaUmEmbaixoDoOutro() {
        val comprida = "Otorrinolaringologista".repeat(2)
        repetir = listOf(gasto("Lanche", 1_000), gasto(comprida, 1_000))
        abrir(SaldoDaConta(17_000))
        assertTrue(lugar("Lanche").bottom <= lugar(comprida).top)
    }

    @Test
    @Config(fontScale = 1.8f)
    fun repetirComValorGrandeFicaUmEmbaixoDoOutro() {
        repetir = listOf(gasto("Lanche", 1_000), gasto("Reforma", 99_999_999_999))
        abrir(SaldoDaConta(17_000))
        assertTrue(lugar("Lanche").bottom <= lugar("Reforma").top)
        mostra("R$\u00A0999.999.999,99")
    }

    @Test
    fun semGastoRepetidoASecaoNaoAparece() {
        abrir(SaldoDaConta(17_000))
        tela.onNodeWithText("Repetir com um toque").assertDoesNotExist()
    }

    @Test
    fun cadaBotaoAbreNoSeuTipo() {
        abrir(SaldoDaConta(17_000))
        tela.onNodeWithText("Ver todas").assertDoesNotExist()
        listOf("Gastei", "Recebi", "Anotar").forEach { tela.onNodeWithText(it).performClick() }
        assertEquals(listOf(Tipo.Gasto, Tipo.Renda, Tipo.Gasto), abertos)
    }

    @Test
    fun seNaoDesfezAvisaEContinuaPodendoDesfazer() {
        val antes = Anotacao(1, Tipo.Renda, 100, 1, 1, LocalDate.of(2027, 1, 2))
        var desfez = 0
        tela.setContent {
            AnotoTheme {
                TelaInicio(
                    listOf(SaldoDaConta(100)), emptyList(), emptyList(), LocalDate.of(2027, 1, 2),
                    mudanca = Mudanca(antes, apagou = true, naoDesfez = true), aoDesfazer = { desfez++ }
                ) {}
            }
        }
        tela.onNodeWithText("Não foi possível desfazer. Tente de novo").assertIsDisplayed()
        tela.onNodeWithText("Desfazer").performClick()
        tela.runOnIdle { assertEquals(1, desfez) }
    }
}

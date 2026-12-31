package br.com.anoto.app

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.AnotoBanco
import br.com.anoto.app.dados.Conta
import br.com.anoto.app.dados.NecessidadeOuDesejo
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.telas.Salvamento
import br.com.anoto.app.ui.theme.AnotoTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** "Ver todas" e a correção de "Começou com", com o banco de verdade (decisões 092 a 097). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class VerTodasTest {
    @get:Rule
    val tela = createAndroidComposeRule<ComponentActivity>()

    private val voltar = StateRestorationTester(tela)
    private val hoje = LocalDate.of(2027, 1, 20)
    private var salvamento = Salvamento()
    private lateinit var banco: AnotoBanco
    private val dao get() = banco.dao()

    @Before
    fun abrirBanco() {
        banco = AnotoBanco.abrir(InstrumentationRegistry.getInstrumentation().targetContext)
    }

    @After
    fun fechar() = banco.close()

    private fun abrir(gastos: Int = 0, agendados: Int = 0) {
        val configuracao = runBlocking {
            val contas = listOf(
                Conta(nome = "Banco A", inicialParaGastar = 15_000),
                Conta(nome = "Banco D", inicialParaGastar = null, inicialGuardado = 20_000)
            )
            dao.comecar(contas, LocalDate.of(2027, 1, 2))
            val categoria = dao.categorias(Tipo.Gasto).first().first().id
            fun gasto(nome: String, dia: LocalDate) =
                Anotacao(0, Tipo.Gasto, 100, categoria, 1, dia, nome, NecessidadeOuDesejo.Desejo)
            (1..gastos).forEach { dao.salvar(gasto("Gasto $it", hoje)) }
            (1..agendados).forEach { dao.salvar(gasto("Futuro $it", hoje.plusDays(it.toLong()))) }
            requireNotNull(dao.configuracao().first())
        }
        voltar.setContent { AnotoTheme { InicioEAnotar(dao, salvamento, configuracao, hoje) } }
        esperar("Gastei")
    }

    private fun esperar(texto: String) = tela.waitUntil(10_000) {
        tela.onAllNodes(hasText(texto)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tocar(texto: String) = tela.onNodeWithText(texto).performClick()
    private fun topoDe(texto: String) = tela.onNodeWithText(texto).fetchSemanticsNode().boundsInRoot.top
    private fun rolarAte(texto: String) { tela.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(texto)) }

    @Test
    fun depoisDeEditarOuApagarVoltaNaMesmaAltura() {
        abrir(gastos = 40)
        tocar("Ver todas")
        esperar("Todas as anotações")
        rolarAte("Gasto 12")
        val antes = topoDe("Gasto 15")

        tocar("Gasto 15")
        esperar("Editar anotação")
        tocar("Cancelar")
        esperar("Todas as anotações")
        assertEquals(antes, topoDe("Gasto 15"), 1f)
        tela.onNodeWithText("Desfazer").assertDoesNotExist()

        tocar("Gasto 15")
        esperar("Editar anotação")
        tocar("Necessidade")
        tocar("Salvar")
        esperar("Anotação corrigida")
        assertEquals(antes, topoDe("Gasto 15"), 1f)

        tocar("Desfazer")
        tela.waitUntil(10_000) { tela.waitForIdle(); !salvamento.desfazendo }
        tocar("Gasto 15")
        esperar("Editar anotação")
        tocar("Apagar")
        tela.onAllNodes(hasText("Apagar"))[1].performClick()
        esperar("Anotação apagada")
        tela.waitUntil(10_000) { tela.onAllNodes(hasText("Gasto 15")).fetchSemanticsNodes().isEmpty() }
        // A de baixo sobe para o lugar da apagada.
        assertEquals(antes, topoDe("Gasto 14"), 1f)
        tocar("Desfazer")
        esperar("Gasto 15")
        assertEquals(antes, topoDe("Gasto 15"), 1f)

        tocar("Voltar")
        esperar("Gastei")
    }

    @Test
    fun corrigirPeloInicioSemAnotacoes() {
        abrir(agendados = 20)
        tocar("Corrigir")
        esperar("Banco A, para gastar")
        // "Começou com" vem aberto, e as agendadas, fechadas embaixo.
        tela.onNodeWithText("Agendadas (20)").assert(hasStateDescription("Fechada")).assertIsDisplayed()
        tela.onNodeWithText("Banco A, para gastar").assertIsDisplayed()
        tela.onNodeWithText("Banco D, guardado").assertIsDisplayed()

        tocar("Banco A, para gastar")
        esperar("Quanto você tinha em 2 de janeiro?")
        tela.onNodeWithContentDescription("Quanto você tinha em 2 de janeiro?").performClick()
        tela.onNodeWithText("Salvar").assertDoesNotExist()
        repeat(5) { tela.onNodeWithContentDescription("Apagar número").performClick() }
        tocar("OK")
        tocar("Salvar")
        tela.onNodeWithText("Digite o valor. Pode ser 0").assertIsDisplayed()

        tela.onNodeWithContentDescription("Quanto você tinha em 2 de janeiro?").performClick()
        listOf("1", "8", "00", "0").forEach(::tocar)
        tocar("OK")
        tocar("Estou devendo nesta conta")
        tela.onNodeWithText("Quanto você devia em 2 de janeiro?").assertIsDisplayed()

        // O que foi digitado não se perde se o Android encerrar o app.
        salvamento = Salvamento()
        voltar.emulateSavedInstanceStateRestore()
        esperar("Quanto você devia em 2 de janeiro?")
        tocar("Salvar")
        esperar("Valor corrigido")
        esperar("-R$\u00A0180,00")
        tocar("Desfazer")
        esperar("R$\u00A0150,00")
        assertEquals(15_000L, runBlocking { dao.contas().first().first().inicialParaGastar })
    }

    @Test
    fun sairDaCorrecaoSoPerguntaSeAlgoMudou() {
        abrir()
        tocar("Corrigir")
        esperar("Banco D, guardado")
        tocar("Banco D, guardado")
        esperar("Quanto estava guardado em 2 de janeiro?")
        tela.onNodeWithText("Estou devendo nesta conta").assertDoesNotExist()
        tocar("Salvar")
        esperar("Todas as anotações")
        tela.onNodeWithText("Valor corrigido").assertDoesNotExist()

        tocar("Banco D, guardado")
        esperar("Cancelar")
        tela.onNodeWithContentDescription("Quanto estava guardado em 2 de janeiro?").performClick()
        tocar("5")
        tocar("OK")
        tocar("Cancelar")
        tocar("Continuar editando")
        tocar("Cancelar")
        tocar("Sair sem salvar")
        esperar("Todas as anotações")
        assertEquals(20_000L, runBlocking { dao.contas().first().last().inicialGuardado })
    }

    @Test
    fun cadaEntradaAbreASuaParteEmCima() {
        abrir(gastos = 40, agendados = 4)
        tela.onNodeWithContentDescription("Ver todas as agendadas").performClick()
        esperar("Agendadas (4)")
        tela.onNodeWithText("Agendadas (4)").assert(hasStateDescription("Aberta"))
        tela.onNodeWithText("Já aconteceram (40)").assert(hasStateDescription("Fechada"))
        val ordem = listOf("Agendadas (4)", "Futuro 1", "Futuro 4", "Já aconteceram (40)").map(::topoDe)
        assertEquals(ordem.sorted(), ordem)
        tocar("Voltar")
        esperar("Gastei")

        tela.onNodeWithContentDescription("Ver todas").performClick()
        esperar("Já aconteceram (40)")
        // Mesmo com a lista comprida, o título da parte fechada fica à vista.
        tela.onNodeWithText("Agendadas (4)").assertIsDisplayed()
        assertTrue(topoDe("Já aconteceram (40)") < topoDe("Agendadas (4)"))
        tela.onNodeWithText("Futuro 1").assertDoesNotExist()
        rolarAte("Gasto 5")

        // O título preso leva até a parte e abre, sem fechar a outra.
        tocar("Agendadas (4)")
        tela.onNodeWithText("Futuro 1").assertIsDisplayed()
        tela.onNodeWithText("Agendadas (4)").assert(hasStateDescription("Aberta"))
        rolarAte("Gasto 40")
        tela.onNodeWithText("Já aconteceram (40)").assert(hasStateDescription("Aberta"))
        // Longe da parte aberta, o título preso continua levando até ela.
        tocar("Agendadas (4)")
        tela.onNodeWithText("Futuro 2").assertIsDisplayed()

        // Continua igual ao abrir uma anotação e se o Android encerrar o app.
        val antes = topoDe("Futuro 2")
        tocar("Futuro 2")
        esperar("Editar anotação")
        tocar("Cancelar")
        esperar("Futuro 2")
        voltar.emulateSavedInstanceStateRestore()
        esperar("Futuro 2")
        assertEquals(antes, topoDe("Futuro 2"), 1f)

        // As duas podem ficar fechadas.
        tocar("Agendadas (4)")
        tela.onNodeWithText("Futuro 2").assertDoesNotExist()
        rolarAte("Gasto 40")
        tocar("Já aconteceram (40)")
        tela.onNodeWithText("Gasto 40").assertDoesNotExist()
        listOf("Já aconteceram (40)", "Agendadas (4)").forEach {
            tela.onNodeWithText(it).assert(hasStateDescription("Fechada")).assertIsDisplayed()
        }
    }

    @Test
    fun parteQueFicaVaziaDaLugarAOutraEVoltaAoDesfazer() {
        abrir(gastos = 1, agendados = 4)
        runBlocking { dao.anotacoes().first().filter { it.descricao in listOf("Futuro 2", "Futuro 3", "Futuro 4") } }
            .also { esperar("Agendadas") }
            .let { outras ->
                tela.onNodeWithContentDescription("Ver todas as agendadas").performClick()
                esperar("Agendadas (4)")
                runBlocking { outras.forEach { dao.apagar(it) } }
            }
        esperar("Agendadas (1)")
        tocar("Futuro 1")
        esperar("Editar anotação")
        tocar("Apagar")
        tela.onAllNodes(hasText("Apagar"))[1].performClick()
        esperar("Gasto 1")
        tela.waitUntil(10_000) { tela.onAllNodes(hasText("Agendadas (1)")).fetchSemanticsNodes().isEmpty() }
        tocar("Desfazer")
        esperar("Futuro 1")
        tela.onNodeWithText("Agendadas (1)").assert(hasStateDescription("Aberta"))
    }

    @Test
    fun filtrarMostrarELimpar() {
        abrir(gastos = 3, agendados = 2)
        runBlocking {
            val salvas = dao.anotacoes().first()
            fun daqui(nome: String) = salvas.first { it.descricao == nome }
            val lazer = dao.categorias(Tipo.Gasto).first().first { it.nome == "Lazer" }.id
            dao.salvar(daqui("Gasto 1").copy(valor = 5_000))
            dao.salvar(daqui("Gasto 2").copy(valor = 1_000, categoriaId = lazer))
            dao.salvar(daqui("Futuro 1").copy(valor = 2_000))
        }
        tela.onNodeWithContentDescription("Ver todas").performClick()
        esperar("Todas as anotações")
        val icone = tela.onNodeWithContentDescription("Filtrar")
        icone.assert(hasStateDescription("Filtro desligado")).performClick()

        // Faixa invertida avisa e não aplica.
        tela.onNodeWithContentDescription("De").performClick()
        listOf("1", "0", "00").forEach(::tocar)
        tocar("OK")
        tocar("5")
        tocar("OK")
        tocar("Mostrar")
        tela.onNodeWithText("O “Até” não pode ser menor que o “De”").assertIsDisplayed()
        tela.onNodeWithContentDescription("Até").performClick()
        listOf("0", "00").forEach(::tocar)
        tocar("OK")

        tela.onNodeWithText("Categorias").performClick()
        tela.onNodeWithText("Pode marcar mais de uma").assertIsDisplayed()
        tela.onNodeWithContentDescription("Explicar como marcar categorias").performClick()
        tela.onNodeWithText("Sem nenhuma marcada, valem todas as categorias.").assertIsDisplayed()
        tocar("Entendi")
        tela.onNodeWithContentDescription("Limpar as categorias marcadas").assertDoesNotExist()
        tocar("Casa")
        tela.onNodeWithContentDescription("Limpar as categorias marcadas").performClick()
        tela.onNodeWithContentDescription("Limpar as categorias marcadas").assertDoesNotExist()
        tocar("Alimentação")
        tocar("Lazer")
        tocar("Pronto")
        tela.onNodeWithText("Categorias").assertTextContains("Alimentação, Lazer").assertHasClickAction()
        tela.onNodeWithText("Mais perto de hoje primeiro").performScrollTo().assertIsDisplayed()
        tela.onAllNodesWithText("Valor").onLast().performScrollTo().performClick()
        tela.onNodeWithText("Menor valor primeiro").assertIsDisplayed()
        tela.onNodeWithText("Inverter").performScrollTo().performClick()
        tela.onNodeWithText("Maior valor primeiro").assertIsDisplayed()
        tocar("Mostrar")

        esperar("Alimentação e Lazer, de R$\u00A010,00 até R$\u00A050,00, maior valor primeiro")
        icone.assert(hasStateDescription("Filtro ligado"))
        assertTrue(topoDe("Gasto 1") < topoDe("Gasto 2"))
        tela.onNodeWithText("Já aconteceram (2)").assertIsDisplayed()
        tela.onNodeWithText("Agendadas (1)").assertIsDisplayed()
        listOf("Gasto 3", "Futuro 1", "Começou com").forEach { tela.onNodeWithText(it).assertDoesNotExist() }

        // Continua ligado ao abrir uma anotação e voltar.
        tocar("Gasto 2")
        esperar("Editar anotação")
        tocar("Cancelar")
        esperar("Limpar")
        tela.onNodeWithText("Gasto 3").assertDoesNotExist()

        tocar("Limpar")
        esperar("Gasto 3")
        tela.onNodeWithText("Agendadas (2)").assertIsDisplayed()
        icone.assert(hasStateDescription("Filtro desligado"))
    }

    @Test
    fun filtroSemResultadoESairLimpa() {
        abrir(gastos = 1)
        tocar("Ver todas")
        esperar("Todas as anotações")
        tela.onNodeWithContentDescription("Filtrar").performClick()
        tocar("Renda")
        tocar("Mostrar")
        esperar("Nenhuma anotação com esse filtro")
        tocar("Voltar")
        esperar("Gastei")
        tocar("Ver todas")
        esperar("Todas as anotações")
        tela.onNodeWithText("Gasto 1").assertIsDisplayed()
        tela.onNodeWithText("Limpar").assertDoesNotExist()
    }

    private fun abrirFiltro() {
        tela.onNodeWithContentDescription("Ver todas").performClick()
        esperar("Todas as anotações")
        tela.onNodeWithContentDescription("Filtrar").performClick()
    }

    @Test
    fun filtroContinuaSeOAndroidEncerrarOApp() {
        abrir(gastos = 2)
        abrirFiltro()
        tocar("Renda")
        voltar.emulateSavedInstanceStateRestore()
        esperar("Mostrar")
        tocar("Mostrar")
        esperar("Nenhuma anotação com esse filtro")
        voltar.emulateSavedInstanceStateRestore()
        esperar("Nenhuma anotação com esse filtro")
        tela.onNodeWithContentDescription("Filtrar").assert(hasStateDescription("Filtro ligado"))
    }

    @Test
    fun corrigidaQueNaoCombinaMaisSaiDaLista() {
        abrir(gastos = 2)
        abrirFiltro()
        tela.onNodeWithText("Categorias").performClick()
        tocar("Alimentação")
        tocar("Pronto")
        tocar("Mostrar")
        esperar("Já aconteceram (2)")
        tocar("Gasto 2")
        esperar("Editar anotação")
        tocar("Transporte")
        tocar("Salvar")
        esperar("Já aconteceram (1)")
        tela.onNodeWithText("Gasto 2").assertDoesNotExist()
        tocar("Desfazer")
        esperar("Gasto 2")
    }

    @Test
    fun trocarODiaMudaDeParte() {
        abrir(gastos = 2)
        tocar("Ver todas")
        esperar("Já aconteceram (2)")
        tocar("Gasto 2")
        esperar("Editar anotação")
        tela.onNodeWithContentDescription("Trocar o dia").performScrollTo().performClick()
        tocar("Amanhã")
        tocar("Salvar")
        esperar("Agendadas (1)")
        tela.onNodeWithText("Já aconteceram (1)").assertIsDisplayed()
        tela.onNodeWithText("Gasto 2").assertDoesNotExist()
    }

    @Test
    fun soComAOrdemTrocadaComecouComContinua() {
        abrir(gastos = 2)
        abrirFiltro()
        // Tocar na frase vale o mesmo que tocar em "Inverter".
        tocar("Mais perto de hoje primeiro")
        tocar("Mostrar")
        esperar("Mais longe de hoje primeiro")
        assertTrue(topoDe("Gasto 1") < topoDe("Gasto 2"))
        tela.onNodeWithText("Começou com").assertIsDisplayed()
    }

    @Test
    fun limparCategoriasSoApareceComAlgumaMarcadaAVista() {
        abrir(gastos = 1)
        abrirFiltro()
        tela.onNodeWithText("Categorias").performClick()
        tocar("Casa")
        tocar("Pronto")
        tocar("Renda")
        tela.onNodeWithText("Categorias").performClick()
        tela.onNodeWithContentDescription("Limpar as categorias marcadas").assertDoesNotExist()
    }

    @Test
    fun desfazerEsperaComOFiltroAberto() {
        abrir(gastos = 1)
        tocar("Ver todas")
        esperar("Todas as anotações")
        tocar("Gasto 1")
        esperar("Editar anotação")
        tocar("Necessidade")
        tocar("Salvar")
        esperar("Anotação corrigida")
        tela.onNodeWithContentDescription("Filtrar").performClick()
        tela.onNodeWithText("Desfazer").assertDoesNotExist()
        tela.mainClock.advanceTimeBy(10_000)
        tocar("Cancelar")
        tela.onNodeWithText("Desfazer").assertIsDisplayed()
        tela.mainClock.advanceTimeBy(6_000)
        tela.onNodeWithText("Desfazer").assertDoesNotExist()
    }

    @Test
    fun trocarSoApareceComCategoriaEscolhida() {
        abrir(gastos = 1)
        abrirFiltro()
        tela.onNodeWithText("Trocar").assertDoesNotExist()
        tela.onNodeWithText("Categorias").performClick()
        tocar("Casa")
        tocar("Pronto")
        tela.onNodeWithText("Categorias").assertTextContains("Casa").assertTextContains("Trocar").performClick()
        tela.onNodeWithText("Pode marcar mais de uma").assertIsDisplayed()
    }

    @Test
    fun correcaoJaSalvaNaoFicaAbertaNemPassaParaAProxima() {
        abrir()
        tocar("Corrigir")
        esperar("Banco A, para gastar")
        tocar("Banco A, para gastar")
        esperar("Cancelar")
        runBlocking { dao.corrigir(dao.contas().first().first().comecos.first().copy(valor = 100)) }
        salvamento = Salvamento()
        voltar.emulateSavedInstanceStateRestore()
        esperar("Todas as anotações")
        esperar("R$\u00A01,00")
        tocar("Banco D, guardado")
        esperar("Cancelar")
        tocar("Salvar")
        esperar("Todas as anotações")
        val contas = runBlocking { dao.contas().first() }
        assertEquals(100L, contas.first().inicialParaGastar)
        assertEquals(20_000L, contas.last().inicialGuardado)
    }

    @Test
    fun diaEValorVoltamAoSentidoInicial() {
        abrir(gastos = 1)
        abrirFiltro()
        val valor = tela.onAllNodesWithText("Valor").onLast()
        valor.performScrollTo().performClick()
        tocar("Menor valor primeiro")
        // O que já está escolhido não muda nada, e o leitor de tela lê a nova ordem.
        valor.performClick()
        tela.onNodeWithText("Maior valor primeiro")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        tocar("Dia")
        tocar("Mais perto de hoje primeiro")
        tocar("Dia")
        tela.onNodeWithText("Mais longe de hoje primeiro").assertIsDisplayed()
        valor.performClick()
        tela.onNodeWithText("Menor valor primeiro").assertIsDisplayed()
    }
}

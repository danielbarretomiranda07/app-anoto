package br.com.anoto.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.AnotoBanco
import br.com.anoto.app.dados.Conta
import br.com.anoto.app.dados.NecessidadeOuDesejo
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.telas.Salvamento
import br.com.anoto.app.ui.theme.AnotoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** O Android encerra o app em segundo plano: o que está na tela volta, mas o resultado de salvar ou apagar se perde. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class VoltarDepoisDeEncerradoTest {
    @get:Rule
    val tela = createAndroidComposeRule<ComponentActivity>()

    private val voltar = StateRestorationTester(tela)
    private val hoje = LocalDate.of(2027, 1, 2)
    private var salvamento = Salvamento()
    private lateinit var banco: AnotoBanco
    private val dao get() = banco.dao()
    private lateinit var gasto: Anotacao

    @Before
    fun abrir() {
        banco = AnotoBanco.abrir(InstrumentationRegistry.getInstrumentation().targetContext)
        val configuracao = runBlocking {
            dao.comecar(listOf(Conta(nome = "Banco A", inicialParaGastar = 15_000)), hoje)
            val categoria = dao.categorias(Tipo.Gasto).first().first().id
            gasto = Anotacao(1, Tipo.Gasto, 1_000, categoria, 1, hoje, "Lanche", NecessidadeOuDesejo.Desejo)
            requireNotNull(dao.configuracao().first())
        }
        voltar.setContent { AnotoTheme { InicioEAnotar(dao, salvamento, configuracao, hoje) } }
        esperar("Gastei")
    }

    @After
    fun fechar() = banco.close()

    private fun esperar(texto: String) = tela.waitUntil(10_000) {
        tela.onAllNodes(hasText(texto)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tocar(texto: String) = tela.onNodeWithText(texto).performClick()

    private fun encerrarEVoltar() {
        salvamento = Salvamento()
        voltar.emulateSavedInstanceStateRestore()
    }

    private fun abrirLanche() {
        runBlocking { dao.salvar(gasto) }
        esperar("Lanche")
        tocar("Lanche")
        esperar("Editar anotação")
    }

    @Test
    fun apagadaNaoVoltaParaATelaDeEditar() {
        abrirLanche()
        runBlocking { dao.apagar(gasto) }
        encerrarEVoltar()
        esperar("Começou com")
    }

    @Test
    fun edicaoQueNaoFoiSalvaContinuaAberta() {
        abrirLanche()
        tocar("Necessidade")
        encerrarEVoltar()
        // A tela só volta depois de o banco responder.
        esperar("Salvar")
        tocar("Salvar")
        esperar("Anotação corrigida")
        assertEquals(
            listOf(gasto.copy(necessidadeOuDesejo = NecessidadeOuDesejo.Necessidade)),
            runBlocking { dao.anotacoes().first() }
        )
    }

    @Test
    fun novaJaSalvaNaoFicaAbertaParaDuplicar() {
        tocar("Gastei")
        tela.waitForIdle()
        // Dá tempo de a tela reservar o número da anotação nova.
        runBlocking { dao.proximoId(); delay(300) }
        tela.waitForIdle()
        runBlocking { dao.salvar(gasto.copy(id = dao.proximoId())) }
        encerrarEVoltar()
        esperar("Lanche")
        esperar("Gastei")
    }

    @Test
    fun aProximaNovaNaoVemComOQueJaFoiSalvo() {
        tocar("Gastei")
        esperar("R$\u00A00,00")
        tocar("5")
        esperar("R$\u00A00,05")
        // Dá tempo de a tela reservar o número da anotação nova.
        runBlocking { dao.proximoId(); delay(300) }
        tela.waitForIdle()
        runBlocking { dao.salvar(gasto.copy(id = dao.proximoId())) }
        encerrarEVoltar()
        esperar("Lanche")
        tocar("Gastei")
        esperar("Cancelar")
        tela.onNodeWithText("R$\u00A00,05").assertDoesNotExist()
    }
}

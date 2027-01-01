package br.com.anoto.app.telas

import android.database.SQLException
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.Categoria
import br.com.anoto.app.dados.Configuracao
import br.com.anoto.app.dados.ContaComSaldo
import br.com.anoto.app.dados.NecessidadeOuDesejo
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.dinheiro.SaldoDaConta
import br.com.anoto.app.ui.theme.AnotoTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class TelaAnotarTest {
    @get:Rule
    val tela = createAndroidComposeRule<ComponentActivity>()

    private val hoje = LocalDate.of(2027, 1, 16)
    private val bancoA = ContaComSaldo(1, "Banco A", SaldoDaConta(15_000))
    private val bancoB = ContaComSaldo(2, "Banco B", SaldoDaConta(2_000))
    private val soGuardado = ContaComSaldo(3, "Banco D", SaldoDaConta(null, 20_000))
    private val categorias =
        listOf("Alimentação", "Transporte", "Casa").mapIndexed { i, nome -> Categoria(i + 1L, nome, Tipo.Gasto, i) } +
            listOf("Trabalho", "Extra", "Venda").mapIndexed { i, nome -> Categoria(i + 11L, nome, Tipo.Renda, i) }

    /** Refaz a tela, como ao girar o celular. */
    private val girar = StateRestorationTester(tela)
    private val salvamento = Salvamento()
    private val salvas = mutableListOf<Anotacao>()
    private val escolhas = mutableListOf<Boolean?>()
    private var saiu = 0
    private var concluiu = 0
    private var corrigiu = 0
    private val apagadas = mutableListOf<Anotacao>()
    private var apagou = 0
    private val lanche = Anotacao(9, Tipo.Gasto, 1_000, 3, 2, hoje.minusDays(1), "Lanche", NecessidadeOuDesejo.Desejo)

    private fun abrir(
        tipo: Tipo = Tipo.Gasto,
        contas: List<ContaComSaldo> = listOf(bancoA, bancoB, soGuardado),
        inicio: LocalDate = hoje.minusDays(9),
        editando: Anotacao? = null,
        repetindo: Anotacao? = null,
        jaEscolhido: Boolean = false,
        corrigindo: Boolean = false,
        apagar: suspend () -> Unit = {},
        salvar: suspend () -> Unit = {}
    ) = girar.setContent {
        AnotoTheme {
            TelaAnotar(
                tipo, contas, categorias, Configuracao(contaDeGastosId = 1, contaDeRendasId = 1, comecouEm = inicio), hoje,
                salvamento = salvamento, gravar = { anotacao, escolha -> salvas += anotacao; escolhas += escolha; salvar() }, aoSair = { saiu++ }, aoSalvar = { concluiu++ },
                editando = editando, repetindo = repetindo, jaEscolhido = jaEscolhido, aoCorrigir = { corrigiu++ }, corrigindo = corrigindo,
                apagar = { apagadas += it; apagar() }, aoApagar = { apagou++ }
            )
        }
    }

    private fun tocar(texto: String) {
        if (texto == "Salvar") tela.fecharTecladoParaSalvar()
        tela.onNodeWithText(texto).performClick()
    }
    private fun rolarETocar(texto: String) = tela.onNodeWithText(texto).performScrollTo().performClick()
    private fun mostra(texto: String) = tela.onNodeWithText(texto).assertIsDisplayed()
    private fun naoMostra(texto: String) = tela.onNodeWithText(texto).assertDoesNotExist()
    private fun trocar(oQue: String) = tela.onNodeWithContentDescription("Trocar $oQue").performScrollTo().performClick()
    private fun voltar() = tela.runOnUiThread { tela.activity.onBackPressedDispatcher.onBackPressed() }

    private fun fecharTeclado() = tela.onNodeWithContentDescription("Fechar teclado").performClick()

    private fun confirmarApagar() =
        tela.onNode(hasText("Apagar") and hasAnyAncestor(isDialog())).performClick()

    private fun preencherGasto() {
        tocar("1")
        tocar("2")
        tocar("00")
        rolarETocar("Alimentação")
        rolarETocar("Desejo")
    }

    private val sempre = "Sempre mostrar em Repetir com um toque"

    @Test
    fun aCaixaDeRepetirSoExisteEmGastoEVaiJuntoAoSalvar() {
        abrir()
        fecharTeclado()
        tela.onNodeWithText(sempre).performScrollTo().assertIsOff()
        tocar("Renda")
        naoMostra(sempre)
        tocar("Gasto")
        // Só a caixa marcada não é trabalho perdido.
        rolarETocar(sempre)
        tela.onNodeWithText(sempre).assertIsOn()
        tocar("Cancelar")
        tela.runOnIdle { assertEquals(1, saiu) }
        tocar("R$\u00A00,00")
        preencherGasto()
        tocar("Salvar")
        tela.runOnIdle { assertEquals(listOf<Boolean?>(true), escolhas) }
    }

    @Test
    fun aoEditarMexerSoNaCaixaContaComoMudanca() {
        abrir(editando = lanche, jaEscolhido = true)
        tela.onNodeWithText(sempre).performScrollTo().assertIsOn().performClick()
        tocar("Cancelar")
        mostra("Sair sem salvar as mudanças?")
        tocar("Continuar editando")
        tocar("Salvar")
        tela.runOnIdle {
            assertEquals(listOf(lanche), salvas)
            assertEquals(listOf<Boolean?>(false), escolhas)
        }
    }

    @Test
    fun aoRepetirACaixaVemMarcadaESairNaoPergunta() {
        abrir(repetindo = lanche, jaEscolhido = true)
        tela.onNodeWithText(sempre).performScrollTo().assertIsOn().performClick()
        tocar("Cancelar")
        tela.runOnIdle { assertEquals(1, saiu) }
    }

    @Test
    fun salvarSemPreencherMostraTudoOQueFalta() {
        abrir()
        naoMostra("Digite o valor")
        tocar("Salvar")
        listOf("Digite o valor", "Escolha a categoria", "Foi necessidade ou desejo?").forEach {
            tela.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
        preencherGasto()
        listOf("Digite o valor", "Escolha a categoria", "Foi necessidade ou desejo?").forEach(::naoMostra)
        tocar("Salvar")
        tela.runOnIdle { assertEquals(1, concluiu) }
    }

    @Test
    fun salvaOQueFoiPreenchidoComOutraContaEOutroDia() {
        abrir()
        preencherGasto()
        tela.onNodeWithContentDescription("O que foi? (opcional)").performScrollTo().performTextInput("Lanche")
        trocar("a conta")
        naoMostra("Banco D")
        tocar("Banco B")
        trocar("o dia")
        tocar("Ontem")
        tocar("Salvar")
        tela.runOnIdle {
            assertEquals(
                listOf(Anotacao(0, Tipo.Gasto, 1200, 1, 2, hoje.minusDays(1), "Lanche", NecessidadeOuDesejo.Desejo)),
                salvas
            )
        }
    }

    @Test
    fun repetirAbrePreenchidoEBastaSalvar() {
        abrir(repetindo = lanche)
        naoMostra("OK")
        naoMostra("Apagar")
        mostra("R$\u00A010,00")
        tela.onNodeWithText("Hoje").assertExists()
        tela.onNodeWithText("Banco B").assertExists()
        tela.onNodeWithText("Salvar").assertIsDisplayed().performClick()
        tela.runOnIdle { assertEquals(listOf(lanche.copy(id = 0, dia = hoje)), salvas) }
    }

    @Test
    fun repetirMostraONomeEACategoriaSemDeixarMudar() {
        abrir(repetindo = lanche)
        listOf("Repetir gasto", "Lanche", "Casa").forEach(::mostra)
        listOf("Anotar", "Gasto", "Renda", "Guardar", "Mais").forEach(::naoMostra)
        tela.onNodeWithContentDescription("O que foi? (opcional)").assertDoesNotExist()
        rolarETocar("Necessidade")
        trocar("a conta")
        tocar("Banco A")
        trocar("o dia")
        tocar("Ontem")
        tocar("Salvar")
        tela.runOnIdle {
            val salva = lanche.copy(
                id = 0, dia = hoje.minusDays(1), contaId = 1, necessidadeOuDesejo = NecessidadeOuDesejo.Necessidade
            )
            assertEquals(listOf(salva), salvas)
        }
    }

    @Test
    fun corrigirPelaLinhaDoNomeSoPerguntaSeAlgoMudou() {
        abrir(repetindo = lanche)
        tocar("Lanche")
        tela.runOnIdle { assertEquals(1, corrigiu) }
        rolarETocar("Necessidade")
        tocar("Lanche")
        tocar("Continuar anotando")
        tela.runOnIdle { assertEquals(1, corrigiu) }
        tocar("Lanche")
        tocar("Descartar")
        tela.runOnIdle {
            assertEquals(2, corrigiu)
            assertEquals(0, saiu)
            assertEquals(emptyList<Anotacao>(), salvas)
        }
    }

    @Test
    fun soAvisaQualAnotacaoCorrigeQuandoVemDeRepetir() {
        abrir(editando = lanche, corrigindo = true)
        mostra("Você está corrigindo a anotação de ontem, não criando uma nova.")
    }

    @Test
    fun editarPelaListaNaoMostraOAviso() {
        abrir(editando = lanche)
        naoMostra("Você está corrigindo a anotação de ontem, não criando uma nova.")
    }

    @Test
    fun repetirSemDescricaoMostraACategoriaUmaVezEOkSoFechaOTeclado() {
        abrir(repetindo = lanche.copy(descricao = null))
        mostra("Casa")
        tocar("R$\u00A010,00")
        tocar("5")
        tocar("OK")
        naoMostra("OK")
        mostra("R$\u00A0100,05")
        tocar("Salvar")
        tela.runOnIdle { assertEquals(listOf(lanche.copy(id = 0, dia = hoje, descricao = null, valor = 10_005)), salvas) }
    }

    @Test
    fun repetirSoPerguntaAoSairSeAlgoMudou() {
        abrir(repetindo = lanche)
        tocar("Cancelar")
        naoMostra("Descartar esta anotação?")
        tela.runOnIdle { assertEquals(1, saiu) }
        rolarETocar("Necessidade")
        tocar("Cancelar")
        mostra("Descartar esta anotação?")
        tocar("Descartar")
        tela.runOnIdle { assertEquals(2, saiu) }
    }

    @Test
    fun maisAbreTodasEMostraAEscolhida() {
        abrir()
        rolarETocar("Mais")
        mostra("Categorias de gasto")
        tocar("Casa")
        naoMostra("Categorias de gasto")
        naoMostra("Mais")
        tela.onNodeWithText("Casa").performScrollTo().assertIsSelected()
        tela.onNodeWithText("Alimentação").assertIsNotSelected()
    }

    @Test
    fun trocarParaRendaMudaAsCategoriasEMantemOValor() {
        abrir()
        preencherGasto()
        rolarETocar("Renda")
        mostra("R$\u00A012,00")
        naoMostra("Alimentação")
        naoMostra("Necessidade")
        naoMostra("Cartão")
        tela.onNodeWithText("Entra em").assertExists()
        rolarETocar("Extra")
        tocar("Salvar")
        tela.runOnIdle { assertEquals(listOf(Anotacao(0, Tipo.Renda, 1200, 12, 1, hoje)), salvas) }
    }

    @Test
    fun guardarECartaoMostramEmBreve() {
        abrir()
        listOf("Guardar", "Cartão").forEach {
            rolarETocar(it)
            mostra("Em breve")
            tela.mainClock.advanceTimeBy(2_000)
            naoMostra("Em breve")
        }
    }

    @Test
    fun adicionarCategoriaMostraEmBreve() {
        abrir(Tipo.Renda)
        rolarETocar("Mais")
        tocar("+ Adicionar categoria")
        mostra("Em breve")
        mostra("Categorias de renda")
    }

    @Test
    @Config(qualifiers = "w360dp-h700dp-xhdpi")
    fun comOTecladoFechadoATelaCabeSemRolar() {
        abrir()
        fecharTeclado()
        naoMostra("7")
        listOf("Gasto", "R$\u00A00,00", "Desejo", "Banco A", "Hoje", "Salvar").forEach(::mostra)
        tocar("R$\u00A00,00")
        tocar("7")
        mostra("R$\u00A00,07")
    }

    @Test
    fun comUmaContaSoNaoHaTrocar() {
        abrir(contas = listOf(bancoA, soGuardado))
        tela.onNodeWithText("Banco A").assertExists()
        tela.onNodeWithContentDescription("Trocar a conta").assertDoesNotExist()
        tela.onNodeWithText("Banco A").assertHasNoClickAction()
    }

    @Test
    fun tocarNoNomeDaContaOuNoDiaAbreAEscolha() {
        abrir()
        rolarETocar("Banco A")
        tocar("Fechar")
        rolarETocar("Hoje")
        mostra("Outro dia")
    }

    private fun escolherNoCalendario(dia: String) {
        trocar("o dia")
        tocar("Outro dia")
        tela.onNodeWithText(dia, substring = true).performClick()
        mostra("Escolher")
        tocar("Escolher")
        naoMostra("Escolher")
    }

    @Test
    fun diaAntesDoPrimeiroUsoPerguntaSeMudaOValor() {
        abrir(inicio = hoje)
        preencherGasto()
        naoMostra("Muda o valor para gastar?")
        escolherNoCalendario("14 de janeiro")
        mostra("Muda o valor para gastar?")
        tocar("Salvar")
        mostra("Escolha sim ou não")
        rolarETocar("Não")
        naoMostra("Escolha sim ou não")
        tocar("Salvar")
        tela.runOnIdle {
            assertEquals(hoje.minusDays(2), salvas.single().dia)
            assertEquals(false, salvas.single().mudaSaldo)
        }
    }

    @Test
    fun amanhaEUmAtalhoEFicaAgendado() {
        abrir()
        preencherGasto()
        trocar("o dia")
        val alturas = listOf("Ontem", "Amanhã", "Outro dia").map { tela.onNodeWithText(it).fetchSemanticsNode().positionInRoot.y }
        assertEquals(alturas.sorted(), alturas)
        tocar("Amanhã")
        mostra("Amanhã")
        mostra("Só muda o valor para gastar amanhã")
        tocar("Salvar")
        tela.runOnIdle { assertEquals(hoje.plusDays(1), salvas.single().dia) }
    }

    @Test
    fun diaFuturoAvisaQuandoOValorMuda() {
        abrir()
        preencherGasto()
        escolherNoCalendario("20 de janeiro")
        mostra("Só muda o valor para gastar em 20 de janeiro")
        naoMostra("Muda o valor para gastar?")
        tocar("Salvar")
        tela.runOnIdle { assertEquals(hoje.plusDays(4), salvas.single().dia) }
    }

    @Test
    fun valorMaximoAvisaJaAoDigitar() {
        abrir()
        repeat(11) { tocar("9") }
        naoMostra("O valor máximo é R$\u00A0999.999.999,99")
        tocar("9")
        mostra("O valor máximo é R$\u00A0999.999.999,99")
        tela.onNodeWithContentDescription("Apagar número").performClick()
        naoMostra("O valor máximo é R$\u00A0999.999.999,99")
    }

    @Test
    fun semNadaPreenchidoSaiDireto() {
        abrir()
        tocar("Cancelar")
        tela.runOnIdle { assertEquals(1, saiu) }
        voltar()
        naoMostra("7")
        tela.runOnIdle { assertEquals(1, saiu) }
        voltar()
        tela.runOnIdle { assertEquals(2, saiu) }
    }

    @Test
    fun comAlgoPreenchidoPerguntaAntesDeSair() {
        abrir()
        tocar("5")
        voltar()
        naoMostra("7")
        naoMostra("Descartar esta anotação?")
        voltar()
        mostra("Descartar esta anotação?")
        tocar("Continuar anotando")
        mostra("R$\u00A00,05")
        tocar("Cancelar")
        tela.runOnIdle { assertEquals(0, saiu) }
        tocar("Descartar")
        tela.runOnIdle { assertEquals(1, saiu) }
    }

    @Test
    fun editarAbrePreenchidoESemTeclado() {
        abrir(editando = lanche)
        mostra("Editar anotação")
        mostra("R$\u00A010,00")
        mostra("Lanche")
        mostra("Banco B")
        mostra("Ontem")
        tela.onNodeWithText("Casa").assertIsSelected()
        tela.onNodeWithText("Desejo").assertIsSelected()
        naoMostra("7")
        tocar("R$\u00A010,00")
        tocar("5")
        tocar("Salvar")
        tela.runOnIdle {
            assertEquals(listOf(lanche.copy(valor = 10_005)), salvas)
            assertEquals(1, concluiu)
        }
    }

    @Test
    fun editarSemMudarNadaSaiDireto() {
        abrir(editando = lanche)
        tocar("Cancelar")
        voltar()
        tocar("Salvar")
        tela.runOnIdle {
            assertEquals(3, saiu)
            assertEquals(emptyList<Anotacao>(), salvas)
        }
    }

    @Test
    fun trocarOTipoEVoltarMantemAsEscolhas() {
        abrir(editando = lanche)
        rolarETocar("Renda")
        tela.onNodeWithText("Extra").assertIsNotSelected()
        // Girar o celular no meio da troca também não perde nada.
        girar.emulateSavedInstanceStateRestore()
        rolarETocar("Gasto")
        tela.onNodeWithText("Casa").assertIsSelected()
        tela.onNodeWithText("Desejo").assertIsSelected()
        tocar("Cancelar")
        tela.runOnIdle { assertEquals(1, saiu) }
    }

    @Test
    fun sairDaEdicaoComMudancaPergunta() {
        abrir(editando = lanche)
        rolarETocar("Necessidade")
        voltar()
        mostra("Sair sem salvar as mudanças?")
        naoMostra("Descartar")
        tocar("Continuar editando")
        tela.onNodeWithText("Necessidade").assertIsSelected()
        tocar("Cancelar")
        tocar("Sair sem salvar")
        tela.runOnIdle {
            assertEquals(1, saiu)
            assertEquals(emptyList<Anotacao>(), salvas)
        }
    }

    @Test
    fun apagarSoExisteAoEditar() {
        abrir()
        naoMostra("Apagar")
    }

    @Test
    fun apagarPedeConfirmacao() {
        abrir(editando = lanche)
        tocar("Apagar")
        mostra("Apagar esta anotação?")
        girar.emulateSavedInstanceStateRestore()
        tocar("Continuar editando")
        naoMostra("Apagar esta anotação?")
        tela.runOnIdle { assertEquals(emptyList<Anotacao>(), apagadas) }
        tocar("Apagar")
        confirmarApagar()
        tela.runOnIdle {
            assertEquals(listOf(lanche), apagadas)
            assertEquals(1, apagou)
        }
    }

    @Test
    fun girarEnquantoApagaNaoApagaDeNovo() {
        val terminou = CompletableDeferred<Unit>()
        abrir(editando = lanche, apagar = { terminou.await() })
        // Apaga a que está salva, mesmo com mudanças não salvas na tela.
        rolarETocar("Necessidade")
        tocar("Apagar")
        confirmarApagar()
        girar.emulateSavedInstanceStateRestore()
        tocar("Apagar")
        naoMostra("Apagar esta anotação?")
        terminou.complete(Unit)
        tela.runOnIdle {
            assertEquals(listOf(lanche), apagadas)
            assertEquals(1, apagou)
            assertEquals(0, concluiu)
        }
    }

    @Test
    fun erroAoApagarAvisaENaoFicaParaAProxima() {
        abrir(editando = lanche, apagar = { throw SQLException("sem espaço") })
        tocar("Apagar")
        confirmarApagar()
        mostra("Não foi possível apagar. Tente de novo")
        tocar("Cancelar")
        tela.runOnIdle {
            assertEquals(0, apagou)
            assertEquals(1, saiu)
            assertEquals(Situacao.Parado, salvamento.situacao)
        }
    }

    @Test
    fun escolhaFeitaNoOutroTipoTambemPerguntaAntesDeSair() {
        abrir()
        rolarETocar("Alimentação")
        rolarETocar("Renda")
        tocar("Cancelar")
        mostra("Descartar esta anotação?")
        tela.runOnIdle { assertEquals(0, saiu) }
    }

    @Test
    fun depoisDaDescricaoOTecladoDeNumerosSoVoltaAoTocarNoValor() {
        abrir()
        tocar("5")
        val descricao = tela.onNodeWithContentDescription("O que foi? (opcional)")
        descricao.performScrollTo().performClick()
        naoMostra("7")
        descricao.performImeAction()
        naoMostra("7")
        tocar("R$\u00A00,05")
        mostra("7")
    }

    /** O Robolectric não abre o teclado do celular: avisa a tela como o Android faria. */
    private fun tecladoDoCelular(aberto: Boolean) {
        tela.runOnUiThread {
            val teclado = WindowInsetsCompat.Type.ime()
            ViewCompat.dispatchApplyWindowInsets(
                tela.activity.window.decorView,
                WindowInsetsCompat.Builder()
                    .setInsets(teclado, Insets.of(0, 0, 0, if (aberto) 200 else 0))
                    .setVisible(teclado, aberto)
                    .build()
            )
        }
        tela.waitForIdle()
    }

    private fun explicar(oQue: String) =
        tela.onNodeWithContentDescription("Explicar $oQue").performScrollTo().performClick()

    @Test
    fun explicaNecessidadeSemMudarNada() {
        abrir()
        explicar("necessidade ou desejo")
        mostra("Necessidade ou desejo?")
        girar.emulateSavedInstanceStateRestore()
        tocar("Entendi")
        naoMostra("Necessidade ou desejo?")
        tela.onNodeWithText("Necessidade").assertIsNotSelected()
        rolarETocar("Renda")
        tela.onNodeWithContentDescription("Explicar necessidade ou desejo").assertDoesNotExist()
    }

    @Test
    fun explicaODiaFuturo() {
        abrir()
        tela.onNodeWithContentDescription("Explicar anotação agendada").assertDoesNotExist()
        trocar("o dia")
        tocar("Amanhã")
        explicar("anotação agendada")
        mostra("O que é uma anotação agendada?")
        tocar("Entendi")
        naoMostra("O que é uma anotação agendada?")
    }

    @Test
    fun explicaODiaAntesDoComecoConformeOTipo() {
        abrir(inicio = hoje)
        trocar("o dia")
        tocar("Ontem")
        mostra("Muda o valor para gastar?")
        explicar("se muda o valor para gastar")
        mostra("Não: o gasto já tinha saído da conta. Fica só anotado.")
        tocar("Entendi")
        rolarETocar("Renda")
        explicar("se muda o valor para gastar")
        mostra("Sim: o dinheiro ainda não tinha entrado na conta. O app soma agora.")
    }

    @Test
    fun tocarDuasVezesSalvaUmaSo() {
        abrir { awaitCancellation() }
        preencherGasto()
        tocar("Salvar")
        tocar("Salvar")
        tela.runOnIdle { assertEquals(1, salvas.size) }
    }

    @Test
    fun girarEnquantoSalvaNaoAnotaDeNovo() {
        val gravou = CompletableDeferred<Unit>()
        abrir { gravou.await() }
        preencherGasto()
        tocar("Salvar")
        girar.emulateSavedInstanceStateRestore()
        tocar("Salvar")
        gravou.complete(Unit)
        tela.runOnIdle {
            assertEquals(1, salvas.size)
            assertEquals(1, concluiu)
        }
    }

    @Test
    fun girarComOCalendarioAbertoMantemODiaTocado() {
        abrir()
        trocar("o dia")
        tocar("Outro dia")
        tela.onNodeWithText("14 de janeiro", substring = true).performClick()
        girar.emulateSavedInstanceStateRestore()
        tocar("Escolher")
        tela.onNodeWithText("14 de janeiro").assertExists()
    }

    @Test
    fun depoisDeDescartarOErroNaoFicaParaAProxima() {
        abrir { throw SQLException("sem espaço") }
        preencherGasto()
        tocar("Salvar")
        tocar("Cancelar")
        tocar("Descartar")
        tela.runOnIdle { assertEquals(Situacao.Parado, salvamento.situacao) }
    }

    @Test
    fun erroAoSalvarAvisaEPermiteTentarDeNovo() {
        abrir { throw SQLException("sem espaço") }
        preencherGasto()
        tocar("Salvar")
        mostra("Não foi possível salvar. Tente de novo")
        mostra("R$\u00A012,00")
        tocar("Salvar")
        tela.runOnIdle { assertEquals(2, salvas.size); assertEquals(0, concluiu) }
    }

    @Test
    @Config(qualifiers = "w320dp-h480dp-xhdpi")
    fun emCelularPequenoOTecladoRolaESalvarVolta() {
        abrir()
        naoMostra("Salvar")
        rolarETocar("7")
        tela.onNodeWithText("R$\u00A00,07").performScrollTo().assertIsDisplayed()
        rolarETocar("OK")
        tela.onNodeWithContentDescription("O que foi? (opcional)").performImeAction()
        mostra("Salvar")
        tela.onNodeWithContentDescription("Trocar o dia").performScrollTo().assertIsDisplayed()
        mostra("Salvar")
    }

    @Test
    fun comTecladoFisicoSalvarVoltaSozinho() {
        abrir()
        tocar("5")
        tocar("OK")
        naoMostra("Salvar")
        // O teclado do celular não abre, e a descrição continua em uso.
        tela.esperarTecladoDoCelular()
        mostra("Salvar")
        tela.onNodeWithContentDescription("O que foi? (opcional)").assertIsFocused()
    }

    @Test
    fun girarNaoAbreDeNovoOTecladoFechado() {
        abrir()
        tocar("Salvar")
        mostra("OK")
        fecharTeclado()
        girar.emulateSavedInstanceStateRestore()
        naoMostra("OK")
        mostra("Salvar")
    }

    @Test
    fun okLevaADescricaoSemSalvar() {
        abrir()
        naoMostra("Salvar")
        tocar("5")
        tocar("OK")
        naoMostra("OK")
        naoMostra("Salvar")
        val descricao = tela.onNodeWithContentDescription("O que foi? (opcional)")
        descricao.assertIsFocused()

        // Com o teclado do celular aberto, "Salvar" continua escondido.
        tecladoDoCelular(aberto = true)
        tela.esperarTecladoDoCelular()
        naoMostra("Salvar")
        descricao.performTextInput("Lanche")
        tecladoDoCelular(aberto = false)
        mostra("Salvar")
        mostra("R$\u00A00,05")

        // Com a descrição já escrita, "OK" só fecha.
        tocar("R$\u00A00,05")
        tocar("OK")
        mostra("Salvar")
        tela.onNodeWithText("Lanche").assertIsNotFocused()
        tela.runOnIdle { assertEquals(emptyList<Anotacao>(), salvas) }
    }
}

package br.com.anoto.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.AnotoDao
import br.com.anoto.app.dados.Configuracao
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.telas.Salvamento
import br.com.anoto.app.telas.TelaAnotar
import br.com.anoto.app.telas.TelaInicio
import br.com.anoto.app.telas.TelaPrimeiroUso
import br.com.anoto.app.telas.esperaParaConferirODia
import br.com.anoto.app.telas.mensagemDeAnotado
import br.com.anoto.app.ui.theme.AnotoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class MainActivity : ComponentActivity() {
    private val salvamento by viewModels<Salvamento>()
    private var hoje by mutableStateOf(LocalDate.now())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Barras do sistema com ícones escuros, mesmo com o celular no modo escuro.
        val barras = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barras, navigationBarStyle = barras)
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.RESUMED) { acompanharODia() } }
        val dao = (application as AnotoApp).banco.dao()
        setContent {
            AnotoTheme {
                Surface(Modifier.fillMaxSize()) { Anoto(dao, salvamento, hoje) }
            }
        }
    }

    /** O app pode ficar aberto de um dia para o outro, inclusive na tela. */
    private suspend fun acompanharODia() {
        while (true) {
            hoje = LocalDate.now()
            delay(esperaParaConferirODia(LocalDateTime.now()))
        }
    }
}

@Composable
private fun Anoto(dao: AnotoDao, salvamento: Salvamento, hoje: LocalDate) {
    // `null` enquanto o banco ainda não respondeu, para não piscar o Primeiro uso ao abrir.
    val configuracoes by remember { dao.configuracao().map(::listOfNotNull) }.collectAsState(null, Dispatchers.Main)
    val configuracao = configuracoes?.firstOrNull()
    when {
        configuracoes == null -> Unit
        configuracao == null -> TelaPrimeiroUso { contas -> dao.comecar(contas, LocalDate.now()) }
        // Se o relógio do celular voltar para antes do Primeiro uso, vale o dia em que a pessoa começou.
        else -> InicioEAnotar(dao, salvamento, configuracao, maxOf(hoje, configuracao.comecouEm))
    }
}

@Composable
internal fun InicioEAnotar(dao: AnotoDao, salvamento: Salvamento, configuracao: Configuracao, hoje: LocalDate) {
    val contas by remember(hoje) { dao.contasComSaldo(hoje) }.collectAsState(null, Dispatchers.Main)
    val ultimas by remember(hoje) { dao.ultimasAnotacoes(3, hoje) }.collectAsState(null, Dispatchers.Main)
    val agendadas by remember(hoje) { dao.agendadas(hoje) }.collectAsState(null, Dispatchers.Main)
    val categorias by remember {
        combine(dao.categorias(Tipo.Gasto), dao.categorias(Tipo.Renda)) { gasto, renda -> gasto + renda }
    }.collectAsState(null, Dispatchers.Main)

    /** O tipo em que Anotar abriu, ou `null` no Início. */
    var anotando by rememberSaveable { mutableStateOf<Tipo?>(null) }
    /** A anotação aberta para corrigir, ou `null` em uma nova. */
    var editando by rememberSaveable { mutableStateOf<Anotacao?>(null) }
    /** Reservado ao abrir uma anotação nova: salvar de novo a mesma não cria outra. */
    var novoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var anotado by remember { mutableStateOf<String?>(null) }

    fun abrir(tipo: Tipo, anotacao: Anotacao? = null) {
        anotado = null
        salvamento.esquecerMudanca()
        editando = anotacao
        novoId = null
        anotando = tipo
    }

    // A lista pode demorar um instante para mudar: vale o que está no banco, e uma apagada não abre.
    val escopo = rememberCoroutineScope()
    fun abrirParaEditar(id: Long) {
        if (salvamento.desfazendo) return
        escopo.launch {
            val salva = dao.anotacao(id)
            if (salva != null && anotando == null && !salvamento.desfazendo) abrir(salva.tipo, salva)
        }
    }

    // O Android pode ter encerrado o app depois de gravar e antes de a tela saber. Ao voltar, confere o banco.
    LaunchedEffect(Unit) {
        val antes = editando
        val id = antes?.id ?: novoId ?: return@LaunchedEffect
        val jaGravou = dao.anotacao(id) != antes
        val continuaAberta = anotando != null && (editando?.id ?: novoId) == id
        if (jaGravou && continuaAberta && !salvamento.ocupado) anotando = null
    }
    LaunchedEffect(anotando) {
        if (anotando != null && editando == null && novoId == null) novoId = dao.proximoId()
    }

    val tipo = anotando
    if (tipo == null) {
        TelaInicio(
            contas = contas?.map { it.saldo } ?: return,
            ultimas = ultimas ?: return,
            agendadas = agendadas ?: return,
            hoje = hoje,
            anotado = anotado,
            mudanca = salvamento.mudanca,
            aoDesfazer = { salvamento.desfazer { dao.salvar(it) } },
            aoPassarOTempoDeDesfazer = salvamento::esquecerMudanca,
            aoEditar = { abrirParaEditar(it.id) },
            aoAnotar = { abrir(it) }
        )
    } else {
        TelaAnotar(
            tipoInicial = tipo,
            contas = contas ?: return,
            categorias = categorias ?: return,
            configuracao = configuracao,
            hoje = hoje,
            salvamento = salvamento,
            gravar = { dao.salvar(if (editando == null) it.copy(id = novoId ?: 0) else it) },
            aoSair = { anotando = null },
            aoSalvar = { salva ->
                val antes = editando
                if (antes == null) anotado = mensagemDeAnotado(salva.tipo, salva.dia, hoje)
                else salvamento.permitirDesfazer(antes, apagou = false)
                anotando = null
            },
            editando = editando,
            apagar = { dao.apagar(it) },
            aoApagar = {
                editando?.let { salvamento.permitirDesfazer(it, apagou = true) }
                anotando = null
            }
        )
    }
}

package br.com.anoto.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import br.com.anoto.app.dados.Comeco
import br.com.anoto.app.dados.AnotoDao
import br.com.anoto.app.dados.Configuracao
import br.com.anoto.app.dados.GastoEscolhido
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.telas.Filtro
import br.com.anoto.app.telas.Salvamento
import br.com.anoto.app.telas.Secao
import br.com.anoto.app.telas.TelaAnotar
import br.com.anoto.app.telas.TelaComecouCom
import br.com.anoto.app.telas.TelaInicio
import br.com.anoto.app.telas.TelaPrimeiroUso
import br.com.anoto.app.telas.TelaVerTodas
import br.com.anoto.app.telas.esperaParaConferirODia
import br.com.anoto.app.telas.gastosParaRepetir
import br.com.anoto.app.telas.mensagemDeAnotado
import br.com.anoto.app.telas.primeiroDiaParaRepetir
import br.com.anoto.app.ui.theme.AnotoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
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
    val repetir by remember(hoje) {
        combine(dao.gastosParaRepetir(primeiroDiaParaRepetir(hoje), hoje), dao.escolhidos()) { gastos, escolhidos ->
            val osEscolhidos = escolhidos.map { it.gasto }.toSet()
            gastosParaRepetir(gastos, osEscolhidos, hoje) to osEscolhidos
        }
    }.collectAsState(null, Dispatchers.Main)
    val categorias by remember {
        combine(dao.categorias(Tipo.Gasto), dao.categorias(Tipo.Renda)) { gasto, renda -> gasto + renda }
    }.collectAsState(null, Dispatchers.Main)

    /** "Ver todas" continua aberta por baixo de Anotar e da correção, para a pessoa voltar a ela (decisão 092). */
    var vendoTodas by rememberSaveable { mutableStateOf(false) }
    /** A parte por onde a pessoa entrou fica em cima (decisão 102). */
    var secaoDeCima by rememberSaveable { mutableStateOf(Secao.JaAconteceram) }
    var secoesAbertas by rememberSaveable { mutableStateOf(setOf(Secao.JaAconteceram)) }
    var filtro by rememberSaveable { mutableStateOf(Filtro()) }
    /** `false` depois de girar o celular ou de o Android encerrar o app: a lista já estava aberta. */
    var abriuTodasAgora by remember { mutableStateOf(false) }
    /** Fica aqui para a lista voltar na mesma altura. */
    val altura = rememberLazyListState()
    val jaAconteceram by remember(hoje, vendoTodas) {
        if (vendoTodas) dao.jaAconteceram(hoje) else flowOf(null)
    }.collectAsState(null, Dispatchers.Main)
    val comecos by remember { dao.contas() }.collectAsState(null, Dispatchers.Main)
    /** O valor inicial aberto para corrigir, como era antes. */
    var corrigindo by rememberSaveable { mutableStateOf<Comeco?>(null) }

    /** O tipo em que Anotar abriu, ou `null` no Início e em "Ver todas". */
    var anotando by rememberSaveable { mutableStateOf<Tipo?>(null) }
    /** A anotação aberta para corrigir, ou `null` em uma nova. */
    var editando by rememberSaveable { mutableStateOf<Anotacao?>(null) }
    /** O gasto que preencheu uma anotação nova, em Repetir com um toque. */
    var repetindo by rememberSaveable { mutableStateOf<Anotacao?>(null) }
    /** A caixa "Sempre mostrar em Repetir com um toque" já vem marcada (decisão 120). */
    var jaEscolhido by rememberSaveable { mutableStateOf(false) }
    /** Os gastos escolhidos como estavam ao abrir uma edição, para o "Desfazer". */
    var escolhidosAntes by rememberSaveable { mutableStateOf<List<GastoEscolhido>?>(null) }
    /** A edição foi aberta por "Corrigir", em Repetir com um toque (decisão 128). */
    var veioDeRepetir by rememberSaveable { mutableStateOf(false) }
    /** Reservado ao abrir uma anotação nova: salvar de novo a mesma não cria outra. */
    var novoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var anotado by remember { mutableStateOf<String?>(null) }
    /**
     * Muda a cada tela aberta. Se o Android encerrar o app e a tela não voltar, por já ter salvado, o que estava
     * digitado nela sobra guardado. Sem um número novo, a próxima tela abriria com esses dados.
     */
    var abertura by rememberSaveable { mutableIntStateOf(0) }

    fun abrir(tipo: Tipo, anotacao: Anotacao? = null, repetida: Anotacao? = null, escolhido: Boolean = false) {
        anotado = null
        salvamento.esquecerMudanca()
        editando = anotacao
        repetindo = repetida
        jaEscolhido = escolhido
        veioDeRepetir = false
        novoId = null
        abertura++
        anotando = tipo
    }

    // A lista pode demorar um instante para mudar: vale o que está no banco, e uma apagada não abre.
    val escopo = rememberCoroutineScope()
    fun abrirParaEditar(id: Long, deRepetir: Boolean = false) {
        if (salvamento.desfazendo) return
        escopo.launch {
            val salva = dao.anotacao(id) ?: return@launch
            val escolhido = dao.foiEscolhido(salva)
            val escolhidos = dao.escolhidosAgora().map { it.escolhido }
            // "Corrigir" troca a tela Repetir gasto pela edição, se ela ainda estiver aberta e sem salvar.
            val podeAbrir = if (deRepetir) anotando != null && repetindo?.id == id && !salvamento.ocupado else anotando == null
            if (podeAbrir && corrigindo == null && !salvamento.desfazendo) {
                abrir(salva.tipo, salva, escolhido = escolhido)
                veioDeRepetir = deRepetir
                escolhidosAntes = ArrayList(escolhidos)
            }
        }
    }

    fun abrirParaCorrigir(comeco: Comeco) {
        if (salvamento.desfazendo) return
        escopo.launch {
            val salvo = dao.conta(comeco.contaId)?.comeco(comeco.parte)
            if (salvo != null && anotando == null && corrigindo == null && !salvamento.desfazendo) {
                salvamento.esquecerMudanca()
                abertura++
                corrigindo = salvo
            }
        }
    }
    fun verTodas(secao: Secao) {
        anotado = null
        filtro = Filtro()
        secaoDeCima = secao
        secoesAbertas = setOf(secao)
        altura.requestScrollToItem(0)
        abertura++
        abriuTodasAgora = true
        vendoTodas = true
    }

    // O Android pode ter encerrado o app depois de gravar e antes de a tela saber. Ao voltar, confere o banco.
    LaunchedEffect(Unit) {
        val antes = editando
        val id = antes?.id ?: novoId ?: return@LaunchedEffect
        val jaGravou = dao.anotacao(id) != antes
        val continuaAberta = anotando != null && (editando?.id ?: novoId) == id
        if (jaGravou && continuaAberta && !salvamento.ocupado) anotando = null
    }
    LaunchedEffect(Unit) {
        val antes = corrigindo ?: return@LaunchedEffect
        val jaGravou = dao.conta(antes.contaId)?.comeco(antes.parte) != antes
        if (jaGravou && corrigindo == antes && !salvamento.ocupado) corrigindo = null
    }
    LaunchedEffect(anotando) {
        if (anotando != null && editando == null && novoId == null) novoId = dao.proximoId()
    }

    val tipo = anotando
    val comeco = corrigindo
    val todas = jaAconteceram
    if (comeco != null) {
        val nomeDaConta = comecos?.firstOrNull { it.id == comeco.contaId }?.nome ?: return
        key(abertura) {
            TelaComecouCom(
                comeco = comeco,
                nomeDaConta = nomeDaConta,
                comecouEm = configuracao.comecouEm,
                hoje = hoje,
                salvamento = salvamento,
                gravar = { dao.corrigir(it) },
                aoSair = { corrigindo = null },
                aoSalvar = {
                    salvamento.permitirDesfazer(comeco, apagou = false)
                    corrigindo = null
                }
            )
        }
    } else if (tipo == null && vendoTodas && todas != null) {
        val futuras = agendadas ?: return
        val doComeco = comecos ?: return
        val todasAsCategorias = categorias ?: return
        key(abertura) {
            TelaVerTodas(
                agendadas = futuras,
                jaAconteceram = todas,
                contas = doComeco,
                deCima = secaoDeCima,
                abertas = secoesAbertas,
                aoMudarAbertas = { secoesAbertas = it },
                categorias = todasAsCategorias,
                filtro = filtro,
                aoFiltrar = { filtro = it },
                hoje = hoje,
                altura = altura,
                mudanca = salvamento.mudanca,
                aoDesfazer = { salvamento.desfazer { dao.devolver(it.antes, it.escolhidos) } },
                aoPassarOTempoDeDesfazer = salvamento::esquecerMudanca,
                aoEditar = { abrirParaEditar(it.id) },
                aoCorrigir = ::abrirParaCorrigir,
                aoVoltar = { vendoTodas = false }
            )
        }
    } else if (tipo == null && vendoTodas && !abriuTodasAgora) {
        // A lista ainda está carregando: o Início não pode piscar no lugar dela.
        BackHandler { vendoTodas = false }
    } else if (tipo == null) {
        val (paraRepetir, osEscolhidos) = repetir ?: return
        TelaInicio(
            contas = contas?.map { it.saldo } ?: return,
            ultimas = ultimas ?: return,
            agendadas = agendadas ?: return,
            hoje = hoje,
            repetir = paraRepetir,
            escolhidos = osEscolhidos,
            aoRepetir = { gasto ->
                abrir(gasto.tipo, repetida = gasto, escolhido = paraRepetir.any { it.anotacao == gasto && it.gasto in osEscolhidos })
            },
            anotado = anotado,
            mudanca = salvamento.mudanca,
            aoDesfazer = { salvamento.desfazer { dao.devolver(it.antes, it.escolhidos) } },
            aoPassarOTempoDeDesfazer = salvamento::esquecerMudanca,
            aoEditar = { abrirParaEditar(it.id) },
            aoVerTodas = ::verTodas,
            aoAnotar = { abrir(it) }
        )
    } else {
        val comSaldo = contas ?: return
        val todasAsCategorias = categorias ?: return
        key(abertura) {
            TelaAnotar(
                tipoInicial = tipo,
                contas = comSaldo,
                categorias = todasAsCategorias,
                configuracao = configuracao,
                hoje = hoje,
                salvamento = salvamento,
                gravar = { anotacao, sempreRepetir ->
                    // Vale a anotação que veio da tela: "Corrigir" muda [editando] um instante antes de a tela trocar.
                    val comId = if (anotacao.id == 0L) anotacao.copy(id = novoId ?: 0) else anotacao
                    dao.salvar(comId, sempreRepetir, aberta = editando ?: repetindo, mudarAlfinete = veioDeRepetir)
                },
                aoSair = { anotando = null },
                aoSalvar = { salva ->
                    val antes = editando.takeIf { salva.id != 0L }
                    if (antes == null) anotado = mensagemDeAnotado(salva.tipo, salva.dia, hoje)
                    else salvamento.permitirDesfazer(antes, apagou = false, escolhidosAntes)
                    anotando = null
                },
                editando = editando,
                repetindo = repetindo,
                jaEscolhido = jaEscolhido,
                aoCorrigir = { repetindo?.let { abrirParaEditar(it.id, deRepetir = true) } },
                corrigindo = veioDeRepetir,
                apagar = { dao.apagar(it) },
                aoApagar = {
                    editando?.let { salvamento.permitirDesfazer(it, apagou = true) }
                    anotando = null
                }
            )
        }
    }
}

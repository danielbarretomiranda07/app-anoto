package br.com.anoto.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import br.com.anoto.app.dados.AnotoDao
import br.com.anoto.app.dados.Configuracao
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.telas.TelaAnotar
import br.com.anoto.app.telas.TelaInicio
import br.com.anoto.app.telas.TelaPrimeiroUso
import br.com.anoto.app.telas.mensagemDeAnotado
import br.com.anoto.app.ui.theme.AnotoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private var hoje by mutableStateOf(LocalDate.now())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Barras do sistema com ícones escuros, mesmo com o celular no modo escuro.
        val barras = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barras, navigationBarStyle = barras)
        val dao = (application as AnotoApp).banco.dao()
        setContent {
            AnotoTheme {
                Surface(Modifier.fillMaxSize()) { Anoto(dao, hoje) }
            }
        }
    }

    /** O app pode ficar aberto de um dia para o outro. */
    override fun onResume() {
        super.onResume()
        hoje = LocalDate.now()
    }
}

@Composable
private fun Anoto(dao: AnotoDao, hoje: LocalDate) {
    // `null` enquanto o banco ainda não respondeu, para não piscar o Primeiro uso ao abrir.
    val configuracoes by remember { dao.configuracao().map(::listOfNotNull) }.collectAsState(null, Dispatchers.Main)
    val configuracao = configuracoes?.firstOrNull()
    when {
        configuracoes == null -> Unit
        configuracao == null -> TelaPrimeiroUso { contas -> dao.comecar(contas, LocalDate.now()) }
        // Se o relógio do celular voltar para antes do Primeiro uso, vale o dia em que a pessoa começou.
        else -> InicioEAnotar(dao, configuracao, maxOf(hoje, configuracao.comecouEm))
    }
}

@Composable
private fun InicioEAnotar(dao: AnotoDao, configuracao: Configuracao, hoje: LocalDate) {
    val contas by remember(hoje) { dao.contasComSaldo(hoje) }.collectAsState(null, Dispatchers.Main)
    val ultimas by remember(hoje) { dao.ultimasAnotacoes(3, hoje) }.collectAsState(null, Dispatchers.Main)
    val agendadas by remember(hoje) { dao.agendadas(hoje) }.collectAsState(null, Dispatchers.Main)
    val categorias by remember {
        combine(dao.categorias(Tipo.Gasto), dao.categorias(Tipo.Renda)) { gasto, renda -> gasto + renda }
    }.collectAsState(null, Dispatchers.Main)

    /** O tipo em que Anotar abriu, ou `null` no Início. */
    var anotando by rememberSaveable { mutableStateOf<Tipo?>(null) }
    var anotado by remember { mutableStateOf<String?>(null) }

    val tipo = anotando
    if (tipo == null) {
        TelaInicio(contas?.map { it.saldo } ?: return, ultimas ?: return, agendadas ?: return, hoje, anotado) {
            anotado = null
            anotando = it
        }
    } else {
        TelaAnotar(
            tipoInicial = tipo,
            contas = contas ?: return,
            categorias = categorias ?: return,
            configuracao = configuracao,
            hoje = hoje,
            salvar = { dao.salvar(it) },
            aoSair = { anotando = null },
            aoSalvar = {
                anotado = mensagemDeAnotado(it.tipo, it.dia, hoje)
                anotando = null
            }
        )
    }
}

package br.com.anoto.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.anoto.app.dados.AnotoDao
import br.com.anoto.app.dinheiro.livreParaGastar
import br.com.anoto.app.dinheiro.textoDoLivre
import br.com.anoto.app.telas.Marca
import br.com.anoto.app.telas.PrimeiroUso
import br.com.anoto.app.telas.TelaPrimeiroUso
import br.com.anoto.app.ui.theme.AnotoTheme
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Barras do sistema com ícones escuros, mesmo com o celular no modo escuro.
        val barras = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barras, navigationBarStyle = barras)
        val dao = (application as AnotoApp).banco.dao()
        setContent {
            AnotoTheme {
                Surface(Modifier.fillMaxSize()) { Anoto(dao) }
            }
        }
    }
}

@Composable
private fun Anoto(dao: AnotoDao) {
    // `null` enquanto o banco ainda não respondeu, para não piscar o Primeiro uso ao abrir.
    val jaComecou by remember { dao.configuracao().map { it != null } }.collectAsState(initial = null)
    when (jaComecou) {
        null -> Unit
        false -> Comeco(dao)
        true -> InicioProvisorio(dao)
    }
}

@Composable
private fun Comeco(dao: AnotoDao) {
    val escopo = rememberCoroutineScope()
    var estado by rememberSaveable { mutableStateOf(PrimeiroUso()) }
    var salvando by remember { mutableStateOf(false) }
    TelaPrimeiroUso(
        estado = estado,
        aoMudar = { estado = it },
        aoComecar = {
            if (!salvando) {
                salvando = true
                escopo.launch { dao.comecar(estado.contas.map { it.paraConta() }, LocalDate.now()) }
            }
        }
    )
}

/** Mostra só o que foi salvo, até existir o Início (pedaço 5 da 1A). */
@Composable
private fun InicioProvisorio(dao: AnotoDao) {
    val contas by remember { dao.contasComSaldo() }.collectAsState(initial = null)
    Column(
        modifier = Modifier
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Marca()
        contas?.let { lista ->
            Text(stringResource(R.string.livre_para_gastar), fontWeight = FontWeight.SemiBold)
            Text(
                text = textoDoLivre(livreParaGastar(lista.map { it.saldo })),
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Text(stringResource(R.string.em_construcao))
    }
}

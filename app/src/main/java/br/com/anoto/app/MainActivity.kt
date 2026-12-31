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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import br.com.anoto.app.dados.AnotoDao
import br.com.anoto.app.telas.TelaInicio
import br.com.anoto.app.telas.TelaPrimeiroUso
import br.com.anoto.app.ui.theme.AnotoTheme
import kotlinx.coroutines.Dispatchers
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
    val jaComecou by remember { dao.configuracao().map { it != null } }.collectAsState(null, Dispatchers.Main)
    when (jaComecou) {
        null -> Unit
        false -> TelaPrimeiroUso { contas -> dao.comecar(contas, LocalDate.now()) }
        true -> {
            val contas by remember { dao.contasComSaldo() }.collectAsState(null, Dispatchers.Main)
            contas?.let { lista -> TelaInicio(lista.map { it.saldo }, hoje) }
        }
    }
}

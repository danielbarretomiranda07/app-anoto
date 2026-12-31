package br.com.anoto.app.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.anoto.app.R
import br.com.anoto.app.ui.theme.Cores
import kotlinx.coroutines.delay

private const val TEMPO_DO_EM_BREVE = 1_800L
const val TEMPO_DO_ANOTADO = 3_000L

/** Mensagem curta que some sozinha. */
@Stable
class Aviso {
    var texto by mutableStateOf<String?>(null)
        private set
    var tempo = 0L
        private set
    var vezes by mutableIntStateOf(0)
        private set

    fun mostrar(texto: String, tempo: Long) {
        this.texto = texto
        this.tempo = tempo
        vezes++
    }

    fun esconder() {
        texto = null
    }
}

@Composable
fun rememberAviso(): Aviso {
    val aviso = remember { Aviso() }
    // Tocar de novo recomeça a contagem.
    LaunchedEffect(aviso.vezes) {
        if (aviso.texto != null) {
            delay(aviso.tempo)
            aviso.esconder()
        }
    }
    return aviso
}

@Composable
fun Aviso.emBreve(): () -> Unit {
    val texto = stringResource(R.string.em_breve)
    return { mostrar(texto, TEMPO_DO_EM_BREVE) }
}

/** Para funções que ainda não existem: avisa também quem usa leitor de tela. */
@Composable
fun Modifier.emBreve(aoTocar: () -> Unit): Modifier {
    val estado = stringResource(R.string.em_breve)
    return clickable(role = Role.Button, onClick = aoTocar).semantics { stateDescription = estado }
}

@Composable
fun AvisoCurto(aviso: Aviso, modifier: Modifier) {
    val texto = aviso.texto ?: return
    Text(
        text = texto,
        modifier = modifier
            .padding(bottom = 16.dp)
            .background(Cores.Texto, RoundedCornerShape(12.dp))
            .padding(horizontal = 18.dp, vertical = 10.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        color = Cores.Fundo,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold
    )
}

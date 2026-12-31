package br.com.anoto.app.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.anoto.app.R
import br.com.anoto.app.ui.theme.Cores

internal val CantoDaBandeja = RoundedCornerShape(12.dp)

/** Em telas mais baixas que isto, o teclado de números rola junto com a tela, para não tomar todo o espaço. */
private val AlturaParaTecladoFixo = 520.dp

/**
 * Se o teclado cabe fixo embaixo. A caixa precisa ocupar a tela toda, sem descontar o teclado do celular:
 * enquanto ele fecha, a tela pareceria baixa, e o teclado do app mudaria de lugar.
 */
@Composable
internal fun BoxWithConstraintsScope.cabeTecladoFixo(): Boolean {
    val barras = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
    return maxHeight - barras.calculateTopPadding() - barras.calculateBottomPadding() >= AlturaParaTecladoFixo
}

/**
 * O teclado de números do app (decisões 071, 083 e 090). A setinha fecha; "OK" confirma o valor, mas não salva nada.
 */
@Composable
internal fun Teclado(aoDigitar: (String) -> Unit, aoApagar: () -> Unit, aoConfirmar: () -> Unit, aoFechar: () -> Unit) {
    val apagar = stringResource(R.string.apagar_numero)
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CantoDaBandeja)
                .clickable(role = Role.Button, onClick = aoFechar)
                .heightIn(min = 36.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.fechar_teclado), stringResource(R.string.fechar_teclado), tint = Cores.TextoSuave)
        }
        Row(Modifier.height(IntrinsicSize.Min)) {
            Column(Modifier.weight(3f)) {
                listOf("123", "456", "789").forEach { linha ->
                    Row { linha.forEach { Tecla(it.toString(), Modifier.weight(1f)) { aoDigitar(it.toString()) } } }
                }
                Row {
                    Tecla("00", Modifier.weight(1f)) { aoDigitar("00") }
                    Tecla("0", Modifier.weight(2f)) { aoDigitar("0") }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Tecla("⌫", Modifier.weight(1f).semantics { contentDescription = apagar }, aoTocar = aoApagar)
                Tecla(stringResource(R.string.ok), Modifier.weight(1f), escura = true, aoTocar = aoConfirmar)
            }
        }
    }
}

/** A folga fica dentro de cada tecla, para as largas e altas se alinharem com as outras. */
@Composable
private fun Tecla(texto: String, modifier: Modifier, escura: Boolean = false, aoTocar: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(3.dp)
            .clip(CantoDaBandeja)
            .background(if (escura) Cores.Texto else Cores.FundoSuave)
            .clickable(role = Role.Button, onClick = aoTocar)
            .heightIn(min = 44.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(texto, color = if (escura) Cores.Fundo else Cores.Texto, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

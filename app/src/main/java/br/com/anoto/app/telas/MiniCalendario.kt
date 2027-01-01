package br.com.anoto.app.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.anoto.app.ui.theme.Cores
import java.time.LocalDate

/** Nas listas, cresce com a letra do celular, porque o número do dia só aparece nele. */
@Composable
internal fun tamanhoDoCalendarioNaLista(): Dp = with(LocalDensity.current) { 24.sp.toDp() }

private val CantoDoCalendario = RoundedCornerShape(4.dp)

/** Uma folhinha com o número do dia, para reconhecer o que está agendado (decisão 125). O leitor de tela pula. */
@Composable
internal fun MiniCalendario(dia: LocalDate, modifier: Modifier = Modifier, tamanho: Dp = 20.dp) {
    Column(
        modifier = modifier
            .size(tamanho)
            .clip(CantoDoCalendario)
            .background(Cores.Fundo)
            .border(1.dp, Cores.Texto, CantoDoCalendario)
            .clearAndSetSemantics {},
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth().height(tamanho / 4).background(Cores.Texto))
        // Acompanha o desenho, e não a letra do celular, para o número não sair dele.
        val letra = with(LocalDensity.current) { (tamanho / 2).toSp() }
        Text(
            text = dia.dayOfMonth.toString(),
            style = LocalTextStyle.current.copy(fontSize = letra, lineHeight = letra * 1.3f, letterSpacing = 0.sp),
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

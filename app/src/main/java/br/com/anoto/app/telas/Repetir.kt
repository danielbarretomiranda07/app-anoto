package br.com.anoto.app.telas

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.anoto.app.R
import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.AnotacaoNaLista
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.dinheiro.formatarReais
import br.com.anoto.app.ui.theme.Cores
import java.time.LocalDate

private const val DIAS_PARA_REPETIR = 30L
private const val VEZES_PARA_REPETIR = 2
private const val REPETIR_VISIVEIS = 3

/** Hoje e os 29 dias anteriores (decisão 117). */
fun primeiroDiaParaRepetir(hoje: LocalDate): LocalDate = hoje.minusDays(DIAS_PARA_REPETIR - 1)

/**
 * A última vez de cada um dos gastos mais anotados, com o mesmo nome e a mesma categoria (decisões 035 e 117).
 * [anotacoes] vem da mais recente para a mais antiga, como na lista.
 */
fun gastosParaRepetir(anotacoes: List<AnotacaoNaLista>, hoje: LocalDate): List<AnotacaoNaLista> = anotacoes
    .filter { it.anotacao.tipo == Tipo.Gasto && it.anotacao.dia in primeiroDiaParaRepetir(hoje)..hoje }
    .groupBy { it.anotacao.categoriaId to it.nome.trim().lowercase() }
    .values
    .filter { it.size >= VEZES_PARA_REPETIR }
    // Mantém a ordem em caso de empate, então o mais recente continua na frente.
    .sortedByDescending { it.size }
    .take(REPETIR_VISIVEIS)
    .map { it.first() }

private val EspacoEntreBotoes = 8.dp
private val MargemDoBotao = 7.dp
private val CantoDoBotao = RoundedCornerShape(12.dp)

/** Tocar abre Anotar preenchido; nada é salvo aqui (decisões 014 e 118). */
@Composable
internal fun RepetirComUmToque(gastos: List<AnotacaoNaLista>, aoRepetir: (Anotacao) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(EspacoEntreBotoes)) {
        Text(
            text = stringResource(R.string.repetir_com_um_toque),
            modifier = Modifier.semantics { heading() },
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        BoxWithConstraints {
            val largura = (maxWidth - EspacoEntreBotoes * (gastos.size - 1)) / gastos.size - MargemDoBotao * 2
            if (cabemLadoALado(gastos, with(LocalDensity.current) { largura.toPx() })) {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(EspacoEntreBotoes)
                ) {
                    gastos.forEach { Repetir(it, aoRepetir, Modifier.weight(1f).fillMaxHeight()) }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(EspacoEntreBotoes)) {
                    gastos.forEach { Repetir(it, aoRepetir, Modifier.fillMaxWidth(), diminuirValor = true) }
                }
            }
        }
    }
}

/** Com letra ou valor grande, um embaixo do outro, para não cortar o valor nem quebrar uma palavra no meio. */
@Composable
private fun cabemLadoALado(gastos: List<AnotacaoNaLista>, largura: Float): Boolean {
    val medidor = rememberTextMeasurer()
    val doNome = estiloDoNome()
    val doValor = estiloDoValor()
    return gastos.all { gasto ->
        val palavras = gasto.nome.split(' ').map { medidor.measure(it, doNome, softWrap = false) }
        val valor = medidor.measure(formatarReais(gasto.anotacao.valor), doValor, softWrap = false)
        (palavras + valor).all { it.size.width <= largura }
    }
}

/** Sem espaço extra entre as letras, "Alimentação" cabe em um terço de um celular de 360 dp. */
@Composable
private fun estiloDoNome() = LocalTextStyle.current.copy(
    fontSize = 14.sp, lineHeight = 19.sp, letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
)

@Composable
private fun estiloDoValor() = estiloDoNome().copy(color = Cores.Gastar)

@Composable
private fun Repetir(
    gasto: AnotacaoNaLista,
    aoRepetir: (Anotacao) -> Unit,
    modifier: Modifier,
    diminuirValor: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(CantoDoBotao)
            .border(1.dp, Cores.Borda, CantoDoBotao)
            .clickable(onClickLabel = stringResource(R.string.repetir), role = Role.Button) { aoRepetir(gasto.anotacao) }
            .heightIn(min = 56.dp)
            .padding(MargemDoBotao),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(gasto.nome, style = estiloDoNome(), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            text = formatarReais(gasto.anotacao.valor),
            style = estiloDoValor(),
            autoSize = if (diminuirValor) TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 14.sp) else null,
            softWrap = false,
            maxLines = 1
        )
    }
}

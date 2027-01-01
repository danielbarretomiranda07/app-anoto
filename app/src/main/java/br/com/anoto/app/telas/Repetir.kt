package br.com.anoto.app.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.anoto.app.R
import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.AnotacaoNaLista
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.dinheiro.formatarReais
import br.com.anoto.app.ui.theme.Cores
import java.text.Normalizer
import java.time.LocalDate

private const val DIAS_PARA_REPETIR = 30L
private const val VEZES_PARA_REPETIR = 2

/** Com mais que isto, os botões deslizam para o lado (decisão 119). */
private const val CABEM_SEM_DESLIZAR = 2

/** Hoje e os 29 dias anteriores (decisão 117). */
fun primeiroDiaParaRepetir(hoje: LocalDate): LocalDate = hoje.minusDays(DIAS_PARA_REPETIR - 1)

/**
 * A última vez de cada um dos gastos mais anotados, com o mesmo nome e a mesma categoria (decisões 035, 117 e 119).
 * [anotacoes] vem da mais recente para a mais antiga, como na lista.
 */
fun gastosParaRepetir(anotacoes: List<AnotacaoNaLista>, hoje: LocalDate): List<AnotacaoNaLista> = anotacoes
    .filter { it.anotacao.tipo == Tipo.Gasto && it.anotacao.dia in primeiroDiaParaRepetir(hoje)..hoje }
    .groupBy { it.anotacao.categoriaId to semAcentos(it.nome.trim().lowercase()) }
    .values
    .filter { it.size >= VEZES_PARA_REPETIR }
    // Mantém a ordem em caso de empate, então o mais recente continua na frente.
    .sortedByDescending { it.size }
    .map { it.first() }

/** "água" vira "agua": um acento esquecido não separa o mesmo gasto. */
private fun semAcentos(texto: String) = Normalizer.normalize(texto, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

private val EspacoEntreBotoes = 8.dp
private val MargemDoBotao = 7.dp
private val CantoDoBotao = RoundedCornerShape(12.dp)

/**
 * Tocar abre Anotar preenchido; nada é salvo aqui (decisões 014, 118 e 119).
 * [margem] é o espaço dos lados da tela, para os botões deslizarem até a borda.
 */
@Composable
internal fun RepetirComUmToque(gastos: List<AnotacaoNaLista>, margem: Dp, aoRepetir: (Anotacao) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(EspacoEntreBotoes)) {
        Text(
            text = stringResource(R.string.repetir_com_um_toque),
            modifier = Modifier.semantics { heading() },
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        BoxWithConstraints {
            val largura = (maxWidth - EspacoEntreBotoes * (gastos.size - 1)) / gastos.size - MargemDoBotao * 2
            val maiorTexto = larguraDoMaiorTexto(gastos)
            if (gastos.size > CABEM_SEM_DESLIZAR) {
                // Cabem dois e meio: o terceiro, pela metade, mostra que dá para deslizar.
                val doisEMeio = (maxWidth + margem - EspacoEntreBotoes * 2) / 2.5f
                val doBotao = maxOf(doisEMeio, maiorTexto + MargemDoBotao * 2).coerceAtMost(maxWidth)
                Row(
                    modifier = Modifier
                        .requiredWidth(maxWidth + margem * 2)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = margem)
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(EspacoEntreBotoes)
                ) {
                    gastos.forEach { Repetir(it, aoRepetir, Modifier.width(doBotao).fillMaxHeight()) }
                }
            } else if (maiorTexto <= largura) {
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

/** A maior palavra ou o maior valor: o botão precisa disso para não cortar o valor nem quebrar uma palavra no meio. */
@Composable
private fun larguraDoMaiorTexto(gastos: List<AnotacaoNaLista>): Dp {
    val medidor = rememberTextMeasurer()
    val doNome = estiloDoNome()
    val doValor = estiloDoValor()
    val maior = gastos.maxOf { gasto ->
        val palavras = gasto.nome.split(' ').map { medidor.measure(it, doNome, softWrap = false) }
        val valor = medidor.measure(formatarReais(gasto.anotacao.valor), doValor, softWrap = false)
        (palavras + valor).maxOf { it.size.width }
    }
    // Um pixel de folga, por causa do arredondamento.
    return with(LocalDensity.current) { (maior + 1).toDp() }
}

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
            // O mesmo desenho de "Cancelar" e "Voltar", para parecer um botão.
            .background(Cores.FundoSuave)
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

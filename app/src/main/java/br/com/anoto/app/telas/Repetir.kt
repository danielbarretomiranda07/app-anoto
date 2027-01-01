package br.com.anoto.app.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
import br.com.anoto.app.dados.GastoIgual
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.dinheiro.formatarReais
import br.com.anoto.app.ui.theme.Cores
import java.time.LocalDate

private const val DIAS_PARA_REPETIR = 30L
private const val VEZES_PARA_REPETIR = 3

/** Com mais que isto, os botões deslizam para o lado (decisão 119). */
private const val CABEM_SEM_DESLIZAR = 2

/** Hoje e os 29 dias anteriores (decisão 117). */
fun primeiroDiaParaRepetir(hoje: LocalDate): LocalDate = hoje.minusDays(DIAS_PARA_REPETIR - 1)

/**
 * A última vez de cada gasto, com o mesmo nome e a mesma categoria (decisões 035, 117, 119, 121, 124 e 129). Primeiro vêm os
 * [escolhidos] pela pessoa, de qualquer dia; depois, os que se repetiram nos últimos 30 dias.
 * [anotacoes] vem do dia mais distante no futuro para o mais antigo.
 */
fun gastosParaRepetir(
    anotacoes: List<AnotacaoNaLista>,
    escolhidos: Set<GastoIgual>,
    hoje: LocalDate
): List<AnotacaoNaLista> {
    val ultimosDias = primeiroDiaParaRepetir(hoje)..hoje
    return anotacoes
        .filter { it.anotacao.tipo == Tipo.Gasto }
        .groupBy { it.gasto }
        .map { (gasto, iguais) ->
            Repetivel(
                // Se ainda não aconteceu, vale a agendada mais próxima.
                mostrada = iguais.firstOrNull { it.anotacao.dia <= hoje } ?: iguais.last(),
                escolhido = gasto in escolhidos,
                vezes = iguais.count { it.anotacao.dia in ultimosDias }
            )
        }
        .filter { it.escolhido || it.vezes >= VEZES_PARA_REPETIR }
        .sortedWith(
            compareByDescending<Repetivel> { it.escolhido }
                .thenByDescending { it.vezes }
                .thenByDescending { it.mostrada.anotacao.dia }
                .thenByDescending { it.mostrada.anotacao.id }
        )
        .map { it.mostrada }
}

/** O dia da próxima agendada de cada gasto, para o calendário do botão (decisão 125). */
fun proximosDias(agendadas: List<AnotacaoNaLista>): Map<GastoIgual, LocalDate> = agendadas
    .filter { it.anotacao.tipo == Tipo.Gasto }
    .groupBy { it.gasto }
    .mapValues { (_, iguais) -> iguais.minOf { it.anotacao.dia } }

private class Repetivel(val mostrada: AnotacaoNaLista, val escolhido: Boolean, val vezes: Int)

private val EspacoEntreBotoes = 8.dp
private val MargemDoBotao = 7.dp
private val CantoDoBotao = RoundedCornerShape(12.dp)

/**
 * Tocar abre Anotar preenchido; nada é salvo aqui (decisões 014, 118 e 119).
 * [margem] é o espaço dos lados da tela, para os botões deslizarem até a borda.
 * Os [escolhidos] pela pessoa têm um alfinete (decisão 123), e os [agendados], um calendário com o dia (125).
 */
@Composable
internal fun RepetirComUmToque(
    gastos: List<AnotacaoNaLista>,
    escolhidos: Set<GastoIgual>,
    agendados: Map<GastoIgual, LocalDate>,
    hoje: LocalDate,
    margem: Dp,
    aoRepetir: (Anotacao) -> Unit
) {
    val botao = @Composable { gasto: AnotacaoNaLista, modifier: Modifier, diminuirValor: Boolean ->
        Repetir(gasto, gasto.gasto in escolhidos, agendados[gasto.gasto], hoje, aoRepetir, modifier, diminuirValor)
    }
    Column(verticalArrangement = Arrangement.spacedBy(EspacoEntreBotoes)) {
        Text(
            text = stringResource(R.string.repetir_com_um_toque),
            // Espaço para o calendário e o alfinete, que passam da borda de cima dos botões.
            modifier = Modifier.padding(bottom = 6.dp).semantics { heading() },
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
                    gastos.forEach { botao(it, Modifier.width(doBotao).fillMaxHeight(), false) }
                }
            } else if (maiorTexto <= largura) {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(EspacoEntreBotoes)
                ) {
                    gastos.forEach { botao(it, Modifier.weight(1f).fillMaxHeight(), false) }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(EspacoEntreBotoes)) {
                    gastos.forEach { botao(it, Modifier.fillMaxWidth(), true) }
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
    escolhido: Boolean,
    agendadoPara: LocalDate?,
    hoje: LocalDate,
    aoRepetir: (Anotacao) -> Unit,
    modifier: Modifier,
    diminuirValor: Boolean
) {
    val marcas = listOfNotNull(
        if (escolhido) stringResource(R.string.escolhido_por_voce) else null,
        agendadoPara?.let { stringResource(R.string.agendado_para, nomeDoDia(it, hoje).replaceFirstChar(Char::lowercase)) }
    ).joinToString(", ")
    Box(modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(CantoDoBotao)
                // O mesmo desenho de "Cancelar" e "Voltar", para parecer um botão.
                .background(Cores.FundoSuave)
                .border(1.dp, Cores.Borda, CantoDoBotao)
                .clickable(onClickLabel = stringResource(R.string.repetir), role = Role.Button) { aoRepetir(gasto.anotacao) }
                .semantics { if (marcas.isNotEmpty()) stateDescription = marcas }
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
        if (escolhido) Alfinete(Modifier.align(Alignment.TopEnd))
        // Do outro lado do alfinete, e sem passar da borda do lado, para não encostar no do botão vizinho.
        if (agendadoPara != null) MiniCalendario(agendadoPara, Modifier.align(Alignment.TopStart).offset(x = 8.dp, y = (-10).dp))
    }
}

/** Fica preso no canto, metade para fora, para não cobrir o nome. */
@Composable
private fun Alfinete(modifier: Modifier) {
    Box(
        modifier = modifier
            .offset(x = 6.dp, y = (-8).dp)
            .size(20.dp)
            .background(Cores.Fundo, CircleShape)
            .border(1.dp, Cores.Borda, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(R.drawable.alfinete), contentDescription = null, Modifier.size(13.dp), tint = Cores.Texto)
    }
}

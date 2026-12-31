package br.com.anoto.app.telas

import android.app.Activity
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import br.com.anoto.app.R
import br.com.anoto.app.dinheiro.SaldoDaConta
import br.com.anoto.app.dinheiro.SituacaoDoLivre
import br.com.anoto.app.dinheiro.formatarReais
import br.com.anoto.app.dinheiro.livreParaGastar
import br.com.anoto.app.dinheiro.situacaoDoLivre
import br.com.anoto.app.dinheiro.totalGuardado
import br.com.anoto.app.ui.theme.AnotoTheme
import br.com.anoto.app.ui.theme.Cores
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private const val TEMPO_DO_AVISO = 1_800L

/** Responde "Quanto posso gastar?" (decisões 003, 016, 017, 026, 039, 061, 063 e 066). */
@Composable
fun TelaInicio(contas: List<SaldoDaConta>, hoje: LocalDate) {
    var toques by remember { mutableIntStateOf(0) }
    var avisando by remember { mutableStateOf(false) }
    // Tocar de novo recomeça a contagem do aviso.
    LaunchedEffect(toques) {
        if (toques > 0) {
            avisando = true
            delay(TEMPO_DO_AVISO)
            avisando = false
        }
    }
    val emBreve: () -> Unit = { toques++ }

    val livre = livreParaGastar(contas)
    val cores = coresDoTopo(situacaoDoLivre(livre))
    val bordas = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val lados = Modifier.windowInsetsPadding(bordas.only(WindowInsetsSides.Horizontal))

    IconesClarosNoTopo()
    Column(Modifier.fillMaxSize()) {
        // Fica parado ao rolar, para as horas e a bateria continuarem visíveis.
        Spacer(Modifier.fillMaxWidth().background(cores.fundo).windowInsetsTopHeight(bordas))
        Box(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Topo(livre, cores, hoje, emBreve, Modifier.fillMaxWidth().background(cores.fundo).then(lados))
                Column(
                    modifier = lados.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    BotoesDeAnotar(emBreve)
                    UltimasAnotacoes()
                    Guardado(totalGuardado(contas))
                }
            }
            if (avisando) AvisoEmBreve(Modifier.align(Alignment.BottomCenter))
        }
        MenuDeBaixo(emBreve, Modifier.windowInsetsPadding(bordas.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)))
    }
}

private class CoresDoTopo(val fundo: Color, val emBreve: Color)

private fun coresDoTopo(situacao: SituacaoDoLivre) = when (situacao) {
    SituacaoDoLivre.Positivo -> CoresDoTopo(Cores.Receber, Cores.EmBreveNoAzul)
    SituacaoDoLivre.Zerado -> CoresDoTopo(Cores.SemLivre, Cores.EmBreveNoCinza)
    SituacaoDoLivre.Negativo -> CoresDoTopo(Cores.Negativo, Cores.EmBreveNoVermelho)
}

/** O topo é escuro, então as horas e a bateria ficam brancas só enquanto o Início está aberto. */
@Composable
private fun IconesClarosNoTopo() {
    val view = LocalView.current
    val janela = (view.context as? Activity)?.window ?: return
    DisposableEffect(janela, view) {
        val barras = WindowCompat.getInsetsController(janela, view)
        barras.isAppearanceLightStatusBars = false
        onDispose { barras.isAppearanceLightStatusBars = true }
    }
}

/** Para funções que ainda não existem: avisa também quem usa leitor de tela. */
@Composable
private fun Modifier.emBreve(aoTocar: () -> Unit): Modifier {
    val estado = stringResource(R.string.em_breve)
    return clickable(role = Role.Button, onClick = aoTocar).semantics { stateDescription = estado }
}

@Composable
private fun Topo(livre: Long, cores: CoresDoTopo, hoje: LocalDate, emBreve: () -> Unit, modifier: Modifier) {
    val situacao = situacaoDoLivre(livre)
    val negativo = situacao == SituacaoDoLivre.Negativo
    val valor = formatarReais(livre)
    // O leitor de tela costuma pular o sinal "-".
    val valorFalado = if (negativo) stringResource(R.string.valor_negativo, valor.removePrefix("-")) else valor
    Column(
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                // Alinha as barrinhas com o texto de baixo, sem diminuir a área de toque.
                modifier = Modifier
                    .offset(x = (-12).dp)
                    .size(48.dp)
                    .emBreve(emBreve),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.menu), stringResource(R.string.menu), tint = cores.emBreve)
            }
            Text(
                text = nomeDoMes(hoje),
                modifier = Modifier.offset(x = (-4).dp),
                color = Cores.Fundo,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = stringResource(if (negativo) R.string.voce_deve else R.string.para_gastar),
            modifier = Modifier.semantics { heading() },
            color = Cores.Fundo,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = valor,
            modifier = Modifier.semantics { contentDescription = valorFalado },
            color = Cores.Fundo,
            // Diminui se for preciso, para um valor grande nunca aparecer cortado.
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 50.sp),
            lineHeight = 55.sp,
            letterSpacing = (-1).sp,
            fontWeight = FontWeight.ExtraBold,
            softWrap = false,
            maxLines = 1
        )
        Text(
            text = stringResource(
                when (situacao) {
                    SituacaoDoLivre.Positivo -> R.string.soma_das_contas
                    SituacaoDoLivre.Zerado -> R.string.contas_zeradas
                    SituacaoDoLivre.Negativo -> R.string.contas_no_vermelho
                }
            ),
            color = Cores.Fundo,
            fontSize = 15.sp
        )
        Box(
            modifier = Modifier.heightIn(min = 48.dp).emBreve(emBreve),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(stringResource(R.string.ver_contas), color = cores.emBreve, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Ficam cinza até Anotar existir (pedaço 6 da 1A). Depois, Gastei é vermelho, e Recebi, azul (decisão 063). */
@Composable
private fun BotoesDeAnotar(emBreve: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BotaoDeAnotar(R.string.gastei, emBreve)
        BotaoDeAnotar(R.string.recebi, emBreve)
    }
}

@Composable
private fun RowScope.BotaoDeAnotar(@StringRes nome: Int, emBreve: () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(Cores.FundoSuave)
            .emBreve(emBreve)
            .heightIn(min = 58.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(nome),
            color = Cores.EmBreve,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/** A lista entra junto com Anotar (pedaço 6 da 1A); até lá, não há o que mostrar. */
@Composable
private fun UltimasAnotacoes() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.ultimas_anotacoes),
            modifier = Modifier.semantics { heading() },
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        Text(text = stringResource(R.string.nada_anotado), color = Cores.TextoSuave)
    }
}

/** Com letra grande ou valor grande, o valor desce para a linha de baixo, sem cortar palavras. */
@Composable
private fun Guardado(total: Long) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(Cores.FundoSuave, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.padding(end = 12.dp)) {
            Text(stringResource(R.string.guardado), fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.guardado_explicacao), color = Cores.TextoSuave, fontSize = 14.sp)
        }
        Text(formatarReais(total), fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun AvisoEmBreve(modifier: Modifier) {
    Text(
        text = stringResource(R.string.em_breve),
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

@Composable
private fun MenuDeBaixo(emBreve: () -> Unit, modifier: Modifier) {
    Column {
        HorizontalDivider(color = Cores.Borda)
        Row(modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            ItemDoMenu(R.drawable.inicio, R.string.inicio, Cores.Texto, Modifier.semantics { selected = true })
            ItemDoMenu(R.drawable.anotar, R.string.anotar, Cores.EmBreve, Modifier.emBreve(emBreve))
            ItemDoMenu(R.drawable.cartao, R.string.cartao, Cores.EmBreve, Modifier.emBreve(emBreve))
            ItemDoMenu(R.drawable.mes, R.string.mes, Cores.EmBreve, Modifier.emBreve(emBreve))
        }
    }
}

@Composable
private fun RowScope.ItemDoMenu(@DrawableRes icone: Int, @StringRes nome: Int, cor: Color, modifier: Modifier) {
    Column(
        modifier = Modifier
            .weight(1f)
            .then(modifier)
            .semantics(mergeDescendants = true) {}
            .heightIn(min = 56.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(painterResource(icone), contentDescription = null, tint = cor)
        Text(
            text = stringResource(nome),
            color = cor,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = if (cor == Cores.Texto) FontWeight.Bold else FontWeight.Medium
        )
    }
}

/** Sempre em português, mesmo com o celular em outro idioma: "Janeiro". */
fun nomeDoMes(dia: LocalDate): String =
    dia.month.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR")).replaceFirstChar { it.uppercase() }

@Preview(showBackground = true, heightDp = 844, widthDp = 390)
@Composable
private fun PrimeiroDiaPreview() {
    AnotoTheme { TelaInicio(listOf(SaldoDaConta(17_000, 20_000)), LocalDate.of(2027, 1, 2)) }
}

@Preview(showBackground = true, heightDp = 844, widthDp = 390)
@Composable
private fun SemLivrePreview() {
    AnotoTheme { TelaInicio(listOf(SaldoDaConta(-3_500, 20_000)), LocalDate.of(2027, 1, 2)) }
}

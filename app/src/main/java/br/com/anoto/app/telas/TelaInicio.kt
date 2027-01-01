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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalAccessibilityManager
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.anoto.app.R
import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.AnotacaoNaLista
import br.com.anoto.app.dados.Comeco
import br.com.anoto.app.dados.GastoIgual
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.dinheiro.SaldoDaConta
import br.com.anoto.app.dinheiro.SituacaoDoLivre
import br.com.anoto.app.dinheiro.formatarReais
import br.com.anoto.app.dinheiro.livreParaGastar
import br.com.anoto.app.dinheiro.situacaoDoLivre
import br.com.anoto.app.dinheiro.totalGuardado
import br.com.anoto.app.ui.theme.AnotoTheme
import br.com.anoto.app.ui.theme.Cores
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.time.LocalDate

private const val AGENDADAS_VISIVEIS = 3
private val MargemDaTela = 20.dp
private const val TEMPO_DO_DESFAZER = 5_000L
private const val PASSO_DO_DESFAZER = 100L

/**
 * Responde "Quanto posso gastar?" (decisões 003, 016, 017, 026, 035, 039, 061, 063, 066, 118, 119, 123, 125 e 126).
 * [anotado] confirma o que acabou de ser salvo (069), e [mudanca], o que foi editado ou apagado (029, 079 e 080).
 */
@Composable
fun TelaInicio(
    contas: List<SaldoDaConta>,
    ultimas: List<AnotacaoNaLista>,
    agendadas: List<AnotacaoNaLista>,
    hoje: LocalDate,
    repetir: List<AnotacaoNaLista> = emptyList(),
    escolhidos: Set<GastoIgual> = emptySet(),
    aoRepetir: (Anotacao) -> Unit = {},
    anotado: String? = null,
    mudanca: Mudanca? = null,
    aoDesfazer: () -> Unit = {},
    aoPassarOTempoDeDesfazer: () -> Unit = {},
    aoEditar: (Anotacao) -> Unit = {},
    aoVerTodas: (Secao) -> Unit = {},
    aoAnotar: (Tipo) -> Unit
) {
    val aviso = rememberAviso()
    LaunchedEffect(anotado) { anotado?.let { aviso.mostrar(it, TEMPO_DO_ANOTADO) } }
    val emBreve = aviso.emBreve()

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
                    modifier = lados.padding(horizontal = MargemDaTela, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    BotoesDeAnotar(aoAnotar)
                    if (repetir.isNotEmpty()) RepetirComUmToque(repetir, escolhidos, proximosDias(agendadas), hoje, MargemDaTela, aoRepetir)
                    UltimasAnotacoes(ultimas, livre, hoje, { aoVerTodas(Secao.JaAconteceram) }, aoEditar)
                    if (agendadas.isNotEmpty()) Agendadas(agendadas, hoje, { aoVerTodas(Secao.Agendadas) }, aoEditar)
                    Guardado(totalGuardado(contas))
                }
            }
            Column(Modifier.align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally) {
                AvisoCurto(aviso, Modifier)
                if (mudanca != null) Desfazer(mudanca, aoDesfazer, aoPassarOTempoDeDesfazer, lados)
            }
        }
        MenuDeBaixo(
            aoAnotar = { aoAnotar(Tipo.Gasto) },
            emBreve = emBreve,
            modifier = Modifier.windowInsetsPadding(bordas.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
        )
    }
}

@Composable
internal fun Desfazer(mudanca: Mudanca, aoDesfazer: () -> Unit, aoPassarOTempo: () -> Unit, modifier: Modifier) {
    val acessibilidade = LocalAccessibilityManager.current
    val ciclo = LocalLifecycleOwner.current.lifecycle
    val passouOTempo by rememberUpdatedState(aoPassarOTempo)
    LaunchedEffect(mudanca) {
        // Quem pediu ao Android mais tempo para tocar nas mensagens recebe esse tempo.
        val tempo = acessibilidade
            ?.calculateRecommendedTimeoutMillis(TEMPO_DO_DESFAZER, containsText = true, containsControls = true)
            ?: TEMPO_DO_DESFAZER
        while (mudanca.mostradaPor < tempo) {
            // Com o app em segundo plano, a contagem espera.
            ciclo.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
            delay(PASSO_DO_DESFAZER)
            mudanca.mostradaPor += PASSO_DO_DESFAZER
        }
        passouOTempo()
    }
    Row(
        modifier = modifier
            .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
            .fillMaxWidth()
            .background(Cores.Texto, RoundedCornerShape(12.dp))
            .padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(
                when {
                    mudanca.naoDesfez -> R.string.nao_desfez
                    mudanca.antes is Comeco -> R.string.valor_corrigido
                    mudanca.apagou -> R.string.anotacao_apagada
                    else -> R.string.anotacao_corrigida
                }
            ),
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            color = Cores.Fundo,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
        Box(
            modifier = Modifier
                .clickable(role = Role.Button, onClick = aoDesfazer)
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(stringResource(R.string.desfazer), color = Cores.Fundo, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        }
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

/** Cada um abre Anotar já no seu tipo (decisão 063). */
@Composable
private fun BotoesDeAnotar(aoAnotar: (Tipo) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BotaoDeAnotar(R.string.gastei, Tipo.Gasto, aoAnotar)
        BotaoDeAnotar(R.string.recebi, Tipo.Renda, aoAnotar)
    }
}

@Composable
private fun RowScope.BotaoDeAnotar(@StringRes nome: Int, tipo: Tipo, aoAnotar: (Tipo) -> Unit) {
    Button(
        onClick = { aoAnotar(tipo) },
        modifier = Modifier.weight(1f).heightIn(min = 58.dp),
        shape = Canto,
        colors = ButtonDefaults.buttonColors(containerColor = corDoTipo(tipo), contentColor = Cores.Fundo)
    ) {
        Text(text = stringResource(nome), fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

/** Sem anotações, o valor para gastar ainda é o do Primeiro uso (decisões 072 e 095). */
@Composable
private fun UltimasAnotacoes(
    ultimas: List<AnotacaoNaLista>,
    livre: Long,
    hoje: LocalDate,
    aoVerTodas: () -> Unit,
    aoEditar: (Anotacao) -> Unit
) {
    Column {
        TituloComVerTodas(R.string.ultimas_anotacoes, R.string.ver_todas, aoVerTodas.takeIf { ultimas.isNotEmpty() })
        if (ultimas.isEmpty()) ComecouCom(livre, aoCorrigir = aoVerTodas)
        ultimas.forEach { LinhaDaAnotacao(it, hoje, aoEditar) }
    }
}

/** Ainda não mudaram o valor para gastar: contam quando o dia chegar (decisões 073, 074 e 094). */
@Composable
private fun Agendadas(
    agendadas: List<AnotacaoNaLista>,
    hoje: LocalDate,
    aoVerTodas: () -> Unit,
    aoEditar: (Anotacao) -> Unit
) {
    Column {
        TituloComVerTodas(
            titulo = R.string.agendadas,
            falado = R.string.ver_todas_as_agendadas,
            aoVerTodas = aoVerTodas.takeIf { agendadas.size > AGENDADAS_VISIVEIS }
        )
        agendadas.take(AGENDADAS_VISIVEIS).forEach { LinhaDaAnotacao(it, hoje, aoEditar) }
    }
}

/** [falado] diferencia, no leitor de tela, os dois "Ver todas" do Início. */
@Composable
private fun TituloComVerTodas(@StringRes titulo: Int, @StringRes falado: Int, aoVerTodas: (() -> Unit)?) {
    val descricao = stringResource(falado)
    Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(titulo),
            modifier = Modifier.weight(1f).semantics { heading() },
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        if (aoVerTodas != null) {
            Box(
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = aoVerTodas)
                    .semantics { contentDescription = descricao }
                    .heightIn(min = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.ver_todas), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** O valor soma todas as contas, então tocar leva à lista em que a pessoa escolhe qual corrigir (decisão 095). */
@Composable
private fun ComecouCom(valor: Long, aoCorrigir: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = aoCorrigir)
            .heightIn(min = 48.dp)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.comecou_com), fontWeight = FontWeight.SemiBold)
            Text(
                text = stringResource(R.string.corrigir),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline
            )
        }
        ValorDoComeco(valor)
    }
    HorizontalDivider(color = Cores.Borda)
}

@Composable
internal fun ValorDoComeco(valor: Long) {
    val texto = formatarReais(valor)
    // O leitor de tela costuma pular o sinal "-".
    val falado = if (valor < 0) stringResource(R.string.valor_negativo, texto.removePrefix("-")) else texto
    Text(
        text = texto,
        modifier = Modifier.semantics { contentDescription = falado },
        fontWeight = FontWeight.Bold,
        softWrap = false
    )
}

/** Três linhas em todas: nome, dia e categoria (decisão 126). Tocar abre a anotação para corrigir ou apagar (029). */
@Composable
internal fun LinhaDaAnotacao(item: AnotacaoNaLista, hoje: LocalDate, aoEditar: (Anotacao) -> Unit) {
    val anotacao = item.anotacao
    val gasto = anotacao.tipo == Tipo.Gasto
    val valor = formatarReais(anotacao.valor)
    // O leitor de tela costuma pular os sinais.
    val valorFalado = stringResource(if (gasto) R.string.valor_negativo else R.string.valor_positivo, valor)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.editar), role = Role.Button) { aoEditar(anotacao) }
            .heightIn(min = 48.dp)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = item.nome,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                // Reserva a altura mesmo sem calendário, para todas as linhas ficarem iguais.
                modifier = Modifier.heightIn(min = tamanhoDoCalendarioNaLista()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val agendada = anotacao.dia > hoje
                val diaFalado = nomeDoDia(anotacao.dia, hoje)
                if (agendada) MiniCalendario(anotacao.dia, tamanho = tamanhoDoCalendarioNaLista())
                Text(
                    text = if (agendada) diaSemNumero(anotacao.dia, hoje) else diaFalado,
                    modifier = Modifier.semantics { contentDescription = diaFalado },
                    color = Cores.TextoSuave,
                    fontSize = 14.sp
                )
            }
            // Mesmo vazia, ocupa a linha, para todas terem a mesma altura.
            Text(detalhesDaAnotacao(item), color = Cores.TextoSuave, fontSize = 14.sp)
            if (!anotacao.mudaSaldo) {
                Text(stringResource(R.string.nao_muda_o_valor), color = Cores.TextoSuave, fontSize = 14.sp)
            }
        }
        Text(
            text = (if (gasto) "\u2212\u00A0" else "+\u00A0") + valor,
            modifier = Modifier.semantics { contentDescription = valorFalado },
            color = corDoTipo(anotacao.tipo),
            fontWeight = FontWeight.Bold,
            softWrap = false
        )
    }
    HorizontalDivider(color = Cores.Borda)
}

/** "Alimentação, desejo". Sem descrição, a categoria já é o título e não se repete aqui. */
fun detalhesDaAnotacao(item: AnotacaoNaLista): String = listOfNotNull(
    item.categoria.takeIf { item.anotacao.descricao != null },
    item.anotacao.necessidadeOuDesejo?.name?.lowercase()
).joinToString(", ").replaceFirstChar { it.uppercase() }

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
private fun MenuDeBaixo(aoAnotar: () -> Unit, emBreve: () -> Unit, modifier: Modifier) {
    Column {
        HorizontalDivider(color = Cores.Borda)
        Row(modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            ItemDoMenu(R.drawable.inicio, R.string.inicio, Cores.Texto, Modifier.semantics { selected = true })
            ItemDoMenu(R.drawable.anotar, R.string.anotar, Cores.TextoSuave, Modifier.clickable(role = Role.Button, onClick = aoAnotar))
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

@Preview(showBackground = true, heightDp = 844, widthDp = 390)
@Composable
private fun PrimeiroDiaPreview() {
    AnotoTheme { TelaInicio(listOf(SaldoDaConta(17_000, 20_000)), emptyList(), emptyList(), LocalDate.of(2027, 1, 2)) {} }
}

@Preview(showBackground = true, heightDp = 844, widthDp = 390)
@Composable
private fun SemLivrePreview() {
    AnotoTheme { TelaInicio(listOf(SaldoDaConta(-3_500, 20_000)), emptyList(), emptyList(), LocalDate.of(2027, 1, 2)) {} }
}

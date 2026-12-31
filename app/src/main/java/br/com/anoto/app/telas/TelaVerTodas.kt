package br.com.anoto.app.telas

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.anoto.app.R
import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.AnotacaoNaLista
import br.com.anoto.app.dados.Categoria
import br.com.anoto.app.dados.Comeco
import br.com.anoto.app.dados.Conta
import br.com.anoto.app.ui.theme.Cores
import java.time.LocalDate

/** As duas partes de "Ver todas". "Começou com" fica no fim das que já aconteceram. */
enum class Secao { JaAconteceram, Agendadas }

private val Secao.outra get() = if (this == Secao.JaAconteceram) Secao.Agendadas else Secao.JaAconteceram

/**
 * Todas as anotações, em duas partes que abrem e fecham (decisões 029, 034, 092, 095, 100, 102, 105 e 106).
 * [deCima] é a parte por onde a pessoa entrou.
 * [altura] vem de fora para a lista voltar no mesmo ponto depois de corrigir ou apagar.
 */
@Composable
fun TelaVerTodas(
    agendadas: List<AnotacaoNaLista>,
    jaAconteceram: List<AnotacaoNaLista>,
    contas: List<Conta>,
    deCima: Secao,
    abertas: Set<Secao>,
    aoMudarAbertas: (Set<Secao>) -> Unit,
    categorias: List<Categoria>,
    filtro: Filtro,
    aoFiltrar: (Filtro) -> Unit,
    hoje: LocalDate,
    altura: LazyListState,
    mudanca: Mudanca?,
    aoDesfazer: () -> Unit,
    aoPassarOTempoDeDesfazer: () -> Unit,
    aoEditar: (Anotacao) -> Unit,
    aoCorrigir: (Comeco) -> Unit,
    aoVoltar: () -> Unit
) {
    var filtrando by rememberSaveable { mutableStateOf(false) }
    // A lista muda, então volta ao começo.
    fun filtrar(novo: Filtro) {
        altura.requestScrollToItem(0)
        aoFiltrar(novo)
        filtrando = false
    }
    if (filtrando) {
        TelaFiltrar(filtro, categorias, aoMostrar = ::filtrar, aoCancelar = { filtrando = false })
        return
    }

    val futuras = remember(filtro, agendadas) { filtro.aplicar(agendadas) }
    val passadas = remember(filtro, jaAconteceram) { filtro.aplicar(jaAconteceram) }
    // "Começou com" não é anotação, então some enquanto um filtro esconde parte da lista.
    fun temAlgo(secao: Secao) =
        if (secao == Secao.Agendadas) futuras.isNotEmpty() else passadas.isNotEmpty() || !filtro.esconde
    val secoes = listOf(deCima, deCima.outra).filter(::temAlgo)
    // Sozinha, a parte fica sempre aberta.
    fun aberta(secao: Secao) = secoes.size == 1 || secao in abertas
    fun anotacoesDe(secao: Secao) = if (secao == Secao.Agendadas) futuras else passadas
    fun temComecouCom(secao: Secao) = secao == Secao.JaAconteceram && !filtro.esconde

    // O lugar do segundo título: depois do primeiro e do que estiver aberto nele.
    val segundoTitulo = 1 + (secoes.firstOrNull()?.let {
        if (!aberta(it)) 0 else anotacoesDe(it).size + if (temComecouCom(it)) 1 else 0
    } ?: 0)
    // Até o segundo título caber inteiro na tela, uma cópia dele fica presa embaixo.
    val segundoForaDaTela by remember(altura, segundoTitulo, secoes.size) {
        derivedStateOf {
            val tela = altura.layoutInfo
            val titulo = tela.visibleItemsInfo.firstOrNull { it.index == segundoTitulo }
            val passouDele = altura.firstVisibleItemIndex > segundoTitulo
            secoes.size > 1 && tela.totalItemsCount > 0 && !passouDele &&
                (titulo == null || titulo.offset + titulo.size > tela.viewportEndOffset)
        }
    }

    BackHandler(onBack = aoVoltar)
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        TituloComBotao(R.string.todas_as_anotacoes, R.string.voltar, aoVoltar) {
            if (agendadas.isNotEmpty() || jaAconteceram.isNotEmpty() || filtro.ligado) {
                BotaoDeFiltro(filtro.ligado) { filtrando = true }
            }
        }
        if (filtro.ligado) ResumoDoFiltro(filtro.resumo(categorias)) { filtrar(Filtro()) }
        Box(Modifier.weight(1f)) {
            // Sem `key`: com ela, a lista iria atrás de uma anotação que mudou de dia, em vez de ficar na mesma altura.
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = altura,
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 12.dp)
            ) {
                if (secoes.isEmpty()) item {
                    Text(stringResource(R.string.nada_com_esse_filtro), Modifier.padding(vertical = 20.dp), color = Cores.TextoSuave)
                }
                secoes.forEachIndexed { indice, secao ->
                    stickyHeader {
                        TituloDaSecao(
                            secao = secao,
                            quantidade = anotacoesDe(secao).size,
                            aberta = aberta(secao),
                            aoTocar = {
                                aoMudarAbertas(if (secao in abertas) abertas - secao else abertas + secao)
                                altura.requestScrollToItem(if (indice == 0) 0 else segundoTitulo)
                            }.takeIf { secoes.size > 1 }
                        )
                    }
                    if (aberta(secao)) {
                        items(anotacoesDe(secao)) { Column { LinhaDaAnotacao(it, hoje, aoEditar) } }
                        if (temComecouCom(secao)) {
                            item { ComecouCom(contas, comTitulo = anotacoesDe(secao).isNotEmpty(), aoCorrigir) }
                        }
                    }
                }
            }
            if (segundoForaDaTela) {
                val secao = secoes.last()
                Box(Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp)) {
                    // Leva até a parte e abre, mas nunca fecha: ela ainda não está à vista.
                    TituloDaSecao(secao, anotacoesDe(secao).size, aberta(secao)) {
                        aoMudarAbertas(abertas + secao)
                        altura.requestScrollToItem(segundoTitulo)
                    }
                }
            }
        }
        // Embaixo de tudo, para não cobrir o título preso.
        if (mudanca != null) {
            Desfazer(mudanca, aoDesfazer, aoPassarOTempoDeDesfazer, Modifier.padding(top = 8.dp))
        }
    }
}

@StringRes
private fun nomeDe(secao: Secao) = if (secao == Secao.Agendadas) R.string.agendadas else R.string.ja_aconteceram

/** [aoTocar] é `null` quando só há uma parte: ela fica aberta, sem setinha. Sem anotações, sobra "Começou com". */
@Composable
private fun TituloDaSecao(secao: Secao, quantidade: Int, aberta: Boolean, aoTocar: (() -> Unit)?) {
    val estado = stringResource(if (aberta) R.string.aberta else R.string.fechada)
    val texto =
        if (quantidade == 0) stringResource(R.string.comecou_com)
        else stringResource(R.string.titulo_com_quantidade, stringResource(nomeDe(secao)), quantidade)
    Row(
        modifier = Modifier
            // O fundo esconde a lista, que passa por baixo do título.
            .background(Cores.Fundo)
            .padding(vertical = 4.dp)
            .fillMaxWidth()
            .clip(CantoDaBandeja)
            .background(Cores.FundoSuave)
            .then(
                if (aoTocar == null) Modifier
                else Modifier.clickable(role = Role.Button, onClick = aoTocar).semantics { stateDescription = estado }
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(texto, Modifier.weight(1f).semantics { heading() }, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        if (aoTocar != null) {
            Icon(
                painter = painterResource(R.drawable.fechar_teclado),
                contentDescription = null,
                modifier = Modifier.rotate(if (aberta) 180f else 0f)
            )
        }
    }
}

/** Fica escuro, como se estivesse aceso, enquanto houver filtro (decisão 100). */
@Composable
private fun BotaoDeFiltro(ligado: Boolean, aoTocar: () -> Unit) {
    val estado = stringResource(if (ligado) R.string.filtro_ligado else R.string.filtro_desligado)
    Box(
        modifier = Modifier
            .clip(CantoDaBandeja)
            .background(if (ligado) Cores.Texto else Cores.FundoSuave)
            .border(1.dp, if (ligado) Cores.Texto else Cores.Borda, CantoDaBandeja)
            .clickable(role = Role.Button, onClick = aoTocar)
            .semantics { stateDescription = estado }
            .size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.filtro),
            contentDescription = stringResource(R.string.filtrar),
            tint = if (ligado) Cores.Fundo else Cores.Texto
        )
    }
}

@Composable
private fun ResumoDoFiltro(texto: String, aoLimpar: () -> Unit) {
    Row(
        modifier = Modifier.padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(texto, Modifier.weight(1f), color = Cores.TextoSuave, fontSize = 14.sp, lineHeight = 19.sp)
        Link(R.string.limpar, aoTocar = aoLimpar)
    }
}

/** Uma linha para cada parte de cada conta. Tocar permite corrigir, mas não apagar (decisão 034). */
@Composable
private fun ComecouCom(contas: List<Conta>, comTitulo: Boolean, aoCorrigir: (Comeco) -> Unit) {
    val linhas = contas.flatMap { conta -> conta.comecos.map { conta.nome to it } }
    Column(
        Modifier
            .padding(top = if (comTitulo) 20.dp else 4.dp)
            .fillMaxWidth()
            .background(Cores.FundoSuave, Canto)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (comTitulo) {
            Text(
                text = stringResource(R.string.comecou_com),
                modifier = Modifier.padding(bottom = 4.dp).semantics { heading() },
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }
        linhas.forEachIndexed { indice, (nome, comeco) ->
            if (indice > 0) HorizontalDivider(color = Cores.Borda)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = stringResource(R.string.corrigir), role = Role.Button) { aoCorrigir(comeco) }
                    .heightIn(min = 48.dp)
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(nomeDaParte(nome, comeco.parte), Modifier.weight(1f), fontSize = 15.sp)
                ValorDoComeco(comeco.valor)
            }
        }
    }
}

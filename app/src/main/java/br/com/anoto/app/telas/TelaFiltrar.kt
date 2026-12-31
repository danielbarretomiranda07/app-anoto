package br.com.anoto.app.telas

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.anoto.app.R
import br.com.anoto.app.dados.Categoria
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.dinheiro.formatarReais
import br.com.anoto.app.dinheiro.soDigitos
import br.com.anoto.app.ui.theme.Cores
import kotlinx.coroutines.launch

private enum class Limite { De, Ate }

/** Escolhe o que aparece em "Ver todas" e em que ordem (decisões 098, 099, 103, 104, 107 a 109 e 112). Nada muda até tocar em "Mostrar". */
@Composable
fun TelaFiltrar(filtro: Filtro, categorias: List<Categoria>, aoMostrar: (Filtro) -> Unit, aoCancelar: () -> Unit) {
    var estado by rememberSaveable { mutableStateOf(filtro) }
    var campo by rememberSaveable { mutableStateOf<Limite?>(null) }
    var vendoCategorias by rememberSaveable { mutableStateOf(false) }
    var explicando by rememberSaveable { mutableStateOf(false) }
    var mostrarErros by rememberSaveable { mutableStateOf(false) }
    val verValor = remember { BringIntoViewRequester() }
    val escopo = rememberCoroutineScope()

    BackHandler { if (campo != null) campo = null else aoCancelar() }

    // O teclado diminui a tela: o campo que está sendo preenchido precisa continuar à vista.
    LaunchedEffect(campo) {
        if (campo != null) {
            withFrameNanos {}
            verValor.bringIntoView()
        }
    }

    fun digitar(mudanca: (String) -> String) {
        estado = when (campo) {
            Limite.De -> estado.copy(de = mudanca(estado.de))
            Limite.Ate -> estado.copy(ate = mudanca(estado.ate))
            null -> estado
        }
    }
    fun mostrar() {
        if (estado.pronto) aoMostrar(estado.arrumado(categorias))
        else {
            mostrarErros = true
            escopo.launch { verValor.bringIntoView() }
        }
    }

    val teclado = @Composable {
        Teclado(
            aoDigitar = { tecla -> digitar { soDigitos(it + tecla) } },
            aoApagar = { digitar { it.dropLast(1) } },
            aoConfirmar = { campo = Limite.Ate.takeIf { campo == Limite.De && estado.ate.isEmpty() } },
            aoFechar = { campo = null }
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val tecladoFixo = cabeTecladoFixo()
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TituloComBotao(R.string.filtrar, R.string.cancelar, aoCancelar)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Bandeja {
                        Opcao(R.string.tudo, estado.tipo == null, Cores.Texto) { estado = estado.copy(tipo = null) }
                        Opcao(R.string.gasto, estado.tipo == Tipo.Gasto, Cores.Gastar) { estado = estado.copy(tipo = Tipo.Gasto) }
                        Opcao(R.string.renda, estado.tipo == Tipo.Renda, Cores.Receber) { estado = estado.copy(tipo = Tipo.Renda) }
                    }
                    val nomes = estado.nomesEscolhidos(categorias)
                    LinhaComTrocar(
                        titulo = R.string.categorias,
                        valor = nomes.joinToString(", ").ifEmpty { stringResource(R.string.todas) },
                        descricaoDoTrocar = R.string.trocar_categorias,
                        escolhido = nomes.isNotEmpty(),
                        aoTrocar = {
                            campo = null
                            vendoCategorias = true
                        }
                    )
                }
                Column(Modifier.bringIntoViewRequester(verValor), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Subtitulo(R.string.valor)
                    CampoDoLimite(R.string.valor_de, estado.de, campo == Limite.De, estado.erroEmDe) { campo = Limite.De }
                    CampoDoLimite(R.string.valor_ate, estado.ate, campo == Limite.Ate, estado.erroEmAte) { campo = Limite.Ate }
                    (estado.erroEmDe ?: estado.erroEmAte)?.let { TextoDeErro(textoDoErro(it)) }
                    if (mostrarErros && estado.faixaInvertida) TextoDeErro(stringResource(R.string.faixa_invertida))
                    if (campo != null && !tecladoFixo) teclado()
                }
                // A ordem não esconde nada, então fica separada do resto.
                HorizontalDivider(color = Cores.Borda)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Subtitulo(R.string.ordem)
                    Bandeja {
                        Opcao(R.string.dia, !estado.ordem.porValor, Cores.Texto) {
                            if (estado.ordem.porValor) estado = estado.copy(ordem = Ordem.PertoDeHoje)
                        }
                        Opcao(R.string.valor, estado.ordem.porValor, Cores.Texto) {
                            if (!estado.ordem.porValor) estado = estado.copy(ordem = Ordem.MenorValor)
                        }
                    }
                    LinhaDaOrdem(estado.ordem) { estado = estado.copy(ordem = estado.ordem.inversa) }
                }
            }
            Box(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                // Com o teclado aberto, "Mostrar" sai para não se confundir com o "OK" (decisão 090).
                if (campo == null) BotaoEscuro(R.string.mostrar, Modifier.fillMaxWidth(), ::mostrar)
                else if (tecladoFixo) teclado()
            }
        }
    }

    if (vendoCategorias) {
        PainelDeBaixo(R.string.categorias, aoFechar = { vendoCategorias = false }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Com letra grande, o texto quebra a linha, e o "i" e "Limpar" continuam na tela.
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.pode_marcar_varias),
                        modifier = Modifier.weight(1f, fill = false),
                        color = Cores.TextoSuave,
                        fontSize = 15.sp
                    )
                    BotaoDeExplicacao(R.string.explicar_categorias) { explicando = true }
                }
                if (estado.escolhidas(categorias).isNotEmpty()) {
                    val limpar = stringResource(R.string.limpar_categorias)
                    Link(R.string.limpar, Modifier.semantics { contentDescription = limpar }) {
                        estado = estado.copy(categorias = emptySet())
                    }
                }
            }
            CategoriasDoTipo(R.string.de_gasto, Tipo.Gasto, estado, categorias) { estado = it }
            CategoriasDoTipo(R.string.de_renda, Tipo.Renda, estado, categorias) { estado = it }
            BotaoEscuro(R.string.pronto, Modifier.fillMaxWidth()) { vendoCategorias = false }
        }
    }
    if (explicando) ExplicacaoDeCategorias { explicando = false }
}

@StringRes
private fun textoDe(ordem: Ordem) = when (ordem) {
    Ordem.PertoDeHoje -> R.string.mais_perto_de_hoje
    Ordem.LongeDeHoje -> R.string.mais_longe_de_hoje
    Ordem.MenorValor -> R.string.menor_valor
    Ordem.MaiorValor -> R.string.maior_valor
}

/** A linha inteira inverte a ordem (decisão 113). */
@Composable
private fun LinhaDaOrdem(ordem: Ordem, aoInverter: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CantoDaBandeja)
            .background(Cores.Fundo)
            .border(1.dp, Cores.Borda, CantoDaBandeja)
            .clickable(role = Role.Button, onClick = aoInverter)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(textoDe(ordem)),
            modifier = Modifier.weight(1f),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        PalavraDaLinha(R.string.inverter)
    }
}

@Composable
private fun Subtitulo(@StringRes texto: Int) =
    Text(stringResource(texto), Modifier.semantics { heading() }, fontSize = 17.sp, fontWeight = FontWeight.Bold)

/** Uma linha baixa, com o título e o valor lado a lado. Tocar abre o teclado de números do app. */
@Composable
private fun CampoDoLimite(@StringRes nome: Int, texto: String, aberto: Boolean, erro: ErroDeCampo?, aoAbrir: () -> Unit) {
    val titulo = stringResource(nome)
    val valor = if (texto.isEmpty()) stringResource(R.string.qualquer) else formatarReais(texto.toLong())
    val aviso = erro?.let { textoDoErro(it) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CantoDaBandeja)
            .background(Cores.Fundo)
            .border(
                width = if (aberto) 2.dp else 1.dp,
                color = if (erro != null) Cores.Gastar else if (aberto) Cores.Texto else Cores.Borda,
                shape = CantoDaBandeja
            )
            .clickable(onClickLabel = stringResource(R.string.abrir_teclado), role = Role.Button, onClick = aoAbrir)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp)
            .semantics {
                contentDescription = titulo
                stateDescription = valor
                liveRegion = LiveRegionMode.Polite
                if (aviso != null) error(aviso)
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Os dois valores começam no mesmo lugar, um embaixo do outro. Em sp, para crescer com a letra.
        Text(titulo, Modifier.widthIn(min = with(LocalDensity.current) { 44.sp.toDp() }), color = Cores.TextoSuave, fontSize = 15.sp)
        Text(
            text = valor,
            color = if (texto.isEmpty()) Cores.TextoSuave else Cores.Texto,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Dá para marcar várias. Separadas por tipo, porque "Presente" e "Outros" existem nos dois. */
@Composable
private fun CategoriasDoTipo(
    @StringRes titulo: Int,
    tipo: Tipo,
    filtro: Filtro,
    categorias: List<Categoria>,
    aoMudar: (Filtro) -> Unit
) {
    if (filtro.tipo != null && filtro.tipo != tipo) return
    Column {
        Subtitulo(titulo)
        categorias.filter { it.tipo == tipo }.chunked(2).forEach { linha ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                linha.forEach { categoria ->
                    Box(Modifier.weight(1f)) {
                        Caixa(categoria.nome, categoria.id in filtro.categorias) { aoMudar(filtro.marcar(categoria.id, it)) }
                    }
                }
                if (linha.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

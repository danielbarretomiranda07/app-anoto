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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.anoto.app.R
import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.Categoria
import br.com.anoto.app.dados.Configuracao
import br.com.anoto.app.dados.ContaComSaldo
import br.com.anoto.app.dados.NecessidadeOuDesejo
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.dinheiro.MAIOR_VALOR_EM_CENTAVOS
import br.com.anoto.app.dinheiro.SaldoDaConta
import br.com.anoto.app.dinheiro.formatarReais
import br.com.anoto.app.ui.theme.AnotoTheme
import br.com.anoto.app.ui.theme.Cores
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.delay

private val CantoDaOpcao = RoundedCornerShape(9.dp)
private val CantoRedondo = RoundedCornerShape(22.dp)

fun corDoTipo(tipo: Tipo) = if (tipo == Tipo.Gasto) Cores.Gastar else Cores.Receber

private enum class Painel { Categorias, Contas, Dias, Calendario, Descartar, DescartarParaCorrigir, Apagar, ExplicaAntes, ExplicaAgendada, ExplicaNecessidade }

/**
 * Responde "O que entrou ou saiu agora?" (decisões 019, 033, 038, 041, 042, 046, 053, 058, 064, 068, 069, 078, 081, 086, 088, 090, 091 e 120).
 * Com [editando], abre preenchida e com a opção Apagar. Com [repetindo], é uma nova já preenchida (014, 035 e 118), em que o nome, a
 * categoria e o tipo ficam parados (127), e [aoCorrigir] abre a edição dela. [corrigindo] avisa que veio de lá (128).
 * Com [jaEscolhido], a caixa de Repetir com um toque vem marcada. [gravar] recebe o que fazer com ela.
 */
@Composable
fun TelaAnotar(
    tipoInicial: Tipo,
    contas: List<ContaComSaldo>,
    categorias: List<Categoria>,
    configuracao: Configuracao,
    hoje: LocalDate,
    salvamento: Salvamento,
    gravar: suspend (Anotacao, Boolean?) -> Unit,
    aoSair: () -> Unit,
    aoSalvar: (Anotacao) -> Unit,
    editando: Anotacao? = null,
    repetindo: Anotacao? = null,
    jaEscolhido: Boolean = false,
    aoCorrigir: () -> Unit = {},
    corrigindo: Boolean = false,
    apagar: suspend (Anotacao) -> Unit = {},
    aoApagar: () -> Unit = {}
) {
    val foco = LocalFocusManager.current
    var estado by rememberSaveable {
        mutableStateOf(
            when {
                editando != null -> digitada(editando, configuracao, jaEscolhido)
                repetindo != null -> repetida(repetindo, configuracao, jaEscolhido)
                else -> AnotacaoDigitada(tipoInicial)
            }
        )
    }
    var painel by rememberSaveable { mutableStateOf<Painel?>(null) }
    val situacao = salvamento.situacao

    LaunchedEffect(situacao) {
        if (situacao is Situacao.Salvou) {
            salvamento.limpar()
            (situacao.registro as? Anotacao)?.let(aoSalvar)
        } else if (situacao == Situacao.Apagou) {
            salvamento.limpar()
            aoApagar()
        }
    }

    fun mudar(nova: AnotacaoDigitada) {
        if (!salvamento.ocupado) {
            estado = nova
            salvamento.limpar()
        }
    }
    fun abrir(novo: Painel) {
        foco.clearFocus()
        painel = novo
    }
    fun sairSemPerguntar() {
        salvamento.limpar()
        aoSair()
    }
    fun sair() {
        val perdeAlgo = when {
            editando != null -> estado.mudou(editando, configuracao, jaEscolhido)
            repetindo != null -> estado.mudouOQueRepetiu(repetindo)
            else -> estado.temAlgoPreenchido
        }
        when {
            salvamento.ocupado -> Unit
            perdeAlgo -> abrir(Painel.Descartar)
            else -> sairSemPerguntar()
        }
    }
    fun corrigir() {
        when {
            salvamento.ocupado || repetindo == null -> Unit
            estado.mudouOQueRepetiu(repetindo) -> abrir(Painel.DescartarParaCorrigir)
            else -> {
                salvamento.limpar()
                aoCorrigir()
            }
        }
    }
    fun tentarSalvar() {
        foco.clearFocus()
        when {
            salvamento.ocupado -> Unit
            !estado.pronta(configuracao) -> mudar(estado.mostrarOQueFalta())
            // Nada mudou: não há o que salvar nem desfazer.
            editando != null && !estado.mudou(editando, configuracao, jaEscolhido) -> sairSemPerguntar()
            else -> {
                val escolha = estado.escolhaParaRepetir(jaEscolhido)
                salvamento.salvar(estado.paraAnotacao(configuracao, hoje).copy(id = editando?.id ?: 0)) { gravar(it, escolha) }
            }
        }
    }

    BackHandler(onBack = ::sair)

    val doTipo = categorias.filter { it.tipo == estado.tipo }
    // Gasto e renda mexem só na parte "para gastar" (decisão 041).
    val comParaGastar = contas.filter { it.saldo.paraGastar != null }
    Conteudo(
        estado, doTipo, comParaGastar, configuracao, hoje,
        // Já preenchida, "Salvar" fica logo à vista (decisões 081 e 118).
        abreComTeclado = editando == null && repetindo == null,
        erro = when (situacao) {
            Situacao.Falhou -> R.string.nao_salvou
            Situacao.NaoApagou -> R.string.nao_apagou
            else -> null
        },
        aoMudar = ::mudar,
        aoAbrir = ::abrir,
        aoSair = ::sair,
        aoSalvar = ::tentarSalvar,
        aoApagar = { if (!salvamento.ocupado) abrir(Painel.Apagar) }.takeIf { editando != null },
        aoCorrigir = ::corrigir.takeIf { repetindo != null },
        avisoNoAlto = if (corrigindo && editando != null) avisoDeCorrecao(editando.dia, hoje) else null
    )

    val fechar = { painel = null }
    when (painel) {
        Painel.Categorias -> PainelDeCategorias(estado, doTipo, fechar) {
            mudar(estado.copy(categoriaId = it))
            fechar()
        }
        Painel.Contas -> PainelDeContas(estado.contaEscolhida(configuracao), comParaGastar, fechar) {
            mudar(estado.copy(contaId = it))
            fechar()
        }
        Painel.Dias -> PainelDeDias(
            dia = estado.dia ?: hoje,
            hoje = hoje,
            aoFechar = fechar,
            aoEscolher = {
                mudar(estado.copy(dia = it))
                fechar()
            },
            aoAbrirCalendario = { painel = Painel.Calendario }
        )
        Painel.Calendario -> Calendario(estado.dia ?: hoje, fechar) {
            mudar(estado.copy(dia = it))
            fechar()
        }
        // Ao editar, "Descartar" pareceria apagar a anotação (decisão 078).
        Painel.Descartar ->
            if (editando == null) Pergunta(
                R.string.descartar_pergunta, R.string.continuar_anotando, R.string.descartar, fechar, ::sairSemPerguntar
            ) else Pergunta(
                R.string.sair_sem_salvar_pergunta, R.string.continuar_editando, R.string.sair_sem_salvar, fechar, ::sairSemPerguntar
            )
        Painel.DescartarParaCorrigir -> Pergunta(
            R.string.descartar_pergunta, R.string.continuar_anotando, R.string.descartar, fechar
        ) {
            fechar()
            salvamento.limpar()
            aoCorrigir()
        }
        Painel.Apagar -> Pergunta(R.string.apagar_pergunta, R.string.continuar_editando, R.string.apagar, fechar) {
            fechar()
            editando?.let { salvamento.apagar(it, apagar) }
        }
        Painel.ExplicaAntes -> ExplicacaoDeAntesDoComeco(estado.tipo, fechar)
        Painel.ExplicaAgendada -> ExplicacaoDeAgendada(fechar)
        Painel.ExplicaNecessidade -> ExplicacaoDeNecessidade(fechar)
        null -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Conteudo(
    estado: AnotacaoDigitada,
    categorias: List<Categoria>,
    contas: List<ContaComSaldo>,
    configuracao: Configuracao,
    hoje: LocalDate,
    abreComTeclado: Boolean,
    @StringRes erro: Int?,
    aoMudar: (AnotacaoDigitada) -> Unit,
    aoAbrir: (Painel) -> Unit,
    aoSair: () -> Unit,
    aoSalvar: () -> Unit,
    /** `null` em uma anotação nova. */
    aoApagar: (() -> Unit)?,
    /** Só existe em Repetir com um toque. */
    aoCorrigir: (() -> Unit)?,
    avisoNoAlto: String?
) {
    val repetindo = aoCorrigir != null
    val foco = LocalFocusManager.current
    val aviso = rememberAviso()
    val emBreve = aviso.emBreve()
    val verValor = remember { BringIntoViewRequester() }
    val verCategoria = remember { BringIntoViewRequester() }
    val verNecessidade = remember { BringIntoViewRequester() }
    val verDia = remember { BringIntoViewRequester() }
    val irParaDescricao = remember { FocusRequester() }
    var escrevendo by remember { mutableStateOf(false) }
    var esperandoTeclado by remember { mutableStateOf(false) }
    var tecladoAberto by rememberSaveable { mutableStateOf(abreComTeclado) }
    val mostrarTeclado = tecladoAberto && !escrevendo
    val aoEscrever = { focado: Boolean ->
        escrevendo = focado
        esperandoTeclado = focado
        // Não volta sozinho quando a pessoa termina de escrever: só ao tocar no valor (decisão 087).
        if (focado) tecladoAberto = false
    }
    val abrirTeclado = {
        foco.clearFocus()
        tecladoAberto = true
    }

    // Fica por cima do voltar da tela: primeiro fecha o teclado, depois sai (decisão 068).
    BackHandler(enabled = mostrarTeclado) { tecladoAberto = false }

    // Ao fechar o teclado do celular, a descrição deixa de estar em uso.
    val tecladoDoCelular = WindowInsets.isImeVisible
    LaunchedEffect(tecladoDoCelular) { if (!tecladoDoCelular && escrevendo) foco.clearFocus() }

    // Evita que "Salvar" pisque enquanto o teclado do celular abre. Com teclado físico, ele não abre, e "Salvar" volta.
    LaunchedEffect(escrevendo) {
        // Se ele demorar menos, "Salvar" segue escondido porque o teclado já está na tela.
        delay(1_500)
        esperandoTeclado = false
    }

    // Leva a pessoa até o primeiro item que falta.
    // Só uma vez em cada tentativa: girar o celular refaz a tela e não pode abrir o teclado de novo.
    var tentativaVista by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(estado.tentativas) {
        if (tentativaVista == estado.tentativas) return@LaunchedEffect
        tentativaVista = estado.tentativas
        if (estado.mostrarErros) when {
            estado.erroNoValor != null -> {
                tecladoAberto = true
                verValor.bringIntoView()
            }
            estado.faltaCategoria -> verCategoria.bringIntoView()
            estado.faltaNecessidadeOuDesejo -> verNecessidade.bringIntoView()
            estado.faltaMudaSaldo(configuracao) -> verDia.bringIntoView()
        }
    }

    // O que aparece embaixo do dia não pode ficar escondido atrás do teclado.
    val diaAoAbrir = remember { estado.dia }
    LaunchedEffect(estado.dia) {
        if (estado.dia != diaAoAbrir) {
            withFrameNanos {}
            verDia.bringIntoView()
        }
    }

    val teclado = @Composable {
        Teclado(
            aoDigitar = { aoMudar(estado.digitar(it)) },
            aoApagar = { aoMudar(estado.apagarNumero()) },
            // A descrição recebe o foco e fecha este teclado (decisão 091).
            aoConfirmar = {
                if (!repetindo && estado.descricao.isBlank()) irParaDescricao.requestFocus() else tecladoAberto = false
            },
            aoFechar = { tecladoAberto = false }
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val tecladoFixo = cabeTecladoFixo()
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column {
                val titulo = when {
                    repetindo -> R.string.repetir_gasto
                    aoApagar != null -> R.string.editar_anotacao
                    else -> R.string.anotar
                }
                Cabecalho(titulo, aoSair, aoApagar)
                if (avisoNoAlto != null) {
                    Text(
                        text = avisoNoAlto,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        color = Cores.TextoSuave,
                        fontSize = 14.sp
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (aoCorrigir != null) {
                        OQueRepete(estado, categorias, aoCorrigir)
                    } else {
                        Bandeja {
                            Opcao(R.string.gasto, estado.tipo == Tipo.Gasto, Cores.Gastar) {
                                aoMudar(estado.trocarTipo(Tipo.Gasto))
                            }
                            Opcao(R.string.renda, estado.tipo == Tipo.Renda, Cores.Receber) {
                                aoMudar(estado.trocarTipo(Tipo.Renda))
                            }
                            OpcaoEmBreve(R.string.guardar, emBreve)
                        }
                    }
                    Valor(estado, Modifier.bringIntoViewRequester(verValor), abrirTeclado.takeUnless { mostrarTeclado })
                    if (!tecladoFixo && mostrarTeclado) teclado()
                    if (!repetindo) {
                        Descricao(estado.descricao, Modifier.focusRequester(irParaDescricao), aoEscrever) {
                            aoMudar(estado.copy(descricao = it))
                        }
                        ComErro(
                            erro = R.string.escolha_categoria.takeIf { estado.mostrarErros && estado.faltaCategoria },
                            modifier = Modifier.bringIntoViewRequester(verCategoria)
                        ) { falta ->
                            Categorias(estado, categorias, falta, aoMudar) { aoAbrir(Painel.Categorias) }
                        }
                    }
                    if (estado.tipo == Tipo.Gasto) {
                        ComErro(
                            erro = R.string.necessidade_ou_desejo
                                .takeIf { estado.mostrarErros && estado.faltaNecessidadeOuDesejo },
                            modifier = Modifier.bringIntoViewRequester(verNecessidade)
                        ) { falta ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Bandeja(Modifier.weight(1f), falta) {
                                    NecessidadeOuDesejo.entries.forEach { opcao ->
                                        Opcao(textoDe(opcao), estado.necessidadeOuDesejo == opcao, Cores.Texto) {
                                            aoMudar(estado.copy(necessidadeOuDesejo = opcao))
                                        }
                                    }
                                }
                                BotaoDeExplicacao(R.string.explicar_necessidade) { aoAbrir(Painel.ExplicaNecessidade) }
                            }
                        }
                        Bandeja {
                            Opcao(R.string.conta, marcada = true, Cores.Texto) {}
                            OpcaoEmBreve(R.string.cartao, emBreve)
                        }
                    }
                    val contaId = estado.contaEscolhida(configuracao)
                    LinhaComTrocar(
                        titulo = if (estado.tipo == Tipo.Gasto) R.string.sai_de else R.string.entra_em,
                        valor = contas.firstOrNull { it.id == contaId }?.nome.orEmpty(),
                        descricaoDoTrocar = R.string.trocar_conta,
                        aoTrocar = { aoAbrir(Painel.Contas) }.takeIf { contas.size > 1 }
                    )
                    Column(Modifier.bringIntoViewRequester(verDia), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        val dia = estado.dia ?: hoje
                        LinhaComTrocar(
                            titulo = R.string.dia,
                            valor = nomeDoDia(dia, hoje),
                            descricaoDoTrocar = R.string.trocar_dia,
                            aoTrocar = { aoAbrir(Painel.Dias) }
                        )
                        if (dia > hoje) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (dia == hoje.plusDays(1)) stringResource(R.string.so_muda_amanha)
                                    else stringResource(R.string.so_muda_em, diaPorExtenso(dia, hoje)),
                                    modifier = Modifier.weight(1f),
                                    color = Cores.TextoSuave,
                                    fontSize = 14.sp
                                )
                                BotaoDeExplicacao(R.string.explicar_agendada) { aoAbrir(Painel.ExplicaAgendada) }
                            }
                        }
                        if (estado.antesDoComeco(configuracao)) {
                            MudaOValor(estado, estado.mostrarErros && estado.faltaMudaSaldo(configuracao), aoMudar) {
                                aoAbrir(Painel.ExplicaAntes)
                            }
                        }
                    }
                    if (estado.tipo == Tipo.Gasto) {
                        Caixa(R.string.sempre_repetir, estado.sempreRepetir) { aoMudar(estado.copy(sempreRepetir = it)) }
                    }
                }
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (tecladoFixo && mostrarTeclado) teclado()
                    if (erro != null) TextoDeErro(stringResource(erro))
                    // Com um teclado aberto, sai da tela para não se confundir com o "OK" (decisão 090).
                    if (!mostrarTeclado && !tecladoDoCelular && !esperandoTeclado) {
                        Button(
                            onClick = aoSalvar,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                            shape = Canto
                        ) {
                            Text(stringResource(R.string.salvar), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            AvisoCurto(aviso, Modifier.align(Alignment.BottomCenter).padding(bottom = 68.dp))
        }
    }
}

@Composable
private fun Cabecalho(@StringRes titulo: Int, aoSair: () -> Unit, aoApagar: (() -> Unit)?) {
    Row(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(titulo),
            modifier = Modifier.weight(1f).semantics { heading() },
            // Diminui um pouco em celular estreito, para caber ao lado dos botões.
            autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 20.sp),
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        if (aoApagar != null) BotaoDoAlto(R.string.apagar, aoApagar)
        BotaoDoAlto(R.string.cancelar, aoSair)
    }
}

/** O nome e a categoria não mudam aqui (decisão 127). Tocar abre a última anotação do gasto, para corrigir (128). */
@Composable
private fun OQueRepete(estado: AnotacaoDigitada, categorias: List<Categoria>, aoCorrigir: () -> Unit) {
    val categoria = categorias.firstOrNull { it.id == estado.categoriaId }?.nome.orEmpty()
    val descricao = stringResource(R.string.corrigir_anotacao)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CantoDaBandeja)
            .background(Cores.Fundo)
            .border(1.dp, Cores.Borda, CantoDaBandeja)
            .clickable(onClickLabel = descricao, role = Role.Button, onClick = aoCorrigir)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(estado.descricao.ifBlank { categoria }, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold)
            if (estado.descricao.isNotBlank()) Text(categoria, color = Cores.TextoSuave, fontSize = 15.sp)
        }
        PalavraDaLinha(R.string.corrigir, Modifier.semantics { contentDescription = descricao })
    }
}

/** Um fundo suave destaca o botão sem competir com Salvar (decisão 085). */
@Composable
internal fun BotaoDoAlto(@StringRes texto: Int, aoTocar: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CantoDaBandeja)
            .background(Cores.FundoSuave)
            .border(1.dp, Cores.Borda, CantoDaBandeja)
            .clickable(role = Role.Button, onClick = aoTocar)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(stringResource(texto), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun Valor(estado: AnotacaoDigitada, modifier: Modifier, aoAbrirTeclado: (() -> Unit)?) {
    val abrir = stringResource(R.string.abrir_teclado)
    val erro = estado.erroNoValor.takeIf { estado.mostrarErros || it == ErroDeCampo.ValorGrande }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = formatarReais(estado.valor.toLongOrNull() ?: 0),
            modifier = Modifier
                .fillMaxWidth()
                .contorno(erro != null, Canto)
                // Com o teclado de números fechado, tocar no valor traz ele de volta (decisão 071).
                .then(
                    if (aoAbrirTeclado == null) Modifier
                    else Modifier.clip(Canto).clickable(onClickLabel = abrir, onClick = aoAbrirTeclado)
                )
                .semantics { liveRegion = LiveRegionMode.Polite },
            color = corDoTipo(estado.tipo),
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 46.sp),
            lineHeight = 51.sp,
            letterSpacing = (-1).sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            softWrap = false,
            maxLines = 1
        )
        when (erro) {
            null -> Unit
            ErroDeCampo.ValorGrande ->
                TextoDeErro(stringResource(R.string.valor_grande, formatarReais(MAIOR_VALOR_EM_CENTAVOS)))
            else -> TextoDeErro(stringResource(R.string.valor_vazio))
        }
    }
}

@Composable
private fun Descricao(
    texto: String,
    modifier: Modifier,
    aoFocar: (Boolean) -> Unit,
    aoDigitar: (String) -> Unit
) {
    val foco = LocalFocusManager.current
    val titulo = stringResource(R.string.o_que_foi)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, color = Cores.TextoSuave, fontSize = 14.sp)
        OutlinedTextField(
            value = texto,
            onValueChange = aoDigitar,
            modifier = modifier
                .fillMaxWidth()
                .onFocusChanged { aoFocar(it.isFocused) }
                // Só com o campo vazio: depois, o leitor de tela precisa falar o que foi digitado.
                .semantics { if (texto.isEmpty()) contentDescription = titulo },
            textStyle = LocalTextStyle.current.merge(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
            placeholder = { Text(stringResource(R.string.usa_a_categoria), color = Cores.TextoSuave) },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions { foco.clearFocus() },
            singleLine = true,
            shape = CantoDaBandeja
        )
    }
}

/** As duas primeiras e "Mais", que dá lugar à categoria escolhida na lista completa (decisão 033). */
@Composable
private fun Categorias(
    estado: AnotacaoDigitada,
    categorias: List<Categoria>,
    falta: Boolean,
    aoMudar: (AnotacaoDigitada) -> Unit,
    aoAbrirTodas: () -> Unit
) {
    val primeiras = categorias.take(2)
    val outra = categorias.drop(2).firstOrNull { it.id == estado.categoriaId }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        primeiras.forEach {
            Pilula(it.nome, estado.categoriaId == it.id, falta) { aoMudar(estado.copy(categoriaId = it.id)) }
        }
        Pilula(outra?.nome ?: stringResource(R.string.mais), outra != null, falta, aoAbrirTodas)
    }
}

@Composable
private fun RowScope.Pilula(texto: String, marcada: Boolean, falta: Boolean, aoTocar: () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .clip(CantoRedondo)
            .background(if (marcada) Cores.Texto else Cores.Fundo)
            .border(1.dp, if (falta) Cores.Gastar else Cores.Borda, CantoRedondo)
            .selectable(selected = marcada, role = Role.Button, onClick = aoTocar)
            .heightIn(min = 44.dp)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = texto,
            color = if (marcada) Cores.Fundo else Cores.Texto,
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 14.sp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
internal fun Bandeja(
    modifier: Modifier = Modifier,
    falta: Boolean = false,
    opcoes: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Cores.FundoSuave, CantoDaBandeja)
            .contorno(falta, CantoDaBandeja)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        content = opcoes
    )
}

@Composable
internal fun RowScope.Opcao(@StringRes texto: Int, marcada: Boolean, cor: Color, aoTocar: () -> Unit) {
    TextoDaOpcao(
        texto = texto,
        cor = if (marcada) Cores.Fundo else Cores.Texto,
        modifier = Modifier
            .background(if (marcada) cor else Color.Transparent)
            .selectable(selected = marcada, role = Role.RadioButton, onClick = aoTocar)
    )
}

@Composable
private fun RowScope.OpcaoEmBreve(@StringRes texto: Int, emBreve: () -> Unit) =
    TextoDaOpcao(texto, Cores.EmBreve, Modifier.emBreve(emBreve))

@Composable
private fun RowScope.TextoDaOpcao(@StringRes texto: Int, cor: Color, modifier: Modifier) {
    Box(
        modifier = Modifier
            .weight(1f)
            .clip(CantoDaOpcao)
            .then(modifier)
            .heightIn(min = 44.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(stringResource(texto), color = cor, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

/** Só para dias anteriores ao Primeiro uso, que podem já estar no valor inicial (decisões 073 e 074). */
@Composable
private fun MudaOValor(
    estado: AnotacaoDigitada,
    falta: Boolean,
    aoMudar: (AnotacaoDigitada) -> Unit,
    aoExplicar: () -> Unit
) {
    ComErro(R.string.escolha_sim_ou_nao.takeIf { falta }, Modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.muda_o_valor), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.antes_do_comeco), color = Cores.TextoSuave, fontSize = 14.sp)
            }
            BotaoDeExplicacao(R.string.explicar_antes, aoExplicar)
        }
        Bandeja(falta = falta) {
            Opcao(R.string.sim, estado.mudaSaldo == true, Cores.Texto) { aoMudar(estado.copy(mudaSaldo = true)) }
            Opcao(R.string.nao, estado.mudaSaldo == false, Cores.Texto) { aoMudar(estado.copy(mudaSaldo = false)) }
        }
    }
}

/**
 * Tocar em qualquer lugar da linha abre a escolha (decisão 112). "Trocar" lembra que dá para mudar o que já foi
 * [escolhido]. Sem [aoTrocar], não há o que escolher, e a linha só mostra o valor.
 */
@Composable
internal fun LinhaComTrocar(
    @StringRes titulo: Int,
    valor: String,
    @StringRes descricaoDoTrocar: Int,
    escolhido: Boolean = true,
    aoTrocar: (() -> Unit)?
) {
    val descricao = stringResource(descricaoDoTrocar)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CantoDaBandeja)
            .background(Cores.Fundo)
            .border(1.dp, Cores.Borda, CantoDaBandeja)
            .then(
                if (aoTrocar == null) Modifier
                else Modifier.clickable(onClickLabel = descricao, role = Role.Button, onClick = aoTrocar)
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(titulo), color = Cores.TextoSuave, fontSize = 15.sp)
        Text(
            text = valor,
            modifier = Modifier.weight(1f),
            color = if (escolhido) Cores.Texto else Cores.TextoSuave,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (aoTrocar != null && escolhido) {
            PalavraDaLinha(R.string.trocar, Modifier.semantics { contentDescription = descricao })
        }
    }
}

/** A palavra sublinhada no canto de uma linha. Ela só mostra o que o toque faz: quem responde é a linha inteira. */
@Composable
internal fun PalavraDaLinha(@StringRes texto: Int, modifier: Modifier = Modifier) = Text(
    text = stringResource(texto),
    modifier = modifier,
    fontSize = 16.sp,
    fontWeight = FontWeight.Bold,
    textDecoration = TextDecoration.Underline
)

@Composable
private fun ComErro(@StringRes erro: Int?, modifier: Modifier, conteudo: @Composable (falta: Boolean) -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        conteudo(erro != null)
        if (erro != null) TextoDeErro(stringResource(erro))
    }
}

@Composable
internal fun TextoDeErro(texto: String) {
    Text(
        text = texto,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = Cores.Gastar,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold
    )
}

private fun Modifier.contorno(falta: Boolean, forma: RoundedCornerShape) =
    if (falta) border(1.dp, Cores.Gastar, forma) else this

private fun textoDe(opcao: NecessidadeOuDesejo) = when (opcao) {
    NecessidadeOuDesejo.Necessidade -> R.string.necessidade
    NecessidadeOuDesejo.Desejo -> R.string.desejo
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PainelDeBaixo(
    @StringRes titulo: Int,
    aoFechar: () -> Unit,
    aviso: Aviso? = null,
    conteudo: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = aoFechar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        dragHandle = null
    ) {
        Box {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(titulo),
                        modifier = Modifier.weight(1f).semantics { heading() },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    BotaoDoAlto(R.string.fechar, aoFechar)
                }
                conteudo()
            }
            // O painel cobre a tela, então a mensagem precisa aparecer dentro dele.
            if (aviso != null) AvisoCurto(aviso, Modifier.align(Alignment.BottomCenter).padding(bottom = 68.dp))
        }
    }
}

@Composable
private fun ItemDoPainel(
    texto: String,
    marcado: Boolean,
    modifier: Modifier = Modifier,
    alinhamento: Alignment = Alignment.CenterStart,
    aoTocar: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(Canto)
            .background(if (marcado) Cores.Texto else Cores.Fundo)
            .border(1.dp, Cores.Borda, Canto)
            .selectable(selected = marcado, role = Role.RadioButton, onClick = aoTocar)
            .heightIn(min = 54.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = alinhamento
    ) {
        Text(texto, color = if (marcado) Cores.Fundo else Cores.Texto, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PainelDeCategorias(
    estado: AnotacaoDigitada,
    categorias: List<Categoria>,
    aoFechar: () -> Unit,
    aoEscolher: (Long) -> Unit
) {
    val titulo = if (estado.tipo == Tipo.Gasto) R.string.categorias_de_gasto else R.string.categorias_de_renda
    val aviso = rememberAviso()
    val emBreve = aviso.emBreve()
    PainelDeBaixo(titulo, aoFechar, aviso) {
        categorias.chunked(2).forEach { linha ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                linha.forEach {
                    ItemDoPainel(it.nome, it.id == estado.categoriaId, Modifier.weight(1f), Alignment.Center) {
                        aoEscolher(it.id)
                    }
                }
            }
        }
        // Criar categorias entra na 1C (decisão 070).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(Canto)
                .background(Cores.FundoSuave)
                .emBreve(emBreve)
                .heightIn(min = 54.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(stringResource(R.string.adicionar_categoria), color = Cores.EmBreve, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PainelDeContas(
    escolhida: Long,
    contas: List<ContaComSaldo>,
    aoFechar: () -> Unit,
    aoEscolher: (Long) -> Unit
) {
    PainelDeBaixo(R.string.qual_conta, aoFechar) {
        contas.forEach { ItemDoPainel(it.nome, it.id == escolhida) { aoEscolher(it.id) } }
    }
}

/** Atalhos para os dias mais comuns; o calendário aceita qualquer dia (decisões 046 e 073). */
@Composable
private fun PainelDeDias(
    dia: LocalDate,
    hoje: LocalDate,
    aoFechar: () -> Unit,
    aoEscolher: (LocalDate) -> Unit,
    aoAbrirCalendario: () -> Unit
) {
    val atalhos = listOf(hoje.minusDays(1), hoje, hoje.plusDays(1))
    PainelDeBaixo(R.string.que_dia, aoFechar) {
        atalhos.forEach {
            ItemDoPainel(nomeDoDia(it, hoje), it == dia) { aoEscolher(it) }
        }
        ItemDoPainel(stringResource(R.string.outro_dia), dia !in atalhos, aoTocar = aoAbrirCalendario)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Calendario(dia: LocalDate, aoFechar: () -> Unit, aoEscolher: (LocalDate) -> Unit) {
    // Guarda o dia tocado, para ele continuar marcado se o celular girar antes de "Escolher".
    var tocado by rememberSaveable { mutableStateOf(dia) }
    val estado = remember {
        DatePickerState(locale = Portugues, initialSelectedDateMillis = paraMilissegundos(tocado))
    }
    LaunchedEffect(estado.selectedDateMillis) { estado.selectedDateMillis?.let { tocado = paraDia(it) } }
    DatePickerDialog(
        onDismissRequest = aoFechar,
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BotaoClaro(R.string.cancelar, Modifier.weight(1f), aoFechar)
                BotaoEscuro(R.string.escolher, Modifier.weight(1f)) {
                    estado.selectedDateMillis?.let { aoEscolher(paraDia(it)) } ?: aoFechar()
                }
            }
        }
    ) {
        DatePicker(
            state = estado,
            modifier = Modifier.verticalScroll(rememberScrollState()),
            title = null,
            headline = null,
            showModeToggle = false
        )
    }
}

// O calendário do Material trabalha com a meia-noite em UTC, qualquer que seja o fuso do celular.
private fun paraMilissegundos(dia: LocalDate) = dia.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun paraDia(milissegundos: Long): LocalDate =
    Instant.ofEpochMilli(milissegundos).atZone(ZoneOffset.UTC).toLocalDate()

@Composable
internal fun BotaoEscuro(@StringRes texto: Int, modifier: Modifier, aoTocar: () -> Unit) {
    Button(onClick = aoTocar, modifier = modifier.heightIn(min = 52.dp), shape = Canto) {
        Text(stringResource(texto), fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BotaoClaro(@StringRes texto: Int, modifier: Modifier, aoTocar: () -> Unit) {
    OutlinedButton(onClick = aoTocar, modifier = modifier.heightIn(min = 52.dp), shape = Canto) {
        Text(stringResource(texto), color = Cores.Texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

/** Um botão embaixo do outro e do mesmo tamanho: lado a lado, os textos não cabem. O escuro é sempre o que não perde nada. */
@Composable
internal fun Pergunta(
    @StringRes titulo: Int,
    @StringRes continuar: Int,
    @StringRes confirmar: Int,
    aoContinuar: () -> Unit,
    aoConfirmar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = aoContinuar,
        title = { Text(stringResource(titulo), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold) },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BotaoEscuro(continuar, Modifier.fillMaxWidth(), aoContinuar)
                BotaoClaro(confirmar, Modifier.fillMaxWidth(), aoConfirmar)
            }
        }
    )
}

@Preview(showBackground = true, heightDp = 844, widthDp = 390)
@Composable
private fun TelaAnotarPreview() {
    val hoje = LocalDate.of(2027, 1, 16)
    AnotoTheme {
        TelaAnotar(
            tipoInicial = Tipo.Gasto,
            contas = listOf(ContaComSaldo(1, "Banco A", SaldoDaConta(15_000))),
            categorias = listOf("Alimentação", "Transporte", "Casa")
                .mapIndexed { i, nome -> Categoria(i + 1L, nome, Tipo.Gasto, i) },
            configuracao = Configuracao(contaDeGastosId = 1, contaDeRendasId = 1, comecouEm = hoje.minusDays(9)),
            hoje = hoje,
            salvamento = remember { Salvamento() },
            gravar = { _, _ -> },
            aoSair = {},
            aoSalvar = {}
        )
    }
}

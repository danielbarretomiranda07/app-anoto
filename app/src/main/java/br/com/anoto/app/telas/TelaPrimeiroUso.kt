package br.com.anoto.app.telas

import android.database.SQLException
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.anoto.app.R
import br.com.anoto.app.dados.Conta
import br.com.anoto.app.dinheiro.MAIOR_VALOR_EM_CENTAVOS
import br.com.anoto.app.dinheiro.formatarReais
import br.com.anoto.app.dinheiro.soDigitos
import br.com.anoto.app.ui.theme.AnotoTheme
import br.com.anoto.app.ui.theme.Cores
import kotlinx.coroutines.launch

internal val Canto = RoundedCornerShape(14.dp)
private val CantoDoBloco = RoundedCornerShape(18.dp)

/** O campo de dinheiro que está com o teclado de números aberto. */
private enum class CampoDeDinheiro { Valor, Guardado }

private fun ContaDigitada.mostra(campo: CampoDeDinheiro) = when (campo) {
    CampoDeDinheiro.Valor -> !soGuardado
    CampoDeDinheiro.Guardado -> pedeGuardado
}

/** O próximo campo de dinheiro ainda vazio, para o "OK" levar a pessoa até ele (decisão 091). */
private fun ContaDigitada.proximoVazio(depoisDe: CampoDeDinheiro?) = CampoDeDinheiro.entries.firstOrNull {
    val vazio = if (it == CampoDeDinheiro.Valor) valor.isEmpty() else guardado.isEmpty()
    (depoisDe == null || it > depoisDe) && mostra(it) && vazio
}

private fun ContaDigitada.mudar(campo: CampoDeDinheiro, mudanca: (String) -> String) = when (campo) {
    CampoDeDinheiro.Valor -> copy(valor = mudanca(valor))
    CampoDeDinheiro.Guardado -> copy(guardado = mudanca(guardado))
}

/** Pergunta quanto a pessoa tem hoje, para começar (decisões 040, 041, 043, 054 a 059, 083 e 091). */
@Composable
fun TelaPrimeiroUso(salvar: suspend (List<Conta>) -> Unit) {
    val escopo = rememberCoroutineScope()
    var estado by rememberSaveable { mutableStateOf(PrimeiroUso()) }
    var salvando by remember { mutableStateOf(false) }
    var naoSalvou by remember { mutableStateOf(false) }
    ConteudoPrimeiroUso(
        estado = estado,
        naoSalvou = naoSalvou,
        aoMudar = { estado = it; naoSalvou = false },
        aoComecar = {
            // Depois de salvar, continua travado: a tela some, e um segundo toque não repete as contas.
            if (!salvando) {
                salvando = true
                naoSalvou = false
                escopo.launch {
                    try {
                        salvar(estado.contas.map { it.paraConta() })
                    } catch (_: SQLException) {
                        naoSalvou = true
                        salvando = false
                    }
                }
            }
        }
    )
}

@Composable
fun ConteudoPrimeiroUso(
    estado: PrimeiroUso,
    naoSalvou: Boolean,
    aoMudar: (PrimeiroUso) -> Unit,
    aoComecar: () -> Unit
) {
    val foco = LocalFocusManager.current
    var campo by rememberSaveable { mutableStateOf<CampoDeDinheiro?>(null) }

    fun mudar(novo: PrimeiroUso) {
        // O teclado não pode ficar aberto para um campo que saiu da tela.
        val mesmaConta = novo.aberta == estado.aberta && novo.contas.size == estado.contas.size
        if (!mesmaConta || campo?.let { novo.contas[novo.aberta].mostra(it) } == false) campo = null
        aoMudar(novo)
    }

    BackHandler(enabled = campo != null) { campo = null }

    val teclado = @Composable {
        fun digitar(mudanca: (String) -> String) {
            campo?.let { mudar(estado.mudar(estado.contas[estado.aberta].mudar(it, mudanca))) }
        }
        Teclado(
            aoDigitar = { tecla -> digitar { soDigitos(it + tecla) } },
            aoApagar = { digitar { it.dropLast(1) } },
            aoConfirmar = { campo = estado.contas[estado.aberta].proximoVazio(depoisDe = campo) },
            aoFechar = { campo = null }
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val tecladoFixo = cabeTecladoFixo()
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Marca()
                    Text(
                        text = stringResource(R.string.comeco_titulo),
                        modifier = Modifier.semantics { heading() },
                        fontSize = 32.sp,
                        lineHeight = 37.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(text = stringResource(R.string.comeco_explicacao), fontSize = 17.sp)
                    estado.contas.forEachIndexed { indice, conta ->
                        key(indice) {
                            if (indice == estado.aberta) {
                                CamposDaConta(
                                    estado = estado,
                                    conta = conta,
                                    aoMudar = ::mudar,
                                    campoAberto = campo,
                                    aoAbrirCampo = {
                                        foco.clearFocus()
                                        campo = it
                                    },
                                    aoEscrever = { campo = null },
                                    aoConfirmarNome = {
                                        foco.clearFocus()
                                        campo = conta.proximoVazio(depoisDe = null)
                                    },
                                    teclado = teclado.takeUnless { tecladoFixo }
                                )
                            } else {
                                ResumoDaConta(conta, estado.completa(indice), principal = indice == 0) {
                                    mudar(estado.abrir(indice))
                                }
                            }
                        }
                    }
                    BotaoAdicionar { mudar(estado.adicionar()) }
                }
                // Com o teclado aberto, "Começar" sai para sobrar espaço para os campos (decisão 083).
                if (campo != null) {
                    if (tecladoFixo) Box(Modifier.padding(horizontal = 24.dp, vertical = 10.dp)) { teclado() }
                } else {
                    if (naoSalvou) {
                        Text(
                            text = stringResource(R.string.nao_salvou),
                            modifier = Modifier
                                .padding(start = 24.dp, end = 24.dp, top = 12.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                            color = Cores.Gastar,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        onClick = { if (estado.pronto) aoComecar() else aoMudar(estado.mostrarOQueFalta()) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                            .heightIn(min = 56.dp),
                        shape = Canto
                    ) {
                        Text(text = stringResource(R.string.comecar), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun Marca() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painter = painterResource(R.drawable.logo), contentDescription = null)
        Text(text = stringResource(R.string.app_name), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CamposDaConta(
    estado: PrimeiroUso,
    conta: ContaDigitada,
    aoMudar: (PrimeiroUso) -> Unit,
    campoAberto: CampoDeDinheiro?,
    aoAbrirCampo: (CampoDeDinheiro) -> Unit,
    aoEscrever: () -> Unit,
    aoConfirmarNome: () -> Unit,
    /** Só em telas baixas: aparece logo abaixo do campo e rola junto. */
    teclado: (@Composable () -> Unit)?
) {
    val primeira = estado.aberta == 0
    val focoNome = remember { FocusRequester() }
    val verValor = remember { BringIntoViewRequester() }
    val verGuardado = remember { BringIntoViewRequester() }
    fun mudar(nova: ContaDigitada) = aoMudar(estado.mudar(nova))
    // O valor máximo avisa já ao digitar; o resto só depois de tentar continuar (decisão 060).
    fun visivel(erro: ErroDeCampo?) = erro.takeIf { estado.mostrarErros || it == ErroDeCampo.ValorGrande }

    val erroNoNome = estado.erroNoNome(estado.aberta)

    // Leva a pessoa até o primeiro campo que falta ou, em uma conta nova, até o nome.
    // Só uma vez em cada tentativa: girar o celular refaz a tela e não pode trocar de campo.
    var tentativaVista by rememberSaveable { mutableIntStateOf(-1) }
    LaunchedEffect(estado.tentativas) {
        if (tentativaVista == estado.tentativas) return@LaunchedEffect
        tentativaVista = estado.tentativas
        if (!estado.mostrarErros) {
            if (!primeira && conta.nome.isEmpty()) focoNome.requestFocus()
        } else when {
            erroNoNome != null -> focoNome.requestFocus()
            conta.erroNoValor != null -> verValor.bringIntoView()
            conta.erroNoGuardado != null -> verGuardado.bringIntoView()
        }
    }

    // O teclado diminui a tela: o campo que está sendo preenchido precisa continuar à vista.
    // Confere de novo quando o teclado do celular termina de fechar, porque a tela muda de tamanho.
    val tecladoDoCelular = WindowInsets.isImeVisible
    LaunchedEffect(campoAberto, tecladoDoCelular) {
        if (campoAberto != null) {
            withFrameNanos {}
            (if (campoAberto == CampoDeDinheiro.Valor) verValor else verGuardado).bringIntoView()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Cores.FundoSuave, CantoDoBloco)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(if (primeira) R.string.conta_principal else R.string.titulo_outra_conta),
                modifier = Modifier.weight(1f).semantics { heading() },
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
            if (!primeira) {
                val descricao = stringResource(R.string.tirar_conta)
                Link(R.string.tirar, Modifier.semantics { contentDescription = descricao }) {
                    aoMudar(estado.tirarAberta())
                }
            }
        }
        CampoDeNome(
            pergunta = if (primeira) R.string.conta_mais_usada else R.string.outra_conta,
            texto = conta.nome,
            aoDigitar = { mudar(conta.copy(nome = it)) },
            aoFocar = aoEscrever,
            aoConfirmar = aoConfirmarNome,
            temProximo = conta.proximoVazio(depoisDe = null) != null,
            foco = focoNome,
            erro = visivel(erroNoNome)
        )
        if (!primeira) {
            Caixa(R.string.so_guardado, conta.soGuardado) { mudar(conta.copy(soGuardado = it)) }
        }
        if (!conta.soGuardado) {
            val comeca = conta.paraGastar?.takeIf { it < 0 }
            CampoDeValor(
                titulo = stringResource(
                    when {
                        conta.devendo -> R.string.quanto_deve
                        conta.tambemGuardado -> R.string.quanto_para_gastar
                        else -> R.string.quanto_tem
                    }
                ),
                texto = conta.valor,
                aberto = campoAberto == CampoDeDinheiro.Valor,
                aoAbrir = { aoAbrirCampo(CampoDeDinheiro.Valor) },
                teclado = teclado,
                modifier = Modifier.bringIntoViewRequester(verValor),
                erro = visivel(conta.erroNoValor),
                nota = comeca?.let { stringResource(R.string.comeca_com, formatarReais(it)) }
            )
            Caixa(R.string.estou_devendo, conta.devendo) { mudar(conta.copy(devendo = it)) }
        }
        if (conta.pedeGuardado) {
            CampoDeValor(
                titulo = stringResource(R.string.quanto_guardado),
                texto = conta.guardado,
                aberto = campoAberto == CampoDeDinheiro.Guardado,
                aoAbrir = { aoAbrirCampo(CampoDeDinheiro.Guardado) },
                teclado = teclado,
                modifier = Modifier.bringIntoViewRequester(verGuardado),
                erro = visivel(conta.erroNoGuardado)
            )
        }
        if (!conta.soGuardado) {
            Link(if (conta.tambemGuardado) R.string.nao_tenho_guardado else R.string.tenho_guardado) {
                mudar(conta.copy(tambemGuardado = !conta.tambemGuardado))
            }
        }
    }
}

/** O bloco inteiro abre a conta para alterar (decisão 113). */
@Composable
private fun ResumoDaConta(conta: ContaDigitada, completa: Boolean, principal: Boolean, aoAlterar: () -> Unit) {
    val nome = conta.nome.trim().ifEmpty { stringResource(R.string.conta_sem_nome) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CantoDoBloco)
            .background(Cores.FundoSuave)
            .clickable(role = Role.Button, onClick = aoAlterar)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(nome, Modifier.weight(1f, fill = false), fontWeight = FontWeight.Bold)
                if (principal) {
                    Text(
                        text = stringResource(R.string.principal),
                        modifier = Modifier
                            .background(Cores.Texto, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp),
                        color = Cores.Fundo,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (completa) {
                conta.paraGastar?.let {
                    Text(stringResource(R.string.para_gastar_valor, formatarReais(it)), color = Cores.TextoSuave)
                }
                conta.valorGuardado?.let {
                    Text(stringResource(R.string.guardado_valor, formatarReais(it)), color = Cores.TextoSuave)
                }
            } else {
                Text(stringResource(R.string.falta_preencher), color = Cores.Gastar)
            }
        }
        val descricao = stringResource(R.string.alterar_conta, nome)
        PalavraDaLinha(R.string.alterar, Modifier.padding(start = 8.dp).semantics { contentDescription = descricao })
    }
}

@Composable
internal fun textoDoErro(erro: ErroDeCampo) = when (erro) {
    ErroDeCampo.NomeVazio -> stringResource(R.string.digite_nome)
    ErroDeCampo.NomeRepetido -> stringResource(R.string.nome_repetido)
    ErroDeCampo.ValorGrande -> stringResource(R.string.valor_grande, formatarReais(MAIOR_VALOR_EM_CENTAVOS))
    ErroDeCampo.ValorVazio -> stringResource(R.string.digite_valor)
}

/** Usa o teclado do celular. Confirmar leva ao próximo valor vazio ou, se não houver, só fecha (decisão 091). */
@Composable
private fun CampoDeNome(
    @StringRes pergunta: Int,
    texto: String,
    aoDigitar: (String) -> Unit,
    aoFocar: () -> Unit,
    aoConfirmar: () -> Unit,
    temProximo: Boolean,
    foco: FocusRequester,
    erro: ErroDeCampo?
) {
    val titulo = stringResource(pergunta)
    var nome by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(texto)) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = titulo, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = if (nome.text == texto) nome else TextFieldValue(texto, TextRange(texto.length)),
            onValueChange = {
                nome = it
                if (it.text != texto) aoDigitar(it.text)
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(foco)
                .onFocusChanged { if (it.isFocused) aoFocar() }
                // Só com o campo vazio: depois, o leitor de tela precisa falar o que foi digitado.
                .semantics { if (texto.isEmpty()) contentDescription = titulo },
            // A altura da linha acompanha a letra; se for menor, o cursor fica fora do lugar.
            textStyle = LocalTextStyle.current.merge(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
            supportingText = erro?.let { { Text(textoDoErro(it), fontSize = 14.sp) } },
            isError = erro != null,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = if (temProximo) ImeAction.Next else ImeAction.Done
            ),
            keyboardActions = KeyboardActions { aoConfirmar() },
            singleLine = true,
            shape = Canto,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Cores.Fundo,
                focusedContainerColor = Cores.Fundo,
                errorContainerColor = Cores.Fundo
            )
        )
    }
}

/** Tocar abre o teclado de números do app (decisão 083). [texto] tem só dígitos, em centavos. */
@Composable
internal fun CampoDeValor(
    titulo: String,
    texto: String,
    aberto: Boolean,
    aoAbrir: () -> Unit,
    teclado: (@Composable () -> Unit)?,
    modifier: Modifier,
    erro: ErroDeCampo?,
    nota: String? = null
) {
    val valor = formatarReais(texto.toLongOrNull() ?: 0)
    val vazio = stringResource(R.string.campo_vazio)
    val aviso = erro?.let { textoDoErro(it) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = titulo, fontWeight = FontWeight.SemiBold)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(Canto)
                .background(Cores.Fundo)
                .border(
                    width = if (aberto) 2.dp else 1.dp,
                    color = if (erro != null) Cores.Gastar else if (aberto) Cores.Texto else Cores.BordaCampo,
                    shape = Canto
                )
                .clickable(
                    onClickLabel = stringResource(R.string.abrir_teclado),
                    role = Role.Button,
                    onClick = aoAbrir
                )
                .heightIn(min = 74.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .semantics {
                    contentDescription = titulo
                    stateDescription = if (texto.isEmpty()) vazio else valor
                    liveRegion = LiveRegionMode.Polite
                    if (aviso != null) error(aviso)
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = valor,
                color = if (texto.isEmpty()) Cores.EmBreve else Cores.Texto,
                // Diminui se for preciso, para um valor grande nunca aparecer cortado.
                autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 30.sp),
                fontWeight = FontWeight.ExtraBold,
                softWrap = false,
                maxLines = 1
            )
        }
        (aviso ?: nota)?.let {
            Text(
                text = it,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .semantics { if (aviso != null) liveRegion = LiveRegionMode.Polite },
                color = if (aviso != null) Cores.Gastar else Cores.TextoSuave,
                fontSize = 14.sp
            )
        }
        if (aberto && teclado != null) teclado()
    }
}

@Composable
internal fun Caixa(@StringRes texto: Int, marcada: Boolean, aoMarcar: (Boolean) -> Unit) =
    Caixa(stringResource(texto), marcada, aoMarcar)

@Composable
internal fun Caixa(texto: String, marcada: Boolean, aoMarcar: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = marcada, role = Role.Checkbox, onValueChange = aoMarcar)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = marcada, onCheckedChange = null)
        Text(text = texto, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun Link(@StringRes texto: Int, modifier: Modifier = Modifier, aoTocar: () -> Unit) {
    TextButton(
        onClick = aoTocar,
        modifier = modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) {
        Text(
            text = stringResource(texto),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textDecoration = TextDecoration.Underline
        )
    }
}

/** Tracejado, para não se confundir com os blocos das contas. */
@Composable
private fun BotaoAdicionar(aoTocar: () -> Unit) {
    TextButton(
        onClick = aoTocar,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .drawBehind {
                val traco = 2.dp.toPx()
                drawRoundRect(
                    color = Cores.BordaCampo,
                    topLeft = Offset(traco / 2, traco / 2),
                    size = Size(size.width - traco, size.height - traco),
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(traco, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))
                )
            },
        shape = Canto
    ) {
        Text(text = stringResource(R.string.adicionar_conta), fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Preview(showBackground = true, heightDp = 844, widthDp = 390)
@Composable
private fun TelaPrimeiroUsoPreview() {
    AnotoTheme {
        ConteudoPrimeiroUso(PrimeiroUso(), naoSalvou = false, aoMudar = {}, aoComecar = {})
    }
}

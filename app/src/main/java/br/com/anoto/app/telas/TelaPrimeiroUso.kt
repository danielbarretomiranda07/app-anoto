package br.com.anoto.app.telas

import android.database.SQLException
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.anoto.app.R
import br.com.anoto.app.dados.Conta
import br.com.anoto.app.dinheiro.MAIOR_VALOR_EM_CENTAVOS
import br.com.anoto.app.dinheiro.formatarReais
import br.com.anoto.app.dinheiro.formatarSemSinal
import br.com.anoto.app.dinheiro.soDigitos
import br.com.anoto.app.ui.theme.AnotoTheme
import br.com.anoto.app.ui.theme.Cores
import kotlinx.coroutines.launch

internal val Canto = RoundedCornerShape(14.dp)
private val CantoDoBloco = RoundedCornerShape(18.dp)

/** Mostra os dígitos como dinheiro: "1200" aparece como "12,00". */
private val ValorEmReais = VisualTransformation { digitos ->
    val valor = digitos.text.toLongOrNull()?.let(::formatarSemSinal).orEmpty()
    TransformedText(AnnotatedString(valor), object : OffsetMapping {
        override fun originalToTransformed(offset: Int) = valor.length
        override fun transformedToOriginal(offset: Int) = digitos.length
    })
}

/** Pergunta quanto a pessoa tem hoje, para começar (decisões 040, 041, 043 e 054 a 059). */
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
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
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
                        CamposDaConta(estado, conta, aoMudar)
                    } else {
                        ResumoDaConta(conta, estado.completa(indice), principal = indice == 0) {
                            aoMudar(estado.abrir(indice))
                        }
                    }
                }
            }
            BotaoAdicionar { aoMudar(estado.adicionar()) }
        }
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

@Composable
fun Marca() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painter = painterResource(R.drawable.logo), contentDescription = null)
        Text(text = stringResource(R.string.app_name), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun CamposDaConta(estado: PrimeiroUso, conta: ContaDigitada, aoMudar: (PrimeiroUso) -> Unit) {
    val primeira = estado.aberta == 0
    val focoNome = remember { FocusRequester() }
    val focoValor = remember { FocusRequester() }
    val focoGuardado = remember { FocusRequester() }
    fun mudar(nova: ContaDigitada) = aoMudar(estado.mudar(nova))
    // O valor máximo avisa já ao digitar; o resto só depois de tentar continuar (decisão 060).
    fun visivel(erro: ErroDeCampo?) = erro.takeIf { estado.mostrarErros || it == ErroDeCampo.ValorGrande }

    val erroNoNome = estado.erroNoNome(estado.aberta)

    // Leva a pessoa até o primeiro campo que falta ou, em uma conta nova, até o nome.
    LaunchedEffect(estado.tentativas) {
        if (!estado.mostrarErros) {
            if (!primeira && conta.nome.isEmpty()) focoNome.requestFocus()
        } else when {
            erroNoNome != null -> focoNome.requestFocus()
            conta.erroNoValor != null -> focoValor.requestFocus()
            conta.erroNoGuardado != null -> focoGuardado.requestFocus()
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
        Campo(
            pergunta = if (primeira) R.string.conta_mais_usada else R.string.outra_conta,
            texto = conta.nome,
            aoDigitar = { mudar(conta.copy(nome = it)) },
            foco = focoNome,
            erro = visivel(erroNoNome)
        )
        if (!primeira) {
            Caixa(R.string.so_guardado, conta.soGuardado) { mudar(conta.copy(soGuardado = it)) }
        }
        if (!conta.soGuardado) {
            val comeca = conta.paraGastar?.takeIf { it < 0 }
            Campo(
                pergunta = when {
                    conta.devendo -> R.string.quanto_deve
                    conta.tambemGuardado -> R.string.quanto_para_gastar
                    else -> R.string.quanto_tem
                },
                texto = conta.valor,
                aoDigitar = { mudar(conta.copy(valor = it)) },
                foco = focoValor,
                erro = visivel(conta.erroNoValor),
                nota = comeca?.let { stringResource(R.string.comeca_com, formatarReais(it)) },
                dinheiro = true
            )
            Caixa(R.string.estou_devendo, conta.devendo) { mudar(conta.copy(devendo = it)) }
        }
        if (conta.pedeGuardado) {
            Campo(
                pergunta = R.string.quanto_guardado,
                texto = conta.guardado,
                aoDigitar = { mudar(conta.copy(guardado = it)) },
                foco = focoGuardado,
                erro = visivel(conta.erroNoGuardado),
                dinheiro = true
            )
        }
        if (!conta.soGuardado) {
            Link(if (conta.tambemGuardado) R.string.nao_tenho_guardado else R.string.tenho_guardado) {
                mudar(conta.copy(tambemGuardado = !conta.tambemGuardado))
            }
        }
    }
}

@Composable
private fun ResumoDaConta(conta: ContaDigitada, completa: Boolean, principal: Boolean, aoAlterar: () -> Unit) {
    val nome = conta.nome.trim().ifEmpty { stringResource(R.string.conta_sem_nome) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Cores.FundoSuave, CantoDoBloco)
            .padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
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
        Link(R.string.alterar, Modifier.semantics { contentDescription = descricao }, aoAlterar)
    }
}

@Composable
private fun Campo(
    @StringRes pergunta: Int,
    texto: String,
    aoDigitar: (String) -> Unit,
    foco: FocusRequester,
    erro: ErroDeCampo?,
    nota: String? = null,
    dinheiro: Boolean = false
) {
    val titulo = stringResource(pergunta)
    var nome by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(texto)) }
    val nomeDigitado = if (nome.text == texto) nome else TextFieldValue(texto, TextRange(texto.length))
    // A altura da linha acompanha a letra; se for menor, o cursor fica fora do lugar.
    val estilo = if (dinheiro) {
        TextStyle(fontSize = 30.sp, lineHeight = 42.sp, fontWeight = FontWeight.ExtraBold)
    } else {
        TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
    }
    val fonte = LocalTextStyle.current.merge(estilo)
    val aviso = when (erro) {
        ErroDeCampo.NomeVazio -> stringResource(R.string.digite_nome)
        ErroDeCampo.NomeRepetido -> stringResource(R.string.nome_repetido)
        ErroDeCampo.ValorGrande -> stringResource(R.string.valor_grande, formatarReais(MAIOR_VALOR_EM_CENTAVOS))
        ErroDeCampo.ValorVazio -> stringResource(R.string.digite_valor)
        null -> nota
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = titulo, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            // No dinheiro, o cursor fica sempre no fim: os números entram pela direita.
            value = if (dinheiro) TextFieldValue(texto, TextRange(texto.length)) else nomeDigitado,
            onValueChange = {
                if (dinheiro) {
                    aoDigitar(soDigitos(it.text))
                } else {
                    nome = it
                    if (it.text != texto) aoDigitar(it.text)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(foco)
                // Só com o campo vazio: depois, o leitor de tela precisa falar o que foi digitado.
                .semantics { if (texto.isEmpty()) contentDescription = titulo },
            textStyle = fonte,
            prefix = if (dinheiro) ({ Text("R$ ", style = fonte) }) else null,
            placeholder = if (dinheiro) ({ Text("0,00", style = fonte) }) else null,
            supportingText = aviso?.let { { Text(it, fontSize = 14.sp) } },
            isError = erro != null,
            keyboardOptions = KeyboardOptions(
                capitalization = if (dinheiro) KeyboardCapitalization.None else KeyboardCapitalization.Words,
                keyboardType = if (dinheiro) KeyboardType.Number else KeyboardType.Text,
                imeAction = ImeAction.Next
            ),
            visualTransformation = if (dinheiro) ValorEmReais else VisualTransformation.None,
            singleLine = true,
            shape = Canto,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Cores.Fundo,
                focusedContainerColor = Cores.Fundo,
                errorContainerColor = Cores.Fundo,
                unfocusedPlaceholderColor = Cores.EmBreve,
                focusedPlaceholderColor = Cores.EmBreve,
                errorPlaceholderColor = Cores.EmBreve
            )
        )
    }
}

@Composable
private fun Caixa(@StringRes texto: Int, marcada: Boolean, aoMarcar: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = marcada, role = Role.Checkbox, onValueChange = aoMarcar)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = marcada, onCheckedChange = null)
        Text(text = stringResource(texto), fontWeight = FontWeight.SemiBold)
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

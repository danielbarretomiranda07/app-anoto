package br.com.anoto.app.telas

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.anoto.app.R
import br.com.anoto.app.dados.Comeco
import br.com.anoto.app.dados.Parte
import br.com.anoto.app.dinheiro.soDigitos
import br.com.anoto.app.ui.theme.Cores
import java.time.LocalDate

/** Corrige o valor informado no Primeiro uso (decisões 034, 076, 083, 090, 093, 096 e 097). */
@Composable
fun TelaComecouCom(
    comeco: Comeco,
    nomeDaConta: String,
    comecouEm: LocalDate,
    hoje: LocalDate,
    salvamento: Salvamento,
    gravar: suspend (Comeco) -> Unit,
    aoSair: () -> Unit,
    aoSalvar: () -> Unit
) {
    var estado by rememberSaveable { mutableStateOf(ComecoDigitado(comeco)) }
    var tecladoAberto by rememberSaveable { mutableStateOf(false) }
    var perguntando by rememberSaveable { mutableStateOf(false) }
    val situacao = salvamento.situacao

    LaunchedEffect(situacao) {
        if (situacao is Situacao.Salvou) {
            salvamento.limpar()
            aoSalvar()
        }
    }

    fun mudar(novo: ComecoDigitado) {
        if (!salvamento.ocupado) {
            estado = novo
            salvamento.limpar()
        }
    }
    fun sairSemPerguntar() {
        salvamento.limpar()
        aoSair()
    }
    fun sair() {
        when {
            salvamento.ocupado -> Unit
            estado.mudou(comeco) -> perguntando = true
            else -> sairSemPerguntar()
        }
    }
    fun tentarSalvar() {
        val corrigido = estado.corrigido(comeco)
        when (corrigido) {
            null -> mudar(estado.copy(mostrarErros = true))
            // Nada mudou: não há o que salvar nem desfazer.
            comeco -> if (!salvamento.ocupado) sairSemPerguntar()
            else -> salvamento.salvar(corrigido, gravar)
        }
    }

    BackHandler { if (tecladoAberto) tecladoAberto = false else sair() }

    val teclado = @Composable {
        Teclado(
            aoDigitar = { mudar(estado.copy(valor = soDigitos(estado.valor + it))) },
            aoApagar = { mudar(estado.copy(valor = estado.valor.dropLast(1))) },
            aoConfirmar = { tecladoAberto = false },
            aoFechar = { tecladoAberto = false }
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val tecladoFixo = cabeTecladoFixo()
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TituloComBotao(R.string.comecou_com, R.string.cancelar, ::sair)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val paraGastar = comeco.parte == Parte.ParaGastar
                Text(nomeDaParte(nomeDaConta, comeco.parte), fontSize = 17.sp)
                CampoDeValor(
                    titulo = stringResource(
                        when {
                            !paraGastar -> R.string.quanto_guardado_em
                            estado.devendo -> R.string.quanto_devia_em
                            else -> R.string.quanto_tinha_em
                        },
                        diaPorExtenso(comecouEm, hoje)
                    ),
                    texto = estado.valor,
                    aberto = tecladoAberto,
                    aoAbrir = { tecladoAberto = true },
                    teclado = teclado.takeUnless { tecladoFixo },
                    modifier = Modifier,
                    erro = estado.erro.takeIf { estado.mostrarErros || it == ErroDeCampo.ValorGrande }
                )
                if (paraGastar) Caixa(R.string.estou_devendo, estado.devendo) { mudar(estado.copy(devendo = it)) }
                Text(
                    text = stringResource(R.string.refaz_o_saldo),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Cores.FundoSuave, Canto)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    fontSize = 15.sp
                )
            }
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (situacao == Situacao.Falhou) {
                    Text(
                        text = stringResource(R.string.nao_salvou),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = Cores.Gastar,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                // Com o teclado aberto, "Salvar" sai para não se confundir com o "OK" (decisão 090).
                if (!tecladoAberto) {
                    Button(
                        onClick = ::tentarSalvar,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        shape = Canto
                    ) {
                        Text(stringResource(R.string.salvar), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                } else if (tecladoFixo) Box { teclado() }
            }
        }
    }

    if (perguntando) {
        Pergunta(
            R.string.sair_sem_salvar_pergunta, R.string.continuar_editando, R.string.sair_sem_salvar,
            aoContinuar = { perguntando = false },
            aoConfirmar = ::sairSemPerguntar
        )
    }
}

/** "Banco A, para gastar" */
@Composable
internal fun nomeDaParte(conta: String, parte: Parte) =
    stringResource(if (parte == Parte.ParaGastar) R.string.parte_para_gastar else R.string.parte_guardado, conta)

@Composable
internal fun TituloComBotao(
    @StringRes titulo: Int,
    @StringRes botao: Int,
    aoTocar: () -> Unit,
    antesDoBotao: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(titulo),
            modifier = Modifier.weight(1f).semantics { heading() },
            // Diminui um pouco em celular estreito, para caber ao lado dos botões.
            autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 22.sp),
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        antesDoBotao()
        BotaoDoAlto(botao, aoTocar)
    }
}

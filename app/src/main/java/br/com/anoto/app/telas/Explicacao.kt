package br.com.anoto.app.telas

import androidx.annotation.StringRes
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.anoto.app.R
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.ui.theme.Cores

/** O "i" ao lado do que pode gerar dúvida (decisão 088). O círculo é pequeno, mas a área de toque não. */
@Composable
internal fun BotaoDeExplicacao(@StringRes descricao: Int, aoTocar: () -> Unit) {
    val falado = stringResource(descricao)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = aoTocar)
            .semantics { contentDescription = falado },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(24.dp).border(1.5.dp, Cores.TextoSuave, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "i",
                modifier = Modifier.clearAndSetSemantics {},
                color = Cores.TextoSuave,
                fontSize = 14.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
internal fun ExplicacaoDeAntesDoComeco(tipo: Tipo, aoFechar: () -> Unit) {
    val gasto = tipo == Tipo.Gasto
    Explicacao(
        // A mesma pergunta da tela, porque "Sim" e "Não" respondem a ela.
        titulo = R.string.muda_o_valor,
        aoFechar,
        AnnotatedString(stringResource(R.string.explica_valor_do_comeco)),
        comDestaque(R.string.nao, if (gasto) R.string.explica_gasto_nao else R.string.explica_renda_nao),
        comDestaque(R.string.sim, if (gasto) R.string.explica_gasto_sim else R.string.explica_renda_sim),
        AnnotatedString(stringResource(if (gasto) R.string.explica_gasto_exemplo else R.string.explica_renda_exemplo))
    )
}

@Composable
internal fun ExplicacaoDeAgendada(aoFechar: () -> Unit) = Explicacao(
    titulo = R.string.explica_agendada,
    aoFechar,
    AnnotatedString(stringResource(R.string.explica_agendada_quando)),
    AnnotatedString(stringResource(R.string.explica_agendada_so_anota))
)

@Composable
internal fun ExplicacaoDeNecessidade(aoFechar: () -> Unit) = Explicacao(
    titulo = R.string.explica_necessidade,
    aoFechar,
    AnnotatedString(stringResource(R.string.explica_o_que_e_necessidade)),
    AnnotatedString(stringResource(R.string.explica_o_que_e_desejo))
)

@Composable
internal fun ExplicacaoDeCategorias(aoFechar: () -> Unit) = Explicacao(
    titulo = R.string.pode_marcar_varias,
    aoFechar,
    AnnotatedString(stringResource(R.string.explica_varias_categorias)),
    AnnotatedString(stringResource(R.string.explica_nenhuma_categoria))
)

/** "**Não:** o gasto já tinha saído da conta." */
@Composable
private fun comDestaque(@StringRes resposta: Int, @StringRes texto: Int): AnnotatedString {
    val inicio = stringResource(resposta)
    val resto = stringResource(texto)
    return buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("$inicio:") }
        append(" $resto")
    }
}

@Composable
private fun Explicacao(@StringRes titulo: Int, aoFechar: () -> Unit, vararg textos: AnnotatedString) {
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(stringResource(titulo), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                textos.forEach { Text(it, color = Cores.Texto, fontSize = 16.sp) }
            }
        },
        confirmButton = { BotaoEscuro(R.string.entendi, Modifier.fillMaxWidth(), aoFechar) }
    )
}

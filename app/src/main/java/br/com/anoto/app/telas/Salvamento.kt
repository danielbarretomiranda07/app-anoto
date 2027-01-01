package br.com.anoto.app.telas

import android.database.SQLException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.GastoEscolhido
import br.com.anoto.app.dados.Registro
import kotlinx.coroutines.launch

sealed interface Situacao {
    data object Parado : Situacao
    data object Salvando : Situacao
    data object Falhou : Situacao
    data object NaoApagou : Situacao
    data class Salvou(val registro: Registro) : Situacao
    data object Apagou : Situacao
}

/**
 * O que dá para desfazer: [antes] é a anotação ou o valor inicial como era antes de editar ou apagar.
 * [escolhidos] é a lista de Repetir com um toque como era antes de editar, ou `null` se não pode ter mudado.
 */
data class Mudanca(
    val antes: Registro,
    val apagou: Boolean,
    val naoDesfez: Boolean = false,
    val escolhidos: List<GastoEscolhido>? = null
) {
    /** Há quantos milissegundos está na tela. Fica aqui para girar o celular não recomeçar a contagem. */
    var mostradaPor = 0L
}

/** Continua salvando se o celular girar, e a tela refeita recebe o resultado. Assim, nada é anotado duas vezes. */
class Salvamento : ViewModel() {
    var situacao by mutableStateOf<Situacao>(Situacao.Parado)
        private set

    /** Fica aqui para o "Desfazer" não sumir se o celular girar. */
    var mudanca by mutableStateOf<Mudanca?>(null)
        private set

    /** Enquanto grava, a lista ainda mostra a anotação como estava antes de desfazer. */
    var desfazendo by mutableStateOf(false)
        private set

    val ocupado
        get() = situacao == Situacao.Salvando || situacao is Situacao.Salvou || situacao == Situacao.Apagou

    fun <T : Registro> salvar(registro: T, gravar: suspend (T) -> Unit) =
        fazer(Situacao.Salvou(registro), Situacao.Falhou) { gravar(registro) }

    fun apagar(anotacao: Anotacao, apagar: suspend (Anotacao) -> Unit) =
        fazer(Situacao.Apagou, Situacao.NaoApagou) { apagar(anotacao) }

    private fun fazer(certo: Situacao, errado: Situacao, acao: suspend () -> Unit) {
        if (ocupado) return
        situacao = Situacao.Salvando
        viewModelScope.launch {
            situacao = try {
                acao()
                certo
            } catch (_: SQLException) {
                errado
            }
        }
    }

    fun limpar() {
        situacao = Situacao.Parado
    }

    fun permitirDesfazer(antes: Registro, apagou: Boolean, escolhidos: List<GastoEscolhido>? = null) {
        mudanca = Mudanca(antes, apagou, escolhidos = escolhidos)
    }

    fun esquecerMudanca() {
        mudanca = null
    }

    fun desfazer(gravar: suspend (Mudanca) -> Unit) {
        if (desfazendo) return
        val desfeita = mudanca ?: return
        mudanca = null
        desfazendo = true
        viewModelScope.launch {
            try {
                gravar(desfeita)
            } catch (_: SQLException) {
                // Se a pessoa já mudou outra coisa, vale o "Desfazer" dela.
                if (mudanca == null) mudanca = desfeita.copy(naoDesfez = true)
            } finally {
                desfazendo = false
            }
        }
    }
}

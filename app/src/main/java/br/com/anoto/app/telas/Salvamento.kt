package br.com.anoto.app.telas

import android.database.SQLException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.anoto.app.dados.Anotacao
import kotlinx.coroutines.launch

sealed interface Situacao {
    data object Parado : Situacao
    data object Salvando : Situacao
    data object Falhou : Situacao
    data object NaoApagou : Situacao
    data class Salvou(val anotacao: Anotacao) : Situacao
    data object Apagou : Situacao
}

/** O que dá para desfazer: [antes] é a anotação como era antes de editar ou apagar. */
data class Mudanca(val antes: Anotacao, val apagou: Boolean, val naoDesfez: Boolean = false) {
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

    fun salvar(anotacao: Anotacao, gravar: suspend (Anotacao) -> Unit) =
        fazer(Situacao.Salvou(anotacao), Situacao.Falhou) { gravar(anotacao) }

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

    fun permitirDesfazer(antes: Anotacao, apagou: Boolean) {
        mudanca = Mudanca(antes, apagou)
    }

    fun esquecerMudanca() {
        mudanca = null
    }

    fun desfazer(gravar: suspend (Anotacao) -> Unit) {
        if (desfazendo) return
        val desfeita = mudanca ?: return
        mudanca = null
        desfazendo = true
        viewModelScope.launch {
            try {
                gravar(desfeita.antes)
            } catch (_: SQLException) {
                // Se a pessoa já mudou outra anotação, vale o "Desfazer" dela.
                if (mudanca == null) mudanca = desfeita.copy(naoDesfez = true)
            } finally {
                desfazendo = false
            }
        }
    }
}

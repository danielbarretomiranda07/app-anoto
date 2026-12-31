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
    data class Salvou(val anotacao: Anotacao) : Situacao
}

/** Continua salvando se o celular girar, e a tela refeita recebe o resultado. Assim, nada é anotado duas vezes. */
class Salvamento : ViewModel() {
    var situacao by mutableStateOf<Situacao>(Situacao.Parado)
        private set

    val ocupado get() = situacao == Situacao.Salvando || situacao is Situacao.Salvou

    fun salvar(anotacao: Anotacao, gravar: suspend (Anotacao) -> Unit) {
        if (ocupado) return
        situacao = Situacao.Salvando
        viewModelScope.launch {
            situacao = try {
                gravar(anotacao)
                Situacao.Salvou(anotacao)
            } catch (_: SQLException) {
                Situacao.Falhou
            }
        }
    }

    fun limpar() {
        situacao = Situacao.Parado
    }
}

package br.com.anoto.app

import android.app.Application
import br.com.anoto.app.dados.AnotoBanco

/** Guarda o único acesso ao banco, usado pelo app inteiro. */
class AnotoApp : Application() {
    val banco by lazy { AnotoBanco.abrir(this) }
}

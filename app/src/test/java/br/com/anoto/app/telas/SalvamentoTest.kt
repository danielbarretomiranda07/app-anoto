package br.com.anoto.app.telas

import android.database.SQLException
import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.Registro
import br.com.anoto.app.dados.Tipo
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class SalvamentoTest {
    private val salvamento = Salvamento()
    private val antes = Anotacao(1, Tipo.Renda, 100, 1, 1, LocalDate.of(2027, 1, 2))
    private val gravadas = mutableListOf<Registro>()

    private fun esperar() = shadowOf(Looper.getMainLooper()).idle()

    @Test
    fun falhaAoDesfazerAvisaEPermiteTentarDeNovo() {
        salvamento.permitirDesfazer(antes, apagou = true)
        salvamento.desfazer { throw SQLException("sem espaço") }
        esperar()
        assertEquals(Mudanca(antes, apagou = true, naoDesfez = true), salvamento.mudanca)
        assertFalse(salvamento.desfazendo)

        salvamento.desfazer { gravadas += it.antes }
        esperar()
        assertEquals(listOf(antes), gravadas)
        assertNull(salvamento.mudanca)
    }

    @Test
    fun doisToquesDesfazemUmaVezSo() {
        val gravou = CompletableDeferred<Unit>()
        salvamento.permitirDesfazer(antes, apagou = false)
        repeat(2) { salvamento.desfazer { gravadas += it.antes; gravou.await() } }
        esperar()
        assertTrue(salvamento.desfazendo)
        gravou.complete(Unit)
        esperar()
        assertFalse(salvamento.desfazendo)
        assertEquals(listOf(antes), gravadas)
    }

    @Test
    fun falhaAntigaNaoTomaOLugarDoDesfazerNovo() {
        val falha = CompletableDeferred<Unit>()
        salvamento.permitirDesfazer(antes, apagou = true)
        salvamento.desfazer { falha.await(); throw SQLException("sem espaço") }
        val outra = antes.copy(id = 2)
        salvamento.permitirDesfazer(outra, apagou = false)
        falha.complete(Unit)
        esperar()
        assertEquals(Mudanca(outra, apagou = false), salvamento.mudanca)
    }
}

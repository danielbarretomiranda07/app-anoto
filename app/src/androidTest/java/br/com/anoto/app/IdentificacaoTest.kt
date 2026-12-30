package br.com.anoto.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IdentificacaoTest {
    @Test
    fun appUsaAIdentificacaoDecidida() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("br.com.anoto.app", contexto.packageName)
    }
}

package br.com.anoto.app.dados

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/** Quem já usa o app não pode perder nada ao atualizar. */
@RunWith(AndroidJUnit4::class)
class AtualizarBancoTest {
    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val dia = LocalDate.of(2027, 1, 2)

    /** Monta o banco como uma versão antiga do app deixava, a partir do desenho guardado em `schemas`. */
    private fun criarVersao(versao: Int) {
        val desenho = JSONObject(File("schemas/br.com.anoto.app.dados.AnotoBanco/$versao.json").readText())
            .getJSONObject("database")
        val arquivo = contexto.getDatabasePath("anoto.db").apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(arquivo, null).use { banco ->
            val tabelas = desenho.getJSONArray("entities")
            for (i in 0 until tabelas.length()) {
                val tabela = tabelas.getJSONObject(i)
                fun criar(sql: String) = banco.execSQL(sql.replace("\${TABLE_NAME}", tabela.getString("tableName")))
                criar(tabela.getString("createSql"))
                val indices = tabela.optJSONArray("indices")
                for (j in 0 until (indices?.length() ?: 0)) criar(indices!!.getJSONObject(j).getString("createSql"))
            }
            val preparo = desenho.getJSONArray("setupQueries")
            for (i in 0 until preparo.length()) banco.execSQL(preparo.getString(i))
            banco.execSQL("INSERT INTO contas VALUES (1, 'Banco A', 15000, 20000)")
            banco.execSQL("INSERT INTO categorias VALUES (1, 'Lazer', 'Gasto', 0)")
            banco.execSQL("INSERT INTO configuracao VALUES (1, 1, 1, ${dia.toEpochDay()})")
            banco.execSQL(
                "INSERT INTO anotacoes (id, tipo, valor, categoriaId, contaId, dia, descricao, necessidadeOuDesejo) " +
                    "VALUES (7, 'Gasto', 1000, 1, 1, ${dia.toEpochDay()}, 'Cinema', 'Desejo')"
            )
            banco.version = versao
        }
    }

    @Test
    fun daVersao1ParaAAtualMantemTudo() = mantemTudo(1)

    @Test
    fun daVersao2ParaAAtualMantemTudo() = mantemTudo(2)

    private fun mantemTudo(versao: Int) = runBlocking {
        criarVersao(versao)
        val banco = AnotoBanco.abrir(contexto)
        val dao = banco.dao()
        assertEquals(
            listOf(Anotacao(7, Tipo.Gasto, 1_000, 1, 1, dia, "Cinema", NecessidadeOuDesejo.Desejo, mudaSaldo = true)),
            dao.anotacoes().first()
        )
        val conta = dao.contasComSaldo(dia).first().single()
        assertEquals(14_000L, conta.saldo.paraGastar)
        assertEquals(20_000L, conta.saldo.guardado)
        assertEquals(dia, dao.configuracao().first()!!.comecouEm)
        assertEquals(listOf(Categoria(1, "Lazer", Tipo.Gasto, 0)), dao.categorias(Tipo.Gasto).first())
        // A lista de gastos escolhidos começa vazia e já funciona.
        assertEquals(emptyList<EscolhidoNaLista>(), dao.escolhidosAgora())
        val cinema = dao.anotacao(7)!!
        dao.salvar(cinema, sempreRepetir = true, aberta = cinema)
        assertTrue(dao.foiEscolhido(cinema))
        banco.close()
    }
}

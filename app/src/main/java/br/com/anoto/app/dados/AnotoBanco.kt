package br.com.anoto.app.dados

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate

@Database(
    entities = [Conta::class, Categoria::class, Anotacao::class, Configuracao::class, GastoEscolhido::class],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)]
)
@TypeConverters(Conversores::class)
abstract class AnotoBanco : RoomDatabase() {
    abstract fun dao(): AnotoDao

    companion object {
        /** Abra uma vez só e use o mesmo banco no app inteiro. */
        fun abrir(contexto: Context): AnotoBanco =
            Room.databaseBuilder(contexto.applicationContext, AnotoBanco::class.java, "anoto.db")
                .addCallback(GravarCategoriasProntas)
                .build()
    }
}

class Conversores {
    @TypeConverter
    fun diaParaNumero(dia: LocalDate?): Long? = dia?.toEpochDay()

    @TypeConverter
    fun numeroParaDia(numero: Long?): LocalDate? = numero?.let(LocalDate::ofEpochDay)
}

/** Categorias que já vêm no app, na ordem em que aparecem (decisão 033). */
private val CategoriasProntas = mapOf(
    Tipo.Gasto to listOf(
        "Alimentação", "Transporte", "Casa", "Saúde", "Educação", "Lazer",
        "Pessoal", "Compras", "Estética", "Financeiro", "Presente", "Outros"
    ),
    Tipo.Renda to listOf(
        "Trabalho", "Extra", "Venda", "Investimento", "Governo", "Presente", "Reembolso", "Outros"
    )
)

/** Roda só quando o banco é criado, então as categorias não se repetem ao abrir o app de novo. */
private object GravarCategoriasProntas : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        CategoriasProntas.forEach { (tipo, nomes) ->
            nomes.forEachIndexed { ordem, nome ->
                db.execSQL(
                    "INSERT INTO categorias (nome, tipo, ordem) VALUES (?, ?, ?)",
                    arrayOf<Any>(nome, tipo.name, ordem)
                )
            }
        }
    }
}

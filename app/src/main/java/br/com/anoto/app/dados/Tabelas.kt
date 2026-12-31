package br.com.anoto.app.dados

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import br.com.anoto.app.dinheiro.SaldoDaConta
import java.io.Serializable
import java.time.LocalDate

// Os nomes destas opções ficam gravados no banco: mudar um nome exige atualizar os dados já salvos.
enum class Tipo { Gasto, Renda }

/** O que a pessoa pode corrigir e desfazer: uma [Anotacao] ou um [Comeco]. */
sealed interface Registro : Serializable

enum class NecessidadeOuDesejo { Necessidade, Desejo }

/** Os valores iniciais são o ponto de partida, em centavos (decisão 034). `null` quando a conta não tem a parte. */
@Entity(tableName = "contas")
data class Conta(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val inicialParaGastar: Long?,
    val inicialGuardado: Long? = null
) {
    /** Um valor para cada parte que a conta tem. */
    val comecos get() = Parte.entries.mapNotNull { parte -> comeco(parte) }

    fun comeco(parte: Parte): Comeco? {
        val valor = if (parte == Parte.ParaGastar) inicialParaGastar else inicialGuardado
        return valor?.let { Comeco(id, parte, it) }
    }
}

enum class Parte { ParaGastar, Guardado }

/** Com quanto uma parte de uma conta começou (decisão 034). */
data class Comeco(val contaId: Long, val parte: Parte, val valor: Long) : Registro

@Entity(tableName = "categorias")
data class Categoria(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val tipo: Tipo,
    val ordem: Int
)

/** O valor é sempre positivo; o tipo diz se ele entra ou sai. `Serializable` para a edição continuar ao girar o celular. */
@Entity(
    tableName = "anotacoes",
    foreignKeys = [
        ForeignKey(entity = Conta::class, parentColumns = ["id"], childColumns = ["contaId"]),
        ForeignKey(entity = Categoria::class, parentColumns = ["id"], childColumns = ["categoriaId"])
    ]
)
data class Anotacao(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tipo: Tipo,
    val valor: Long,
    @ColumnInfo(index = true) val categoriaId: Long,
    @ColumnInfo(index = true) val contaId: Long,
    val dia: LocalDate,
    val descricao: String? = null,
    val necessidadeOuDesejo: NecessidadeOuDesejo? = null,
    /** `false` só no que é anterior ao Primeiro uso e já estava no valor inicial (decisões 073 e 074). */
    @ColumnInfo(defaultValue = "1") val mudaSaldo: Boolean = true
) : Registro

/** Tem uma única linha, criada ao terminar o Primeiro uso. */
@Entity(
    tableName = "configuracao",
    foreignKeys = [
        ForeignKey(entity = Conta::class, parentColumns = ["id"], childColumns = ["contaDeGastosId"]),
        ForeignKey(entity = Conta::class, parentColumns = ["id"], childColumns = ["contaDeRendasId"])
    ]
)
data class Configuracao(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(index = true) val contaDeGastosId: Long,
    @ColumnInfo(index = true) val contaDeRendasId: Long,
    val comecouEm: LocalDate
)

/** Uma anotação pronta para aparecer em uma lista. */
data class AnotacaoNaLista(@Embedded val anotacao: Anotacao, val categoria: String) {
    /** Sem descrição, vale o nome da categoria. */
    val nome get() = anotacao.descricao ?: categoria
}

data class ContaComSaldo(val id: Long, val nome: String, @Embedded val saldo: SaldoDaConta)

package br.com.anoto.app.dados

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import br.com.anoto.app.dinheiro.MAIOR_VALOR_EM_CENTAVOS
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
abstract class AnotoDao {
    /** `null` enquanto o Primeiro uso não terminar. */
    @Query("SELECT * FROM configuracao")
    abstract fun configuracao(): Flow<Configuracao?>

    @Query("SELECT * FROM contas ORDER BY id")
    abstract fun contas(): Flow<List<Conta>>

    @Query("SELECT * FROM categorias WHERE tipo = :tipo ORDER BY ordem")
    abstract fun categorias(tipo: Tipo): Flow<List<Categoria>>

    @Query("SELECT * FROM anotacoes ORDER BY dia DESC, id DESC")
    abstract fun anotacoes(): Flow<List<Anotacao>>

    @Query(
        """
        SELECT a.*, c.nome AS categoria FROM anotacoes a JOIN categorias c ON c.id = a.categoriaId
        WHERE a.dia <= :hoje ORDER BY a.dia DESC, a.id DESC LIMIT :quantas
        """
    )
    abstract fun ultimasAnotacoes(quantas: Int, hoje: LocalDate): Flow<List<AnotacaoNaLista>>

    /** Todas, fora as agendadas. No SQLite, um limite negativo é o mesmo que não ter limite. */
    fun jaAconteceram(hoje: LocalDate) = ultimasAnotacoes(-1, hoje)

    /** Os gastos de um dia até outro, na ordem de "Últimas anotações". */
    @Query(
        """
        SELECT a.*, c.nome AS categoria FROM anotacoes a JOIN categorias c ON c.id = a.categoriaId
        WHERE a.tipo = 'Gasto' AND a.dia BETWEEN :de AND :ate ORDER BY a.dia DESC, a.id DESC
        """
    )
    abstract fun gastosEntre(de: LocalDate, ate: LocalDate): Flow<List<AnotacaoNaLista>>

    /** As de dias que ainda não chegaram, da mais próxima para a mais distante (decisão 074). */
    @Query(
        """
        SELECT a.*, c.nome AS categoria FROM anotacoes a JOIN categorias c ON c.id = a.categoriaId
        WHERE a.dia > :hoje ORDER BY a.dia, a.id
        """
    )
    abstract fun agendadas(hoje: LocalDate): Flow<List<AnotacaoNaLista>>

    /**
     * O saldo é sempre refeito a partir do valor inicial, então editar ou apagar não deixa diferença.
     * As agendadas só contam quando o dia chega (decisão 073).
     */
    @Query(
        """
        SELECT c.id, c.nome,
            c.inicialParaGastar
                + COALESCE(SUM(CASE a.tipo WHEN 'Renda' THEN a.valor ELSE -a.valor END), 0) AS paraGastar,
            c.inicialGuardado AS guardado
        FROM contas c LEFT JOIN anotacoes a
            ON a.contaId = c.id AND a.mudaSaldo = 1 AND a.dia <= :hoje
        GROUP BY c.id ORDER BY c.id
        """
    )
    abstract fun contasComSaldo(hoje: LocalDate): Flow<List<ContaComSaldo>>

    /** Termina o Primeiro uso. A primeira conta vira a principal de gastos e de rendas (decisão 007). */
    @Transaction
    open suspend fun comecar(contas: List<Conta>, hoje: LocalDate) {
        require(contas.isNotEmpty()) { "É preciso ter uma conta" }
        require(contas.first().inicialParaGastar != null) { "A primeira conta precisa da parte para gastar" }
        require(contas.distinctBy { it.nome.trim().lowercase() }.size == contas.size) { "Há contas com o mesmo nome" }
        contas.forEach {
            require(it.nome.isNotBlank()) { "A conta precisa de um nome" }
            require(it.inicialParaGastar != null || it.inicialGuardado != null) { "A conta precisa de uma parte" }
            require((it.inicialParaGastar ?: 0) in -MAIOR_VALOR_EM_CENTAVOS..MAIOR_VALOR_EM_CENTAVOS)
            require((it.inicialGuardado ?: 0) in 0..MAIOR_VALOR_EM_CENTAVOS) { "O guardado não pode ser negativo" }
        }
        val principal = contas.map { inserir(it) }.first()
        inserir(Configuracao(contaDeGastosId = principal, contaDeRendasId = principal, comecouEm = hoje))
    }

    @Query("SELECT * FROM anotacoes WHERE id = :id")
    abstract suspend fun anotacao(id: Long): Anotacao?

    /** O número da próxima anotação. Nunca repete o de uma apagada, que ainda pode voltar pelo "Desfazer". */
    @Query("SELECT COALESCE((SELECT seq FROM sqlite_sequence WHERE name = 'anotacoes'), 0) + 1")
    abstract suspend fun proximoId(): Long

    /** Cria, edita ou, com o mesmo `id`, devolve uma anotação apagada (para desfazer). */
    @Transaction
    open suspend fun salvar(anotacao: Anotacao) {
        require(anotacao.valor in 1..MAIOR_VALOR_EM_CENTAVOS) { "Valor fora do limite" }
        require((anotacao.tipo == Tipo.Gasto) == (anotacao.necessidadeOuDesejo != null)) {
            "Só gasto tem necessidade ou desejo"
        }
        require(tipoDaCategoria(anotacao.categoriaId) == anotacao.tipo) { "A categoria é de outro tipo" }
        require(temParaGastar(anotacao.contaId) == true) { "A conta não tem a parte para gastar" }
        val inicio = requireNotNull(comecouEm()) { "O Primeiro uso não terminou" }
        require(anotacao.mudaSaldo || anotacao.dia < inicio) { "Só o que é anterior ao Primeiro uso pode não mudar o saldo" }
        gravar(anotacao.copy(descricao = anotacao.descricao?.trim()?.ifEmpty { null }))
    }

    @Delete
    abstract suspend fun apagar(anotacao: Anotacao)

    @Query("SELECT * FROM contas WHERE id = :id")
    abstract suspend fun conta(id: Long): Conta?

    /** Corrige o valor informado no Primeiro uso. O saldo muda junto, porque é refeito a partir dele (decisão 034). */
    @Transaction
    open suspend fun corrigir(comeco: Comeco) {
        val menor = if (comeco.parte == Parte.ParaGastar) -MAIOR_VALOR_EM_CENTAVOS else 0
        require(comeco.valor in menor..MAIOR_VALOR_EM_CENTAVOS) { "Valor fora do limite" }
        val mudadas = when (comeco.parte) {
            Parte.ParaGastar -> mudarInicialParaGastar(comeco.contaId, comeco.valor)
            Parte.Guardado -> mudarInicialGuardado(comeco.contaId, comeco.valor)
        }
        require(mudadas == 1) { "A conta não tem essa parte" }
    }

    /** Volta uma anotação ou um valor inicial para como era antes. */
    suspend fun devolver(registro: Registro) = when (registro) {
        is Anotacao -> salvar(registro)
        is Comeco -> corrigir(registro)
    }

    @Query("UPDATE contas SET inicialParaGastar = :valor WHERE id = :id AND inicialParaGastar IS NOT NULL")
    protected abstract suspend fun mudarInicialParaGastar(id: Long, valor: Long): Int

    @Query("UPDATE contas SET inicialGuardado = :valor WHERE id = :id AND inicialGuardado IS NOT NULL")
    protected abstract suspend fun mudarInicialGuardado(id: Long, valor: Long): Int

    @Insert
    protected abstract suspend fun inserir(conta: Conta): Long

    @Insert
    protected abstract suspend fun inserir(configuracao: Configuracao)

    @Upsert
    protected abstract suspend fun gravar(anotacao: Anotacao)

    @Query("SELECT tipo FROM categorias WHERE id = :id")
    protected abstract suspend fun tipoDaCategoria(id: Long): Tipo?

    @Query("SELECT inicialParaGastar IS NOT NULL FROM contas WHERE id = :id")
    protected abstract suspend fun temParaGastar(id: Long): Boolean?

    @Query("SELECT comecouEm FROM configuracao")
    protected abstract suspend fun comecouEm(): LocalDate?
}

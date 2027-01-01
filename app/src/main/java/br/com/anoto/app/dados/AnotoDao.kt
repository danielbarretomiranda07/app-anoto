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

    /** Os gastos de um dia até outro e, de qualquer dia, os que podem ter sido escolhidos. Os de dia maior vêm primeiro. */
    @Query(
        """
        SELECT a.*, c.nome AS categoria FROM anotacoes a JOIN categorias c ON c.id = a.categoriaId
        WHERE a.tipo = 'Gasto'
            AND (a.dia BETWEEN :de AND :ate OR a.categoriaId IN (SELECT categoriaId FROM gastos_escolhidos))
        ORDER BY a.dia DESC, a.id DESC
        """
    )
    abstract fun gastosParaRepetir(de: LocalDate, ate: LocalDate): Flow<List<AnotacaoNaLista>>

    @Query("SELECT e.*, c.nome AS categoria FROM gastos_escolhidos e JOIN categorias c ON c.id = e.categoriaId")
    abstract fun escolhidos(): Flow<List<EscolhidoNaLista>>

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

    /**
     * Salva e, conforme a caixa "Sempre mostrar em Repetir com um toque", põe o gasto na lista ou tira (decisão 120).
     * Com [sempreRepetir] `null`, a lista não muda. [aberta] é a que preencheu a tela, onde a caixa veio marcada.
     * Com [mudarAlfinete], um nome ou uma categoria corrigidos levam a escolha junto, em vez de ficar nos dois (128).
     */
    @Transaction
    open suspend fun salvar(anotacao: Anotacao, sempreRepetir: Boolean?, aberta: Anotacao?, mudarAlfinete: Boolean = false) {
        salvar(anotacao)
        if (sempreRepetir == null) return
        require(anotacao.tipo == Tipo.Gasto) { "Só gasto entra em Repetir com um toque" }
        if (sempreRepetir) {
            if (mudarAlfinete && aberta != null && gastoDe(aberta) != gastoDe(anotacao)) tirarDaLista(aberta)
            if (!foiEscolhido(anotacao)) {
                escolher(listOf(GastoEscolhido(anotacao.categoriaId, anotacao.descricao?.trim().orEmpty())))
            }
        } else {
            listOfNotNull(anotacao, aberta).forEach { tirarDaLista(it) }
        }
    }

    private suspend fun tirarDaLista(anotacao: Anotacao) {
        val gasto = gastoDe(anotacao)
        escolhidosAgora().filter { it.gasto == gasto }.forEach { tirar(it.escolhido) }
    }

    suspend fun foiEscolhido(anotacao: Anotacao) =
        anotacao.tipo == Tipo.Gasto && gastoDe(anotacao).let { gasto -> escolhidosAgora().any { it.gasto == gasto } }

    private suspend fun gastoDe(anotacao: Anotacao) =
        GastoIgual(anotacao.categoriaId, anotacao.descricao, nomeDaCategoria(anotacao.categoriaId))

    @Query("SELECT e.*, c.nome AS categoria FROM gastos_escolhidos e JOIN categorias c ON c.id = e.categoriaId")
    abstract suspend fun escolhidosAgora(): List<EscolhidoNaLista>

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

    /** Volta uma anotação ou um valor inicial para como era antes e, se houver [escolhidos], a lista de Repetir também. */
    @Transaction
    open suspend fun devolver(registro: Registro, escolhidos: List<GastoEscolhido>? = null) {
        when (registro) {
            is Anotacao -> salvar(registro)
            is Comeco -> corrigir(registro)
        }
        if (escolhidos != null) {
            tirarTodos()
            escolher(escolhidos)
        }
    }

    @Insert
    protected abstract suspend fun escolher(gastos: List<GastoEscolhido>)

    @Delete
    protected abstract suspend fun tirar(gasto: GastoEscolhido)

    @Query("DELETE FROM gastos_escolhidos")
    protected abstract suspend fun tirarTodos()

    @Query("SELECT nome FROM categorias WHERE id = :id")
    protected abstract suspend fun nomeDaCategoria(id: Long): String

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

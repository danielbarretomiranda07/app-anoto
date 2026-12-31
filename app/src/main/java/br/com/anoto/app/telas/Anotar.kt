package br.com.anoto.app.telas

import br.com.anoto.app.dados.Anotacao
import br.com.anoto.app.dados.Configuracao
import br.com.anoto.app.dados.NecessidadeOuDesejo
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.dinheiro.lerCentavos
import br.com.anoto.app.dinheiro.soDigitos
import java.io.Serializable
import java.time.LocalDate

/** Uma anotação como a pessoa preencheu, antes de virar [Anotacao]. [valor] tem só dígitos, em centavos. */
data class AnotacaoDigitada(
    val tipo: Tipo,
    val valor: String = "",
    val descricao: String = "",
    val categoriaId: Long? = null,
    val necessidadeOuDesejo: NecessidadeOuDesejo? = null,
    /** `null` enquanto a pessoa não trocar: vale a conta principal. */
    val contaId: Long? = null,
    /** `null` enquanto a pessoa não trocar: vale hoje. */
    val dia: LocalDate? = null,
    /** Resposta a "Muda o valor para gastar?", que só vale para dias anteriores ao Primeiro uso. */
    val mudaSaldo: Boolean? = null,
    val mostrarErros: Boolean = false,
    val tentativas: Int = 0
) : Serializable {
    private val centavos get() = lerCentavos(valor)

    /** O valor vazio ou zero só avisa ao salvar; o valor máximo avisa já ao digitar. */
    val erroNoValor
        get() = when {
            valor.isNotEmpty() && centavos == null -> ErroDeCampo.ValorGrande
            (centavos ?: 0) == 0L -> ErroDeCampo.ValorVazio
            else -> null
        }
    val faltaCategoria get() = categoriaId == null
    val faltaNecessidadeOuDesejo get() = tipo == Tipo.Gasto && necessidadeOuDesejo == null

    fun antesDoComeco(configuracao: Configuracao) = dia != null && dia < configuracao.comecouEm
    fun faltaMudaSaldo(configuracao: Configuracao) = antesDoComeco(configuracao) && mudaSaldo == null
    fun pronta(configuracao: Configuracao) =
        erroNoValor == null && !faltaCategoria && !faltaNecessidadeOuDesejo && !faltaMudaSaldo(configuracao)

    /** Sair só pergunta se algo disto se perder (decisão 068). */
    val temAlgoPreenchido
        get() = valor.any { it != '0' } || descricao.isNotBlank() || categoriaId != null || necessidadeOuDesejo != null

    fun digitar(tecla: String) = copy(valor = soDigitos(valor + tecla))

    fun apagarNumero() = copy(valor = valor.dropLast(1))

    /** As categorias de gasto e de renda são outras; o resto continua (decisão 038). */
    fun trocarTipo(novo: Tipo) =
        if (novo == tipo) this
        else copy(tipo = novo, categoriaId = null, necessidadeOuDesejo = null, mostrarErros = false)

    fun mostrarOQueFalta() = copy(mostrarErros = true, tentativas = tentativas + 1)

    fun contaEscolhida(configuracao: Configuracao) = contaId ?: when (tipo) {
        Tipo.Gasto -> configuracao.contaDeGastosId
        Tipo.Renda -> configuracao.contaDeRendasId
    }

    /** Só chame com tudo preenchido ([pronta]). */
    fun paraAnotacao(configuracao: Configuracao, hoje: LocalDate) = Anotacao(
        tipo = tipo,
        valor = requireNotNull(centavos),
        categoriaId = requireNotNull(categoriaId),
        contaId = contaEscolhida(configuracao),
        dia = dia ?: hoje,
        descricao = descricao.trim().ifEmpty { null },
        necessidadeOuDesejo = necessidadeOuDesejo,
        mudaSaldo = if (antesDoComeco(configuracao)) requireNotNull(mudaSaldo) else true
    )
}

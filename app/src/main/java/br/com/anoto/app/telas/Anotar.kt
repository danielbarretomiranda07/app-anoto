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
    /** A caixa "Sempre mostrar em Repetir com um toque", que só existe em Gasto (decisão 120). */
    val sempreRepetir: Boolean = false,
    /** O que estava marcado no outro tipo, para voltar se a pessoa trocar de novo (decisão 084). */
    val doOutroTipo: Marcadas = Marcadas(),
    val mostrarErros: Boolean = false,
    val tentativas: Int = 0
) : Serializable {
    data class Marcadas(
        val categoriaId: Long? = null,
        val necessidadeOuDesejo: NecessidadeOuDesejo? = null
    ) : Serializable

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

    /** Sair só pergunta se algo disto se perder, inclusive o que ficou marcado no outro tipo (decisões 068 e 084). */
    val temAlgoPreenchido
        get() = valor.any { it != '0' } || descricao.isNotBlank() || categoriaId != null ||
            necessidadeOuDesejo != null || doOutroTipo != Marcadas()

    /** Ao editar, sair só pergunta se algo ficou diferente do que está salvo (decisão 078). */
    fun mudou(salva: Anotacao, configuracao: Configuracao, jaEscolhido: Boolean = false) =
        comparavel(configuracao) != digitada(salva, configuracao, jaEscolhido).comparavel(configuracao)

    /** `true` põe o gasto em Repetir com um toque, `false` tira e `null` não mexe. Só tira quem desmarca (decisão 120). */
    fun escolhaParaRepetir(jaEscolhido: Boolean) = when {
        tipo != Tipo.Gasto -> null
        sempreRepetir -> true
        jaEscolhido -> false
        else -> null
    }

    /** Em Repetir com um toque, o que já veio preenchido não conta como trabalho da pessoa (118). O nome, a categoria e o tipo não mudam (127). */
    fun mudouOQueRepetiu(repetida: Anotacao) =
        valor != repetida.valor.toString() || necessidadeOuDesejo != repetida.necessidadeOuDesejo

    private fun comparavel(configuracao: Configuracao) = copy(
        descricao = descricao.trim(),
        mudaSaldo = mudaSaldo.takeIf { antesDoComeco(configuracao) },
        sempreRepetir = sempreRepetir && tipo == Tipo.Gasto,
        doOutroTipo = Marcadas(),
        mostrarErros = false,
        tentativas = 0
    )

    fun digitar(tecla: String) = copy(valor = soDigitos(valor + tecla))

    fun apagarNumero() = copy(valor = valor.dropLast(1))

    /** As categorias de gasto e de renda são outras, e cada tipo lembra as suas; o resto continua (decisões 038 e 084). */
    fun trocarTipo(novo: Tipo) =
        if (novo == tipo) this
        else copy(
            tipo = novo,
            categoriaId = doOutroTipo.categoriaId,
            necessidadeOuDesejo = doOutroTipo.necessidadeOuDesejo,
            doOutroTipo = Marcadas(categoriaId, necessidadeOuDesejo),
            mostrarErros = false
        )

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

/** Para editar: abre com o que foi salvo (decisão 038). */
fun digitada(salva: Anotacao, configuracao: Configuracao, jaEscolhido: Boolean = false) = AnotacaoDigitada(
    tipo = salva.tipo,
    valor = salva.valor.toString(),
    descricao = salva.descricao.orEmpty(),
    categoriaId = salva.categoriaId,
    necessidadeOuDesejo = salva.necessidadeOuDesejo,
    contaId = salva.contaId,
    dia = salva.dia,
    // Nos outros dias ninguém respondeu: se o dia mudar para antes do começo, é preciso escolher (decisão 074).
    mudaSaldo = salva.mudaSaldo.takeIf { salva.dia < configuracao.comecouEm },
    sempreRepetir = jaEscolhido
)

/** Para repetir: tudo da última vez, menos o dia, que volta a ser hoje (decisão 035). */
fun repetida(ultima: Anotacao, configuracao: Configuracao, jaEscolhido: Boolean = false) =
    digitada(ultima, configuracao, jaEscolhido).copy(dia = null, mudaSaldo = null)

package br.com.anoto.app.telas

import br.com.anoto.app.dados.AnotacaoNaLista
import br.com.anoto.app.dados.Categoria
import br.com.anoto.app.dados.Tipo
import br.com.anoto.app.dinheiro.formatarReais
import br.com.anoto.app.dinheiro.lerCentavos
import java.io.Serializable

enum class Ordem {
    PertoDeHoje, LongeDeHoje, MenorValor, MaiorValor;

    val porValor get() = this == MenorValor || this == MaiorValor
    val inversa
        get() = when (this) {
            PertoDeHoje -> LongeDeHoje
            LongeDeHoje -> PertoDeHoje
            MenorValor -> MaiorValor
            MaiorValor -> MenorValor
        }
}

/**
 * O que a pessoa escolheu ver em "Ver todas" (decisões 098 a 100, 102, 104 e 108). [Filtro] sem nada escolhido mostra tudo.
 * [de] e [ate] têm só dígitos, em centavos; vazio ou zero é sem limite. Sem [categorias], valem todas.
 */
data class Filtro(
    val tipo: Tipo? = null,
    val categorias: Set<Long> = emptySet(),
    val de: String = "",
    val ate: String = "",
    val ordem: Ordem = Ordem.PertoDeHoje
) : Serializable {
    private val menor get() = limite(de)
    private val maior get() = limite(ate)

    val ligado get() = this != Filtro()

    /** Com só a ordem trocada, a lista continua completa. */
    val esconde get() = copy(ordem = Ordem.PertoDeHoje) != Filtro()

    val erroEmDe get() = erroEm(de)
    val erroEmAte get() = erroEm(ate)
    val faixaInvertida: Boolean
        get() {
            val menor = menor ?: return false
            return maior?.let { it < menor } ?: false
        }
    val pronto get() = erroEmDe == null && erroEmAte == null && !faixaInvertida

    fun marcar(categoria: Long, marcada: Boolean) =
        copy(categorias = if (marcada) categorias + categoria else categorias - categoria)

    /** Tira o que não muda nada: valores zerados e categorias do tipo que não foi escolhido. */
    fun arrumado(todas: List<Categoria>) = copy(
        categorias = escolhidas(todas).map { it.id }.toSet(),
        de = if (menor == null) "" else de,
        ate = if (maior == null) "" else ate
    )

    fun escolhidas(todas: List<Categoria>) =
        todas.filter { it.id in categorias && (tipo == null || it.tipo == tipo) }

    /** "Presente" e "Outros" existem em gasto e em renda: em "Tudo", o nome diz de qual tipo é. */
    fun nomesEscolhidos(todas: List<Categoria>) = escolhidas(todas).map { escolhida ->
        val existeNosDois = tipo == null && todas.any { it.nome == escolhida.nome && it.tipo != escolhida.tipo }
        when {
            !existeNosDois -> escolhida.nome
            escolhida.tipo == Tipo.Gasto -> "${escolhida.nome} (gasto)"
            else -> "${escolhida.nome} (renda)"
        }
    }

    /** [lista] vem com a mais perto de hoje primeiro. Em caso de valores iguais, essa ordem continua. */
    fun aplicar(lista: List<AnotacaoNaLista>): List<AnotacaoNaLista> {
        val combinam = lista.filter {
            val anotacao = it.anotacao
            (tipo == null || anotacao.tipo == tipo) &&
                (categorias.isEmpty() || anotacao.categoriaId in categorias) &&
                anotacao.valor >= (menor ?: 0) && anotacao.valor <= (maior ?: Long.MAX_VALUE)
        }
        return when (ordem) {
            Ordem.PertoDeHoje -> combinam
            Ordem.LongeDeHoje -> combinam.reversed()
            Ordem.MenorValor -> combinam.sortedBy { it.anotacao.valor }
            Ordem.MaiorValor -> combinam.sortedByDescending { it.anotacao.valor }
        }
    }

    /** "Gastos, Lazer, de R$ 10,00 até R$ 50,00, menor valor primeiro" */
    fun resumo(todas: List<Categoria>): String {
        val nomes = nomesEscolhidos(todas)
        return listOfNotNull(
            when (tipo) {
                Tipo.Gasto -> "gastos"
                Tipo.Renda -> "rendas"
                null -> null
            },
            when {
                nomes.isEmpty() -> null
                nomes.size <= 2 -> nomes.joinToString(" e ")
                else -> "${nomes.size} categorias"
            },
            faixa(),
            when (ordem) {
                Ordem.PertoDeHoje -> null
                Ordem.LongeDeHoje -> "mais longe de hoje primeiro"
                Ordem.MenorValor -> "menor valor primeiro"
                Ordem.MaiorValor -> "maior valor primeiro"
            }
        ).joinToString(", ").replaceFirstChar { it.uppercase() }
    }

    private fun faixa(): String? {
        val menor = menor?.let(::formatarReais)
        val maior = maior?.let(::formatarReais)
        return when {
            menor != null && maior != null -> "de $menor até $maior"
            menor != null -> "a partir de $menor"
            maior != null -> "até $maior"
            else -> null
        }
    }

    private fun limite(digitos: String) = lerCentavos(digitos)?.takeIf { it > 0 }
    private fun erroEm(digitos: String) =
        ErroDeCampo.ValorGrande.takeIf { digitos.isNotEmpty() && lerCentavos(digitos) == null }
}

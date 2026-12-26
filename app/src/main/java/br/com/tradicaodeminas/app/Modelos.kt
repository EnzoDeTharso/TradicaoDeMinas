package br.com.tradicaodeminas.app

data class Unidade(
    val idUnidade: String = "",
    val cidade: String = "",
    val funcionarios: Int = 0,
    val producaoDiaria: Float = 0f,
    val quantidadePaes: Int = 0,
    val excluindo: Boolean = false
)

data class PaoDeQueijo(
    val idPaoDeQueijo: String = "",
    val nome: String = "",
    val tipo: String = "",
    val aroma: Int = 0,
    val aparencia: Int = 0,
    val formato: Int = 0,
    val sabor: Int = 0,
    val preco: Double = 0.0,
    val fkIdUnidade: String = ""
)

val tiposDePao = listOf("Tradicional", "Com linguiça suína", "Com requeijão")

object Validacao {
    fun unidade(cidade: String, funcionarios: String, producao: String): Unidade {
        val qtd = funcionarios.trim().toIntOrNull()
        val kg = producao.trim().replace(',', '.').toFloatOrNull()
        require(cidade.isNotBlank()) { "Informe a cidade da unidade." }
        require(qtd != null && qtd > 0) { "Informe uma quantidade inteira de funcionários maior que zero." }
        require(kg != null && kg.isFinite() && kg > 0) { "Informe a produção diária em kg, maior que zero." }
        return Unidade(cidade = cidade.trim(), funcionarios = qtd, producaoDiaria = kg)
    }

    fun pao(pao: PaoDeQueijo, preco: String): PaoDeQueijo {
        val valor = preco.trim().replace(',', '.').toDoubleOrNull()
        require(pao.nome.isNotBlank()) { "Informe o nome do pão de queijo." }
        require(pao.tipo in tiposDePao) { "Selecione um dos três tipos de pão de queijo." }
        require(listOf(pao.aroma, pao.aparencia, pao.formato, pao.sabor).all { it in 1..5 }) {
            "Selecione uma nota de 1 a 5 para cada avaliação."
        }
        require(valor != null && valor.isFinite() && valor > 0) { "Informe um preço maior que zero." }
        require(pao.fkIdUnidade.isNotBlank()) { "Selecione uma unidade cadastrada." }
        return pao.copy(nome = pao.nome.trim(), preco = valor)
    }
}

// Funções simples sobre os dados que chegaram do Firestore, independentes da interface.
data class DadosProducao(
    val unidades: List<Unidade> = emptyList(),
    val paes: List<PaoDeQueijo> = emptyList()
) {
    fun maisCaros(): List<PaoDeQueijo> {
        val maximo = paes.maxOfOrNull { it.preco } ?: return emptyList()
        return paes.filter { it.preco == maximo }
    }

    fun porSabor(): List<PaoDeQueijo> =
        paes.sortedWith(compareByDescending<PaoDeQueijo> { it.sabor }.thenBy { it.nome.lowercase() })

    fun precoMedio(unidadeId: String): Double? {
        val precos = paes.filter { it.fkIdUnidade == unidadeId }.map { it.preco }
        return if (precos.isEmpty()) null else precos.average()
    }

    fun maisAromaticos(): List<PaoDeQueijo> {
        val maiorNota = paes.maxOfOrNull { it.aroma } ?: return emptyList()
        return paes.filter { it.aroma == maiorNota }
    }

    fun unidadesComAparenciaRuim(): List<Pair<Unidade, Int>> {
        val quantidades = paes.filter { it.aparencia in 1..2 }
            .groupingBy { it.fkIdUnidade }.eachCount()
        val resultado = unidades.map { it to (quantidades[it.idUnidade] ?: 0) }
        val maximo = resultado.maxOfOrNull { it.second } ?: 0
        return if (maximo == 0) emptyList() else resultado.filter { it.second == maximo }
    }

    fun cidade(id: String): String = unidades.find { it.idUnidade == id }?.cidade ?: "Unidade indisponível"

    fun opcoesUnidades(): List<Pair<String, String>> {
        val repetidas = unidades.groupingBy { it.cidade.lowercase() }.eachCount()
        return unidades.filterNot { it.excluindo }.map {
            it.idUnidade to if ((repetidas[it.cidade.lowercase()] ?: 0) > 1)
                "${it.cidade} · ${it.idUnidade.takeLast(6)}" else it.cidade
        }
    }
}

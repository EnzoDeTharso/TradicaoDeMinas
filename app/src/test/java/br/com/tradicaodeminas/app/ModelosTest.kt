package br.com.tradicaodeminas.app

import org.junit.Assert.*
import org.junit.Test

class ModelosTest {
    private val u1 = Unidade("a", "Uberaba", 10, 30f)
    private val u2 = Unidade("b", "Araxá", 5, 60f)
    private val u3 = Unidade("c", "Uberlândia", 20, 100f)

    private val p1 = PaoDeQueijo("p1", "Original", tiposDePao[0], 5, 1, 4, 3, 15.0, "a")
    private val p2 = PaoDeQueijo("p2", "Recheado", tiposDePao[2], 4, 2, 4, 5, 20.0, "a")
    private val p3 = PaoDeQueijo("p3", "Linguiça", tiposDePao[1], 5, 2, 4, 4, 20.0, "b")
    private val p4 = PaoDeQueijo("p4", "Mini", tiposDePao[0], 3, 5, 4, 1, 10.0, "b")
    private val dados = DadosProducao(listOf(u1, u2, u3), listOf(p1, p2, p3, p4))

    @Test fun contagem() {
        assertEquals(3, dados.unidades.size)
        assertEquals(4, dados.paes.size)
    }

    @Test fun maiorPrecoComEmpate() = assertEquals(listOf(p2, p3), dados.maisCaros())
    @Test fun saborDecrescente() = assertEquals(listOf(p2, p3, p1, p4), dados.porSabor())
    @Test fun mediaPorUnidade() {
        assertEquals(17.5, dados.precoMedio("a")!!, 0.00001)
        assertEquals(15.0, dados.precoMedio("b")!!, 0.00001)
        assertNull(dados.precoMedio("c"))
    }
    @Test fun maiorAromaComEmpate() = assertEquals(listOf(p1, p3), dados.maisAromaticos())
    @Test fun aparenciaRuim() {
        assertEquals(listOf(u1 to 2), dados.unidadesComAparenciaRuim())
        assertEquals(listOf(u1 to 1, u2 to 1),
            dados.copy(paes = listOf(p1, p3)).unidadesComAparenciaRuim())
        assertTrue(dados.copy(paes = listOf(p4)).unidadesComAparenciaRuim().isEmpty())
    }
    @Test fun bancoVazio() {
        val vazio = DadosProducao()
        assertTrue(vazio.maisCaros().isEmpty())
        assertTrue(vazio.maisAromaticos().isEmpty())
        assertTrue(vazio.porSabor().isEmpty())
        assertTrue(vazio.unidadesComAparenciaRuim().isEmpty())
        assertNull(vazio.precoMedio("a"))
    }
    @Test fun unidadeValida() {
        val resultado = Validacao.unidade(" Uberaba ", "3", "12,5")
        assertEquals("Uberaba", resultado.cidade)
        assertEquals(3, resultado.funcionarios)
        assertEquals(12.5f, resultado.producaoDiaria, 0.001f)
    }
    @Test fun unidadeInvalida() {
        rejeitar { Validacao.unidade("", "3", "15") }
        rejeitar { Validacao.unidade("Uberaba", "0", "15") }
        rejeitar { Validacao.unidade("Uberaba", "-3", "15") }
        rejeitar { Validacao.unidade("Uberaba", "1.2", "15") }
        rejeitar { Validacao.unidade("Uberaba", "3", "0") }
        rejeitar { Validacao.unidade("Uberaba", "3", "NaN") }
        rejeitar { Validacao.unidade("Uberaba", "3", "Infinity") }
    }
    @Test fun paoValido() = assertEquals(19.9, Validacao.pao(p1, "19,90").preco, 0.0001)
    @Test fun paoInvalido() {
        rejeitar { Validacao.pao(p1.copy(nome = " "), "5") }
        rejeitar { Validacao.pao(p1.copy(tipo = "Outro"), "5") }
        rejeitar { Validacao.pao(p1.copy(aroma = 0), "5") }
        rejeitar { Validacao.pao(p1.copy(aparencia = 6), "5") }
        rejeitar { Validacao.pao(p1.copy(formato = 9), "5") }
        rejeitar { Validacao.pao(p1.copy(sabor = -1), "5") }
        rejeitar { Validacao.pao(p1.copy(fkIdUnidade = ""), "5") }
        rejeitar { Validacao.pao(p1, "0") }
        rejeitar { Validacao.pao(p1, "-5") }
        rejeitar { Validacao.pao(p1, "NaN") }
        rejeitar { Validacao.pao(p1, "Infinity") }
    }

    private fun rejeitar(acao: () -> Any?) {
        try {
            acao()
            fail("Era esperado um erro de validação.")
        } catch (_: IllegalArgumentException) { }
    }
}

package br.com.tradicaodeminas.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class ProducaoViewModel(application: Application) : AndroidViewModel(application) {
    private val repositorio = Repositorio(application)

    var dados by mutableStateOf(DadosProducao())
        private set
    var carregando by mutableStateOf(false)
        private set
    var disponivel by mutableStateOf(false)
        private set
    var aviso by mutableStateOf<String?>(null)
        private set
    var erro by mutableStateOf<String?>(null)
        private set

    init { atualizar() }

    fun limparMensagens() { erro = null; aviso = null }
    fun atualizar() = executar {
        try {
            dados = repositorio.carregar()
            disponivel = true
        } catch (e: Exception) {
            disponivel = false
            throw e
        }
    }

    fun salvarUnidade(id: String, cidade: String, funcionarios: String, producao: String, sucesso: () -> Unit) {
        val unidade = try { Validacao.unidade(cidade, funcionarios, producao).copy(idUnidade = id) }
        catch (e: IllegalArgumentException) { erro = e.message; return }
        gravar("Unidade salva.", sucesso) { repositorio.salvarUnidade(unidade) }
    }

    fun salvarPao(pao: PaoDeQueijo, preco: String, sucesso: () -> Unit) {
        val validado = try {
            val valor = Validacao.pao(pao, preco)
            require(dados.unidades.any { it.idUnidade == valor.fkIdUnidade && !it.excluindo }) {
                "Selecione uma unidade cadastrada e disponível."
            }
            valor
        } catch (e: IllegalArgumentException) { erro = e.message; return }
        gravar("Pão de queijo salvo.", sucesso) { repositorio.salvarPao(validado) }
    }

    fun excluirPao(id: String) = gravar("Pão de queijo excluído.") { repositorio.excluirPao(id) }

    fun excluirUnidade(id: String) = gravar("Unidade e seus pães de queijo excluídos.") {
        repositorio.excluirUnidade(id)
    }

    private fun gravar(mensagem: String, sucesso: () -> Unit = {}, operacao: suspend () -> Unit) {
        if (!disponivel) { erro = "Atualize a conexão com o banco antes de realizar alterações."; return }
        executar {
            try {
                operacao()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Atualiza a tela inclusive quando uma cascata foi iniciada e não terminou.
                try { dados = repositorio.carregar() }
                catch (cancelado: CancellationException) { throw cancelado }
                catch (_: Exception) { disponivel = false }
                throw e
            }
            sucesso()
            aviso = mensagem
            try { dados = repositorio.carregar() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                disponivel = false
                erro = "Alteração concluída, mas não foi possível atualizar a lista. Atualize a conexão."
            }
        }
    }

    private fun executar(acao: suspend () -> Unit) {
        if (carregando) return
        carregando = true
        limparMensagens()
        viewModelScope.launch {
            try { acao() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                erro = when (e) {
                    is IllegalStateException, is IllegalArgumentException -> e.message
                    else -> "Não foi possível concluir a operação no Firebase. Verifique a internet e a configuração. (${e.localizedMessage ?: "erro desconhecido"})"
                }
            } finally { carregando = false }
        }
    }
}

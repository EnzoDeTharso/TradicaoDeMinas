package br.com.tradicaodeminas.app

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

// UNICA CLASSE COM ACESSO AO FIREBASE
class Repositorio(private val contexto: Context) {
    private lateinit var banco: FirebaseFirestore
    private lateinit var unidades: CollectionReference
    private lateinit var paes: CollectionReference

    suspend fun conectar() {
        if (::banco.isInitialized && ::unidades.isInitialized && ::paes.isInitialized) return
        val app = FirebaseApp.initializeApp(contexto)
            ?: error("Firebase não configurado. Adicione google-services.json ao projeto e compile novamente.")
        val auth = FirebaseAuth.getInstance(app)
        val usuario = auth.currentUser ?: auth.signInAnonymously().await().user
            ?: error("Não foi possível estabelecer a sessão no Firebase.")
        banco = FirebaseFirestore.getInstance(app)
        val raiz = banco.collection("usuarios").document(usuario.uid)
        unidades = raiz.collection("unidades")
        paes = raiz.collection("paesDeQueijo")
    }

    suspend fun carregar(): DadosProducao {
        conectar()
        val listaUnidades = unidades.get(Source.SERVER).await().documents.map { doc ->
            Unidade(doc.id, doc.getString("cidade").orEmpty(),
                (doc.getLong("funcionarios") ?: 0L).toInt(),
                (doc.getDouble("producaoDiaria") ?: 0.0).toFloat(),
                (doc.getLong("quantidadePaes") ?: 0L).toInt(),
                doc.getBoolean("excluindo") ?: false)
        }.sortedBy { it.cidade.lowercase() }
        val listaPaes = paes.get(Source.SERVER).await().documents.map { doc ->
            PaoDeQueijo(doc.id, doc.getString("nome").orEmpty(), doc.getString("tipo").orEmpty(),
                doc.nota("aroma"), doc.nota("aparencia"), doc.nota("formato"), doc.nota("sabor"),
                doc.getDouble("preco") ?: 0.0, doc.getString("fkIdUnidade").orEmpty())
        }.sortedBy { it.nome.lowercase() }
        return DadosProducao(listaUnidades, listaPaes)
    }

    private fun DocumentSnapshot.nota(campo: String) = (getLong(campo) ?: 0L).toInt()
    private fun DocumentSnapshot.total() = getLong("quantidadePaes") ?: 0L

    suspend fun salvarUnidade(unidade: Unidade) {
        val nova = unidade.idUnidade.isEmpty()
        val ref = if (nova) unidades.document() else unidades.document(unidade.idUnidade)
        val campos = mapOf(
            "idUnidade" to ref.id,
            "cidade" to unidade.cidade,
            "funcionarios" to unidade.funcionarios,
            "producaoDiaria" to unidade.producaoDiaria.toDouble()
        )
        if (nova) {
            ref.set(campos + mapOf("quantidadePaes" to 0, "excluindo" to false)).await()
        } else {
            banco.runTransaction { tx ->
                val atual = tx.get(ref)
                check(atual.exists() && atual.getBoolean("excluindo") != true) {
                    "A unidade não está disponível para edição."
                }
                tx.update(ref, campos)
                null
            }.await()
        }
    }

    suspend fun salvarPao(pao: PaoDeQueijo) {
        val novo = pao.idPaoDeQueijo.isEmpty()
        val ref = if (novo) paes.document() else paes.document(pao.idPaoDeQueijo)
        val destinoRef = unidades.document(pao.fkIdUnidade)
        banco.runTransaction { tx ->
            val destino = tx.get(destinoRef)
            check(destino.exists() && destino.getBoolean("excluindo") != true) {
                "A unidade selecionada não está disponível."
            }
            val antigo = if (novo) null else tx.get(ref)
            check(novo || antigo?.exists() == true) { "O pão de queijo não existe mais." }
            val origemId = antigo?.getString("fkIdUnidade")
            val movendo = origemId != null && origemId != pao.fkIdUnidade
            val origemRef = if (movendo) unidades.document(requireNotNull(origemId)) else null
            val origem = origemRef?.let { tx.get(it) }
            if (origem != null) {
                check(origem.exists() && origem.getBoolean("excluindo") != true && origem.total() > 0) {
                    "A unidade de origem está indisponível."
                }
            }
            // Todas as leituras devem ocorrer antes das escritas em uma transação.
            if (novo || movendo) tx.update(destinoRef, "quantidadePaes", destino.total() + 1)
            if (origemRef != null && origem != null)
                tx.update(origemRef, "quantidadePaes", origem.total() - 1)
            tx.set(ref, mapOf(
                "idPaoDeQueijo" to ref.id, "nome" to pao.nome, "tipo" to pao.tipo,
                "aroma" to pao.aroma, "aparencia" to pao.aparencia, "formato" to pao.formato,
                "sabor" to pao.sabor, "preco" to pao.preco, "fkIdUnidade" to pao.fkIdUnidade
            ))
            null
        }.await()
    }

    suspend fun excluirPao(id: String) {
        val ref = paes.document(id)
        banco.runTransaction { tx ->
            val produto = tx.get(ref)
            if (produto.exists()) {
                val unidadeRef = unidades.document(requireNotNull(produto.getString("fkIdUnidade")))
                val unidade = tx.get(unidadeRef)
                check(unidade.exists() && unidade.total() > 0) {
                    "Não foi possível confirmar o vínculo do pão de queijo."
                }
                tx.delete(ref)
                tx.update(unidadeRef, "quantidadePaes", unidade.total() - 1)
            }
            null
        }.await()
    }

    suspend fun excluirUnidade(id: String) {
        val ref = unidades.document(id)
        // Bloqueia novos produtos e alterações de vínculo enquanto a exclusão ocorre.
        val existe = banco.runTransaction { tx ->
            val atual = tx.get(ref)
            if (atual.exists()) tx.update(ref, "excluindo", true)
            atual.exists()
        }.await()
        if (!existe) return

        // Se houver interrupção, a unidade fica bloqueada e a exclusão pode ser retomada.
        while (true) {
            val filhos = paes.whereEqualTo("fkIdUnidade", id).limit(100)
                .get(Source.SERVER).await()
            if (filhos.isEmpty) break
            for (doc in filhos.documents) excluirPao(doc.id)
        }
        // O contador é atualizado na mesma transação que o filho. A filial só sai por último.
        banco.runTransaction { tx ->
            val atual = tx.get(ref)
            if (atual.exists()) {
                check(atual.getBoolean("excluindo") == true && atual.total() == 0L) {
                    "A exclusão ainda possui produtos pendentes. Tente novamente."
                }
                tx.delete(ref)
            }
            null
        }.await()
    }
}

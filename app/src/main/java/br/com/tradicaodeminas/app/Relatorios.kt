package br.com.tradicaodeminas.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun TelaRelatorios(dados: DadosProducao) {
    var unidadeMedia by rememberSaveable { mutableStateOf("") }
    val opcoes = dados.unidades.map { it.idUnidade to "${it.cidade} · ${it.idUnidade.takeLast(6)}" }
    val media = dados.precoMedio(unidadeMedia)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Relatórios", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text("Indicadores da produção e qualidade", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Indicador("Unidades no banco", dados.unidades.size.toString(), Modifier.weight(1f))
                    Indicador("Pães no banco", dados.paes.size.toString(), Modifier.weight(1f))
                }
            }
        }
        item {
            Secao("Pães de queijo mais caros") {
                val caros = dados.maisCaros()
                if (caros.isEmpty()) SemDados() else {
                    Text(dinheiro(caros.first().preco), style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    caros.forEach { LinhaPao(it, dados.cidade(it.fkIdUnidade), dinheiro(it.preco)) }
                }
            }
        }
        item {
            Secao("Ranking de sabor") {
                Text("Do maior para o menor", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (dados.paes.isEmpty()) SemDados()
                else dados.porSabor().forEach { LinhaPao(it, dados.cidade(it.fkIdUnidade), "${it.sabor}/5") }
            }
        }
        item {
            Secao("Preço médio por unidade") {
                if (opcoes.isEmpty()) Text("Cadastre uma unidade para calcular a média.")
                else {
                    Seletor("Unidade", opcoes, unidadeMedia, { unidadeMedia = it })
                    if (unidadeMedia.isNotEmpty() && opcoes.none { it.first == unidadeMedia }) {
                        Text("Selecione novamente uma unidade.")
                    } else if (unidadeMedia.isBlank()) {
                        Text("Selecione a unidade que deseja consultar.")
                    } else if (media == null) Text("Esta unidade não possui pães de queijo cadastrados.")
                    else {
                        Text(dinheiro(media), style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text("${dados.paes.count { it.fkIdUnidade == unidadeMedia }} produtos considerados")
                    }
                }
            }
        }
        item {
            Secao("Maior nota de aroma") {
                val aromaticos = dados.maisAromaticos()
                if (aromaticos.isEmpty()) SemDados() else {
                    Text("${aromaticos.first().aroma}/5", style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    aromaticos.forEach { LinhaPao(it, dados.cidade(it.fkIdUnidade), "${it.aroma}/5") }
                }
            }
        }
        item {
            Secao("Unidade com mais produtos de aparência ruim") {
                Text("Considera produtos com nota 1 ou 2.", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                val piores = dados.unidadesComAparenciaRuim()
                if (piores.isEmpty()) Text("Nenhuma unidade possui produtos avaliados com aparência 1 ou 2.")
                else piores.forEach { (unidade, quantidade) ->
                    HorizontalDivider()
                    Text(unidade.cidade, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("$quantidade produtos com aparência ruim", color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold)
                    DadosUnidade(unidade, dados.paes.count { it.fkIdUnidade == unidade.idUnidade })
                }
            }
        }
    }
}

@Composable
private fun Secao(titulo: String, conteudo: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            conteudo()
        }
    }
}

@Composable
private fun LinhaPao(pao: PaoDeQueijo, cidade: String, valor: String) {
    HorizontalDivider()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(pao.nome, fontWeight = FontWeight.SemiBold)
            Text("${pao.tipo} · $cidade", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(valor, Modifier.padding(start = 8.dp), fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun SemDados() {
    Text("Nenhum pão de queijo cadastrado.", color = MaterialTheme.colorScheme.onSurfaceVariant)
}

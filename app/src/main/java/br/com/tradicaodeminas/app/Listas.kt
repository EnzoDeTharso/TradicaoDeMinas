package br.com.tradicaodeminas.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.Locale

private val localBrasil = Locale("pt", "BR")
fun dinheiro(valor: Double): String = NumberFormat.getCurrencyInstance(localBrasil).format(valor)
fun quilogramas(valor: Float): String = NumberFormat.getNumberInstance(localBrasil).apply {
    maximumFractionDigits = 2
}.format(valor) + " kg"

@Composable
fun TelaUnidades(dados: DadosProducao, habilitado: Boolean,
                 editar: (Unidade) -> Unit, excluir: (Unidade) -> Unit) {
    var busca by rememberSaveable { mutableStateOf("") }
    val filtradas = dados.unidades.filter { it.cidade.contains(busca.trim(), ignoreCase = true) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CabecalhoLista("Unidades", "${dados.unidades.size} filiais cadastradas",
                "Produção diária total", quilogramas(dados.unidades.sumOf { it.producaoDiaria.toDouble() }.toFloat()),
                Icons.Filled.Apartment)
        }
        item { Busca("Buscar por cidade", busca, { busca = it }) }
        if (filtradas.isEmpty()) item {
            EstadoVazio(Icons.Filled.Apartment,
                if (dados.unidades.isEmpty()) "Nenhuma unidade cadastrada" else "Nenhuma unidade encontrada",
                if (dados.unidades.isEmpty()) "Toque em Nova unidade para cadastrar a primeira filial." else "Altere o termo de busca.")
        }
        items(filtradas, key = { it.idUnidade }) { unidade ->
            CartaoUnidade(unidade, dados.paes.count { it.fkIdUnidade == unidade.idUnidade },
                habilitado, editar, excluir)
        }
    }
}

@Composable
fun TelaPaes(dados: DadosProducao, habilitado: Boolean, editar: (PaoDeQueijo) -> Unit,
             excluir: (PaoDeQueijo) -> Unit, irUnidades: () -> Unit) {
    var busca by rememberSaveable { mutableStateOf("") }
    val filtrados = dados.paes.filter {
        it.nome.contains(busca.trim(), true) || it.tipo.contains(busca.trim(), true) ||
            dados.cidade(it.fkIdUnidade).contains(busca.trim(), true)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CabecalhoLista("Pães de queijo", "${dados.paes.size} produtos cadastrados",
                "Unidades de produção", dados.unidades.size.toString(), Icons.Filled.BakeryDining)
        }
        item { Busca("Buscar por nome, tipo ou cidade", busca, { busca = it }) }
        if (dados.unidades.none { !it.excluindo }) item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cadastre uma unidade disponível antes de incluir produtos.")
                    OutlinedButton(onClick = irUnidades, enabled = habilitado) { Text("Ir para unidades") }
                }
            }
        }
        if (filtrados.isEmpty()) item {
            EstadoVazio(Icons.Filled.BakeryDining,
                if (dados.paes.isEmpty()) "Nenhum produto cadastrado" else "Nenhum produto encontrado",
                if (dados.paes.isEmpty()) "Os pães de queijo cadastrados aparecerão aqui." else "Altere o termo de busca.")
        }
        items(filtrados, key = { it.idPaoDeQueijo }) { pao ->
            val unidade = dados.unidades.find { it.idUnidade == pao.fkIdUnidade }
            CartaoPao(pao, dados.cidade(pao.fkIdUnidade), habilitado && unidade?.excluindo == false,
                habilitado, editar, excluir)
        }
    }
}

@Composable
private fun CabecalhoLista(titulo: String, subtitulo: String, rotulo: String, valor: String, icone: ImageVector) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(titulo, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text(subtitulo, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(rotulo, style = MaterialTheme.typography.labelLarge)
                    Text(valor, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                Icon(icone, null, modifier = Modifier.size(36.dp))
            }
        }
    }
}

@Composable
private fun Busca(rotulo: String, valor: String, alterar: (String) -> Unit) {
    OutlinedTextField(value = valor, onValueChange = alterar, singleLine = true,
        label = { Text(rotulo) }, leadingIcon = { Icon(Icons.Filled.Search, null) },
        modifier = Modifier.fillMaxWidth())
}

@Composable
private fun EstadoVazio(icone: ImageVector, titulo: String, mensagem: String) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icone, null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
            Text(titulo, fontWeight = FontWeight.Bold)
            Text(mensagem, color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun CartaoUnidade(unidade: Unidade, quantidade: Int, habilitado: Boolean,
                          editar: (Unidade) -> Unit, excluir: (Unidade) -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(unidade.cidade, modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = { editar(unidade) }, enabled = habilitado && !unidade.excluindo) {
                    Icon(Icons.Filled.Edit, "Editar unidade", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { excluir(unidade) }, enabled = habilitado) {
                    Icon(Icons.Filled.DeleteOutline, "Excluir unidade", tint = MaterialTheme.colorScheme.error)
                }
            }
            HorizontalDivider()
            DadosUnidade(unidade, quantidade)
            if (unidade.excluindo) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.WarningAmber, null, tint = MaterialTheme.colorScheme.error)
                    Text("Exclusão pendente. Toque em excluir para retomá-la.",
                        Modifier.padding(start = 8.dp), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun DadosUnidade(unidade: Unidade, quantidade: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Indicador("Funcionários", unidade.funcionarios.toString(), Modifier.weight(1f))
        Indicador("Produção diária", quilogramas(unidade.producaoDiaria), Modifier.weight(1f))
    }
    Text("Pães vinculados: $quantidade", style = MaterialTheme.typography.bodyMedium)
    Text("ID: ${unidade.idUnidade}", style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun CartaoPao(pao: PaoDeQueijo, cidade: String, editarHabilitado: Boolean,
                      excluirHabilitado: Boolean, editar: (PaoDeQueijo) -> Unit,
                      excluir: (PaoDeQueijo) -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(pao.nome, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(pao.tipo, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { editar(pao) }, enabled = editarHabilitado) {
                    Icon(Icons.Filled.Edit, "Editar pão de queijo", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { excluir(pao) }, enabled = excluirHabilitado) {
                    Icon(Icons.Filled.DeleteOutline, "Excluir pão de queijo", tint = MaterialTheme.colorScheme.error)
                }
            }
            Text(dinheiro(pao.preco), style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text("Unidade: $cidade")
            HorizontalDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Indicador("Aroma", "${pao.aroma}/5", Modifier.weight(1f))
                Indicador("Aparência", "${pao.aparencia}/5", Modifier.weight(1f), pao.aparencia <= 2)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Indicador("Formato", "${pao.formato}/5", Modifier.weight(1f))
                Indicador("Sabor", "${pao.sabor}/5", Modifier.weight(1f))
            }
            Text("ID do pão: ${pao.idPaoDeQueijo}", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("ID da unidade: ${pao.fkIdUnidade}", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun Indicador(rotulo: String, valor: String, modifier: Modifier = Modifier, alerta: Boolean = false) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp),
        color = if (alerta) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(rotulo, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, fontWeight = FontWeight.Bold, color = if (alerta) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onSurface)
        }
    }
}

package br.com.tradicaodeminas.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun FormularioUnidade(
    unidade: Unidade,
    habilitado: Boolean,
    cancelar: () -> Unit,
    salvar: (String, String, String) -> Unit
) {
    var cidade by rememberSaveable { mutableStateOf(unidade.cidade) }
    var funcionarios by rememberSaveable { mutableStateOf(unidade.funcionarios.takeIf { it > 0 }?.toString().orEmpty()) }
    var producao by rememberSaveable { mutableStateOf(unidade.producaoDiaria.takeIf { it > 0 }?.toString().orEmpty()) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Unidade de produção", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Preencha os dados da filial. Todos os campos são obrigatórios.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Campo("Cidade da filial", cidade, { cidade = it }, habilitado)
        Campo("Quantidade de funcionários", funcionarios, { funcionarios = it }, habilitado,
            KeyboardType.Number)
        Campo("Produção diária (kg)", producao, { producao = it }, habilitado, KeyboardType.Decimal)
        AcoesFormulario(habilitado, cancelar) { salvar(cidade, funcionarios, producao) }
    }
}

@Composable
fun FormularioPao(
    pao: PaoDeQueijo,
    opcoes: List<Pair<String, String>>,
    habilitado: Boolean,
    cancelar: () -> Unit,
    salvar: (PaoDeQueijo, String) -> Unit
) {
    var nome by rememberSaveable { mutableStateOf(pao.nome) }
    var tipo by rememberSaveable { mutableStateOf(pao.tipo) }
    var preco by rememberSaveable { mutableStateOf(pao.preco.takeIf { it > 0 }?.toString().orEmpty()) }
    var unidade by rememberSaveable { mutableStateOf(pao.fkIdUnidade) }
    var aroma by rememberSaveable { mutableIntStateOf(pao.aroma) }
    var aparencia by rememberSaveable { mutableIntStateOf(pao.aparencia) }
    var formato by rememberSaveable { mutableIntStateOf(pao.formato) }
    var sabor by rememberSaveable { mutableIntStateOf(pao.sabor) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Pão de queijo", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Informações do produto", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Campo("Nome do produto", nome, { nome = it }, habilitado)
        Seletor("Tipo", tiposDePao.map { it to it }, tipo, { tipo = it }, habilitado)
        Campo("Preço (R$)", preco, { preco = it }, habilitado, KeyboardType.Decimal)
        Seletor("Unidade responsável", opcoes, unidade, { unidade = it }, habilitado)
        HorizontalDivider()
        Text("Avaliação sensorial", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Escolha uma nota de 1 (ruim) a 5 (excelente) em cada critério.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Notas("Aroma", aroma, { aroma = it }, habilitado)
        Notas("Aparência agradável", aparencia, { aparencia = it }, habilitado)
        Notas("Formato regular", formato, { formato = it }, habilitado)
        Notas("Sabor", sabor, { sabor = it }, habilitado)
        AcoesFormulario(habilitado, cancelar) {
            salvar(pao.copy(nome = nome, tipo = tipo, aroma = aroma, aparencia = aparencia,
                formato = formato, sabor = sabor, fkIdUnidade = unidade), preco)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun Campo(rotulo: String, valor: String, alterar: (String) -> Unit, habilitado: Boolean,
                  teclado: KeyboardType = KeyboardType.Text) {
    OutlinedTextField(
        value = valor, onValueChange = alterar, label = { Text(rotulo) },
        modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = habilitado,
        keyboardOptions = KeyboardOptions(keyboardType = teclado)
    )
}

@Composable
fun Seletor(rotulo: String, opcoes: List<Pair<String, String>>, selecionado: String,
            selecionar: (String) -> Unit, habilitado: Boolean = true) {
    var aberto by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(rotulo, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(onClick = { aberto = true }, enabled = habilitado && opcoes.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(opcoes.find { it.first == selecionado }?.second ?: "Selecione",
                    modifier = Modifier.weight(1f))
                Icon(Icons.Filled.ArrowDropDown, null)
            }
            DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
                opcoes.forEach { (id, texto) ->
                    DropdownMenuItem(text = { Text(texto) }, onClick = { selecionar(id); aberto = false })
                }
            }
        }
    }
}

@Composable
private fun Notas(rotulo: String, valor: Int, selecionar: (Int) -> Unit, habilitado: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(rotulo, fontWeight = FontWeight.Medium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..5).forEach { nota ->
                FilterChip(
                    selected = nota == valor,
                    onClick = { selecionar(nota) },
                    label = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text(nota.toString()) } },
                    modifier = Modifier.weight(1f),
                    enabled = habilitado
                )
            }
        }
    }
}

@Composable
private fun AcoesFormulario(habilitado: Boolean, cancelar: () -> Unit, salvar: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = cancelar, enabled = habilitado, modifier = Modifier.weight(1f)) { Text("Cancelar") }
        Button(onClick = salvar, enabled = habilitado, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.Save, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp)); Text("Salvar")
        }
    }
}

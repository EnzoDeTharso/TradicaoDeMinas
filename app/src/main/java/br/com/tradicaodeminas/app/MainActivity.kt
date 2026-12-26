package br.com.tradicaodeminas.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

private val Creme = Color(0xFFFFF8EF)
private val Chocolate = Color(0xFF763A20)
private val OuroClaro = Color(0xFFFFE2AD)
private val Verde = Color(0xFF415C38)
private val Esquema = lightColorScheme(
    primary = Chocolate, onPrimary = Color.White,
    primaryContainer = OuroClaro, onPrimaryContainer = Color(0xFF3C210F),
    secondary = Verde, secondaryContainer = Color(0xFFDCEAD2),
    onSecondaryContainer = Color(0xFF23341C),
    tertiary = Color(0xFF8C581C),
    background = Creme, onBackground = Color(0xFF291A13),
    surface = Color(0xFFFFFCF7), onSurface = Color(0xFF291A13),
    surfaceVariant = Color(0xFFF2E5D7), onSurfaceVariant = Color(0xFF57463B),
    outline = Color(0xFF9B877B),
    error = Color(0xFFB3261E)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = Esquema) { Aplicativo() }
        }
    }
}

private enum class Aba(val titulo: String) {
    UNIDADES("Unidades"), PAES("Pães de queijo"), RELATORIOS("Relatórios")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Aplicativo(vm: ProducaoViewModel = viewModel()) {
    var aba by rememberSaveable { mutableStateOf(Aba.UNIDADES.name) }
    var formulario by rememberSaveable { mutableStateOf("") }
    var idEdicao by rememberSaveable { mutableStateOf("") }
    val secao = Aba.valueOf(aba)
    val emFormulario = formulario.isNotEmpty()
    var confirmarUnidade by remember { mutableStateOf<Unidade?>(null) }
    var confirmarPao by remember { mutableStateOf<PaoDeQueijo?>(null) }

    fun fechar() {
        formulario = ""; idEdicao = ""; vm.limparMensagens()
    }
    fun abrir(tipo: String, id: String = "") {
        vm.limparMensagens(); formulario = tipo; idEdicao = id
    }
    BackHandler(emFormulario) { if (!vm.carregando) fechar() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        if (emFormulario) {
                            Text(if (idEdicao.isEmpty()) "Novo cadastro" else "Editar cadastro",
                                fontWeight = FontWeight.Bold)
                        } else {
                            Text("Tradição de Minas", fontWeight = FontWeight.Bold)
                            Text("Gestão de produção", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = {
                    if (emFormulario) IconButton(onClick = { fechar() }, enabled = !vm.carregando) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar")
                    } else Box(Modifier.padding(start = 16.dp, end = 8.dp).size(40.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.BakeryDining, null, tint = MaterialTheme.colorScheme.primary)
                    }
                },
                actions = {
                    if (!emFormulario) IconButton(onClick = { vm.atualizar() }, enabled = !vm.carregando) {
                        Icon(Icons.Filled.Refresh, "Atualizar banco de dados")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            if (!emFormulario) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Aba.entries.forEach { item ->
                    NavigationBarItem(
                        selected = secao == item,
                        onClick = { aba = item.name; vm.limparMensagens() },
                        enabled = !vm.carregando,
                        icon = {
                            Icon(when (item) {
                                Aba.UNIDADES -> Icons.Filled.Apartment
                                Aba.PAES -> Icons.Filled.BakeryDining
                                Aba.RELATORIOS -> Icons.Filled.Analytics
                            }, null)
                        },
                        label = { Text(item.titulo) }
                    )
                }
            }
        },
        floatingActionButton = {
            if (!emFormulario && vm.disponivel && !vm.carregando && secao != Aba.RELATORIOS &&
                (secao == Aba.UNIDADES || vm.dados.opcoesUnidades().isNotEmpty())) {
                ExtendedFloatingActionButton(
                    onClick = { abrir(if (secao == Aba.UNIDADES) "unidade" else "pao") },
                    icon = { Icon(Icons.Filled.Add, null) },
                    text = { Text(if (secao == Aba.UNIDADES) "Nova unidade" else "Novo pão de queijo") }
                )
            }
        }
    ) { margens ->
        Column(Modifier.fillMaxSize().padding(margens)) {
            if (vm.carregando) LinearProgressIndicator(Modifier.fillMaxWidth())
            vm.erro?.let { mensagem ->
                Mensagem(mensagem, true, { vm.limparMensagens() })
            }
            vm.aviso?.let { mensagem ->
                Mensagem(mensagem, false, { vm.limparMensagens() })
            }
            if (!vm.disponivel && !vm.carregando && !emFormulario) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Conecte-se ao Firestore", style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold)
                    Text("As listas e os relatórios dependem de uma conexão com o banco de dados.")
                    Button(onClick = { vm.atualizar() }) {
                        Icon(Icons.Filled.Refresh, null); Spacer(Modifier.width(8.dp)); Text("Tentar novamente")
                    }
                }
            } else if (!vm.disponivel && vm.carregando) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Carregando dados da produção…")
                }
            } else if (emFormulario) {
                key(formulario, idEdicao) {
                    if (formulario == "unidade") {
                        val unidade = vm.dados.unidades.find { it.idUnidade == idEdicao } ?: Unidade()
                        FormularioUnidade(unidade, !vm.carregando && vm.disponivel, { fechar() }) { cidade, funcionarios, producao ->
                            vm.salvarUnidade(idEdicao, cidade, funcionarios, producao) { fechar() }
                        }
                    } else {
                        val pao = vm.dados.paes.find { it.idPaoDeQueijo == idEdicao } ?: PaoDeQueijo()
                        FormularioPao(pao, vm.dados.opcoesUnidades(), !vm.carregando && vm.disponivel, { fechar() }) { novo, preco ->
                            vm.salvarPao(novo.copy(idPaoDeQueijo = idEdicao), preco) { fechar() }
                        }
                    }
                }
            } else {
                when (secao) {
                    Aba.UNIDADES -> TelaUnidades(vm.dados, !vm.carregando,
                        { abrir("unidade", it.idUnidade) }, { confirmarUnidade = it })
                    Aba.PAES -> TelaPaes(vm.dados, !vm.carregando,
                        { abrir("pao", it.idPaoDeQueijo) }, { confirmarPao = it },
                        { aba = Aba.UNIDADES.name })
                    Aba.RELATORIOS -> TelaRelatorios(vm.dados)
                }
            }
        }
    }

    confirmarUnidade?.let { unidade ->
        val qtd = vm.dados.paes.count { it.fkIdUnidade == unidade.idUnidade }
        AlertDialog(
            onDismissRequest = { confirmarUnidade = null },
            title = { Text(if (unidade.excluindo) "Retomar exclusão?" else "Excluir unidade?") },
            text = { Text("${unidade.cidade}: os ${qtd} pães de queijo vinculados serão excluídos antes da unidade. A exclusão é definitiva.") },
            confirmButton = {
                TextButton(onClick = { confirmarUnidade = null; vm.excluirUnidade(unidade.idUnidade) }) {
                    Text("Excluir em cascata", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmarUnidade = null }) { Text("Cancelar") } }
        )
    }
    confirmarPao?.let { pao ->
        AlertDialog(
            onDismissRequest = { confirmarPao = null },
            title = { Text("Excluir pão de queijo?") },
            text = { Text("O produto ${pao.nome} será removido definitivamente.") },
            confirmButton = {
                TextButton(onClick = { confirmarPao = null; vm.excluirPao(pao.idPaoDeQueijo) }) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmarPao = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun Mensagem(texto: String, erro: Boolean, fechar: () -> Unit) {
    Surface(
        color = if (erro) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (erro) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(if (erro) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle, null)
            Text(texto, Modifier.weight(1f).padding(horizontal = 10.dp), style = MaterialTheme.typography.bodySmall)
            IconButton(onClick = fechar) { Icon(Icons.Filled.Close, "Fechar mensagem") }
        }
    }
}

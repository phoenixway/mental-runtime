package ua.mentalruntime.ui.library

import ua.mentalruntime.*
import ua.mentalruntime.Runtime
import ua.mentalruntime.ui.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable internal fun ProtocolEditor(operations: List<Operation>, protocol: Protocol?, save: (Protocol) -> Unit) {
    var name by rememberSaveable { mutableStateOf(protocol?.name ?: "") }
    var chain by rememberSaveable { mutableStateOf(ArrayList(protocol?.operationIds ?: emptyList())) }
    var picking by remember { mutableStateOf(false) }
    fun move(from: Int, to: Int) { chain = ArrayList(chain).apply { add(to, removeAt(from)) } }
    Page {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Назва протоколу") }, singleLine = true)
        Heading("Послідовність операцій")
        if (chain.isEmpty()) Hint("Додайте щонайменше одну операцію.")
        chain.forEachIndexed { i, id ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${i + 1}. ${operations.find { it.id == id }?.name ?: "Невідома операція"}", fontWeight = FontWeight.Medium)
                    Row { TextButton(onClick = { move(i, i - 1) }, enabled = i > 0) { Text("↑ Вище") }; TextButton(onClick = { move(i, i + 1) }, enabled = i < chain.lastIndex) { Text("↓ Нижче") }; Spacer(Modifier.weight(1f)); TextButton(onClick = { chain = ArrayList(chain).apply { removeAt(i) } }) { Text("×") } }
                }
            }
        }
        OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth(), enabled = operations.isNotEmpty()) { Text("+ Додати операцію") }
        FullButton("Зберегти протокол", name.isNotBlank() && chain.isNotEmpty()) { save(Protocol(protocol?.id ?: newId(), name.trim(), chain.toList())) }
    }
    if (picking) AlertDialog(onDismissRequest = { picking = false }, title = { Text("Додати операцію") }, text = {
        Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
            operations.forEach { op -> TextButton(onClick = { chain = ArrayList(chain).apply { add(op.id) }; picking = false }, modifier = Modifier.fillMaxWidth()) { Text(op.name) } }
        }
    }, confirmButton = { TextButton(onClick = { picking = false }) { Text("Закрити") } })
}


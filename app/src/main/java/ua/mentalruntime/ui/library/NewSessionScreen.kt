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

@Composable internal fun NewSession(data: RuntimeData, start: (Protocol, String) -> Unit, manage: () -> Unit) {
    var task by rememberSaveable { mutableStateOf("") }
    var protocolId by rememberSaveable { mutableStateOf("") }
    val selected = data.protocols.find { it.id == protocolId }
    Page {
        Heading("1. Загальне завдання")
        OutlinedTextField(task, { task = it }, Modifier.fillMaxWidth(), label = { Text("Що потрібно вирішити?") }, minLines = 5)
        Heading("2. Ментальний протокол")
        if (data.protocols.isEmpty()) { Hint("Спочатку створіть протокол."); OutlinedButton(onClick = manage) { Text("До протоколів") } }
        data.protocols.forEach { p ->
            OutlinedCard(onClick = { protocolId = p.id }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = protocolId == p.id, onClick = { protocolId = p.id })
                    Column(Modifier.weight(1f)) { Heading(p.name); Hint("${p.operationIds.size} етапів") }
                }
            }
        }
        selected?.let { p -> Hint(p.operationIds.mapNotNull { id -> data.operations.find { it.id == id }?.name }.joinToString(" → ")) }
        FullButton("Почати виконання", selected != null && task.isNotBlank()) { selected?.let { start(it, task) } }
    }
}


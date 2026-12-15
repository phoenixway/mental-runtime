package ua.mentalruntime.ui.library

import ua.mentalruntime.*
import ua.mentalruntime.ui.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable internal fun NewSession(
    data: RuntimeData,
    start: (protocol: Protocol, description: String, title: String, successCriteria: String) -> Unit,
    manage: () -> Unit
) {
    var taskTitle by rememberSaveable { mutableStateOf("") }
    var task by rememberSaveable { mutableStateOf("") }
    var successCriteria by rememberSaveable { mutableStateOf("") }
    var protocolId by rememberSaveable { mutableStateOf("") }
    val selected = data.protocols.find { it.id == protocolId }
    Page {
        Heading("Завдання")
        OutlinedTextField(taskTitle, { taskTitle = it }, Modifier.fillMaxWidth(), label = { Text("Коротка назва") }, singleLine = true)
        OutlinedTextField(task, { task = it }, Modifier.fillMaxWidth(), label = { Text("Повний опис") }, minLines = 5)
        OutlinedTextField(
            successCriteria, { successCriteria = it }, Modifier.fillMaxWidth(),
            label = { Text("Критерії успіху (необов’язково)") },
            supportingText = { Text("За якими ознаками ви оціните результат?") },
            minLines = 2
        )
        Heading("Ментальний протокол")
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
        FullButton("Почати виконання", selected != null && taskTitle.isNotBlank() && task.isNotBlank()) {
            selected?.let { start(it, task, taskTitle, successCriteria) }
        }
    }
}


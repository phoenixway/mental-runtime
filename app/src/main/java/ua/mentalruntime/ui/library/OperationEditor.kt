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

@Composable internal fun OperationEditor(op: Operation?, save: (Operation) -> Unit) {
    var name by rememberSaveable { mutableStateOf(op?.name ?: "") }
    var template by rememberSaveable { mutableStateOf(op?.template ?: Runtime.defaultTemplate) }
    val valid = Runtime.validTemplate(template)
    Page {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Назва") }, singleLine = true)
        OutlinedTextField(template, { template = it }, Modifier.fillMaxWidth(), label = { Text("Шаблон промпта") }, minLines = 10, isError = !valid)
        Hint("Змінні, обов'язкові в шаблоні:")
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            AssistChip(onClick = { template += "\n${Runtime.TASK}" }, label = { Text(Runtime.TASK) })
            Spacer(Modifier.width(8.dp))
            AssistChip(onClick = { template += "\n${Runtime.PREVIOUS}" }, label = { Text(Runtime.PREVIOUS) })
        }
        Hint("Задайте також очікуваний формат виходу. Натискання на змінну додає її в кінець шаблону.")
        if (!valid) Text("Додайте обидві змінні.", color = MaterialTheme.colorScheme.error)
        FullButton("Зберегти операцію", name.isNotBlank() && valid) { save(Operation(op?.id ?: newId(), name.trim(), template)) }
    }
}


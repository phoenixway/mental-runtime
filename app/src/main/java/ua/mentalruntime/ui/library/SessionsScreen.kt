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

@Composable internal fun Sessions(sessions: List<Session>, add: () -> Unit, open: (String) -> Unit, delete: (String) -> Unit) {
    var deleting by remember { mutableStateOf<Session?>(null) }
    Page {
        FullButton("+ Нова сесія", click = add)
        Heading("Мої сесії")
        if (sessions.isEmpty()) Hint("Почніть із завдання та протоколу. Виконавець ШІ може бути будь-яким.")
        sessions.sortedByDescending { it.createdAt }.forEach { s ->
            OutlinedCard(onClick = { open(s.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(s.displayTaskTitle, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Hint(s.protocolName)
                    Text("${s.approvedCount}/${s.stages.size} · ${if (s.complete) "Завершено" else "У роботі"}")
                    LinearProgressIndicator(progress = { s.approvedCount.toFloat() / s.stages.size }, modifier = Modifier.fillMaxWidth())
                    if (s.stages.any { it.dirty }) Hint("Є незатверджені зміни")
                    Row { TextButton(onClick = { open(s.id) }) { Text("Відкрити") }; Spacer(Modifier.weight(1f)); TextButton(onClick = { deleting = s }) { Text("Видалити") } }
                }
            }
        }
    }
    deleting?.let { s -> Confirm("Видалити сесію?", "Усі промпти та артефакти цієї сесії буде видалено.", "Видалити", { deleting = null }) { delete(s.id); deleting = null } }
}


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

@Composable internal fun Protocols(data: RuntimeData, add: () -> Unit, edit: (String) -> Unit, delete: (String) -> Unit) {
    var deleting by remember { mutableStateOf<Protocol?>(null) }
    Page {
        FullButton("+ Новий протокол", click = add)
        Hint("Протокол задає послідовність операцій. Зміни застосовуються до нових сесій.")
        data.protocols.forEach { p ->
            OutlinedCard(onClick = { edit(p.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Heading(p.name)
                    p.operationIds.forEachIndexed { i, id -> Text("${i + 1}. ${data.operations.find { it.id == id }?.name ?: "Невідома операція"}") }
                    Row { TextButton(onClick = { edit(p.id) }) { Text("Редагувати") }; Spacer(Modifier.weight(1f)); TextButton(onClick = { deleting = p }) { Text("Видалити") } }
                }
            }
        }
    }
    deleting?.let { p -> Confirm("Видалити протокол?", "Збережені сесії залишаться.", "Видалити", { deleting = null }) { delete(p.id); deleting = null } }
}


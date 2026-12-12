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

@Composable internal fun Operations(data: RuntimeData, add: () -> Unit, edit: (String) -> Unit, delete: (String) -> Unit) {
    var deleting by remember { mutableStateOf<Operation?>(null) }
    Page {
        FullButton("+ Нова операція", click = add)
        Hint("Операція визначає інструкцію та формат результату. Шаблон не містить даних конкретної сесії.")
        data.operations.forEach { op ->
            val used = data.protocols.count { op.id in it.operationIds }
            OutlinedCard(onClick = { edit(op.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Heading(op.name); Text(op.template, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                    Hint("Протоколів: $used")
                    Row { TextButton(onClick = { edit(op.id) }) { Text("Редагувати") }; Spacer(Modifier.weight(1f)); TextButton(onClick = { deleting = op }, enabled = used == 0) { Text("Видалити") } }
                    if (used > 0) Hint("Щоб видалити, спочатку вилучіть із протоколів.")
                }
            }
        }
    }
    deleting?.let { op -> Confirm("Видалити операцію?", op.name, "Видалити", { deleting = null }) { delete(op.id); deleting = null } }
}


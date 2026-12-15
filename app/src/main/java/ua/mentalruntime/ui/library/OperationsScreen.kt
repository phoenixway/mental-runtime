package ua.mentalruntime.ui.library

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ua.mentalruntime.IdeaVariants
import ua.mentalruntime.Operation
import ua.mentalruntime.RuntimeData
import ua.mentalruntime.ui.*

@Composable internal fun Operations(data: RuntimeData, add: () -> Unit, edit: (String) -> Unit, delete: (String) -> Unit) {
    var deleting by remember { mutableStateOf<Operation?>(null) }
    Page {
        FullButton("+ Нова операція", click = add)
        Hint("Варіанти операції задають інструкції та формат результату.")
        data.operations.forEach { op ->
            val used = data.protocols.count { op.id in it.operationIds }
            OutlinedCard(onClick = { edit(op.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Heading(op.name)
                    Hint("За замовчуванням: ${op.defaultVariant.name}")
                    Text(op.defaultVariant.template, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                    Hint("Варіантів: ${op.variants.size}")
                    if (IdeaVariants.canAdd(op)) Hint("Приклади варіантів доступні в редакторі.")
                    Hint("Протоколів: $used")
                    Row { TextButton(onClick = { edit(op.id) }) { Text("Редагувати") }; Spacer(Modifier.weight(1f)); TextButton(onClick = { deleting = op }, enabled = used == 0) { Text("Видалити") } }
                    if (used > 0) Hint("Щоб видалити, спочатку вилучіть із протоколів.")
                }
            }
        }
    }
    deleting?.let { op -> Confirm("Видалити операцію?", op.name, "Видалити", { deleting = null }) { delete(op.id); deleting = null } }
}


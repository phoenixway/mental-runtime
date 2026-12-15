package ua.mentalruntime.ui.library

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ua.mentalruntime.IdeaVariants
import ua.mentalruntime.Operation
import ua.mentalruntime.OperationVariant
import ua.mentalruntime.Runtime
import ua.mentalruntime.newId
import ua.mentalruntime.ui.Confirm
import ua.mentalruntime.ui.FullButton
import ua.mentalruntime.ui.Heading
import ua.mentalruntime.ui.Hint

private val variantListSaver = listSaver<List<OperationVariant>, String>(
    save = { variants -> variants.flatMap { listOf(it.id, it.name, it.description, it.template) } },
    restore = { values ->
        values.chunked(4).map { (id, name, description, template) ->
            OperationVariant(id, name, description, template)
        }
    }
)

@Composable internal fun OperationEditor(op: Operation?, onBack: () -> Unit, save: (Operation) -> Unit) {
    val operationId = rememberSaveable { op?.id ?: newId() }
    var name by rememberSaveable { mutableStateOf(op?.name.orEmpty()) }
    var variants by rememberSaveable(stateSaver = variantListSaver) {
        mutableStateOf(op?.variants ?: listOf(OperationVariant(name = "Основний", template = Runtime.defaultTemplate)))
    }
    var defaultId by rememberSaveable { mutableStateOf(op?.defaultVariantId ?: variants.first().id) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<OperationVariant?>(null) }

    fun move(from: Int, to: Int) {
        variants = variants.toMutableList().apply { add(to, removeAt(from)) }
    }

    val targetId = editingId
    if (targetId != null) {
        key(targetId) {
            VariantEditor(targetId, variants.find { it.id == targetId }, onBack = { editingId = null }) { updated ->
                variants = if (variants.any { it.id == updated.id }) {
                    variants.map { if (it.id == updated.id) updated else it }
                } else {
                    variants + updated
                }
                editingId = null
            }
        }
        return
    }

    val draft = Operation(operationId, name, variants, defaultId)
    val invalidVariant = variants.firstOrNull { it.name.isBlank() || !Runtime.validTemplate(it.template) }
    OperationEditorPage("Редактор операції", onBack) {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Назва операції") }, singleLine = true)
        Heading("Варіанти")
        variants.forEachIndexed { index, variant ->
            key(variant.id) {
                VariantRow(
                    variant = variant,
                    isDefault = variant.id == defaultId,
                    onEdit = { editingId = variant.id },
                    onDefault = { defaultId = variant.id },
                    onDuplicate = {
                        val copyName = "${variant.name} (копія)"
                        val uniqueName = generateSequence(1) { it + 1 }
                            .map { if (it == 1) copyName else "$copyName $it" }
                            .first { candidate -> variants.none { it.name == candidate } }
                        variants = variants.toMutableList().apply {
                            add(index + 1, variant.copy(id = newId(), name = uniqueName))
                        }
                    },
                    onMoveUp = if (index > 0) ({ move(index, index - 1) }) else null,
                    onMoveDown = if (index < variants.lastIndex) ({ move(index, index + 1) }) else null,
                    onDelete = if (variants.size > 1) ({ deleting = variant }) else null
                )
            }
        }
        OutlinedButton(onClick = { editingId = newId() }, modifier = Modifier.fillMaxWidth()) { Text("+ Новий варіант") }
        if (IdeaVariants.canAdd(draft)) {
            OutlinedButton(onClick = { variants = IdeaVariants.addTo(draft).variants }, modifier = Modifier.fillMaxWidth()) {
                Text("Додати приклади варіантів")
            }
        }
        if (invalidVariant != null) {
            val label = invalidVariant.name.ifBlank { "Варіант без назви" }
            val error = if (invalidVariant.name.isBlank()) "Вкажіть назву варіанта." else templateError(invalidVariant.template)
            Text("$label. $error", color = MaterialTheme.colorScheme.error)
        }
        FullButton("Зберегти операцію", name.isNotBlank() && invalidVariant == null) {
            save(draft.copy(name = name.trim()))
        }
    }

    deleting?.let { variant ->
        Confirm("Видалити варіант?", variant.name, "Видалити", { deleting = null }) {
            variants = variants.filterNot { it.id == variant.id }
            if (defaultId == variant.id) defaultId = variants.first().id
            deleting = null
        }
    }
}

@Composable private fun VariantRow(
    variant: OperationVariant,
    isDefault: Boolean,
    onEdit: () -> Unit,
    onDefault: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    var menu by remember { mutableStateOf(false) }
    OutlinedCard(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Heading(variant.name.ifBlank { "Варіант без назви" })
                if (isDefault) Hint("За замовчуванням")
                if (variant.description.isNotBlank()) {
                    Text(variant.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Дії з варіантом «${variant.name}»") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    fun itemAction(action: (() -> Unit)?) {
                        menu = false
                        action?.invoke()
                    }
                    DropdownMenuItem(text = { Text("Редагувати") }, onClick = { itemAction(onEdit) })
                    DropdownMenuItem(text = { Text("Зробити типовим") }, enabled = !isDefault, onClick = { itemAction(onDefault) })
                    DropdownMenuItem(text = { Text("Дублювати") }, onClick = { itemAction(onDuplicate) })
                    DropdownMenuItem(text = { Text("Перемістити вгору") }, enabled = onMoveUp != null, onClick = { itemAction(onMoveUp) })
                    DropdownMenuItem(text = { Text("Перемістити вниз") }, enabled = onMoveDown != null, onClick = { itemAction(onMoveDown) })
                    DropdownMenuItem(text = { Text("Видалити") }, enabled = onDelete != null, onClick = { itemAction(onDelete) })
                }
            }
        }
    }
}

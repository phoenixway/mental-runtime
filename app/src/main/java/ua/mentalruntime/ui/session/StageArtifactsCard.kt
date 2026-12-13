package ua.mentalruntime.ui.session

import ua.mentalruntime.ui.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable internal fun StageArtifactsCard(
    artifacts: List<String>, expanded: Boolean, toggle: () -> Unit,
    onAdd: () -> Unit, onPaste: () -> Unit, onEdit: (Int) -> Unit,
    onPreview: (Int) -> Unit, onCopy: (Int) -> Unit, onDelete: (Int) -> Unit
) {
    CollapsibleCard(title = "2. Артефакти", icon = Icons.Outlined.Layers, expanded = expanded,
        toggle = toggle, summary = "Кількість: ${artifacts.size}") {
        artifacts.forEachIndexed { i, value ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Артефакт ${i + 1}", style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = { onCopy(i) }) { Icon(Icons.Outlined.ContentCopy, "Копіювати артефакт ${i + 1}") }
                IconButton(onClick = { onDelete(i) }) { Icon(Icons.Outlined.DeleteOutline, "Видалити артефакт ${i + 1}") }
            }
            TextPreview(value, { onEdit(i) })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { onEdit(i) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Редагувати")
                }
                OutlinedIconButton(onClick = { onPreview(i) }) { Icon(Icons.Outlined.OpenInFull, "Переглянути артефакт ${i + 1}") }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        GradientAction("Додати артефакт", onAdd, Modifier.fillMaxWidth(), icon = Icons.Outlined.Add)
        OutlinedButton(onClick = onPaste, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.ContentPaste, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Додати з буфера")
        }
    }
}

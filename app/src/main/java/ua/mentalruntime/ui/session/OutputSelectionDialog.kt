package ua.mentalruntime.ui.session

import ua.mentalruntime.Stage
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable internal fun OutputSelectionDialog(stage: Stage, onClose: () -> Unit, onSave: (Set<String>) -> Unit) {
    var selected by remember { mutableStateOf(stage.outputs.map { it.id }.toSet()) }
    AlertDialog(onDismissRequest = onClose, title = { Text("Вихідні артефакти") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Лише вибрані результати передаються далі. Решта зберігаються в історії етапу.")
            Row { TextButton(onClick = { selected = stage.draftArtifacts.map { it.id }.toSet() }) { Text("Усі") }; TextButton(onClick = { selected = emptySet() }) { Text("Жодного") } }
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                stage.draftArtifacts.forEachIndexed { i, artifact ->
                    Row(Modifier.fillMaxWidth().clickable { selected = if (artifact.id in selected) selected - artifact.id else selected + artifact.id }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(artifact.id in selected, { checked -> selected = if (checked) selected + artifact.id else selected - artifact.id })
                        Column(Modifier.weight(1f)) {
                            Text(artifact.displayTitle(i))
                            Text(artifact.metadata.sourceLabel(), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Text("Вибрано: ${selected.size} з ${stage.draftArtifacts.size}")
        }
    }, confirmButton = { TextButton(onClick = { onSave(selected) }) { Text("Зберегти") } }, dismissButton = { TextButton(onClick = onClose) { Text("Скасувати") } })
}

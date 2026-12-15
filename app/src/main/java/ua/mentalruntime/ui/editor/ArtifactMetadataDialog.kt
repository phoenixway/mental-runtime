package ua.mentalruntime.ui.editor

import ua.mentalruntime.ArtifactMetadata
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable internal fun ArtifactMetadataDialog(
    initial: ArtifactMetadata, onDismiss: () -> Unit, artifactVariant: String?, onApply: (ArtifactMetadata) -> Unit
) {
    var title by rememberSaveable { mutableStateOf(initial.title) }
    var executor by rememberSaveable { mutableStateOf(initial.executor) }
    var model by rememberSaveable { mutableStateOf(initial.model) }
    var comment by rememberSaveable { mutableStateOf(initial.comment) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Метадані артефакту") }, text = {
        Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!artifactVariant.isNullOrBlank()) {
                Text("Варіант: $artifactVariant", style = MaterialTheme.typography.bodyMedium)
            }
            Text("Усі поля необов’язкові.", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Назва") }, singleLine = true)
            OutlinedTextField(executor, { executor = it }, Modifier.fillMaxWidth(), label = { Text("Виконавець") }, placeholder = { Text("ChatGPT, Gemini, людина…") }, singleLine = true)
            OutlinedTextField(model, { model = it }, Modifier.fillMaxWidth(), label = { Text("Модель ШІ") }, singleLine = true)
            OutlinedTextField(comment, { comment = it }, Modifier.fillMaxWidth(), label = { Text("Коментар") }, minLines = 2, maxLines = 6)
        }
    }, confirmButton = { TextButton(onClick = { onApply(ArtifactMetadata(title, executor, model, comment).normalized()) }) { Text("Застосувати") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Скасувати") } })
}

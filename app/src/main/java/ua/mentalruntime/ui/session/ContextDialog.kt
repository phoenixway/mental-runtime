package ua.mentalruntime.ui.session

import ua.mentalruntime.ArtifactContext
import ua.mentalruntime.ArtifactRef
import ua.mentalruntime.Session
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Selection is a transaction: closing this dialog leaves prompt and selection unchanged. */
@Composable internal fun ContextDialog(
    session: Session,
    selection: Set<ArtifactRef>,
    onSelection: (Set<ArtifactRef>) -> Unit,
    onClose: () -> Unit,
    onRebuild: () -> Unit
) {
    val available = ArtifactContext.available(session, session.current)
    val allRefs = available.map { it.ref }.toSet()
    val selected = available.filter { it.ref in selection }
    val chars = ArtifactContext.markdown(session, session.current, selected.map { it.ref }).length
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Контекст промпта") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${selected.size} із ${available.size} артефактів · ${if (selected.isEmpty()) 0 else chars} символів", fontWeight = FontWeight.SemiBold)
                Text("Загальне завдання додається завжди.", style = MaterialTheme.typography.bodySmall)
                if (available.isEmpty()) {
                    Text("Попередніх затверджених артефактів немає.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { onSelection(allRefs) }, enabled = selection != allRefs, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text("Вибрати всі") }
                        TextButton(onClick = { onSelection(emptySet()) }, enabled = selection.isNotEmpty(), modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text("Зняти всі") }
                    }
                    HorizontalDivider()
                    Column(Modifier.weight(1f, fill = false).heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        available.groupBy { it.ref.stageIndex }.forEach { (i, artifacts) ->
                            val group = artifacts.map { it.ref }.toSet()
                            val count = group.count { it in selection }
                            val state = when (count) { 0 -> ToggleableState.Off; group.size -> ToggleableState.On; else -> ToggleableState.Indeterminate }
                            fun toggleGroup() = onSelection(if (count == group.size) selection - group else selection + group)
                            Row(Modifier.fillMaxWidth().clickable { toggleGroup() }, verticalAlignment = Alignment.CenterVertically) {
                                TriStateCheckbox(state, onClick = { toggleGroup() })
                                Text("${i + 1}. ${session.stages[i].operation.name} ($count/${group.size})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            }
                            artifacts.forEach { input ->
                                val artifact = input.artifact
                                val checked = input.ref in selection
                                fun toggle() = onSelection(if (checked) selection - input.ref else selection + input.ref)
                                Row(Modifier.fillMaxWidth().padding(start = 12.dp).clickable { toggle() }, verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked, onCheckedChange = { toggle() })
                                    Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                                        Text(artifact.displayTitle(input.ordinal), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        val source = artifact.metadata.sourceLabel()
                                        if (source.isNotBlank()) Text(source, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Text(artifact.text, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
                Text("Перебудова замінить поточний фінальний промпт, включно з ручними правками. Артефакти не зміняться.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onRebuild) { Text("Перебудувати") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Скасувати") } }
    )
}

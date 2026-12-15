package ua.mentalruntime.ui.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ua.mentalruntime.Artifact
import ua.mentalruntime.INITIAL_ROUND
import ua.mentalruntime.Stage

private const val ARTIFACT_PREVIEW_COUNT = 3

@Composable internal fun StageArtifactsCard(
    stage: Stage, expanded: Boolean, toggle: () -> Unit,
    showAll: Boolean, onToggleAll: () -> Unit,
    onAdd: () -> Unit, onPaste: () -> Unit, onEdit: (Int) -> Unit, onOutputs: () -> Unit
) {
    val artifacts = stage.draftArtifacts
    val outputIds = stage.outputs.map { it.id }.toSet()
    val colors = MaterialTheme.colorScheme
    CollapsibleCard(
        title = "Артефакти", icon = Icons.Outlined.Layers, expanded = expanded, toggle = toggle,
        summary = if (artifacts.isEmpty()) null else "Вихідних: ${outputIds.size} з ${artifacts.size}"
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                if (artifacts.isEmpty()) {
                    Text("Немає артефактів", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                } else {
                    TextButton(onClick = onOutputs, contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Text("Вибрати вихідні")
                    }
                }
            }
            IconButton(onClick = onAdd) { Icon(Icons.Outlined.Add, "Створити артефакт", tint = colors.primary) }
            IconButton(onClick = onPaste) { Icon(Icons.Outlined.ContentPaste, "Додати з буфера", tint = colors.primary) }
        }
        if (artifacts.isNotEmpty()) {
            val first = if (showAll) 0 else (artifacts.size - ARTIFACT_PREVIEW_COUNT).coerceAtLeast(0)
            val roundNumbers = stage.rounds.mapIndexed { index, round -> round.id to index + 2 }.toMap()
            Surface(
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                color = colors.surface, border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Column {
                    for (index in first..artifacts.lastIndex) {
                        val artifact = artifacts[index]
                        val roundNumber = if (artifact.roundId == INITIAL_ROUND) 1 else roundNumbers[artifact.roundId]
                        val status = if (artifact.id in outputIds) "Вихідний" else "Внутрішній"
                        key(artifact.id) {
                            if (index > first) HorizontalDivider(color = colors.outlineVariant)
                            ArtifactRow(artifact, index, roundNumber, status) { onEdit(index) }
                        }
                    }
                }
            }
            if (artifacts.size > ARTIFACT_PREVIEW_COUNT) {
                TextButton(onClick = onToggleAll, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(if (showAll) "Показати останні $ARTIFACT_PREVIEW_COUNT" else "Показати всі (${artifacts.size})")
                }
            }
        }
    }
}

@Composable private fun ArtifactRow(artifact: Artifact, index: Int, roundNumber: Int?, status: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClickLabel = "Відкрити артефакт", onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Outlined.Description, null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(artifact.displayTitle(index), style = MaterialTheme.typography.titleSmall,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(listOfNotNull(roundNumber?.let { "Раунд $it" }, status, artifact.metadata.sourceLabel().takeIf { it.isNotBlank() })
                .joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

package ua.mentalruntime.ui.session

import ua.mentalruntime.Artifact
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable internal fun StageArtifactsCard(
    artifacts: List<Artifact>, expanded: Boolean, toggle: () -> Unit,
    onAdd: () -> Unit, onPaste: () -> Unit, onEdit: (Int) -> Unit
) {
    CollapsibleCard(title = "2. Артефакти (${artifacts.size})", icon = Icons.Outlined.Layers,
        expanded = expanded, toggle = toggle) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            // Fixed add/paste actions remain reachable even with a long attachment strip.
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (artifacts.isEmpty()) Text("Немає артефактів", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                artifacts.forEachIndexed { i, artifact -> key(artifact.id) {
                    ArtifactTile(artifact, i) { onEdit(i) }
                } }
            }
            ArtifactQuickAction(Icons.Outlined.Add, "Створити артефакт", onAdd)
            ArtifactQuickAction(Icons.Outlined.ContentPaste, "Додати з буфера", onPaste)
        }
    }
}

@Composable internal fun ArtifactTile(artifact: Artifact, index: Int, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(onClick = onClick, modifier = Modifier.width(132.dp).height(64.dp),
        shape = RoundedCornerShape(12.dp), color = c.surface, border = BorderStroke(1.dp, c.outlineVariant)) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(Icons.Outlined.Description, null, tint = c.primary, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f)) {
                Text(artifact.displayTitle(index), fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                val source = artifact.metadata.sourceLabel()
                if (source.isNotBlank()) Text(source, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, color = c.onSurfaceVariant)
            }
        }
    }
}

@Composable private fun ArtifactQuickAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    OutlinedIconButton(onClick = onClick, modifier = Modifier.size(48.dp), shape = RoundedCornerShape(12.dp)) {
        Icon(icon, label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
    }
}

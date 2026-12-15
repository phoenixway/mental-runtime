package ua.mentalruntime.ui.session

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable internal fun SessionCard(content: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.verticalGradient(listOf(c.surfaceVariant, c.surface)))
        .border(1.dp, c.outlineVariant, RoundedCornerShape(16.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable internal fun CollapsibleCard(
    title: String, icon: ImageVector, expanded: Boolean, toggle: () -> Unit,
    summary: String? = null, headerAction: (@Composable () -> Unit)? = null,
    headerContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = MaterialTheme.colorScheme
    SessionCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClickLabel = if (expanded) "Згорнути" else "Розгорнути", onClick = toggle)
                    .semantics { stateDescription = if (expanded) "Розгорнуто" else "Згорнуто" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, null, tint = c.primary, modifier = Modifier.size(24.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    if (summary != null) Text(summary, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                }
                Icon(if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown, null)
            }
            headerAction?.invoke()
        }
        headerContent?.invoke()
        if (expanded) {
            HorizontalDivider(color = c.outlineVariant)
            content()
        }
    }
}

@Composable private fun PromptPreview(value: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().heightIn(min = 68.dp).clip(RoundedCornerShape(11.dp)).background(c.surface)
        .border(1.dp, c.outlineVariant, RoundedCornerShape(11.dp))
        .clickable(role = Role.Button, onClickLabel = "Редагувати промпт", onClick = onClick).padding(12.dp)) {
        Text(value.ifBlank { "Промпт ще не сформовано" }, color = if (value.isBlank()) c.onSurfaceVariant else c.onSurface,
            style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
    }
}

@Composable internal fun CurrentOperationCard(value: String, expanded: Boolean, toggle: () -> Unit,
    onEdit: () -> Unit, onPreview: () -> Unit, onCopy: () -> Unit, onShare: () -> Unit,
    selectedCount: Int, onContext: () -> Unit, roundTitle: String,
    variantControl: (@Composable () -> Unit)?,
    roundControls: @Composable ColumnScope.() -> Unit) {
    CollapsibleCard(title = "Поточна операція", icon = Icons.Outlined.Description, expanded = expanded, toggle = toggle, summary = roundTitle,
        headerContent = if (expanded) null else variantControl,
        headerAction = { IconButton(onClick = onCopy, enabled = value.isNotBlank()) { Icon(Icons.Outlined.ContentCopy, "Копіювати промпт") } }) {
        roundControls()
        variantControl?.invoke()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Промпт", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = onContext) { Text("Контекст ($selectedCount)") }
        }
        PromptPreview(value, onEdit)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(onClick = onEdit, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) {
                Icon(Icons.Outlined.Edit, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Редагувати")
            }
            IconButton(onClick = onPreview) { Icon(Icons.Outlined.OpenInFull, "Промпт на весь екран") }
            IconButton(onClick = onShare, enabled = value.isNotBlank()) { Icon(Icons.Outlined.Share, "Поширити промпт") }
        }
    }
}

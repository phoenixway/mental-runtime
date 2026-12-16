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

@Composable internal fun CurrentOperationCard(value: String, expanded: Boolean, toggle: () -> Unit,
    onPreview: () -> Unit, onCopy: () -> Unit, onShare: () -> Unit,
    selectedCount: Int, onContext: () -> Unit, roundTitle: String, roundNumber: Int,
    variantName: String, variantControl: (@Composable () -> Unit)?,
    onExecutors: () -> Unit, roundControls: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    CollapsibleCard(title = "Поточна операція", icon = Icons.Outlined.Description, expanded = expanded, toggle = toggle,
        summary = if (expanded) null else "Раунд $roundNumber · $roundTitle\n$variantName · Контекст: $selectedCount",
        headerAction = {
            if (!expanded) IconButton(onClick = onCopy, enabled = value.isNotBlank()) { Icon(Icons.Outlined.ContentCopy, "Копіювати промпт") }
            else Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Меню операції") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text("Поширити промпт") }, leadingIcon = { Icon(Icons.Outlined.Share, null) },
                        enabled = value.isNotBlank(), onClick = { menu = false; onShare() })
                }
            }
        }) {
        roundControls()
        Text(roundTitle, style = MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                if (variantControl != null) variantControl()
                else Surface(shape = RoundedCornerShape(8.dp), color = c.secondaryContainer) {
                    Text(variantName, Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium, color = c.onSecondaryContainer)
                }
            }
            AssistChip(onClick = onContext, label = { Text("Контекст ($selectedCount)") },
                leadingIcon = { Icon(Icons.Outlined.Layers, null, Modifier.size(18.dp)) })
        }
        // The full-screen Markdown editor is the only prompt viewer. No inline excerpt.
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.surface)
            .border(1.dp, c.outlineVariant, RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = Role.Button,
                onClickLabel = "Відкрити промпт на весь екран", onClick = onPreview),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Description, null, tint = c.primary)
                Column(Modifier.weight(1f)) {
                    Text("Промпт", style = MaterialTheme.typography.titleSmall)
                    Text("Перегляд і редагування", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                }
                Icon(Icons.Outlined.OpenInFull, null, tint = c.primary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onCopy, enabled = value.isNotBlank()) { Icon(Icons.Outlined.ContentCopy, "Копіювати промпт", tint = if (value.isNotBlank()) c.primary else c.onSurface.copy(alpha = 0.38f)) }
        }
        HorizontalDivider(color = c.outlineVariant)
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onExecutors),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Memory, null, tint = c.primary)
            Column(Modifier.weight(1f)) {
                Text("Виконавці", style = MaterialTheme.typography.titleSmall)
                Text("Профілі та параметри моделей", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            }
            Icon(Icons.Outlined.ChevronRight, null)
        }
    }
}

package ua.mentalruntime.ui.session

import ua.mentalruntime.ui.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable internal fun SessionCard(content: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.verticalGradient(listOf(c.surfaceVariant, c.surface)))
        .border(1.dp, c.outlineVariant, RoundedCornerShape(16.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable internal fun TaskCard(task: String, expanded: Boolean, toggle: () -> Unit) {
    CollapsibleCard(title = "Загальне завдання", icon = Icons.Outlined.MyLocation, expanded = expanded, toggle = toggle) {
        Text(task, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable internal fun CollapsibleCard(
    title: String, icon: ImageVector, expanded: Boolean, toggle: () -> Unit,
    summary: String? = null, headerAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = MaterialTheme.colorScheme
    SessionCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).heightIn(min = 48.dp).clickable(onClick = toggle), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = c.primary, modifier = Modifier.size(27.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    if (summary != null) Hint(summary)
                }
                Icon(if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    if (expanded) "Згорнути" else "Розгорнути", modifier = Modifier.size(24.dp))
            }
            headerAction?.invoke()
        }
        if (expanded) {
            HorizontalDivider(color = c.outlineVariant)
            content()
        }
    }
}

@Composable internal fun TextPreview(value: String, onClick: () -> Unit, placeholder: String = "Немає тексту") {
    val c = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().heightIn(min = 68.dp).clip(RoundedCornerShape(11.dp)).background(c.surface)
        .border(1.dp, c.outline, RoundedCornerShape(11.dp)).clickable(onClick = onClick).padding(12.dp)) {
        Text(value.ifBlank { placeholder }, color = if (value.isBlank()) c.onSurfaceVariant else c.onSurface,
            style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
    }
}

@Composable internal fun PromptCard(value: String, expanded: Boolean, toggle: () -> Unit,
    onEdit: () -> Unit, onPreview: () -> Unit, onCopy: () -> Unit, onShare: () -> Unit,
    selectedCount: Int, onContext: () -> Unit, roundTitle: String, roundControls: @Composable ColumnScope.() -> Unit) {
    CollapsibleCard(title = "1. Вхідний промпт", icon = Icons.Outlined.Description, expanded = expanded, toggle = toggle, summary = roundTitle,
        headerAction = { IconButton(onClick = onCopy, enabled = value.isNotBlank()) { Icon(Icons.Outlined.ContentCopy, "Копіювати промпт") } }) {
        roundControls()
        TextPreview(value, onEdit, "Промпт ще не сформовано")
        TextButton(onClick = onContext, contentPadding = PaddingValues(horizontal = 4.dp)) {
            Icon(Icons.Outlined.Layers, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Контекст ($selectedCount)")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            GradientAction("Редагувати", onEdit, Modifier.weight(1f), icon = Icons.Outlined.Edit)
            OutlinedIconButton(onClick = onPreview) { Icon(Icons.Outlined.OpenInFull, "На весь екран") }
            OutlinedIconButton(onClick = onShare, enabled = value.isNotBlank()) { Icon(Icons.Outlined.Share, "Поширити промпт") }
        }
    }
}

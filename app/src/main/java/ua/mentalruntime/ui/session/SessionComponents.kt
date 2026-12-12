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
    val c = MaterialTheme.colorScheme
    SessionCard {
        Row(Modifier.fillMaxWidth().clickable(onClick = toggle), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.MyLocation, null, tint = c.primary, modifier = Modifier.size(30.dp)); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text("Загальне завдання", fontWeight = FontWeight.SemiBold, fontSize = 17.sp); Hint(if (expanded) "Приховати" else "Показати завдання") }
            Icon(if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown, if (expanded) "Приховати" else "Розгорнути")
        }
        if (expanded) { HorizontalDivider(color = c.outlineVariant); Text(task, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable internal fun EditorCard(title: String, subtitle: String, value: String, placeholder: String, icon: ImageVector,
    onEdit: () -> Unit, onPreview: () -> Unit, thirdIcon: ImageVector, thirdDescription: String, onThird: () -> Unit,
    thirdLabel: String? = null, thirdEnabled: Boolean = true, taller: Boolean = false) {
    val c = MaterialTheme.colorScheme
    SessionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = c.primary, modifier = Modifier.size(29.dp)); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) { Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold); Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant) }
            OutlinedIconButton(onClick = onPreview, modifier = Modifier.size(43.dp), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, c.outline)) { Icon(Icons.Outlined.OpenInFull, "На весь екран", modifier = Modifier.size(19.dp)) }
        }
        Box(Modifier.fillMaxWidth().heightIn(min = if (taller) 116.dp else 94.dp).clip(RoundedCornerShape(11.dp)).background(c.surface).border(1.dp, c.outline, RoundedCornerShape(11.dp)).clickable(onClick = onEdit).padding(12.dp)) {
            Text(value.ifBlank { placeholder }, color = if (value.isBlank()) c.onSurfaceVariant else c.onSurface, style = MaterialTheme.typography.bodyMedium, maxLines = if (taller) 6 else 4, overflow = TextOverflow.Ellipsis)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            GradientAction("Редагувати", onEdit, Modifier.weight(1.1f), icon = Icons.Outlined.Edit)
            CompactOutline("На весь екран", Icons.Outlined.OpenInFull, onPreview, Modifier.weight(1f))
            if (thirdLabel == null) OutlinedIconButton(onClick = onThird, enabled = thirdEnabled, modifier = Modifier.size(44.dp), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, c.outline)) { Icon(thirdIcon, thirdDescription, modifier = Modifier.size(20.dp)) }
            else CompactOutline(thirdLabel, thirdIcon, onThird, Modifier.weight(1f), thirdEnabled)
        }
    }
}

@Composable private fun CompactOutline(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = MaterialTheme.colorScheme
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, c.outline), contentPadding = PaddingValues(horizontal = 5.dp, vertical = 4.dp)) {
        Icon(icon, null, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(3.dp)); Text(text, fontSize = 10.sp, lineHeight = 12.sp, textAlign = TextAlign.Center, maxLines = 2)
    }
}

package ua.mentalruntime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal data class NavItem(val label: String, val icon: ImageVector)

@Composable internal fun RuntimeBottomBar(items: List<NavItem>, selected: Int, onSelect: (Int) -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(13.dp)
    Surface(color = c.background) {
        Column(Modifier.fillMaxWidth()) {
            HorizontalDivider(color = c.outlineVariant)
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 10.dp, vertical = 6.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                items.forEachIndexed { i, item ->
                    val active = selected == i
                    val tint = if (active) c.primary else c.onSurface
                    val fill = if (active) Brush.verticalGradient(listOf(c.primaryContainer, c.surfaceVariant)) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    Column(Modifier.weight(1f).heightIn(min = 62.dp).clip(shape).background(fill)
                        .then(if (active) Modifier.border(1.dp, c.outlineVariant, shape) else Modifier)
                        .selectable(selected = active, onClick = { onSelect(i) }, role = Role.Tab).padding(horizontal = 2.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(25.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(item.label, color = tint, fontSize = 11.sp, lineHeight = 13.sp, textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
            }
        }
    }
}

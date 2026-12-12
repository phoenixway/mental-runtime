package ua.mentalruntime.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable internal fun GradientAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null, trailing: ImageVector? = null, prominent: Boolean = false) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(26.dp)
    val fill = if (enabled) Brush.linearGradient(listOf(AccentLight, AccentMiddle, AccentDeep)) else Brush.linearGradient(listOf(c.surfaceVariant, c.surfaceVariant))
    val ink = if (enabled) AccentInk else c.onSurfaceVariant.copy(alpha = .55f)
    Row(modifier.heightIn(min = if (prominent) 54.dp else 48.dp).clip(shape).background(fill).border(1.dp, if (enabled) AccentLight.copy(alpha = .55f) else c.outlineVariant, shape)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 9.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { Icon(icon, null, tint = ink, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(5.dp)) }
        Text(text, fontSize = if (prominent) 16.sp else 13.sp, fontWeight = FontWeight.SemiBold, color = ink, textAlign = TextAlign.Center, modifier = Modifier.weight(1f, fill = false), lineHeight = if (prominent) 20.sp else 16.sp)
        if (trailing != null) { Spacer(Modifier.width(5.dp)); Icon(trailing, null, tint = ink, modifier = Modifier.size(20.dp)) }
    }
}


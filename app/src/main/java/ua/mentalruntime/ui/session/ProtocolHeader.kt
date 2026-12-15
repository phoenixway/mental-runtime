package ua.mentalruntime.ui.session

import ua.mentalruntime.*
import ua.mentalruntime.ui.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable internal fun ProtocolHeader(session: Session, onTask: () -> Unit, actions: @Composable RowScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    SessionCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(session.protocolName, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClickLabel = "Прочитати завдання", onClick = onTask),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(session.displayTaskTitle, modifier = Modifier.weight(1f, fill = false), color = colors.primary,
                        style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Outlined.ChevronRight, null, modifier = Modifier.size(18.dp), tint = colors.primary)
                }
            }
            actions()
        }
    }
}

@Composable internal fun CurrentStageCard(session: Session, onStage: (Int) -> Unit) {
    val c = MaterialTheme.colorScheme
    val index = session.current
    SessionCard {
        Column {
            Text("Етап ${index + 1} з ${session.stages.size}", color = c.primary, style = MaterialTheme.typography.labelLarge)
            Text(session.stages[index].operation.name, style = MaterialTheme.typography.titleMedium)
        }
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(c.surfaceVariant)) {
            Box(Modifier.fillMaxWidth((index + 1f) / session.stages.size).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(AccentLight, AccentMiddle, AccentDeep))))
        }
        StageStepper(session, onStage)
    }
}

@Composable private fun StageStepper(session: Session, onStage: (Int) -> Unit) {
    val c = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cell = maxOf(54.dp, maxWidth / session.stages.size.toFloat())
        val scroll = rememberScrollState()
        val cellPx = with(LocalDensity.current) { cell.roundToPx() }
        val viewportPx = with(LocalDensity.current) { maxWidth.roundToPx() }
        LaunchedEffect(session.current, cellPx, viewportPx) { scroll.scrollTo((session.current * cellPx - (viewportPx - cellPx) / 2).coerceIn(0, scroll.maxValue)) }
        Box(Modifier.horizontalScroll(scroll)) {
            Canvas(Modifier.matchParentSize()) {
                val start = cell.toPx() / 2
                val end = size.width - start
                val y = 20.dp.toPx()
                drawLine(c.outlineVariant, Offset(start, y), Offset(end.coerceAtLeast(start), y), strokeWidth = 1.5.dp.toPx())
                drawLine(c.primary, Offset(start, y), Offset(start + session.current * cell.toPx(), y), strokeWidth = 1.5.dp.toPx())
            }
            Row {
                session.stages.forEachIndexed { i, stage ->
                    val active = i == session.current
                    val done = stage.approvedArtifacts != null
                    Column(Modifier.width(cell).clickable(enabled = session.reachable(i)) { onStage(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(if (active) Brush.linearGradient(listOf(AccentLight, AccentDeep)) else Brush.verticalGradient(listOf(c.surfaceVariant, c.surfaceVariant)))
                            .border(1.dp, if (active) AccentLight else if (done) c.primary else c.outline, CircleShape), contentAlignment = Alignment.Center) {
                            Text(if (done && !active) if (stage.dirty) "*" else "✓" else "${i + 1}", color = if (active) AccentInk else if (done) c.primary else c.onSurfaceVariant, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, fontSize = 17.sp)
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(shortName(stage.operation), fontSize = 10.sp, lineHeight = 12.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, color = if (active) c.onSurface else c.onSurfaceVariant, modifier = Modifier.padding(horizontal = 2.dp))
                    }
                }
            }
        }
    }
}
private fun shortName(op: Operation): String = when (op.name) {
    "Уточнення завдання" -> "Мета"
    "Аналіз відомого" -> "Аналіз"
    "Генерація альтернатив" -> "Ідеї"
    "Валідація альтернатив" -> "Валідація"
    "Синтез рішення" -> "Підсумок"
    else -> op.name
}


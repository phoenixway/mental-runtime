package ua.mentalruntime.ui.session

import ua.mentalruntime.*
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

@Composable internal fun ProtocolHeader(session: Session, onStage: (Int) -> Unit, actions: @Composable RowScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    val index = session.current
    SessionCard {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))) {
            Canvas(Modifier.matchParentSize()) {
                val purple = AccentMiddle
                for (i in 0..5) {
                    val path = Path().apply {
                        moveTo(size.width * .40f, size.height * (.93f - i * .035f))
                        cubicTo(size.width * .67f, size.height * 1.05f, size.width * .80f, size.height * (.13f + i * .045f), size.width, size.height * (.12f + i * .11f))
                    }
                    drawPath(path, purple.copy(alpha = .12f + i * .015f), style = Stroke(width = 1.dp.toPx()))
                }
            }
            Row(Modifier.fillMaxWidth().padding(2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(c.primaryContainer, c.surfaceVariant))).border(1.dp, c.outlineVariant, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Layers, null, tint = c.primary, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(session.protocolName, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                actions()
            }
        }
        Text("Етап ${index + 1} з ${session.stages.size}", color = c.primary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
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


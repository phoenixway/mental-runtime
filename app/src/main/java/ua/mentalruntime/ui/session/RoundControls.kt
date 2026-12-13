package ua.mentalruntime.ui.session

import ua.mentalruntime.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable internal fun RoundControls(stage: Stage, onSelect: (String) -> Unit, onNew: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(stage.activeRoundId == INITIAL_ROUND, { onSelect(INITIAL_ROUND) }, label = { Text("1 · Початковий") })
            stage.rounds.forEachIndexed { index, round ->
                FilterChip(stage.activeRoundId == round.id, { onSelect(round.id) }, label = {
                    Text("${index + 2} · ${round.title}", maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 160.dp))
                })
            }
        }
        IconButton(onClick = onNew) { Icon(Icons.Outlined.Add, "Новий раунд") }
    }
}

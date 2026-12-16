package ua.mentalruntime.ui.session

import ua.mentalruntime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable internal fun RoundControls(stage: Stage, onSelect: (String) -> Unit, onNew: () -> Unit) {
    val rounds = listOf(INITIAL_ROUND to "Початковий") + stage.rounds.map { it.id to it.title }
    val activeIndex = rounds.indexOfFirst { it.first == stage.activeRoundId }.coerceAtLeast(0)
    val scroll = rememberLazyListState()
    LaunchedEffect(activeIndex, rounds.size) {
        if (scroll.layoutInfo.visibleItemsInfo.none { it.index == activeIndex }) scroll.scrollToItem(activeIndex)
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Раунди", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(Modifier.weight(1f), state = scroll, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            itemsIndexed(rounds, key = { _, item -> item.first }) { index, round ->
                FilterChip(selected = stage.activeRoundId == round.first, onClick = { onSelect(round.first) },
                    label = { Text("${index + 1}") },
                    modifier = Modifier.semantics { contentDescription = "Раунд ${index + 1}: ${round.second}" })
            }
        }
        IconButton(onClick = onNew) { Icon(Icons.Outlined.Add, "Новий раунд") }
    }
}

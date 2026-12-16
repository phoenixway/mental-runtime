package ua.mentalruntime.ui.session

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ua.mentalruntime.OperationVariant

@Composable
internal fun VariantSelector(
    variants: List<OperationVariant>,
    selected: OperationVariant,
    onSelect: (OperationVariant) -> Unit,
    onNewRound: (() -> Unit)? = null,
    compact: Boolean = false
) {
    if (variants.size <= 1) return

    var expanded by remember { mutableStateOf(false) }
    Box {
        val label: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            Text(if (compact) selected.name else "Варіант: ${selected.name}",
                modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(Icons.Outlined.KeyboardArrowDown, "Вибір варіанта")
        }
        if (compact) {
            FilledTonalButton(onClick = { expanded = true }, modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 10.dp), content = label)
        } else TextButton(
            onClick = { expanded = true },
            modifier = Modifier.heightIn(min = 48.dp),
            contentPadding = PaddingValues(horizontal = 8.dp), content = label
        )
        DropdownMenu(expanded, { expanded = false }) {
            variants.forEach { variant ->
                val current = variant.id == selected.id
                DropdownMenuItem(
                    text = {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            Text(variant.name)
                            if (variant.description.isNotBlank()) {
                                Text(variant.description, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        if (!current) onSelect(variant)
                    },
                    modifier = Modifier.semantics { this.selected = current },
                    trailingIcon = { if (current) Icon(Icons.Outlined.Check, null) }
                )
            }
            if (onNewRound != null) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Новий раунд з іншим варіантом") },
                    leadingIcon = { Icon(Icons.Outlined.Add, null) },
                    onClick = { expanded = false; onNewRound() }
                )
            }
        }
    }
}

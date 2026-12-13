package ua.mentalruntime.ui.session

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*

internal enum class SessionTab(val title: String) {
    RUN("Виконання"), ARTIFACTS("Артефакти сесії"), TEMPLATE("Шаблон"), SETTINGS("Налаштування")
}

@Composable internal fun SessionMenu(tab: SessionTab, onTab: (SessionTab) -> Unit, canShare: Boolean,
    onSharePrompt: () -> Unit, onContext: () -> Unit, onShareSession: () -> Unit, onExit: () -> Unit, onExport: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) { Icon(Icons.Outlined.MoreVert, "Меню сесії") }
        DropdownMenu(expanded, { expanded = false }) {
            listOf(SessionTab.RUN to Icons.Outlined.PlayArrow, SessionTab.ARTIFACTS to Icons.Outlined.Layers,
                SessionTab.TEMPLATE to Icons.Outlined.Dashboard, SessionTab.SETTINGS to Icons.Outlined.Settings).forEach { (destination, icon) ->
                DropdownMenuItem(text = { Text(destination.title) }, leadingIcon = { Icon(icon, null) },
                    trailingIcon = { if (destination == tab) Icon(Icons.Outlined.Check, "Поточний екран") },
                    onClick = { expanded = false; onTab(destination) })
            }
            HorizontalDivider()
            DropdownMenuItem(text = { Text("Поширити промпт") }, enabled = canShare, onClick = { expanded = false; onSharePrompt() })
            DropdownMenuItem(text = { Text("Контекст промпта") }, onClick = { expanded = false; onContext() })
            DropdownMenuItem(text = { Text("Експорт у Markdown (.md)") }, leadingIcon = { Icon(Icons.Outlined.Description, null) }, onClick = { expanded = false; onExport() })
            DropdownMenuItem(text = { Text("Поширити всю сесію") }, onClick = { expanded = false; onShareSession() })
            DropdownMenuItem(text = { Text("До списку сесій") }, onClick = { expanded = false; onExit() })
        }
    }
}

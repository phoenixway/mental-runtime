package ua.mentalruntime.ui.editor

import ua.mentalruntime.ui.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun MarkdownEditorScreen(title: String, initialText: String, initialPreview: Boolean, onClose: () -> Unit, onSave: (String) -> Unit, onCopy: (String) -> Unit, onShare: (String) -> Unit) {
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(initialText)) }
    var preview by rememberSaveable { mutableStateOf(initialPreview) }
    var discard by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme
    fun close() { if (value.text != initialText) discard = true else onClose() }
    BackHandler { close() }
    Scaffold(containerColor = c.background,
        topBar = { TopAppBar(title = { Text(title, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { IconButton(onClick = { close() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } },
            actions = { Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Меню редактора") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text("Копіювати текст") }, onClick = { menu = false; onCopy(value.text) })
                    DropdownMenuItem(text = { Text("Поширити текст") }, onClick = { menu = false; onShare(value.text) })
                }
            } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = c.background)) },
        bottomBar = {
            Surface(color = c.background) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!preview) FormattingBar { action ->
                        val edited = applyMarkdown(value.text, value.selection.start, value.selection.end, action)
                        value = TextFieldValue(edited.text, TextRange(edited.start, edited.end))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { close() }, modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp)) { Text("Скасувати") }
                        GradientAction("Зберегти", { onSave(value.text) }, Modifier.weight(1.1f), icon = Icons.Outlined.Check)
                    }
                }
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp)).background(c.surfaceVariant).border(1.dp, c.outlineVariant, RoundedCornerShape(25.dp)).padding(3.dp).selectableGroup()) {
                EditorToggle(!preview, Icons.Outlined.Edit, "Редагування", Modifier.weight(1f)) { preview = false }
                EditorToggle(preview, Icons.Outlined.Visibility, "Перегляд (Markdown)", Modifier.weight(1.1f)) { preview = true }
            }
            if (preview) {
                Surface(modifier = Modifier.weight(1f).fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = c.surface, border = androidx.compose.foundation.BorderStroke(1.dp, c.outline)) {
                    MarkdownPreview(value.text, Modifier.fillMaxSize().padding(14.dp))
                }
            } else {
                OutlinedTextField(value = value, onValueChange = { value = it }, modifier = Modifier.weight(1f).fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 28.sp),
                    placeholder = { Text("Введіть текст…") }, shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = c.surface, unfocusedContainerColor = c.surface, focusedBorderColor = c.primary, unfocusedBorderColor = c.outline))
            }
        }
    }
    if (discard) Confirm("Відкинути зміни?", "Незбережені зміни редактора буде втрачено.", "Відкинути", { discard = false }) { discard = false; onClose() }
}

@Composable private fun EditorToggle(selected: Boolean, icon: ImageVector, title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val ink = if (selected) AccentInk else c.onSurface
    val shape = RoundedCornerShape(22.dp)
    Row(modifier.heightIn(min = 44.dp).clip(shape).then(if (selected) Modifier.background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(AccentLight, AccentMiddle))) else Modifier)
        .selectable(selected, onClick = onClick, role = Role.Tab).padding(horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Icon(icon, null, tint = ink, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(title, fontSize = 11.sp, color = ink, maxLines = 2, lineHeight = 13.sp)
    }
}

@Composable private fun FormattingBar(onAction: (MarkdownAction) -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surfaceVariant).border(1.dp, c.outlineVariant, RoundedCornerShape(14.dp))
        .horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.SpaceEvenly) {
        listOf("H1" to MarkdownAction.H1, "H2" to MarkdownAction.H2, "H3" to MarkdownAction.H3,
            "B" to MarkdownAction.BOLD, "I" to MarkdownAction.ITALIC, "</>" to MarkdownAction.CODE,
            "•≡" to MarkdownAction.BULLET, "1≡" to MarkdownAction.NUMBERED).forEach { (label, action) ->
            TextButton(onClick = { onAction(action) }, modifier = Modifier.width(43.dp).heightIn(min = 44.dp), contentPadding = PaddingValues(0.dp)) {
                Text(label, color = c.onSurface, fontSize = 15.sp, fontWeight = if (action == MarkdownAction.BOLD) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if (action == MarkdownAction.ITALIC) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal)
            }
        }
    }
}

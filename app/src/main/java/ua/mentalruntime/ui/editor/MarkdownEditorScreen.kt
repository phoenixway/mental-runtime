package ua.mentalruntime.ui.editor

import ua.mentalruntime.ui.*
import ua.mentalruntime.ArtifactMetadata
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.mentalruntime.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun MarkdownEditorScreen(title: String, initialText: String, initialPreview: Boolean, onClose: () -> Unit, onSave: (String, ArtifactMetadata?) -> Unit, onCopy: (String) -> Unit, onShare: (String) -> Unit,
    initialMetadata: ArtifactMetadata? = null, onDelete: (() -> Unit)? = null, artifactVariant: String? = null,
    insertableTokens: List<String> = emptyList(), showTokenCount: Boolean = false, validationMessage: (String) -> String? = { null }) {
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(initialText)) }
    var preview by rememberSaveable { mutableStateOf(initialPreview) }
    var discard by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var metaTitle by rememberSaveable { mutableStateOf(initialMetadata?.title.orEmpty()) }
    var executor by rememberSaveable { mutableStateOf(initialMetadata?.executor.orEmpty()) }
    var model by rememberSaveable { mutableStateOf(initialMetadata?.model.orEmpty()) }
    var comment by rememberSaveable { mutableStateOf(initialMetadata?.comment.orEmpty()) }
    var showMetadata by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    fun metadata() = initialMetadata?.let { ArtifactMetadata(metaTitle, executor, model, comment) }
    val c = MaterialTheme.colorScheme
    val validationError = validationMessage(value.text)
    fun close() { if (value.text != initialText || metadata() != initialMetadata) discard = true else onClose() }
    BackHandler { close() }
    Scaffold(containerColor = c.background,
        topBar = {
            TopAppBar(
                title = { Text(title, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = { close() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } },
                actions = {
                    val switchShape = RoundedCornerShape(25.dp)
                    Row(Modifier.clip(switchShape).background(c.surfaceVariant).border(1.dp, c.outlineVariant, switchShape).selectableGroup()) {
                        EditorToggle(!preview, Icons.Outlined.Edit, "Редагування") { preview = false }
                        EditorToggle(preview, Icons.Outlined.Visibility, "Перегляд (Markdown)") { preview = true }
                    }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Меню редактора") }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem(text = { Text("Копіювати текст") }, onClick = { menu = false; onCopy(value.text) })
                            DropdownMenuItem(text = { Text("Поширити текст") }, onClick = { menu = false; onShare(value.text) })
                            if (initialMetadata != null) DropdownMenuItem(text = { Text("Метадані") }, onClick = { menu = false; showMetadata = true })
                            if (onDelete != null) DropdownMenuItem(text = { Text("Видалити артефакт", color = c.error) }, onClick = { menu = false; confirmDelete = true })
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = c.background)
            )
        },
        bottomBar = {
            Surface(color = c.background) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!preview && insertableTokens.isNotEmpty()) {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            insertableTokens.forEach { token ->
                                AssistChip(
                                    onClick = {
                                        val start = value.selection.min
                                        val end = value.selection.max
                                        value = TextFieldValue(value.text.replaceRange(start, end, token), TextRange(start + token.length))
                                    },
                                    label = { Text(token) }
                                )
                            }
                        }
                    }
                    if (!preview) FormattingBar { action ->
                        val edited = applyMarkdown(value.text, value.selection.start, value.selection.end, action)
                        value = TextFieldValue(edited.text, TextRange(edited.start, edited.end))
                    }
                    if (validationError != null) Text(validationError, color = c.error, style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { close() }, modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp)) { Text("Скасувати") }
                        GradientAction("Зберегти", { onSave(value.text, metadata()) }, Modifier.weight(1.1f), enabled = validationError == null, icon = Icons.Outlined.Check)
                    }
                }
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (initialMetadata != null) {
                val meta = metadata()!!
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(listOf(meta.title, meta.sourceLabel()).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Метадані не задано" },
                        modifier = Modifier.weight(1f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = c.onSurfaceVariant)
                    TextButton(onClick = { showMetadata = true }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("Метадані", fontSize = 12.sp) }
                }
            }
            if (preview) {
                Surface(modifier = Modifier.weight(1f).fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = c.surface, border = androidx.compose.foundation.BorderStroke(1.dp, c.outline)) {
                    MarkdownPreview(value.text, Modifier.fillMaxSize().padding(14.dp))
                }
            } else {
                OutlinedTextField(value = value, onValueChange = { value = it }, modifier = Modifier.weight(1f).fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 28.sp),
                    placeholder = { Text("Введіть текст…") }, shape = RoundedCornerShape(12.dp),
                    supportingText = if (showTokenCount) ({ TokenCount(value.text) }) else null,
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = c.surface, unfocusedContainerColor = c.surface, focusedBorderColor = c.primary, unfocusedBorderColor = c.outline))
            }
        }
    }
    if (showMetadata && initialMetadata != null) ArtifactMetadataDialog(metadata()!!, { showMetadata = false }, artifactVariant) { result ->
        metaTitle = result.title; executor = result.executor; model = result.model; comment = result.comment; showMetadata = false
    }
    if (confirmDelete && onDelete != null) Confirm("Видалити артефакт?", "Артефакт і його незбережені правки буде вилучено з чернетки етапу.", "Видалити", { confirmDelete = false }) { confirmDelete = false; onDelete() }
    if (discard) Confirm("Відкинути зміни?", "Незбережені зміни редактора буде втрачено.", "Відкинути", { discard = false }) { discard = false; onClose() }
}

@Composable
private fun TokenCount(text: String) {
    val count = remember(text) {
        // UTF-8 byte length also accounts for multibyte characters in Ukrainian prompts.
        val bytes = text.encodeToByteArray().size
        ((bytes + 3L) / 4).toInt()
    }
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Surface(shape = RoundedCornerShape(12.dp), color = colors.surfaceVariant, contentColor = colors.onSurfaceVariant) {
            Text(
                text = stringResource(R.string.prompt_token_count, count),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable private fun EditorToggle(selected: Boolean, icon: ImageVector, title: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val ink = if (selected) AccentInk else c.onSurface
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier.size(48.dp).clip(shape).selectable(selected, onClick = onClick, role = Role.Tab),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(42.dp).clip(shape).then(if (selected) Modifier.background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(AccentLight, AccentMiddle))) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, title, tint = ink, modifier = Modifier.size(20.dp))
        }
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

package ua.mentalruntime.ui.session

import ua.mentalruntime.*
import ua.mentalruntime.Runtime
import ua.mentalruntime.ui.*
import ua.mentalruntime.ui.editor.MarkdownEditorScreen
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class SessionTab { RUN, ARTIFACTS, TEMPLATE, SETTINGS }
private const val EDIT_PROMPT = -1
private const val NEW_ARTIFACT = -2

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun SessionScreen(session: Session, update: (Session) -> Unit, onBack: () -> Unit, onExport: () -> Unit) {
    val index = session.current
    val stage = session.stages[index]
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var tab by rememberSaveable { mutableStateOf(SessionTab.RUN) }
    var editor by rememberSaveable(index) { mutableStateOf<Int?>(null) }
    var previewFirst by rememberSaveable(index) { mutableStateOf(false) }
    var showTask by rememberSaveable { mutableStateOf(false) }
    var showPrompt by rememberSaveable(index) { mutableStateOf(false) }
    var showArtifacts by rememberSaveable(index) { mutableStateOf(true) }
    var deleting by remember(index) { mutableStateOf<Int?>(null) }
    var menu by remember { mutableStateOf(false) }
    var rebuild by remember(index) { mutableStateOf(false) }
    var invalidate by remember(index) { mutableStateOf(false) }
    var selection by remember(index) { mutableStateOf(stage.included.toSet()) }
    val runScroll = rememberScrollState()
    LaunchedEffect(index) { runScroll.scrollTo(0) }
    fun copy(text: String) { clipboard.setText(AnnotatedString(text)); Toast.makeText(context, "Скопійовано", Toast.LENGTH_SHORT).show() }
    fun share(text: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text); putExtra(Intent.EXTRA_SUBJECT, title) }
        try { context.startActivity(Intent.createChooser(intent, title)) } catch (_: Exception) { Toast.makeText(context, "Не вдалося поширити текст", Toast.LENGTH_SHORT).show() }
    }
    fun openEditor(target: Int, preview: Boolean = false) { previewFirst = preview; editor = target }
    fun openContext() { selection = stage.included.toSet(); rebuild = true }
    fun openStage(i: Int) { if (session.reachable(i)) { update(Runtime.initialize(session, i)); tab = SessionTab.RUN } }
    fun back() { if (tab != SessionTab.RUN) tab = SessionTab.RUN else onBack() }
    val target = editor
    if (target != null) {
        key(index, target) {
            MarkdownEditorScreen(
                title = when (target) { EDIT_PROMPT -> "Редактор промпта"; NEW_ARTIFACT -> "Новий артефакт"; else -> "Артефакт ${target + 1}" },
                initialText = when (target) { EDIT_PROMPT -> stage.prompt; NEW_ARTIFACT -> ""; else -> stage.draftArtifacts[target] },
                initialPreview = previewFirst,
                onClose = { editor = null },
                onSave = { text ->
                    if (target != EDIT_PROMPT && text.isBlank()) {
                        Toast.makeText(context, "Артефакт не може бути порожнім", Toast.LENGTH_SHORT).show()
                    } else {
                        update(when (target) { EDIT_PROMPT -> Runtime.updatePrompt(session, text); NEW_ARTIFACT -> Runtime.addArtifact(session, text); else -> Runtime.updateArtifact(session, target, text) })
                        editor = null
                    }
                },
                onCopy = { copy(it) }, onShare = { share(it, if (target == EDIT_PROMPT) "Промпт" else "Артефакт") }
            )
        }
        return
    }
    BackHandler { back() }
    val colors = MaterialTheme.colorScheme
    Scaffold(containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text(when (tab) { SessionTab.RUN -> "Виконання"; SessionTab.ARTIFACTS -> "Артефакти"; SessionTab.TEMPLATE -> "Шаблон"; SessionTab.SETTINGS -> "Налаштування" }, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = { back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } },
                actions = {
                    TextButton(onClick = onExport, contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Icon(Icons.Outlined.Description, null, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(4.dp)); Text("Експорт .md", fontSize = 12.sp)
                    }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Меню сесії") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Поширити промпт") }, enabled = stage.prompt.isNotBlank(), onClick = { menu = false; share(stage.prompt, "Промпт") })
                            DropdownMenuItem(text = { Text("Контекст промпта") }, onClick = { menu = false; openContext() })
                            DropdownMenuItem(text = { Text("Поширити всю сесію") }, onClick = { menu = false; share(Runtime.markdown(session), "Результати сесії") })
                            DropdownMenuItem(text = { Text("До списку сесій") }, onClick = { menu = false; onBack() })
                        }
                    }
                }, colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        },
        bottomBar = {
            Column {
                if (tab == SessionTab.RUN) {
                    Surface(color = colors.background) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                            GradientAction(
                                text = if (index == session.stages.lastIndex) "Затвердити й завершити" else "Затвердити артефакти й далі",
                                enabled = stage.canApprove,
                                modifier = Modifier.fillMaxWidth(), icon = Icons.Outlined.Check, trailing = Icons.Outlined.ChevronRight, prominent = true,
                                onClick = { if (Runtime.willInvalidate(session)) invalidate = true else update(Runtime.approve(session)) }
                            )
                        }
                    }
                }
                RuntimeBottomBar(items = listOf(NavItem("Виконання", Icons.Outlined.PlayArrow), NavItem("Артефакти", Icons.Outlined.Layers), NavItem("Шаблон", Icons.Outlined.Dashboard), NavItem("Налаштування", Icons.Outlined.Settings)), selected = tab.ordinal, onSelect = { tab = SessionTab.values()[it] })
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (tab) {
                SessionTab.RUN -> Column(Modifier.fillMaxSize().verticalScroll(runScroll).padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProtocolHeader(session, onStage = ::openStage)
                    TaskCard(session.task, showTask) { showTask = !showTask }
                    PromptCard(stage.prompt, showPrompt, { showPrompt = !showPrompt },
                        onEdit = { openEditor(EDIT_PROMPT) }, onPreview = { openEditor(EDIT_PROMPT, true) },
                        onCopy = { copy(stage.prompt) }, onShare = { share(stage.prompt, "Промпт") })
                    StageArtifactsCard(stage.draftArtifacts, showArtifacts, { showArtifacts = !showArtifacts },
                        onAdd = { openEditor(NEW_ARTIFACT) },
                        onPaste = {
                            val incoming = clipboard.getText()?.text
                            if (!incoming.isNullOrBlank()) update(Runtime.addArtifact(session, incoming))
                            else Toast.makeText(context, "Буфер порожній", Toast.LENGTH_SHORT).show()
                        }, onEdit = { openEditor(it) }, onPreview = { openEditor(it, true) },
                        onCopy = { copy(stage.draftArtifacts[it]) }, onDelete = { deleting = it })
                    if (stage.dirty) {
                        Text("Є незатверджені зміни. Наступні етапи використовують попередні затверджені артефакти.", color = colors.error, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { update(Runtime.restoreApproved(session)) }) { Text("Повернути затверджені тексти") }
                    }
                    if (session.complete) Text("Сесію завершено. Результати доступні у вкладці «Артефакти».", color = colors.primary)
                    Spacer(Modifier.height(4.dp))
                }
                SessionTab.ARTIFACTS -> ArtifactsTab(session, ::openStage, ::copy)
                SessionTab.TEMPLATE -> TemplateTab(session, ::openContext, ::copy)
                SessionTab.SETTINGS -> SessionSettingsTab(session, ::openContext, onExport, { share(Runtime.markdown(session), "Результати сесії") }, onBack)
            }
        }
    }
    deleting?.let { artifactIndex ->
        Confirm("Видалити артефакт ${artifactIndex + 1}?", "Артефакт буде вилучено з поточного набору.", "Видалити", { deleting = null }) {
            update(Runtime.deleteArtifact(session, artifactIndex)); deleting = null
        }
    }
    if (invalidate) Confirm("Оновити затверджені артефакти?", "Промпти та результати всіх наступних етапів буде скинуто, оскільки їхній контекст змінився. За потреби спочатку експортуйте сесію.", "Оновити й скинути", { invalidate = false }) { invalidate = false; update(Runtime.approve(session, allowInvalidate = true)) }
    if (rebuild) ContextDialog(session, selection, { selection = it }, { rebuild = false }, { update(Runtime.rebuild(session, index, selection.toList())); rebuild = false; tab = SessionTab.RUN })
}

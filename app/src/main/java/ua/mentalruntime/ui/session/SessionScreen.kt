package ua.mentalruntime.ui.session

import ua.mentalruntime.*
import ua.mentalruntime.Runtime
import ua.mentalruntime.ui.*
import ua.mentalruntime.ui.editor.MarkdownEditorScreen
import ua.mentalruntime.ui.editor.MarkdownPreview
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp

private const val EDIT_PROMPT = -1
private const val NEW_ARTIFACT = -2

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun SessionScreen(session: Session, update: (Session) -> Unit, onBack: () -> Unit, onExport: () -> Unit,
    executorCatalog: @Composable (() -> Unit) -> Unit) {
    val index = session.current
    val stage = session.stages[index]
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var tab by rememberSaveable { mutableStateOf(SessionTab.RUN) }
    var editor by rememberSaveable(index) { mutableStateOf<Int?>(null) }
    var previewFirst by rememberSaveable(index) { mutableStateOf(false) }
    var showTask by rememberSaveable { mutableStateOf(false) }
    var showPrompt by rememberSaveable(index) { mutableStateOf(true) }
    var showExecutors by rememberSaveable { mutableStateOf(false) }
    var showArtifacts by rememberSaveable(index) { mutableStateOf(true) }
    var showAllArtifacts by rememberSaveable(index) { mutableStateOf(false) }
    var roundEditor by rememberSaveable(index) { mutableStateOf(false) }
    var editingRoundId by rememberSaveable(index) { mutableStateOf<String?>(null) }
    var newRoundVariantId by rememberSaveable(index) { mutableStateOf<String?>(null) }
    var pendingVariantId by rememberSaveable(index) { mutableStateOf<String?>(null) }
    var outputPicker by remember(index) { mutableStateOf(false) }
    var rebuild by remember(index) { mutableStateOf(false) }
    var invalidate by remember(index) { mutableStateOf(false) }
    var restore by rememberSaveable(index) { mutableStateOf(false) }
    var selection by remember(index) { mutableStateOf(stage.includedArtifacts.toSet()) }
    val runScroll = rememberScrollState()
    LaunchedEffect(index) { runScroll.scrollTo(0) }
    fun copy(text: String) { clipboard.setText(AnnotatedString(text)); Toast.makeText(context, "Скопійовано", Toast.LENGTH_SHORT).show() }
    fun share(text: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text); putExtra(Intent.EXTRA_SUBJECT, title) }
        try { context.startActivity(Intent.createChooser(intent, title)) } catch (_: Exception) { Toast.makeText(context, "Не вдалося поширити текст", Toast.LENGTH_SHORT).show() }
    }
    fun openEditor(target: Int, preview: Boolean = false) { previewFirst = preview; editor = target }
    fun openRound(id: String? = null, variantId: String? = null) {
        editingRoundId = id
        newRoundVariantId = variantId
        roundEditor = true
    }
    fun openContext() {
        if (stage.activeRoundId != INITIAL_ROUND) openRound(stage.activeRoundId)
        else { selection = stage.includedArtifacts.toSet(); rebuild = true }
    }
    fun openStage(i: Int) { if (session.reachable(i)) { update(Runtime.initialize(session, i)); tab = SessionTab.RUN } }
    fun back() { if (tab != SessionTab.RUN) tab = SessionTab.RUN else onBack() }
    if (showExecutors) {
        executorCatalog { showExecutors = false }
        return
    }
    if (roundEditor) {
        key(index, editingRoundId, newRoundVariantId) {
            RoundEditorScreen(session, stage.rounds.find { it.id == editingRoundId },
                onClose = { roundEditor = false }, onSave = { next -> update(next); roundEditor = false; tab = SessionTab.RUN; showPrompt = true },
                preselectedVariantId = newRoundVariantId)
        }
        return
    }
    val target = editor
    if (target != null) {
        key(index, target) {
            MarkdownEditorScreen(
                title = when (target) { EDIT_PROMPT -> "Вхідний промпт"; NEW_ARTIFACT -> "Новий артефакт"; else -> stage.draftArtifacts[target].displayTitle(target) },
                initialText = when (target) { EDIT_PROMPT -> stage.activePrompt; NEW_ARTIFACT -> ""; else -> stage.draftArtifacts[target].text },
                initialPreview = previewFirst,
                showTokenCount = target == EDIT_PROMPT,
                onClose = { editor = null },
                onSave = { text, metadata ->
                    if (target != EDIT_PROMPT && text.isBlank()) {
                        Toast.makeText(context, "Артефакт не може бути порожнім", Toast.LENGTH_SHORT).show()
                    } else {
                        update(when (target) { EDIT_PROMPT -> RoundRuntime.updatePrompt(session, text); NEW_ARTIFACT -> Runtime.addArtifact(session, text, metadata ?: ArtifactMetadata()); else -> Runtime.updateArtifact(session, target, text, metadata) })
                        editor = null
                    }
                },
                onCopy = { copy(it) }, onShare = { share(it, if (target == EDIT_PROMPT) "Промпт" else "Артефакт") },
                initialMetadata = when (target) { EDIT_PROMPT -> null; NEW_ARTIFACT -> ArtifactMetadata(); else -> stage.draftArtifacts[target].metadata },
                onDelete = if (target >= 0) ({ update(Runtime.deleteArtifact(session, target)); editor = null }) else null,
                artifactVariant = when (target) {
                    EDIT_PROMPT -> null
                    NEW_ARTIFACT -> stage.activeVariant.name
                    else -> artifactVariantLabel(stage.draftArtifacts[target])
                }
            )
        }
        return
    }
    BackHandler { back() }
    val colors = MaterialTheme.colorScheme
    val headerActions: @Composable RowScope.() -> Unit = {
        IconButton(onClick = onBack) { Icon(Icons.Outlined.Close, "Закрити виконання") }
        SessionMenu(tab, { tab = it }, stage.activePrompt.isNotBlank(),
            { share(stage.activePrompt, "Вхідний промпт") }, ::openContext,
            { share(Runtime.markdown(session), "Результати сесії") }, onBack, onExport)
    }
    Scaffold(containerColor = colors.background,
        bottomBar = {
            if (tab == SessionTab.RUN) {
                Surface(color = colors.background) {
                    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 6.dp)) {
                        if (stage.dirty) {
                            HorizontalDivider(color = colors.outlineVariant)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Незатверджені зміни", modifier = Modifier.weight(1f),
                                    color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { restore = true }) { Text("Відновити…") }
                            }
                        }
                        GradientAction(
                            text = if (index == session.stages.lastIndex) "Затвердити й завершити" else "Затвердити й далі",
                            enabled = stage.canApprove,
                            modifier = Modifier.fillMaxWidth(), icon = Icons.Outlined.Check, trailing = Icons.Outlined.ChevronRight, prominent = true,
                            onClick = { if (Runtime.willInvalidate(session)) invalidate = true else update(Runtime.approve(session)) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (tab) {
                SessionTab.RUN -> Column(Modifier.fillMaxSize().verticalScroll(runScroll).padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProtocolHeader(session, onTask = { showTask = true }, actions = headerActions)
                    CurrentStageCard(session, onStage = ::openStage)
                    val variants = stage.operation.variants
                    CurrentOperationCard(stage.activePrompt, showPrompt, { showPrompt = !showPrompt },
                        onPreview = { openEditor(EDIT_PROMPT, true) },
                        onCopy = { copy(stage.activePrompt) }, onShare = { share(stage.activePrompt, "Вхідний промпт") },
                        selectedCount = stage.activeRound?.contextRefs?.size ?: stage.includedArtifacts.size, onContext = ::openContext,
                        roundTitle = stage.activeRound?.title ?: "Початковий",
                        roundNumber = stage.activeRound?.let { stage.rounds.indexOf(it) + 2 } ?: 1,
                        variantName = stage.activeVariant.name,
                        onExecutors = { showExecutors = true },
                        variantControl = if (variants.size > 1) ({
                            VariantSelector(variants, stage.activeVariant, compact = true, onSelect = { variant ->
                                if (stage.activePromptEdited) pendingVariantId = variant.id
                                else update(RoundRuntime.changeVariant(session, variant.id))
                            }, onNewRound = {
                                openRound(variantId = variants.first { it.id != stage.activeVariant.id }.id)
                            })
                        }) else null,
                        roundControls = {
                            RoundControls(stage, { update(RoundRuntime.select(session, it)) }, { openRound() })
                        })
                    StageArtifactsCard(stage, showArtifacts, { showArtifacts = !showArtifacts },
                        showAll = showAllArtifacts, onToggleAll = { showAllArtifacts = !showAllArtifacts },
                        onAdd = { openEditor(NEW_ARTIFACT) },
                        onPaste = {
                            val incoming = clipboard.getText()?.text
                            if (!incoming.isNullOrBlank()) update(Runtime.addArtifact(session, incoming))
                            else Toast.makeText(context, "Буфер порожній", Toast.LENGTH_SHORT).show()
                        }, onEdit = { openEditor(it) }, onOutputs = { outputPicker = true })
                    if (session.complete) Text("Сесію завершено. Результати доступні в меню «Артефакти сесії».", color = colors.primary)
                    Spacer(Modifier.height(4.dp))
                }
                else -> Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(tab.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        headerActions()
                    }
                    Box(Modifier.weight(1f)) {
                        when (tab) {
                            SessionTab.ARTIFACTS -> ArtifactsTab(session, ::openStage, ::copy)
                            SessionTab.TEMPLATE -> TemplateTab(session, ::openContext, ::copy)
                            SessionTab.SETTINGS -> SessionSettingsTab(session, ::openContext, onExport, { share(Runtime.markdown(session), "Результати сесії") }, onBack)
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
    if (showTask) {
        AlertDialog(
            onDismissRequest = { showTask = false },
            title = { Text(session.taskTitle.ifBlank { "Завдання" }) },
            text = { MarkdownPreview(session.taskBrief, Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { showTask = false }) { Text("Закрити") } }
        )
    }
    if (outputPicker) OutputSelectionDialog(stage, { outputPicker = false }, { ids -> update(RoundRuntime.selectOutputs(session, ids)); outputPicker = false })
    pendingVariantId?.let { variantId ->
        val variant = stage.operation.variants.find { it.id == variantId }
        if (variant != null) {
            Confirm("Змінити варіант промпта?",
                "Варіант «${variant.name}» сформує промпт заново. Ручні правки промпта цього раунду буде втрачено.",
                "Змінити варіант", { pendingVariantId = null }) {
                pendingVariantId = null
                update(RoundRuntime.changeVariant(session, variantId))
            }
        }
    }
    if (restore && stage.dirty) {
        Confirm(
            title = "Відновити затверджений стан етапу?",
            message = "Незатверджені зміни буде втрачено. Промпти, раунди й артефакти повернуться до стану на момент останнього затвердження.",
            action = "Відновити",
            cancel = { restore = false },
            yes = { restore = false; update(Runtime.restoreApproved(session)) }
        )
    }
    if (invalidate) Confirm("Оновити затверджені артефакти?", "Промпти та результати всіх наступних етапів буде скинуто, оскільки їхній контекст змінився. За потреби спочатку експортуйте сесію.", "Оновити й скинути", { invalidate = false }) { invalidate = false; update(Runtime.approve(session, allowInvalidate = true)) }
    if (rebuild) ContextDialog(session, selection, { selection = it }, { rebuild = false }, { update(Runtime.rebuildSelected(session, index, selection.toList())); rebuild = false; tab = SessionTab.RUN })
}

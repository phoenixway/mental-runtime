package ua.mentalruntime

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(applicationContext)
        setContent { MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) { MentalApp(store) } }
    }
}

private const val SESSIONS = "sessions"
private const val PROTOCOLS = "protocols"
private const val OPERATIONS = "operations"
private const val NEW = "new"
private const val RUN = "run"
private const val OP_EDIT = "op_edit"
private const val PROTO_EDIT = "proto_edit"

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun MentalApp(store: Store) {
    var route by rememberSaveable { mutableStateOf(SESSIONS) }
    var selected by rememberSaveable { mutableStateOf("") }
    var exportSessionId by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val data = store.data
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri != null) {
            try {
                val output = context.contentResolver.openOutputStream(uri) ?: error("Не вдалося відкрити файл")
                val snapshot = store.data.sessions.firstOrNull { it.id == exportSessionId } ?: error("Сесію не знайдено")
                output.use { it.write(Runtime.markdown(snapshot).toByteArray(Charsets.UTF_8)) }
                Toast.makeText(context, "Експортовано", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) { Toast.makeText(context, "Помилка експорту: ${e.message}", Toast.LENGTH_LONG).show() }
        }
        exportSessionId = ""
    }
    fun go(to: String, id: String = "") { selected = id; route = to }
    fun back() { go(when (route) { OP_EDIT -> OPERATIONS; PROTO_EDIT -> PROTOCOLS; else -> SESSIONS }) }
    val root = route in listOf(SESSIONS, PROTOCOLS, OPERATIONS)
    BackHandler(!root) { back() }
    Scaffold(
        topBar = { TopAppBar(title = { Text(when (route) {
            SESSIONS -> "Ментальний рантайм"; PROTOCOLS -> "Протоколи"; OPERATIONS -> "Атомарні операції"
            NEW -> "Нова сесія"; RUN -> "Виконання"; OP_EDIT -> "Шаблон операції"; else -> "Редактор протоколу"
        }, maxLines = 1, overflow = TextOverflow.Ellipsis) }, navigationIcon = {
            if (!root) TextButton(onClick = { back() }) { Text("Назад") }
        }) },
        bottomBar = { if (root) NavigationBar {
            listOf(Triple(SESSIONS, "Сесії", "◫"), Triple(PROTOCOLS, "Протоколи", "≡"), Triple(OPERATIONS, "Операції", "◇")).forEach { (id, title, symbol) ->
                NavigationBarItem(selected = route == id, onClick = { go(id) }, icon = { Text(symbol, style = MaterialTheme.typography.titleLarge) }, label = { Text(title) })
            }
        } }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (store.loadError != null) { Text(store.loadError!! + "\nДані не перезаписано.", Modifier.padding(16.dp)); return@Box }
            key(route, selected) { when (route) {
                SESSIONS -> Sessions(data.sessions, { go(NEW) }, { go(RUN, it) }, store::deleteSession)
                PROTOCOLS -> Protocols(data, { go(PROTO_EDIT) }, { go(PROTO_EDIT, it) }, store::deleteProtocol)
                OPERATIONS -> Operations(data, { go(OP_EDIT) }, { go(OP_EDIT, it) }, store::deleteOperation)
                NEW -> NewSession(data, { protocol, task -> val s = Runtime.start(data, protocol, task); store.putSession(s); go(RUN, s.id) }, { go(PROTOCOLS) })
                OP_EDIT -> OperationEditor(data.operations.find { it.id == selected }) { store.putOperation(it); back() }
                PROTO_EDIT -> ProtocolEditor(data.operations, data.protocols.find { it.id == selected }) { store.putProtocol(it); back() }
                RUN -> data.sessions.find { it.id == selected }?.let { session ->
                    SessionScreen(session, store::putSession, onExport = {
                        exportSessionId = session.id
                        export.launch("mental-runtime-${session.id.take(8)}.md")
                    })
                } ?: Text("Сесію не знайдено.", Modifier.padding(16.dp))
                else -> Text("Невідомий екран", Modifier.padding(16.dp))
            } }
        }
    }
}

@Composable private fun Page(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}
@Composable private fun Heading(text: String) { Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
@Composable private fun Hint(text: String) { Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
@Composable private fun FullButton(text: String, enabled: Boolean = true, click: () -> Unit) { Button(onClick = click, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(text) } }
@Composable private fun Confirm(title: String, message: String, action: String, cancel: () -> Unit, yes: () -> Unit) {
    AlertDialog(onDismissRequest = cancel, title = { Text(title) }, text = { Text(message) }, confirmButton = { TextButton(onClick = yes) { Text(action) } }, dismissButton = { TextButton(onClick = cancel) { Text("Скасувати") } })
}

@Composable private fun Sessions(sessions: List<Session>, add: () -> Unit, open: (String) -> Unit, delete: (String) -> Unit) {
    var deleting by remember { mutableStateOf<Session?>(null) }
    Page {
        FullButton("+ Нова сесія", click = add)
        Heading("Мої сесії")
        if (sessions.isEmpty()) Hint("Почніть із завдання та протоколу. Виконавець ШІ може бути будь-яким.")
        sessions.sortedByDescending { it.createdAt }.forEach { s ->
            OutlinedCard(onClick = { open(s.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(s.task, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Hint(s.protocolName)
                    Text("${s.approvedCount}/${s.stages.size} · ${if (s.complete) "Завершено" else "У роботі"}")
                    LinearProgressIndicator(progress = { s.approvedCount.toFloat() / s.stages.size }, modifier = Modifier.fillMaxWidth())
                    if (s.stages.any { it.dirty }) Hint("Є незатверджені зміни")
                    Row { TextButton(onClick = { open(s.id) }) { Text("Відкрити") }; Spacer(Modifier.weight(1f)); TextButton(onClick = { deleting = s }) { Text("Видалити") } }
                }
            }
        }
    }
    deleting?.let { s -> Confirm("Видалити сесію?", "Усі промпти та артефакти цієї сесії буде видалено.", "Видалити", { deleting = null }) { delete(s.id); deleting = null } }
}

@Composable private fun Operations(data: RuntimeData, add: () -> Unit, edit: (String) -> Unit, delete: (String) -> Unit) {
    var deleting by remember { mutableStateOf<Operation?>(null) }
    Page {
        FullButton("+ Нова операція", click = add)
        Hint("Операція визначає інструкцію та формат результату. Шаблон не містить даних конкретної сесії.")
        data.operations.forEach { op ->
            val used = data.protocols.count { op.id in it.operationIds }
            OutlinedCard(onClick = { edit(op.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Heading(op.name); Text(op.template, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                    Hint("Протоколів: $used")
                    Row { TextButton(onClick = { edit(op.id) }) { Text("Редагувати") }; Spacer(Modifier.weight(1f)); TextButton(onClick = { deleting = op }, enabled = used == 0) { Text("Видалити") } }
                    if (used > 0) Hint("Щоб видалити, спочатку вилучіть із протоколів.")
                }
            }
        }
    }
    deleting?.let { op -> Confirm("Видалити операцію?", op.name, "Видалити", { deleting = null }) { delete(op.id); deleting = null } }
}

@Composable private fun Protocols(data: RuntimeData, add: () -> Unit, edit: (String) -> Unit, delete: (String) -> Unit) {
    var deleting by remember { mutableStateOf<Protocol?>(null) }
    Page {
        FullButton("+ Новий протокол", click = add)
        Hint("Протокол задає послідовність операцій. Зміни застосовуються до нових сесій.")
        data.protocols.forEach { p ->
            OutlinedCard(onClick = { edit(p.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Heading(p.name)
                    p.operationIds.forEachIndexed { i, id -> Text("${i + 1}. ${data.operations.find { it.id == id }?.name ?: "Невідома операція"}") }
                    Row { TextButton(onClick = { edit(p.id) }) { Text("Редагувати") }; Spacer(Modifier.weight(1f)); TextButton(onClick = { deleting = p }) { Text("Видалити") } }
                }
            }
        }
    }
    deleting?.let { p -> Confirm("Видалити протокол?", "Збережені сесії залишаться.", "Видалити", { deleting = null }) { delete(p.id); deleting = null } }
}

@Composable private fun OperationEditor(op: Operation?, save: (Operation) -> Unit) {
    var name by rememberSaveable { mutableStateOf(op?.name ?: "") }
    var template by rememberSaveable { mutableStateOf(op?.template ?: Runtime.defaultTemplate) }
    val valid = Runtime.validTemplate(template)
    Page {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Назва") }, singleLine = true)
        OutlinedTextField(template, { template = it }, Modifier.fillMaxWidth(), label = { Text("Шаблон промпта") }, minLines = 10, isError = !valid)
        Hint("Змінні, обов'язкові в шаблоні:")
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            AssistChip(onClick = { template += "\n${Runtime.TASK}" }, label = { Text(Runtime.TASK) })
            Spacer(Modifier.width(8.dp))
            AssistChip(onClick = { template += "\n${Runtime.PREVIOUS}" }, label = { Text(Runtime.PREVIOUS) })
        }
        Hint("Задайте також очікуваний формат виходу. Натискання на змінну додає її в кінець шаблону.")
        if (!valid) Text("Додайте обидві змінні.", color = MaterialTheme.colorScheme.error)
        FullButton("Зберегти операцію", name.isNotBlank() && valid) { save(Operation(op?.id ?: newId(), name.trim(), template)) }
    }
}

@Composable private fun ProtocolEditor(operations: List<Operation>, protocol: Protocol?, save: (Protocol) -> Unit) {
    var name by rememberSaveable { mutableStateOf(protocol?.name ?: "") }
    var chain by rememberSaveable { mutableStateOf(ArrayList(protocol?.operationIds ?: emptyList())) }
    var picking by remember { mutableStateOf(false) }
    fun move(from: Int, to: Int) { chain = ArrayList(chain).apply { add(to, removeAt(from)) } }
    Page {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Назва протоколу") }, singleLine = true)
        Heading("Послідовність операцій")
        if (chain.isEmpty()) Hint("Додайте щонайменше одну операцію.")
        chain.forEachIndexed { i, id ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${i + 1}. ${operations.find { it.id == id }?.name ?: "Невідома операція"}", fontWeight = FontWeight.Medium)
                    Row { TextButton(onClick = { move(i, i - 1) }, enabled = i > 0) { Text("↑ Вище") }; TextButton(onClick = { move(i, i + 1) }, enabled = i < chain.lastIndex) { Text("↓ Нижче") }; Spacer(Modifier.weight(1f)); TextButton(onClick = { chain = ArrayList(chain).apply { removeAt(i) } }) { Text("×") } }
                }
            }
        }
        OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth(), enabled = operations.isNotEmpty()) { Text("+ Додати операцію") }
        FullButton("Зберегти протокол", name.isNotBlank() && chain.isNotEmpty()) { save(Protocol(protocol?.id ?: newId(), name.trim(), chain.toList())) }
    }
    if (picking) AlertDialog(onDismissRequest = { picking = false }, title = { Text("Додати операцію") }, text = {
        Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
            operations.forEach { op -> TextButton(onClick = { chain = ArrayList(chain).apply { add(op.id) }; picking = false }, modifier = Modifier.fillMaxWidth()) { Text(op.name) } }
        }
    }, confirmButton = { TextButton(onClick = { picking = false }) { Text("Закрити") } })
}

@Composable private fun NewSession(data: RuntimeData, start: (Protocol, String) -> Unit, manage: () -> Unit) {
    var task by rememberSaveable { mutableStateOf("") }
    var protocolId by rememberSaveable { mutableStateOf("") }
    val selected = data.protocols.find { it.id == protocolId }
    Page {
        Heading("1. Загальне завдання")
        OutlinedTextField(task, { task = it }, Modifier.fillMaxWidth(), label = { Text("Що потрібно вирішити?") }, minLines = 5)
        Heading("2. Ментальний протокол")
        if (data.protocols.isEmpty()) { Hint("Спочатку створіть протокол."); OutlinedButton(onClick = manage) { Text("До протоколів") } }
        data.protocols.forEach { p ->
            OutlinedCard(onClick = { protocolId = p.id }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = protocolId == p.id, onClick = { protocolId = p.id })
                    Column(Modifier.weight(1f)) { Heading(p.name); Hint("${p.operationIds.size} етапів") }
                }
            }
        }
        selected?.let { p -> Hint(p.operationIds.mapNotNull { id -> data.operations.find { it.id == id }?.name }.joinToString(" → ")) }
        FullButton("Почати виконання", selected != null && task.isNotBlank()) { selected?.let { start(it, task) } }
    }
}

@Composable private fun SessionScreen(session: Session, update: (Session) -> Unit, onExport: () -> Unit) {
    val index = session.current
    val stage = session.stages[index]
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var rebuild by remember(index) { mutableStateOf(false) }
    var invalidate by remember(index) { mutableStateOf(false) }
    var selection by remember(index) { mutableStateOf(stage.included.toSet()) }
    var showTask by remember { mutableStateOf(false) }
    fun copy(text: String) { clipboard.setText(AnnotatedString(text)); Toast.makeText(context, "Скопійовано", Toast.LENGTH_SHORT).show() }
    fun share(text: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text); putExtra(Intent.EXTRA_SUBJECT, title) }
        try { context.startActivity(Intent.createChooser(intent, title)) }
        catch (e: Exception) { Toast.makeText(context, "Не вдалося поширити текст", Toast.LENGTH_SHORT).show() }
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Hint(session.protocolName)
                    Text("Етап ${index + 1} з ${session.stages.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onExport) { Text("Експорт .md") }
            }
            LinearProgressIndicator(progress = { session.approvedCount.toFloat() / session.stages.size }, modifier = Modifier.fillMaxWidth())
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                session.stages.forEachIndexed { i, s ->
                    FilterChip(selected = i == index, onClick = { update(Runtime.initialize(session, i)) }, enabled = session.reachable(i),
                        label = { Text("${i + 1}${if (s.approved != null) if (s.dirty) "*" else " ✓" else ""}") })
                }
            }
        }
        HorizontalDivider()
        key(index) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stage.operation.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (session.complete) Text("Сесію завершено. Можна переглянути, змінити або експортувати результати.", color = MaterialTheme.colorScheme.primary)
                if (stage.dirty) Text("Є незатверджені правки. Інші етапи поки використовують попередній затверджений артефакт.", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { showTask = !showTask }) { Text(if (showTask) "Приховати загальне завдання" else "Показати загальне завдання") }
                if (showTask) Text(session.task)
                Heading("1. Фінальний промпт")
                Hint("Відредагуйте текст, передайте його будь-якому зовнішньому ШІ. Застосунок нічого не надсилає автоматично.")
                OutlinedTextField(stage.prompt, { update(Runtime.updatePrompt(session, it)) }, Modifier.fillMaxWidth(), label = { Text("Запит до виконавця") }, minLines = 6, maxLines = 14)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { copy(stage.prompt) }, enabled = stage.prompt.isNotBlank(), modifier = Modifier.weight(1f)) { Text("Копіювати") }
                    OutlinedButton(onClick = { share(stage.prompt, "Промпт") }, enabled = stage.prompt.isNotBlank(), modifier = Modifier.weight(1f)) { Text("Поширити") }
                }
                OutlinedButton(onClick = { selection = stage.included.toSet(); rebuild = true }, modifier = Modifier.fillMaxWidth()) { Text("Контекст / перебудувати промпт") }
                Hint("Попередніх артефактів у шаблоні: ${stage.included.size}. Ручні зміни промпта можуть відрізнятися від шаблону.")
                HorizontalDivider(Modifier.padding(vertical = 5.dp))
                Heading("2. Артефакт етапу")
                Hint("Вставте відповідь ШІ, доповніть власними ідеями або відредагуйте. Можна написати результат самостійно.")
                OutlinedTextField(stage.draft, { update(Runtime.updateDraft(session, it)) }, Modifier.fillMaxWidth(), label = { Text("Чернетка результату") }, minLines = 6, maxLines = 14)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val incoming = clipboard.getText()?.text
                        if (!incoming.isNullOrBlank()) update(Runtime.updateDraft(session, if (stage.draft.isBlank()) incoming else stage.draft + "\n\n" + incoming))
                        else Toast.makeText(context, "Буфер порожній", Toast.LENGTH_SHORT).show()
                    }, modifier = Modifier.weight(1f)) { Text("Вставити / додати") }
                    OutlinedButton(onClick = { copy(stage.draft) }, enabled = stage.draft.isNotBlank(), modifier = Modifier.weight(1f)) { Text("Копіювати") }
                }
                if (stage.approved != null) {
                    Hint("Артефакт затверджено${if (stage.dirty) "; є нова чернетка" else ""}.")
                    if (stage.dirty) TextButton(onClick = {
                        update(Runtime.replace(session, index, stage.copy(draft = stage.approved, prompt = stage.approvedPrompt ?: stage.prompt, included = stage.approvedIncluded ?: stage.included)))
                    }) { Text("Повернути затверджені тексти") }
                }
                if (session.complete) OutlinedButton(onClick = { share(Runtime.markdown(session), "Результати сесії") }, modifier = Modifier.fillMaxWidth()) { Text("Поширити всю сесію") }
            }
        }
        HorizontalDivider()
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            FullButton(if (index == session.stages.lastIndex) "Затвердити й завершити" else "Затвердити артефакт і далі", stage.draft.isNotBlank() && stage.prompt.isNotBlank()) {
                if (Runtime.willInvalidate(session)) invalidate = true else update(Runtime.approve(session))
            }
            if (index > 0) TextButton(onClick = { update(Runtime.initialize(session, index - 1)) }, modifier = Modifier.fillMaxWidth()) { Text("Попередній етап") }
        }
    }
    if (invalidate) Confirm("Оновити затверджений артефакт?", "Промпти та результати всіх наступних етапів буде скинуто, оскільки їхній контекст змінився. За потреби спочатку експортуйте сесію.", "Оновити й скинути", { invalidate = false }) { invalidate = false; update(Runtime.approve(session, allowInvalidate = true)) }
    if (rebuild) AlertDialog(onDismissRequest = { rebuild = false }, title = { Text("Контекст промпта") }, text = {
        Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Завдання підставляється завжди. Виберіть затверджені артефакти, які будуть додані до промпта. Поточні ручні правки промпта буде замінено.")
            if (index == 0) Hint("Це перший етап, попередніх результатів немає.")
            (0 until index).forEach { i ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(i in selection, { checked -> selection = if (checked) selection + i else selection - i })
                    Text("${i + 1}. ${session.stages[i].operation.name}")
                }
            }
        }
    }, confirmButton = { TextButton(onClick = { update(Runtime.rebuild(session, index, selection.toList())); rebuild = false }) { Text("Перебудувати") } }, dismissButton = { TextButton(onClick = { rebuild = false }) { Text("Скасувати") } })
}

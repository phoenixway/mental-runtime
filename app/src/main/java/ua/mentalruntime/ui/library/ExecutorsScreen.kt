package ua.mentalruntime.ui.library

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp
import ua.mentalruntime.Executor
import ua.mentalruntime.newId
import ua.mentalruntime.ui.*

@Composable internal fun ExecutorsList(executors: List<Executor>, onAdd: () -> Unit, onOpen: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val visible = remember(executors, query) {
        executors.filter { e ->
            listOf(e.name, e.provider, e.profile, e.recommendedParameters, e.notes)
                .any { it.contains(query.trim(), ignoreCase = true) }
        }.sortedBy { it.name.lowercase() }
    }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), state = listState,
        contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            FullButton("+ Новий виконавець", click = onAdd)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Пошук виконавців") }, leadingIcon = { Icon(Icons.Outlined.Search, null) })
            Spacer(Modifier.height(8.dp))
            Hint("Довідник моделей: профілі, параметри та практичні спостереження. Без автоматичного запуску ШІ.")
        }
        if (visible.isEmpty()) item { Hint(if (executors.isEmpty()) "Додайте першого виконавця." else "Нічого не знайдено.") }
        items(visible, key = { it.id }) { executor ->
            OutlinedCard(onClick = { onOpen(executor.id) }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Outlined.Memory, null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        Heading(executor.name)
                        if (executor.provider.isNotBlank()) Hint(executor.provider)
                    }
                    Icon(Icons.Outlined.ChevronRight, null)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun ExecutorDetailScreen(executor: Executor?, onBack: () -> Unit,
    onSave: suspend (Executor) -> Unit, onDelete: suspend (String) -> Unit, storageBusy: Boolean = false) {
    val id = rememberSaveable { executor?.id ?: newId() }
    var editing by rememberSaveable { mutableStateOf(executor == null) }
    var name by rememberSaveable { mutableStateOf(executor?.name.orEmpty()) }
    var provider by rememberSaveable { mutableStateOf(executor?.provider.orEmpty()) }
    var profile by rememberSaveable { mutableStateOf(executor?.profile.orEmpty()) }
    var parameters by rememberSaveable { mutableStateOf(executor?.recommendedParameters.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(executor?.notes.orEmpty()) }
    var discard by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var localBusy by remember { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val busy = storageBusy || localBusy
    fun persist(action: suspend () -> Unit) {
        if (busy || localBusy) return
        localBusy = true
        errorMessage = null
        scope.launch {
            try {
                action()
                onBack()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                errorMessage = e.message ?: "Не вдалося зберегти зміни."
            } finally {
                localBusy = false
            }
        }
    }
    val draft = Executor(id, name, provider, profile, parameters, notes)
    val dirty = draft != (executor ?: Executor(id = id, name = ""))
    fun back() { if (busy || localBusy) return; if (editing && dirty) discard = true else onBack() }
    BackHandler { back() }
    Scaffold(topBar = {
        TopAppBar(title = { Text(if (executor == null) "Новий виконавець" else if (editing) "Редагування" else executor.name) },
            navigationIcon = { IconButton(onClick = ::back, enabled = !busy) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } },
            actions = {
                if (editing) TextButton(enabled = name.isNotBlank() && !busy, onClick = {
                    persist { onSave(draft.copy(name = name.trim(), provider = provider.trim())) }
                }) { Text("Зберегти") }
                else {
                    IconButton(onClick = { editing = true }, enabled = !busy) { Icon(Icons.Outlined.Edit, "Редагувати") }
                    IconButton(onClick = { deleting = true }, enabled = !busy) { Icon(Icons.Outlined.Delete, "Видалити") }
                }
            })
    }) { padding ->
        Box(Modifier.padding(padding)) {
            Page {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (editing) {
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Назва моделі") }, singleLine = true, enabled = !busy)
                    OutlinedTextField(provider, { provider = it }, Modifier.fillMaxWidth(), label = { Text("Сервіс / середовище") }, singleLine = true, enabled = !busy)
                    ExecutorField("Профіль", profile, { profile = it }, "Сильні й слабкі сторони, придатність до операцій", enabled = !busy)
                    ExecutorField("Рекомендовані параметри", parameters, { parameters = it }, "Наприклад: num_ctx, temperature; можна записувати різні набори", enabled = !busy)
                    ExecutorField("Практичні спостереження", notes, { notes = it }, "Результати експериментів, вдалі промпти, помилки", enabled = !busy)
                } else {
                    if (provider.isNotBlank()) Hint(provider)
                    ExecutorTextCard("Профіль", profile)
                    ExecutorTextCard("Рекомендовані параметри", parameters)
                    ExecutorTextCard("Практичні спостереження", notes)
                }
            }
        }
    }
    if (discard) Confirm("Відкинути зміни?", "Незбережені зміни буде втрачено.", "Відкинути", { discard = false }, onBack)
    if (deleting && executor != null) Confirm("Видалити виконавця?", executor.name, "Видалити", { deleting = false }) {
        deleting = false
        persist { onDelete(executor.id) }
    }
}

@Composable private fun ExecutorField(label: String, value: String, onChange: (String) -> Unit, hint: String, enabled: Boolean) {
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), label = { Text(label) },
        placeholder = { Text(hint) }, minLines = 4, enabled = enabled)
}

@Composable private fun ExecutorTextCard(label: String, value: String) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Heading(label) }
                IconButton(enabled = value.isNotBlank(), onClick = {
                    clipboard.setText(AnnotatedString(value))
                    Toast.makeText(context, "Скопійовано", Toast.LENGTH_SHORT).show()
                }) { Icon(Icons.Outlined.ContentCopy, "Копіювати: $label") }
            }
            if (value.isBlank()) Hint("Не заповнено") else SelectionContainer { Text(value) }
        }
    }
}

// Reuse the same catalog when opened from a running session; no session mutation.
@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun ExecutorReferenceScreen(executors: List<Executor>, onSave: suspend (Executor) -> Unit,
    onDelete: suspend (String) -> Unit, onBack: () -> Unit, storageBusy: Boolean = false) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = selectedId
    val listHolder = rememberSaveableStateHolder()
    if (selected != null) {
        key(selected) {
            ExecutorDetailScreen(executors.find { it.id == selected }, onBack = { selectedId = null },
                onSave = onSave, onDelete = onDelete, storageBusy = storageBusy)
        }
    } else {
        BackHandler { onBack() }
        Scaffold(topBar = {
            TopAppBar(title = { Text("Виконавці") }, navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "До операції") }
            })
        }) { padding ->
            Box(Modifier.padding(padding)) {
                listHolder.SaveableStateProvider("executors-list") {
                    ExecutorsList(executors, { selectedId = "" }, { selectedId = it })
                }
            }
        }
    }
}

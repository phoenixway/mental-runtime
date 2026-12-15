package ua.mentalruntime.ui

import ua.mentalruntime.Store
import ua.mentalruntime.Runtime
import ua.mentalruntime.ui.library.*
import ua.mentalruntime.ui.session.SessionScreen
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private enum class Route { SESSIONS, PROTOCOLS, OPERATIONS, NEW, RUN, OP_EDIT, PROTO_EDIT, BACKUP }

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun MentalApp(store: Store) {
    var route by rememberSaveable { mutableStateOf(Route.SESSIONS) }
    var selected by rememberSaveable { mutableStateOf("") }
    var exportSessionId by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val data = store.data
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri != null) {
            try {
                val snapshot = store.data.sessions.firstOrNull { it.id == exportSessionId } ?: error("Сесію не знайдено")
                val output = context.contentResolver.openOutputStream(uri) ?: error("Не вдалося відкрити файл")
                output.use { it.write(Runtime.markdown(snapshot).toByteArray(Charsets.UTF_8)) }
                Toast.makeText(context, "Експортовано", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) { Toast.makeText(context, "Помилка експорту: ${e.message}", Toast.LENGTH_LONG).show() }
        }
        exportSessionId = ""
    }
    fun go(to: Route, id: String = "") { selected = id; route = to }
    fun back() { go(when (route) { Route.OP_EDIT -> Route.OPERATIONS; Route.PROTO_EDIT -> Route.PROTOCOLS; else -> Route.SESSIONS }) }
    val root = route in listOf(Route.SESSIONS, Route.PROTOCOLS, Route.OPERATIONS)
    if (route == Route.BACKUP) {
        BackupScreen(store, onBack = ::back)
        return
    }
    val loadError = store.loadError
    if (loadError != null) {
        Scaffold { padding ->
            Box(Modifier.padding(padding)) {
                Page {
                    Text(loadError)
                    FullButton("Резервна копія") { go(Route.BACKUP) }
                }
            }
        }
        return
    }
    val session = data.sessions.find { it.id == selected }
    if (route == Route.RUN && session != null) {
        key(session.id) {
            SessionScreen(session, store::putSession, onBack = { back() }, onExport = {
                exportSessionId = session.id
                export.launch("mentat-studio-${session.id.take(8)}.md")
            })
        }
        return
    }
    if (route == Route.OP_EDIT) {
        key(selected) {
            OperationEditor(data.operations.find { it.id == selected }, onBack = ::back) {
                store.putOperation(it)
                back()
            }
        }
        return
    }
    BackHandler(!root) { back() }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(when (route) {
                Route.SESSIONS -> "Mentat Studio"; Route.PROTOCOLS -> "Протоколи"; Route.OPERATIONS -> "Атомарні операції"
                Route.NEW -> "Нова сесія"; Route.RUN -> "Виконання"; Route.OP_EDIT -> "Редактор операції"; Route.PROTO_EDIT -> "Редактор протоколу"
                Route.BACKUP -> "Резервна копія"
            }, maxLines = 1, overflow = TextOverflow.Ellipsis) }, navigationIcon = {
                if (!root) IconButton(onClick = { back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
            }, actions = {
                if (route == Route.SESSIONS) IconButton(onClick = { go(Route.BACKUP) }) {
                    Icon(Icons.Outlined.Backup, "Резервна копія")
                }
            }, colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background))
        },
        bottomBar = { if (root) RuntimeBottomBar(
            items = listOf(NavItem("Сесії", Icons.Outlined.PlayArrow), NavItem("Протоколи", Icons.Outlined.Layers), NavItem("Операції", Icons.Outlined.Dashboard)),
            selected = listOf(Route.SESSIONS, Route.PROTOCOLS, Route.OPERATIONS).indexOf(route),
            onSelect = { go(listOf(Route.SESSIONS, Route.PROTOCOLS, Route.OPERATIONS)[it]) }
        ) }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            key(route, selected) { when (route) {
                Route.SESSIONS -> Sessions(data.sessions, { go(Route.NEW) }, { go(Route.RUN, it) }, store::deleteSession)
                Route.PROTOCOLS -> Protocols(data, { go(Route.PROTO_EDIT) }, { go(Route.PROTO_EDIT, it) }, store::deleteProtocol)
                Route.OPERATIONS -> Operations(data, { go(Route.OP_EDIT) }, { go(Route.OP_EDIT, it) }, store::deleteOperation)
                Route.NEW -> NewSession(data, { protocol, task, title, successCriteria ->
                    val s = Runtime.start(data, protocol, task, taskTitle = title, successCriteria = successCriteria)
                    store.putSession(s)
                    go(Route.RUN, s.id)
                }, { go(Route.PROTOCOLS) })
                Route.OP_EDIT, Route.BACKUP -> Unit
                Route.PROTO_EDIT -> ProtocolEditor(data.operations, data.protocols.find { it.id == selected }) { store.putProtocol(it); back() }
                Route.RUN -> Text("Сесію не знайдено.", Modifier.padding(16.dp))
            } }
        }
    }
}

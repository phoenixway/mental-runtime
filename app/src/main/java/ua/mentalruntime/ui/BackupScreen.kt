package ua.mentalruntime.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ua.mentalruntime.RuntimeData
import ua.mentalruntime.StateBackup
import ua.mentalruntime.Store
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun BackupScreen(store: Store, onBack: () -> Unit) {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    var source by rememberSaveable { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<RuntimeData?>(null) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var failed by rememberSaveable { mutableStateOf(false) }
    val busy = store.backupInProgress || (source != null && pending == null)

    fun report(text: String, error: Boolean = false) {
        message = text
        failed = error
    }

    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            message = null
            scope.launch {
                try {
                    store.writeBackup {
                        resolver.openOutputStream(uri, "wt") ?: error("Не вдалося відкрити файл для запису.")
                    }
                    report("Резервну копію збережено.")
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (e: Exception) {
                    report("Не вдалося зберегти копію. ${e.message.orEmpty()}", error = true)
                }
            }
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            message = null
            source = uri.toString()
        }
    }
    LaunchedEffect(source) {
        val uri = source?.let(Uri::parse) ?: return@LaunchedEffect
        try {
            pending = withContext(Dispatchers.IO) {
                val input = resolver.openInputStream(uri) ?: error("Не вдалося відкрити файл.")
                input.bufferedReader(Charsets.UTF_8).use { StateBackup.decode(it.readText()) }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            source = null
            report("Не вдалося прочитати резервну копію. ${e.localizedMessage.orEmpty()}", error = true)
        }
    }

    BackHandler { if (!busy) onBack() }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Резервна копія") },
            navigationIcon = {
                IconButton(onClick = onBack, enabled = !busy) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад")
                }
            }
        )
    }) { padding ->
        Box(Modifier.padding(padding)) {
            Page {
                Hint("Один JSON-файл із сесіями, чернетками, артефактами, операціями, протоколами й виконавцями.")
                FullButton("Експортувати копію", enabled = !busy && pending == null && store.loadError == null) {
                    val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
                    create.launch("mentat-studio-backup-$stamp.json")
                }
                OutlinedButton(
                    onClick = { open.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
                    enabled = !busy && pending == null,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Відновити з копії") }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                message?.let {
                    Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    pending?.let { backup ->
        fun close() { source = null; pending = null }
        Confirm(
            title = "Замінити дані резервною копією?",
            message = "Усі поточні сесії, операції, протоколи й виконавців буде замінено.\n\n" +
                "У копії: сесій — ${backup.sessions.size}, операцій — ${backup.operations.size}, протоколів — ${backup.protocols.size}, виконавців — ${backup.executors.size}.",
            action = "Замінити",
            cancel = ::close,
            yes = {
                close()
                scope.launch {
                    try {
                        store.restoreBackup(backup)
                        report("Дані відновлено.")
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (e: Exception) {
                        report("Помилка відновлення. ${e.message.orEmpty()}", error = true)
                    }
                }
            }
        )
    }
}

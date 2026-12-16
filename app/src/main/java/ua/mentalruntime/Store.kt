package ua.mentalruntime

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStream


class Store(context: Context) {
    private val prefs = context.getSharedPreferences("mental_runtime", Context.MODE_PRIVATE)
    private var legacySnapshot: Pair<Int, String>? = null
    var loadError by mutableStateOf<String?>(null)
        private set
    var backupInProgress by mutableStateOf(false)
        private set
    var data by mutableStateOf(load())
        private set
    private fun load(): RuntimeData {
        val raw = prefs.getString("data", null) ?: return seedData()
        return try {
            val json = JSONObject(raw)
            val decoded = json.data()
            val version = json.getInt("version")
            if (version < 7) legacySnapshot = version to raw
            decoded
        } catch (e: Exception) {
            // Don't silently overwrite data we cannot read.
            loadError = "Не вдалося прочитати локальне сховище: ${e.message}"
            seedData()
        }
    }
    private fun save(next: RuntimeData) {
        check(loadError == null && !backupInProgress)
        editState(next.json().toString()).apply()
        legacySnapshot = null
        data = next
    }

    private fun editState(encoded: String) = prefs.edit().putString("data", encoded).apply {
        legacySnapshot?.let { (version, raw) ->
            val backupKey = "data_v${version}_backup"
            if (!prefs.contains(backupKey)) putString(backupKey, raw)
        }
    }

    private suspend fun runBackupOperation(block: suspend () -> Unit) {
        check(!backupInProgress)
        backupInProgress = true
        try {
            withContext(NonCancellable) { block() }
        } finally {
            backupInProgress = false
        }
    }

    internal suspend fun writeBackup(openOutput: () -> OutputStream) = runBackupOperation {
        check(loadError == null)
        val snapshot = data
        withContext(Dispatchers.IO) {
            val encoded = StateBackup.encode(snapshot)
            openOutput().bufferedWriter(Charsets.UTF_8).use { it.write(encoded) }
        }
    }

    internal suspend fun restoreBackup(backup: RuntimeData) = runBackupOperation {
        withContext(Dispatchers.IO) {
            val previous = prefs.getString("data", null)
            if (!editState(backup.json().toString()).commit()) {
                prefs.edit().putString("data", previous).apply()
                error("Не вдалося зберегти відновлені дані.")
            }
        }
        data = backup
        loadError = null
        legacySnapshot = null
    }
    // Executor edits can contain long notes. Serialize and commit off the UI thread.
    // Reuse the existing exclusive storage-operation gate, so backup/restore and
    // ordinary saves cannot overtake this snapshot.
    private suspend fun saveExecutors(next: RuntimeData) = runBackupOperation {
        check(loadError == null)
        withContext(Dispatchers.IO) {
            val encoded = next.json().toString()
            val previous = prefs.getString("data", null)
            if (!editState(encoded).commit()) {
                // SharedPreferences updates its in-memory map even on commit failure.
                prefs.edit().putString("data", previous).apply()
                error("Не вдалося зберегти виконавців.")
            }
        }
        data = next
        legacySnapshot = null
    }

    suspend fun putExecutor(executor: Executor) {
        require(executor.id.isNotBlank() && executor.name.isNotBlank())
        val updated = if (data.executors.any { it.id == executor.id })
            data.executors.map { if (it.id == executor.id) executor else it }
        else data.executors + executor
        saveExecutors(data.copy(executors = updated))
    }
    suspend fun deleteExecutor(id: String) = saveExecutors(data.copy(executors = data.executors.filterNot { it.id == id }))
    fun putOperation(op: Operation) {
        require(op.name.isNotBlank() && op.variants.isNotEmpty() && op.variants.any { it.id == op.defaultVariantId } && op.variants.all { it.name.isNotBlank() && Runtime.validTemplate(it.template) })
        save(data.copy(operations = if (data.operations.any { it.id == op.id }) data.operations.map { if (it.id == op.id) op else it } else data.operations + op))
    }
    fun deleteOperation(id: String) {
        require(data.protocols.none { id in it.operationIds })
        save(data.copy(operations = data.operations.filterNot { it.id == id }))
    }
    fun putProtocol(protocol: Protocol) {
        require(protocol.name.isNotBlank() && protocol.operationIds.isNotEmpty() && protocol.operationIds.all { id -> data.operations.any { it.id == id } })
        save(data.copy(protocols = if (data.protocols.any { it.id == protocol.id }) data.protocols.map { if (it.id == protocol.id) protocol else it } else data.protocols + protocol))
    }
    fun deleteProtocol(id: String) = save(data.copy(protocols = data.protocols.filterNot { it.id == id }))
    fun putSession(session: Session) = save(data.copy(sessions = if (data.sessions.any { it.id == session.id }) data.sessions.map { if (it.id == session.id) session else it } else data.sessions + session))
    fun deleteSession(id: String) = save(data.copy(sessions = data.sessions.filterNot { it.id == id }))
}

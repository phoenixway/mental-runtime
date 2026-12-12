package ua.mentalruntime

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

private fun <T> JSONArray.items(read: (Int) -> T): List<T> = List(length(), read)
private fun <T> arr(values: List<T>, encode: (T) -> Any): JSONArray = JSONArray().apply { values.forEach { put(encode(it)) } }
private fun JSONObject.nullable(key: String): String? = if (isNull(key)) null else getString(key)
private fun Operation.json() = JSONObject().put("id", id).put("name", name).put("template", template)
private fun JSONObject.operation() = Operation(getString("id"), getString("name"), getString("template"))
private fun Protocol.json() = JSONObject().put("id", id).put("name", name).put("operations", arr(operationIds) { it })
private fun JSONObject.protocol() = Protocol(getString("id"), getString("name"), getJSONArray("operations").let { a -> a.items { a.getString(it) } })
private fun Stage.json() = JSONObject().put("operation", operation.json()).put("prompt", prompt).put("draft", draft)
    .put("approved", approved ?: JSONObject.NULL).put("approvedPrompt", approvedPrompt ?: JSONObject.NULL)
    .put("included", arr(included) { it }).put("initialized", initialized)
    .put("approvedIncluded", approvedIncluded?.let { arr(it) { n -> n } } ?: JSONObject.NULL)
private fun JSONObject.stage() = Stage(getJSONObject("operation").operation(), getString("prompt"), getString("draft"),
    nullable("approved"), nullable("approvedPrompt"), getJSONArray("included").let { a -> a.items { a.getInt(it) } }, getBoolean("initialized"),
    optJSONArray("approvedIncluded")?.let { a -> a.items { a.getInt(it) } })
private fun Session.json() = JSONObject().put("id", id).put("task", task).put("protocolName", protocolName)
    .put("stages", arr(stages) { it.json() }).put("current", current).put("createdAt", createdAt)
private fun JSONObject.session() = Session(getString("id"), getString("task"), getString("protocolName"),
    getJSONArray("stages").let { a -> a.items { a.getJSONObject(it).stage() } }, getInt("current"), getLong("createdAt"))
private fun RuntimeData.json() = JSONObject().put("version", 1).put("operations", arr(operations) { it.json() })
    .put("protocols", arr(protocols) { it.json() }).put("sessions", arr(sessions) { it.json() })
private fun JSONObject.data(): RuntimeData {
    require(getInt("version") == 1) { "Непідтримувана версія даних" }
    return RuntimeData(getJSONArray("operations").let { a -> a.items { a.getJSONObject(it).operation() } },
        getJSONArray("protocols").let { a -> a.items { a.getJSONObject(it).protocol() } },
        getJSONArray("sessions").let { a -> a.items { a.getJSONObject(it).session() } })
}

class Store(context: Context) {
    private val prefs = context.getSharedPreferences("mental_runtime", Context.MODE_PRIVATE)
    var loadError: String? = null
        private set
    var data by mutableStateOf(load())
        private set
    private fun load(): RuntimeData {
        val raw = prefs.getString("data", null) ?: return seedData()
        return try { JSONObject(raw).data() } catch (e: Exception) {
            // Don't silently overwrite data we cannot read.
            loadError = "Не вдалося прочитати локальне сховище: ${e.message}"
            seedData()
        }
    }
    private fun save(next: RuntimeData) {
        check(loadError == null)
        prefs.edit().putString("data", next.json().toString()).apply()
        data = next
    }
    fun putOperation(op: Operation) {
        require(op.name.isNotBlank() && Runtime.validTemplate(op.template))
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

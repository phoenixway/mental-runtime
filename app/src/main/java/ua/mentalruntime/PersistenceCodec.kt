package ua.mentalruntime

import org.json.JSONArray
import org.json.JSONObject

private fun <T> JSONArray.items(read: (Int) -> T): List<T> = List(length(), read)
private fun <T> arr(values: List<T>, encode: (T) -> Any): JSONArray = JSONArray().apply { values.forEach { put(encode(it)) } }
private fun JSONObject.nullable(key: String): String? = if (isNull(key)) null else getString(key)
private fun Operation.json() = JSONObject().put("id", id).put("name", name).put("template", template)
private fun JSONObject.operation() = Operation(getString("id"), getString("name"), getString("template"))
private fun Protocol.json() = JSONObject().put("id", id).put("name", name).put("operations", arr(operationIds) { it })
private fun JSONObject.protocol() = Protocol(getString("id"), getString("name"), getJSONArray("operations").let { a -> a.items { a.getString(it) } })
private fun Stage.json() = JSONObject().put("operation", operation.json()).put("prompt", prompt)
    .put("draftArtifacts", arr(draftArtifacts) { it })
    .put("approvedArtifacts", approvedArtifacts?.let { arr(it) { text -> text } } ?: JSONObject.NULL)
    .put("approvedPrompt", approvedPrompt ?: JSONObject.NULL)
    .put("included", arr(included) { it }).put("initialized", initialized)
    .put("approvedIncluded", approvedIncluded?.let { arr(it) { n -> n } } ?: JSONObject.NULL)

private fun JSONObject.stage(version: Int): Stage {
    // V1 stored one plain string. Preserve its content as one artifact, even if it contains headings.
    val draft = if (version == 1) getString("draft").let { if (it.isEmpty()) emptyList() else listOf(it) }
        else getJSONArray("draftArtifacts").let { a -> a.items { a.getString(it) } }
    val approved = if (version == 1) nullable("approved")?.let { listOf(it) }
        else if (isNull("approvedArtifacts")) null else getJSONArray("approvedArtifacts").let { a -> a.items { a.getString(it) } }
    return Stage(operation = getJSONObject("operation").operation(), prompt = getString("prompt"),
        draftArtifacts = draft, approvedArtifacts = approved, approvedPrompt = nullable("approvedPrompt"),
        included = getJSONArray("included").let { a -> a.items { a.getInt(it) } }, initialized = getBoolean("initialized"),
        approvedIncluded = optJSONArray("approvedIncluded")?.let { a -> a.items { a.getInt(it) } })
}
private fun Session.json() = JSONObject().put("id", id).put("task", task).put("protocolName", protocolName)
    .put("stages", arr(stages) { it.json() }).put("current", current).put("createdAt", createdAt)
private fun JSONObject.session(version: Int) = Session(getString("id"), getString("task"), getString("protocolName"),
    getJSONArray("stages").let { a -> a.items { a.getJSONObject(it).stage(version) } }, getInt("current"), getLong("createdAt"))
internal fun RuntimeData.json() = JSONObject().put("version", 2).put("operations", arr(operations) { it.json() })
    .put("protocols", arr(protocols) { it.json() }).put("sessions", arr(sessions) { it.json() })
internal fun JSONObject.data(): RuntimeData {
    val version = getInt("version")
    require(version in 1..2) { "Непідтримувана версія даних" }
    return RuntimeData(getJSONArray("operations").let { a -> a.items { a.getJSONObject(it).operation() } },
        getJSONArray("protocols").let { a -> a.items { a.getJSONObject(it).protocol() } },
        getJSONArray("sessions").let { a -> a.items { a.getJSONObject(it).session(version) } })
}


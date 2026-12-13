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
private fun Artifact.json() = JSONObject().put("id", id).put("text", text)
    .put("title", metadata.title).put("executor", metadata.executor).put("model", metadata.model).put("comment", metadata.comment)
private fun JSONObject.artifact() = Artifact(text = getString("text"), id = getString("id"),
    metadata = ArtifactMetadata(optString("title", ""), optString("executor", ""), optString("model", ""), optString("comment", "")))
private fun Stage.json() = JSONObject().put("operation", operation.json()).put("prompt", prompt)
    .put("draftArtifacts", arr(draftArtifacts) { it.json() })
    .put("approvedArtifacts", approvedArtifacts?.let { arr(it) { artifact -> artifact.json() } } ?: JSONObject.NULL)
    .put("approvedPrompt", approvedPrompt ?: JSONObject.NULL)
    .put("included", arr(included) { it }).put("initialized", initialized)
    .put("approvedIncluded", approvedIncluded?.let { arr(it) { n -> n } } ?: JSONObject.NULL)

private fun JSONObject.stage(version: Int): Stage {
    // v1/v2 had no IDs. Share IDs for equal approved/draft entries, preserving clean stages.
    val legacyIds = mutableMapOf<Int, String>()
    fun legacyArtifact(i: Int, text: String) = Artifact(text, id = legacyIds.getOrPut(i) { newId() })
    val draft = when (version) {
        1 -> getString("draft").let { if (it.isEmpty()) emptyList() else listOf(legacyArtifact(0, it)) }
        2 -> getJSONArray("draftArtifacts").let { a -> a.items { legacyArtifact(it, a.getString(it)) } }
        else -> getJSONArray("draftArtifacts").let { a -> a.items { a.getJSONObject(it).artifact() } }
    }
    val approved = when {
        version == 1 -> nullable("approved")?.let { listOf(legacyArtifact(0, it)) }
        isNull("approvedArtifacts") -> null
        version == 2 -> getJSONArray("approvedArtifacts").let { a -> a.items { legacyArtifact(it, a.getString(it)) } }
        else -> getJSONArray("approvedArtifacts").let { a -> a.items { a.getJSONObject(it).artifact() } }
    }
    return Stage(operation = getJSONObject("operation").operation(), prompt = getString("prompt"),
        draftArtifacts = draft, approvedArtifacts = approved, approvedPrompt = nullable("approvedPrompt"),
        included = getJSONArray("included").let { a -> a.items { a.getInt(it) } }, initialized = getBoolean("initialized"),
        approvedIncluded = optJSONArray("approvedIncluded")?.let { a -> a.items { a.getInt(it) } })
}
private fun Session.json() = JSONObject().put("id", id).put("task", task).put("protocolName", protocolName)
    .put("stages", arr(stages) { it.json() }).put("current", current).put("createdAt", createdAt)
private fun JSONObject.session(version: Int) = Session(getString("id"), getString("task"), getString("protocolName"),
    getJSONArray("stages").let { a -> a.items { a.getJSONObject(it).stage(version) } }, getInt("current"), getLong("createdAt"))
internal fun RuntimeData.json() = JSONObject().put("version", 3).put("operations", arr(operations) { it.json() })
    .put("protocols", arr(protocols) { it.json() }).put("sessions", arr(sessions) { it.json() })
internal fun JSONObject.data(): RuntimeData {
    val version = getInt("version")
    require(version in 1..3) { "Непідтримувана версія даних" }
    return RuntimeData(getJSONArray("operations").let { a -> a.items { a.getJSONObject(it).operation() } },
        getJSONArray("protocols").let { a -> a.items { a.getJSONObject(it).protocol() } },
        getJSONArray("sessions").let { a -> a.items { a.getJSONObject(it).session(version) } })
}


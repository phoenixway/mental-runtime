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
private fun ArtifactRef.json() = JSONObject().put("stage", stageIndex).put("id", artifactId)
private fun JSONObject.artifactRef() = ArtifactRef(getInt("stage"), getString("id"))
private fun Stage.json() = JSONObject().put("operation", operation.json()).put("prompt", prompt)
    .put("draftArtifacts", arr(draftArtifacts) { it.json() })
    .put("approvedArtifacts", approvedArtifacts?.let { arr(it) { artifact -> artifact.json() } } ?: JSONObject.NULL)
    .put("approvedPrompt", approvedPrompt ?: JSONObject.NULL)
    .put("includedArtifacts", arr(includedArtifacts) { it.json() }).put("initialized", initialized)
    .put("approvedIncludedArtifacts", approvedIncludedArtifacts?.let { arr(it) { ref -> ref.json() } } ?: JSONObject.NULL)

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
        initialized = getBoolean("initialized"),
        includedArtifacts = if (version >= 4) getJSONArray("includedArtifacts").let { a -> a.items { a.getJSONObject(it).artifactRef() } } else emptyList(),
        approvedIncludedArtifacts = if (version >= 4) optJSONArray("approvedIncludedArtifacts")?.let { a -> a.items { a.getJSONObject(it).artifactRef() } } else null)
}
private fun Session.json() = JSONObject().put("id", id).put("task", task).put("protocolName", protocolName)
    .put("stages", arr(stages) { it.json() }).put("current", current).put("createdAt", createdAt)
private fun JSONObject.session(version: Int): Session {
    val rawStages = getJSONArray("stages")
    val session = Session(getString("id"), getString("task"), getString("protocolName"),
        rawStages.items { rawStages.getJSONObject(it).stage(version) }, getInt("current"), getLong("createdAt"))
    if (version >= 4) {
        session.stages.forEachIndexed { i, stage ->
            ArtifactContext.resolve(session, i, stage.includedArtifacts)
            stage.approvedIncludedArtifacts?.let { ArtifactContext.resolve(session, i, it) }
        }
        return session
    }
    // Resolve old stage-level selections after every approved artifact has an ID.
    // Do not regenerate prompts: existing manual edits are preserved exactly.
    return session.copy(stages = session.stages.mapIndexed { i, stage ->
        val raw = rawStages.getJSONObject(i)
        fun refs(key: String): List<ArtifactRef>? = raw.optJSONArray(key)?.let { a ->
            ArtifactContext.fromStages(session, i, a.items { a.getInt(it) })
        }
        stage.copy(includedArtifacts = refs("included").orEmpty(), approvedIncludedArtifacts = refs("approvedIncluded"))
    })
}
internal fun RuntimeData.json() = JSONObject().put("version", 4).put("operations", arr(operations) { it.json() })
    .put("protocols", arr(protocols) { it.json() }).put("sessions", arr(sessions) { it.json() })
internal fun JSONObject.data(): RuntimeData {
    val version = getInt("version")
    require(version in 1..4) { "Непідтримувана версія даних" }
    return RuntimeData(getJSONArray("operations").let { a -> a.items { a.getJSONObject(it).operation() } },
        getJSONArray("protocols").let { a -> a.items { a.getJSONObject(it).protocol() } },
        getJSONArray("sessions").let { a -> a.items { a.getJSONObject(it).session(version) } })
}


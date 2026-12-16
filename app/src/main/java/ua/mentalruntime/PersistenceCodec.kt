package ua.mentalruntime

import org.json.JSONArray
import org.json.JSONObject

private fun <T> JSONArray.items(read: (Int) -> T): List<T> = List(length(), read)
private fun <T> arr(values: List<T>, encode: (T) -> Any): JSONArray = JSONArray().apply { values.forEach { put(encode(it)) } }
private fun JSONObject.nullable(key: String): String? = if (isNull(key)) null else getString(key)
private fun OperationVariant.json() = JSONObject().put("id", id).put("name", name)
    .put("description", description).put("template", template)
private fun JSONObject.variant() = OperationVariant(getString("id"), getString("name"),
    optString("description", ""), getString("template"))
private fun Operation.json() = JSONObject().put("id", id).put("name", name)
    .put("variants", arr(variants) { it.json() })
    .put("defaultVariantId", defaultVariantId)
private fun JSONObject.operation(version: Int): Operation = if (version < 6) {
    Operation(getString("id"), getString("name"), getString("template"))
} else {
    val variants = getJSONArray("variants").let { a -> a.items { a.getJSONObject(it).variant() } }
    Operation(getString("id"), getString("name"), variants, getString("defaultVariantId"))
}
private fun Protocol.json() = JSONObject().put("id", id).put("name", name).put("operations", arr(operationIds) { it })
private fun JSONObject.protocol() = Protocol(getString("id"), getString("name"), getJSONArray("operations").let { a -> a.items { a.getString(it) } })
private fun Artifact.json() = JSONObject().put("id", id).put("text", text)
    .put("roundId", roundId).put("sourcePrompt", sourcePrompt ?: JSONObject.NULL)
    .put("variantId", variantId ?: JSONObject.NULL).put("variantName", variantName ?: JSONObject.NULL)
    .put("title", metadata.title).put("executor", metadata.executor).put("model", metadata.model).put("comment", metadata.comment)
private fun JSONObject.artifact() = Artifact(text = getString("text"), id = getString("id"),
    metadata = ArtifactMetadata(optString("title", ""), optString("executor", ""), optString("model", ""), optString("comment", "")), roundId = optString("roundId", INITIAL_ROUND), sourcePrompt = nullable("sourcePrompt"), variantId = nullable("variantId"), variantName = nullable("variantName"))
private fun ArtifactRef.json() = JSONObject().put("stage", stageIndex).put("id", artifactId)
private fun JSONObject.artifactRef() = ArtifactRef(getInt("stage"), getString("id"))
private fun ExecutionRound.json() = JSONObject().put("id", id).put("title", title).put("instruction", instruction)
    .put("contextRefs", arr(contextRefs) { it.json() }).put("finalPrompt", finalPrompt).put("variantId", variantId).put("promptEdited", promptEdited)
private fun JSONObject.round(version: Int, operation: Operation) = ExecutionRound(getString("id"), getString("title"), getString("instruction"),
    getJSONArray("contextRefs").let { a -> a.items { a.getJSONObject(it).artifactRef() } }, getString("finalPrompt"),
    if (version >= 6) getString("variantId") else operation.defaultVariantId, if (version >= 6) optBoolean("promptEdited", false) else true)
private fun Stage.json() = JSONObject().put("operation", operation.json()).put("prompt", prompt)
    .put("draftArtifacts", arr(draftArtifacts) { it.json() })
    .put("approvedArtifacts", approvedArtifacts?.let { arr(it) { artifact -> artifact.json() } } ?: JSONObject.NULL)
    .put("approvedPrompt", approvedPrompt ?: JSONObject.NULL)
    .put("includedArtifacts", arr(includedArtifacts) { it.json() }).put("initialized", initialized)
    .put("approvedIncludedArtifacts", approvedIncludedArtifacts?.let { arr(it) { ref -> ref.json() } } ?: JSONObject.NULL)
    .put("rounds", arr(rounds) { it.json() }).put("activeRoundId", activeRoundId)
    .put("outputIds", outputIds?.let { arr(it.toList()) { id -> id } } ?: JSONObject.NULL)
    .put("approvedRounds", approvedRounds?.let { arr(it) { r -> r.json() } } ?: JSONObject.NULL)
    .put("approvedAllArtifacts", approvedAllArtifacts?.let { arr(it) { a -> a.json() } } ?: JSONObject.NULL)
    .put("variantId", variantId).put("promptEdited", promptEdited)
    .put("approvedVariantId", approvedVariantId ?: JSONObject.NULL).put("approvedPromptEdited", approvedPromptEdited ?: JSONObject.NULL)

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
    val operation = getJSONObject("operation").operation(version)
    val initialized = getBoolean("initialized")
    val approvedPrompt = nullable("approvedPrompt")
    val stage = Stage(operation = operation, prompt = getString("prompt"),
        draftArtifacts = draft, approvedArtifacts = approved, approvedPrompt = approvedPrompt,
        initialized = initialized,
        includedArtifacts = if (version >= 4) getJSONArray("includedArtifacts").let { a -> a.items { a.getJSONObject(it).artifactRef() } } else emptyList(),
        approvedIncludedArtifacts = if (version >= 4) optJSONArray("approvedIncludedArtifacts")?.let { a -> a.items { a.getJSONObject(it).artifactRef() } } else null,
        rounds = if (version >= 5) optJSONArray("rounds")?.let { a -> a.items { a.getJSONObject(it).round(version, operation) } }.orEmpty() else emptyList(),
        activeRoundId = if (version >= 5) optString("activeRoundId", INITIAL_ROUND) else INITIAL_ROUND,
        outputIds = if (version >= 5) optJSONArray("outputIds")?.let { a -> a.items { a.getString(it) }.toSet() } else null,
        approvedRounds = if (version >= 5) optJSONArray("approvedRounds")?.let { a -> a.items { a.getJSONObject(it).round(version, operation) } } else null,
        approvedAllArtifacts = if (version >= 5) optJSONArray("approvedAllArtifacts")?.let { a -> a.items { a.getJSONObject(it).artifact() } } else null,
        variantId = if (version >= 6) optString("variantId", operation.defaultVariantId) else operation.defaultVariantId,
        promptEdited = if (version >= 6) optBoolean("promptEdited", false) else initialized,
        approvedVariantId = if (version >= 6) nullable("approvedVariantId") else approvedPrompt?.let { operation.defaultVariantId },
        approvedPromptEdited = if (version >= 6) {
            if (isNull("approvedPromptEdited")) null else getBoolean("approvedPromptEdited")
        } else approvedPrompt?.let { true })
    if (version >= 6) {
        val ids = operation.variants.map { it.id }.toSet()
        val selections = listOfNotNull(stage.variantId, stage.approvedVariantId) +
            (stage.rounds + stage.approvedRounds.orEmpty()).map { it.variantId }
        require(ids.containsAll(selections)) { "Відсутній вибраний варіант операції" }
    }
    return stage
}
private fun Session.json() = JSONObject().put("id", id).put("task", task).put("protocolName", protocolName)
    .put("taskTitle", taskTitle).put("successCriteria", successCriteria)
    .put("stages", arr(stages) { it.json() }).put("current", current).put("createdAt", createdAt)
private fun JSONObject.session(version: Int): Session {
    val rawStages = getJSONArray("stages")
    val session = Session(getString("id"), getString("task"), getString("protocolName"),
        rawStages.items { rawStages.getJSONObject(it).stage(version) }, getInt("current"), getLong("createdAt"),
        taskTitle = optString("taskTitle", ""), successCriteria = optString("successCriteria", ""))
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
private fun Executor.json() = JSONObject().put("id", id).put("name", name)
    .put("provider", provider).put("profile", profile).put("recommendedParameters", recommendedParameters).put("notes", notes)
private fun JSONObject.executor() = Executor(getString("id"), getString("name"),
    optString("provider", ""), optString("profile", ""), optString("recommendedParameters", ""), optString("notes", ""))
internal fun RuntimeData.json() = JSONObject().put("version", 7).put("operations", arr(operations) { it.json() })
    .put("protocols", arr(protocols) { it.json() }).put("sessions", arr(sessions) { it.json() })
    .put("executors", arr(executors) { it.json() })
internal fun JSONObject.data(): RuntimeData {
    val version = getInt("version")
    require(version in 1..7) { "Непідтримувана версія даних" }
    val executors = if (version >= 7) getJSONArray("executors").let { a -> a.items { a.getJSONObject(it).executor() } } else emptyList()
    require(executors.all { it.id.isNotBlank() && it.name.isNotBlank() } &&
        executors.map { it.id }.toSet().size == executors.size) { "Некоректні ідентифікатори або назви виконавців" }
    return RuntimeData(getJSONArray("operations").let { a -> a.items { a.getJSONObject(it).operation(version) } },
        getJSONArray("protocols").let { a -> a.items { a.getJSONObject(it).protocol() } },
        getJSONArray("sessions").let { a -> a.items { a.getJSONObject(it).session(version) } }, executors)
}


package ua.mentalruntime

import org.json.JSONArray
import org.json.JSONObject

// JVM test: requires a real org.json implementation (not Android SDK's stub jar).
fun main() {
    val legacy = JSONObject("""{
      "version":1,"operations":[],"protocols":[],"sessions":[{
        "id":"session1","task":"Task","protocolName":"Protocol","current":1,"createdAt":123,
        "stages":[{
          "operation":{"id":"op1","name":"First","template":"{{task}} {{previous_artifacts}}"},
          "prompt":"Edited prompt","draft":"Edited draft\n#### Артефакт 2\nLiteral text",
          "approved":"Original approved","approvedPrompt":"Original prompt",
          "included":[],"initialized":true,"approvedIncluded":[]
        },{
          "operation":{"id":"op2","name":"Second","template":"{{task}} {{previous_artifacts}}"},
          "prompt":"Existing manually edited prompt","draft":"","approved":null,"approvedPrompt":null,
          "included":[0],"initialized":true,"approvedIncluded":null
        }]
      }]
    }""")
    val migrated = legacy.data()
    check(migrated.sessions.single().stages[0].operation.defaultVariantId == legacy.data().sessions.single().stages[0].operation.defaultVariantId)
    val session = migrated.sessions.single()
    check(session.displayTaskTitle == "Task" && session.taskBrief == "Task")
    check(session.current == 1 && session.reachable(1))
    check(session.stages[0].draftArtifacts.map { it.text } == listOf("Edited draft\n#### Артефакт 2\nLiteral text"))
    check(session.stages[0].approvedArtifacts?.map { it.text } == listOf("Original approved"))
    check(session.stages[0].dirty)
    check(session.stages[1].draftArtifacts.isEmpty())
    check(session.stages[1].approvedArtifacts == null)
    check(session.stages[1].prompt == "Existing manually edited prompt")
    val next = Runtime.addArtifact(session, "First new artifact")
    val next2 = Runtime.addArtifact(next, "Second new artifact")
    val data2 = migrated.copy(sessions = listOf(next2))
    val encoded = data2.json()
    check(encoded.getInt("version") == 7)
    check(JSONObject(encoded.toString()).data() == data2)
    fun JSONArray.objects() = (0 until length()).map(::getJSONObject)
    fun JSONObject.useLegacyTemplate() {
        val variants = getJSONArray("variants").objects()
        val default = variants.single { it.getString("id") == getString("defaultVariantId") }
        put("template", default.getString("template"))
        remove("variants")
        remove("defaultVariantId")
    }
    fun legacyOperations(json: JSONObject) {
        json.getJSONArray("operations").objects().forEach { it.useLegacyTemplate() }
        val stages = json.getJSONArray("sessions").objects().flatMap { it.getJSONArray("stages").objects() }
        for (stage in stages) {
            stage.getJSONObject("operation").useLegacyTemplate()
            listOf("variantId", "promptEdited", "approvedVariantId", "approvedPromptEdited").forEach { stage.remove(it) }
            for (key in listOf("draftArtifacts", "approvedArtifacts", "approvedAllArtifacts")) {
                stage.optJSONArray(key)?.objects().orEmpty().forEach { artifact ->
                    artifact.remove("variantId")
                    artifact.remove("variantName")
                }
            }
            for (key in listOf("rounds", "approvedRounds")) {
                stage.optJSONArray(key)?.objects().orEmpty().forEach { round ->
                    round.remove("variantId")
                    round.remove("promptEdited")
                }
            }
        }
    }
    val op = Operation("variant-op", "Variant operation", listOf(
        OperationVariant("v-default", "Standard", template = "{{task}} {{previous_artifacts}}"),
        OperationVariant("v-alt", "Alternative", "Alternate", "{{task}}\n{{previous_artifacts}}")
    ), "v-alt")
    val variantSession = migrated.sessions.single().let { s -> s.copy(current = 0, stages = listOf(s.stages[0].copy(
        operation = op, variantId = "v-alt", promptEdited = true, approvedVariantId = "v-default", approvedPromptEdited = false,
        draftArtifacts = s.stages[0].draftArtifacts.map { it.copy(roundId = "round-1", sourcePrompt = "source", variantId = "v-alt", variantName = "Alternative") },
        rounds = listOf(ExecutionRound("round-1", "More", "Expand", emptyList(), "round prompt", "v-alt", true)),
        approvedRounds = listOf(ExecutionRound("round-approved", "Review", "Review", emptyList(), "approved round prompt", "v-default", false))
    ))) }
    val variantRoundTrip = RuntimeData(listOf(op), emptyList(), listOf(variantSession))
    check(JSONObject(variantRoundTrip.json().toString()).data() == variantRoundTrip)
    val legacyV5Variants = variantRoundTrip.json().put("version", 5).also(::legacyOperations)
    val migratedV5 = legacyV5Variants.data()
    val migratedV5Variant = migratedV5.sessions.single().stages.single()
    val standard = migratedV5.operations.single().defaultVariant
    check(migratedV5.operations.single().id == op.id)
    check(standard.name == "Стандартний" && standard.template == op.defaultVariant.template)
    check(migratedV5Variant.variantId == standard.id && migratedV5Variant.promptEdited)
    check(migratedV5Variant.prompt == variantSession.stages.single().prompt)
    check(migratedV5Variant.approvedVariantId == standard.id && migratedV5Variant.approvedPromptEdited == true)
    check(migratedV5Variant.rounds.single().variantId == standard.id && migratedV5Variant.rounds.single().promptEdited)
    check(migratedV5Variant.rounds.single().finalPrompt == "round prompt")
    check(migratedV5Variant.draftArtifacts.single().variantId == null && migratedV5Variant.draftArtifacts.single().roundId == "round-1" && migratedV5Variant.draftArtifacts.single().sourcePrompt == "source")
    check(migratedV5Variant.approvedArtifacts!!.single().variantId == null)
    val named = next2.copy(taskTitle = "Short name", successCriteria = "Document two options")
    val namedData = migrated.copy(sessions = listOf(named))
    check(JSONObject(namedData.json().toString()).data() == namedData)
    val oldV5 = namedData.json().put("version", 5)
    oldV5.getJSONArray("sessions").getJSONObject(0).apply {
        remove("taskTitle")
        remove("successCriteria")
    }
    legacyOperations(oldV5)
    check(oldV5.data().sessions.single().stages[0].variantId == data2.sessions.single().stages[0].operation.defaultVariantId)
    val v2 = JSONObject("""{
      "version":2,"operations":[],"protocols":[],"sessions":[{
        "id":"s2","task":"Task","protocolName":"Protocol","current":1,"createdAt":123,
        "stages":[{
          "operation":{"id":"op1","name":"First","template":"{{task}} {{previous_artifacts}}"},
          "prompt":"p","draftArtifacts":["A","B"],"approvedArtifacts":["A","B"],"approvedPrompt":"p",
          "included":[],"initialized":true,"approvedIncluded":[]
        },{
          "operation":{"id":"op2","name":"Second","template":"{{task}} {{previous_artifacts}}"},
          "prompt":"Edited prompt","draftArtifacts":["C"],"approvedArtifacts":null,"approvedPrompt":null,
          "included":[0],"initialized":true,"approvedIncluded":null
        }]
      }]
    }""")
    val fromV2 = v2.data()
    val stage = fromV2.sessions.single().stages[0]
    check(!stage.dirty && stage.approvedArtifacts == stage.draftArtifacts)
    check(stage.draftArtifacts.map { it.text } == listOf("A", "B"))
    check(stage.draftArtifacts.map { it.id }.distinct().size == 2)
    check(stage.draftArtifacts.all { it.metadata == ArtifactMetadata() })
    val updated = Runtime.updateArtifact(fromV2.sessions.single(), 0, "C", ArtifactMetadata("Named", "Executor", "Model", "Comment"))
    val v3 = fromV2.copy(sessions = listOf(updated))
    check(JSONObject(v3.json().toString()).data() == v3)
    // Simulate a v3 persisted session with explicit stage-level choices.
    val oldV3 = v3.json().put("version", 3).also(::legacyOperations)
    val rawStages = oldV3.getJSONArray("sessions").getJSONObject(0).getJSONArray("stages")
    for (i in 0 until rawStages.length()) {
        val stageJson = rawStages.getJSONObject(i)
        stageJson.remove("includedArtifacts")
        stageJson.remove("approvedIncludedArtifacts")
        stageJson.put("included", if (i == 0) JSONArray() else JSONArray().put(0))
        stageJson.put("approvedIncluded", if (i == 0) JSONArray() else JSONObject.NULL)
    }
    val migratedV3 = oldV3.data()
    val current = migratedV3.sessions.single()
    check(current.stages[1].prompt == "Edited prompt")
    val refs = ArtifactContext.available(current, 1).map { it.ref }
    check(current.stages[1].includedArtifacts == refs)
    check(refs.size == 2)
    val filtered = Runtime.rebuildSelected(current, 1, listOf(refs[1]))
    val selectedData = migratedV3.copy(sessions = listOf(filtered))
    check(JSONObject(selectedData.json().toString()).data() == selectedData)
    val approvedData = migratedV3.copy(sessions = listOf(Runtime.approve(filtered)))
    check(JSONObject(approvedData.json().toString()).data() == approvedData)
    check(approvedData.sessions.single().stages[1].approvedIncludedArtifacts == listOf(refs[1]))
    val oldV4 = approvedData.json().put("version", 4).also(::legacyOperations)
    val migratedV4 = oldV4.data()
    var roundSession = Runtime.initialize(migratedV4.sessions.single(), 1)
    check(roundSession.stages[1].rounds.isEmpty())
    check(roundSession.stages[1].prompt == approvedData.sessions.single().stages[1].prompt)
    roundSession = RoundRuntime.configure(roundSession, null, "More", "Expand", RoundRuntime.defaults(roundSession))
    roundSession = Runtime.addArtifact(roundSession, "New round result")
    val result = roundSession.stages[1].draftArtifacts.last()
    roundSession = RoundRuntime.selectOutputs(roundSession, setOf(result.id))
    roundSession = Runtime.approve(roundSession, true)
    val roundData = migratedV4.copy(sessions = listOf(roundSession))
    check(JSONObject(roundData.json().toString()).data() == roundData)
    check(roundSession.stages[1].approvedAllArtifacts!!.size > roundSession.stages[1].approvedArtifacts!!.size)
    println("OK: v1–v5 migration and v6 variant, round, provenance, and output round-trip")
}

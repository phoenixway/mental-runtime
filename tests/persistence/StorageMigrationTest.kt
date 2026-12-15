package ua.mentalruntime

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
    check(encoded.getInt("version") == 5)
    check(JSONObject(encoded.toString()).data() == data2)
    val named = next2.copy(taskTitle = "Short name", successCriteria = "Document two options")
    val namedData = migrated.copy(sessions = listOf(named))
    check(JSONObject(namedData.json().toString()).data() == namedData)
    val oldV5 = namedData.json()
    oldV5.getJSONArray("sessions").getJSONObject(0).apply {
        remove("taskTitle")
        remove("successCriteria")
    }
    check(oldV5.data() == data2)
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
    val oldV3 = v3.json().put("version", 3)
    val rawStages = oldV3.getJSONArray("sessions").getJSONObject(0).getJSONArray("stages")
    for (i in 0 until rawStages.length()) {
        val stageJson = rawStages.getJSONObject(i)
        stageJson.remove("includedArtifacts")
        stageJson.remove("approvedIncludedArtifacts")
        stageJson.put("included", if (i == 0) org.json.JSONArray() else org.json.JSONArray().put(0))
        stageJson.put("approvedIncluded", if (i == 0) org.json.JSONArray() else JSONObject.NULL)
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
    val oldV4 = approvedData.json().put("version", 4)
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
    println("OK: v1–v4 migration and v5 round/output round-trip")
}

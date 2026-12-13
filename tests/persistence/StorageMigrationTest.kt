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
    check(encoded.getInt("version") == 3)
    check(JSONObject(encoded.toString()).data() == data2)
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
    println("OK: v1/v2 migration, approved identity, v3 metadata round-trip")
}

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
    check(session.stages[0].draftArtifacts == listOf("Edited draft\n#### Артефакт 2\nLiteral text"))
    check(session.stages[0].approvedArtifacts == listOf("Original approved"))
    check(session.stages[0].dirty)
    check(session.stages[1].draftArtifacts.isEmpty())
    check(session.stages[1].approvedArtifacts == null)
    check(session.stages[1].prompt == "Existing manually edited prompt")
    val next = Runtime.addArtifact(session, "First new artifact")
    val next2 = Runtime.addArtifact(next, "Second new artifact")
    val data2 = migrated.copy(sessions = listOf(next2))
    val encoded = data2.json()
    check(encoded.getInt("version") == 2)
    check(JSONObject(encoded.toString()).data() == data2)
    println("OK: v1 migration and v2 round-trip")
}

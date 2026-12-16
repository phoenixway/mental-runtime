package ua.mentalruntime

import org.json.JSONArray
import org.json.JSONObject

fun main() {
    val library = seedData()
    val protocol = library.protocols.single()
    var session = Runtime.start(library, protocol, "Опис\nзавдання", "Назва", "Два варіанти")
    session = Runtime.addArtifact(session, "Затверджений результат", ArtifactMetadata("Результат", "Людина"))
    session = Runtime.approve(session)
    val input = ArtifactContext.available(session, 1).single().ref
    session = RoundRuntime.configure(session, null, "Повтор", "Уточни висновки", setOf(input))
    session = RoundRuntime.updatePrompt(session, "Промпт із ручними правками")
    session = Runtime.addArtifact(session, "Внутрішній артефакт")
    session = Runtime.addArtifact(session, "Вихідний артефакт")
    session = RoundRuntime.selectOutputs(session, setOf(session.stages[1].draftArtifacts.last().id))
    val executor = Executor("local-model", "Gemma", "Ollama", "# Профіль\nІдеї", "num_ctx: 8192", "Спостереження")
    val data = library.copy(sessions = listOf(session), executors = listOf(executor))
    val encoded = StateBackup.encode(data)
    check(StateBackup.decode(encoded) == data)
    val v6 = data.json().put("version", 6).apply { remove("executors") }
    check(StateBackup.decode(v6.toString()) == data.copy(executors = emptyList()))
    check(StateBackup.decode("\uFEFF$encoded") == data)
    val empty = RuntimeData(emptyList(), emptyList(), emptyList())
    check(StateBackup.decode(StateBackup.encode(empty)) == empty)

    fun reject(broken: JSONObject) {
        check(runCatching { StateBackup.decode(broken.toString()) }.isFailure)
    }
    check(runCatching { StateBackup.decode("# Markdown") }.isFailure)
    check(runCatching { StateBackup.decode(encoded + "{}") }.isFailure)
    check(runCatching { StateBackup.decode(encoded.dropLast(10)) }.isFailure)
    reject(data.json().put("version", 100))
    reject(data.json().apply { remove("executors") })
    reject(data.json().apply { val a = getJSONArray("executors"); a.put(a.getJSONObject(0)) })
    reject(data.json().apply { getJSONArray("executors").getJSONObject(0).put("name", " ") })
    reject(data.json().put("protocols", JSONArray().put(
        JSONObject().put("id", "bad").put("name", "Broken").put("operations", JSONArray().put("absent"))
    )))
    reject(data.json().apply { getJSONArray("sessions").getJSONObject(0).put("current", 999) })
    reject(data.json().apply {
        val sessions = getJSONArray("sessions")
        sessions.put(sessions.getJSONObject(0))
    })
    reject(data.json().apply {
        getJSONArray("sessions").getJSONObject(0).getJSONArray("stages").getJSONObject(1)
            .put("activeRoundId", "absent")
    })
    println("OK: full state backup, saved drafts and provenance, and malformed import rejection")
}

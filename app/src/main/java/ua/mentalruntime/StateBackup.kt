package ua.mentalruntime

import org.json.JSONObject
import org.json.JSONTokener
import org.json.JSONException

internal object StateBackup {
    fun encode(data: RuntimeData): String = data.json().toString(2)

    fun decode(text: String): RuntimeData {
        val data = try {
            val tokens = JSONTokener(text.removePrefix("\uFEFF"))
            val json = tokens.nextValue()
            require(json is JSONObject && tokens.nextClean() == '\u0000') { "Очікується один JSON-об’єкт." }
            json.data()
        } catch (e: JSONException) {
            throw IllegalArgumentException("Файл має некоректний формат резервної копії.", e)
        }
        val operationIds = data.operations.map { it.id }
        require(uniqueIds(operationIds) &&
            uniqueIds(data.protocols.map { it.id }) && uniqueIds(data.sessions.map { it.id })) {
            "У копії є порожні або повторювані ідентифікатори."
        }
        val availableOperations = operationIds.toSet()
        require(data.protocols.all { it.operationIds.isNotEmpty() && availableOperations.containsAll(it.operationIds) }) {
            "У копії є протоколи з відсутніми операціями."
        }
        for (session in data.sessions) {
            require(session.reachable(session.current) && session.stages[session.current].initialized) {
                "У сесії відсутній доступний поточний етап."
            }
            for (stage in session.stages) {
                val roundIds = stage.rounds.map { it.id }
                require(uniqueIds(roundIds) && INITIAL_ROUND !in roundIds &&
                    (stage.activeRoundId == INITIAL_ROUND || stage.activeRoundId in roundIds)) {
                    "У сесії є некоректні раунди."
                }
                val artifactIds = stage.draftArtifacts.map { it.id }
                require(uniqueIds(artifactIds) && uniqueIds(stage.approvedArtifacts.orEmpty().map { it.id }) &&
                    uniqueIds(stage.approvedAllArtifacts.orEmpty().map { it.id }) &&
                    artifactIds.containsAll(stage.outputIds.orEmpty())) {
                    "У сесії є некоректні артефакти."
                }
            }
        }
        return data
    }

    private fun uniqueIds(ids: List<String>): Boolean = ids.none { it.isBlank() } && ids.toSet().size == ids.size
}

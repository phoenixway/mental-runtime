package ua.mentalruntime

const val INITIAL_ROUND = "initial"

data class ExecutionRound(
    val id: String = newId(),
    val title: String,
    val instruction: String,
    val contextRefs: List<ArtifactRef>,
    val finalPrompt: String
)

data class RoundPreset(val title: String, val instruction: String)

object RoundPresets {
    val all = listOf(
        RoundPreset("Доповнити", "Доповни наявні результати новими ідеями та інформацією."),
        RoundPreset("Унікальні ідеї", "Запропонуй нові ідеї, яких ще немає в наданих артефактах. Уникай змістовного дублювання."),
        RoundPreset("Критика", "Критично проаналізуй результати. Вияви помилки, прогалини та суперечності."),
        RoundPreset("Синтез", "Об'єднай результати в єдиний артефакт без дублювання та втрати цінної інформації."),
        RoundPreset("Поглибити", "Поглиб опрацювання найбільш важливих аспектів наданих результатів."),
        RoundPreset("Поставити під сумнів", "Перевір припущення, запропонуй контраргументи та альтернативні пояснення."),
        RoundPreset("Перевірити", "Перевір факти й висновки. Відокрем підтверджені дані від неперевірених."),
        RoundPreset("Скоротити", "Скороти результат без втрати цінної інформації."),
        RoundPreset("Власна інструкція", "")
    )
}

object RoundRuntime {
    fun available(session: Session, roundId: String? = null): List<ContextArtifact> {
        val stage = session.stages[session.current]
        val earlier = if (roundId == null) stage.rounds else stage.rounds.takeWhile { it.id != roundId }
        val allowed = earlier.map { it.id }.toSet() + INITIAL_ROUND
        return ArtifactContext.available(session, session.current) + stage.draftArtifacts.mapIndexedNotNull { i, a ->
            if (a.roundId in allowed) ContextArtifact(ArtifactRef(session.current, a.id), i, a) else null
        }
    }
    fun defaults(session: Session): Set<ArtifactRef> {
        val stage = session.stages[session.current]
        return available(session).filter { it.ref.stageIndex == session.current || it.ref in stage.includedArtifacts }.map { it.ref }.toSet()
    }
    fun configure(session: Session, roundId: String?, title: String, instruction: String, refs: Set<ArtifactRef>): Session {
        require(title.isNotBlank() && instruction.isNotBlank())
        val stage = session.stages[session.current]
        require(roundId == null || stage.rounds.any { it.id == roundId })
        val inputs = available(session, roundId).filter { it.ref in refs }
        require(inputs.map { it.ref }.toSet() == refs)
        val prompt = buildString {
            appendLine("# Додатковий раунд: ${title.trim()}")
            appendLine("## Інструкція цього раунду\n${instruction.trim()}")
            appendLine("Виконуй саме інструкцію цього раунду. Початковий шаблон нижче задає загальну мету та обмеження, але не вимагає повторення попередньої роботи.")
            appendLine("\n## Загальне завдання\n${session.taskBrief}")
            // Render the original template with only the selected previous-stage inputs.
            val previous = inputs.filter { it.ref.stageIndex < session.current }.map { it.ref }
            val original = if (previous == stage.includedArtifacts) stage.prompt else Runtime.renderSelected(session, session.current, previous)
            appendLine("\n## Початкова операція\n$original")
            appendLine("\n## Результати поточного етапу")
            appendLine(inputs.filter { it.ref.stageIndex == session.current }.joinToString("\n\n") { it.artifact.numberedMarkdown(it.ordinal) }.ifEmpty { "(Немає вибраних.)" })
        }
        val round = ExecutionRound(roundId ?: newId(), title.trim(), instruction.trim(), inputs.map { it.ref }, prompt)
        val rounds = if (roundId == null) stage.rounds + round else stage.rounds.map { if (it.id == roundId) round else it }
        return Runtime.replace(session, session.current, stage.copy(rounds = rounds, activeRoundId = round.id))
    }
    fun select(session: Session, id: String): Session {
        val stage = session.stages[session.current]
        require(id == INITIAL_ROUND || stage.rounds.any { it.id == id })
        return Runtime.replace(session, session.current, stage.copy(activeRoundId = id))
    }
    fun updatePrompt(session: Session, text: String): Session {
        val stage = session.stages[session.current]
        return if (stage.activeRoundId == INITIAL_ROUND) Runtime.updatePrompt(session, text)
        else Runtime.replace(session, session.current, stage.copy(rounds = stage.rounds.map { if (it.id == stage.activeRoundId) it.copy(finalPrompt = text) else it }))
    }
    fun selectOutputs(session: Session, ids: Set<String>): Session {
        val stage = session.stages[session.current]
        require(stage.draftArtifacts.map { it.id }.containsAll(ids))
        return Runtime.replace(session, session.current, stage.copy(outputIds = ids))
    }
}

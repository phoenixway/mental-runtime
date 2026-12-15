package ua.mentalruntime

const val INITIAL_ROUND = "initial"

data class ExecutionRound(
    val id: String = newId(),
    val title: String,
    val instruction: String,
    val contextRefs: List<ArtifactRef>,
    val finalPrompt: String,
    val variantId: String,
    val promptEdited: Boolean = false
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
        val refs = (stage.activeRound?.contextRefs ?: stage.includedArtifacts).toSet()
        return available(session).filter { it.ref.stageIndex == session.current || it.ref in refs }.map { it.ref }.toSet()
    }

    fun configure(
        session: Session,
        roundId: String?,
        title: String,
        instruction: String,
        refs: Set<ArtifactRef>,
        variantId: String = session.stages[session.current].let { stage ->
            stage.rounds.find { it.id == roundId }?.variantId ?: stage.activeVariant.id
        }
    ): Session {
        require(title.isNotBlank() && instruction.isNotBlank())
        val stage = session.stages[session.current]
        val editedRound = stage.rounds.find { it.id == roundId }
        require(roundId == null || editedRound != null)
        val inputs = available(session, roundId).filter { it.ref in refs }
        require(inputs.map { it.ref }.toSet() == refs)
        val inheritedVariantId = editedRound?.variantId ?: stage.activeVariant.id
        val prompt = renderPrompt(session, title.trim(), instruction.trim(), inputs, variantId,
            reuseInitialPrompt = variantId == inheritedVariantId)
        val round = ExecutionRound(roundId ?: newId(), title.trim(), instruction.trim(), inputs.map { it.ref }, prompt, variantId)
        val rounds = if (roundId == null) stage.rounds + round else stage.rounds.map { if (it.id == roundId) round else it }
        return Runtime.replace(session, session.current, stage.copy(rounds = rounds, activeRoundId = round.id))
    }

    fun changeVariant(session: Session, variantId: String): Session {
        val index = session.current
        val stage = session.stages[index]
        if (variantId == stage.activeVariant.id) return session
        val round = stage.activeRound
        if (round == null) {
            val prompt = Runtime.renderSelected(session, index, stage.includedArtifacts, variantId)
            return Runtime.replace(session, index, stage.copy(variantId = variantId, prompt = prompt, promptEdited = false))
        }
        val inputs = available(session, round.id).filter { it.ref in round.contextRefs }
        val prompt = renderPrompt(session, round.title, round.instruction, inputs, variantId, reuseInitialPrompt = false)
        val updated = round.copy(variantId = variantId, finalPrompt = prompt, promptEdited = false)
        return Runtime.replace(session, index, stage.copy(rounds = stage.rounds.map { if (it.id == round.id) updated else it }))
    }

    private fun renderPrompt(
        session: Session,
        title: String,
        instruction: String,
        inputs: List<ContextArtifact>,
        variantId: String,
        reuseInitialPrompt: Boolean
    ): String = buildString {
        val stage = session.stages[session.current]
        val previous = inputs.filter { it.ref.stageIndex < session.current }.map { it.ref }
        val original = if (reuseInitialPrompt && variantId == stage.variantId && previous == stage.includedArtifacts) stage.prompt
        else Runtime.renderSelected(session, session.current, previous, variantId)
        appendLine("# Додатковий раунд: $title")
        appendLine("## Інструкція цього раунду\n$instruction")
        appendLine("Виконуй саме інструкцію цього раунду. Шаблон операції нижче задає спосіб виконання, загальну мету та обмеження.")
        appendLine("\n## Загальне завдання\n${session.taskBrief}")
        appendLine("\n## Початкова операція\n$original")
        appendLine("\n## Результати поточного етапу")
        appendLine(inputs.filter { it.ref.stageIndex == session.current }.joinToString("\n\n") { it.artifact.numberedMarkdown(it.ordinal) }
            .ifEmpty { "(Немає вибраних.)" })
    }
    fun select(session: Session, id: String): Session {
        val stage = session.stages[session.current]
        require(id == INITIAL_ROUND || stage.rounds.any { it.id == id })
        return Runtime.replace(session, session.current, stage.copy(activeRoundId = id))
    }
    fun updatePrompt(session: Session, text: String): Session {
        val stage = session.stages[session.current]
        val active = stage.activeRound ?: return Runtime.updatePrompt(session, text)
        if (active.finalPrompt == text) return session
        val updated = active.copy(finalPrompt = text, promptEdited = true)
        return Runtime.replace(session, session.current, stage.copy(rounds = stage.rounds.map { if (it.id == active.id) updated else it }))
    }
    fun selectOutputs(session: Session, ids: Set<String>): Session {
        val stage = session.stages[session.current]
        require(stage.draftArtifacts.map { it.id }.containsAll(ids))
        return Runtime.replace(session, session.current, stage.copy(outputIds = ids))
    }
}

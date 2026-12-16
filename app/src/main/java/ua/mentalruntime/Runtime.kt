package ua.mentalruntime

import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

data class Protocol(val id: String = newId(), val name: String, val operationIds: List<String>)
data class Stage(
    val operation: Operation,
    val prompt: String = "",
    val draftArtifacts: List<Artifact> = emptyList(),
    val approvedArtifacts: List<Artifact>? = null,
    val approvedPrompt: String? = null,
    val includedArtifacts: List<ArtifactRef> = emptyList(),
    val initialized: Boolean = false,
    val approvedIncludedArtifacts: List<ArtifactRef>? = null,
    val rounds: List<ExecutionRound> = emptyList(),
    val activeRoundId: String = INITIAL_ROUND,
    val outputIds: Set<String>? = null,
    val approvedRounds: List<ExecutionRound>? = null,
    val approvedAllArtifacts: List<Artifact>? = null,
    val variantId: String = operation.defaultVariantId,
    val promptEdited: Boolean = false,
    val approvedVariantId: String? = null,
    val approvedPromptEdited: Boolean? = null
) {
    val activeRound get() = rounds.find { it.id == activeRoundId }
    val activePrompt get() = activeRound?.finalPrompt ?: prompt
    val activeVariant get() = operation.variant(activeRound?.variantId ?: variantId)
    val activePromptEdited get() = activeRound?.promptEdited ?: promptEdited
    val outputs get() = draftArtifacts.filter { outputIds == null || it.id in outputIds }
    val canApprove get() = prompt.isNotBlank() && outputs.isNotEmpty() && outputs.all { it.text.isNotBlank() }
    val dirty get() = approvedArtifacts != null && (approvedArtifacts != outputs || (approvedAllArtifacts ?: approvedArtifacts) != draftArtifacts ||
        approvedPrompt != prompt || (approvedVariantId ?: operation.defaultVariantId) != variantId ||
        approvedIncludedArtifacts != includedArtifacts || approvedRounds.orEmpty() != rounds)
}
data class Session(
    val id: String = newId(), val task: String, val protocolName: String,
    val stages: List<Stage>, val current: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val taskTitle: String = "",
    val successCriteria: String = ""
) {
    val displayTaskTitle get() = taskTitle.ifBlank { task.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty() }
    val taskBrief get() = if (successCriteria.isBlank()) task else "$task\n\n### Критерії успіху\n\n$successCriteria"
    val complete get() = stages.all { it.approvedArtifacts != null }
    val approvedCount get() = stages.count { it.approvedArtifacts != null }
    fun reachable(index: Int) = index in stages.indices && stages.take(index).all { it.approvedArtifacts != null }
}
// Reference data only: no credentials, API connections or execution bindings.
data class Executor(
    val id: String = newId(),
    val name: String,
    val provider: String = "",
    val profile: String = "",
    val recommendedParameters: String = "",
    val notes: String = ""
)

data class RuntimeData(val operations: List<Operation>, val protocols: List<Protocol>, val sessions: List<Session>,
    val executors: List<Executor> = emptyList())

object Runtime {
    const val TASK = "{{task}}"
    const val PREVIOUS = "{{previous_artifacts}}"
    val defaultTemplate = "Виконай описану нижче операцію.\n\nЗавдання:\n$TASK\n\nКонтекст попередніх етапів:\n$PREVIOUS\n\nОчікуваний артефакт:\n"
    fun validTemplate(template: String) = TASK in template && PREVIOUS in template

    fun start(data: RuntimeData, protocol: Protocol, task: String, taskTitle: String = "", successCriteria: String = ""): Session {
        require(task.isNotBlank() && protocol.operationIds.isNotEmpty())
        val stages = protocol.operationIds.map { id ->
            val operation = data.operations.first { it.id == id }
            Stage(operation.copy(variants = operation.variants.toList()))
        }
        return initialize(Session(task = task.trim(), protocolName = protocol.name, stages = stages,
            taskTitle = taskTitle.trim(), successCriteria = successCriteria.trim()), 0)
    }

    // Compatibility helpers for callers selecting whole stages.
    fun context(session: Session, index: Int, included: List<Int>): String =
        ArtifactContext.markdown(session, index, ArtifactContext.fromStages(session, index, included))

    fun numberedArtifacts(artifacts: List<Artifact>): String = artifacts.mapIndexed { i, artifact ->
        artifact.numberedMarkdown(i)
    }.joinToString("\n\n")

    fun render(session: Session, index: Int, included: List<Int>): String {
        return renderSelected(session, index, ArtifactContext.fromStages(session, index, included))
    }

    fun renderSelected(
        session: Session,
        index: Int,
        selected: List<ArtifactRef>,
        variantId: String = session.stages[index].variantId
    ): String {
        val previous = ArtifactContext.markdown(session, index, selected)
        val template = session.stages[index].operation.variant(variantId).template
        // Single pass: placeholder-looking strings inside task/artifacts are literal data.
        return Regex("\\{\\{(?:task|previous_artifacts)\\}\\}").replace(template) {
            if (it.value == TASK) session.taskBrief else previous
        }
    }

    fun replace(session: Session, index: Int, stage: Stage): Session =
        session.copy(stages = session.stages.mapIndexed { i, old -> if (i == index) stage else old })

    fun initialize(session: Session, index: Int): Session {
        require(session.reachable(index))
        val stage = session.stages[index]
        if (stage.initialized) return session.copy(current = index)
        val selected = ArtifactContext.available(session, index).map { it.ref }
        return replace(session, index, stage.copy(prompt = renderSelected(session, index, selected), includedArtifacts = selected, initialized = true)).copy(current = index)
    }

    fun rebuild(session: Session, index: Int, included: List<Int>): Session {
        return rebuildSelected(session, index, ArtifactContext.fromStages(session, index, included))
    }

    fun rebuildSelected(session: Session, index: Int, selected: List<ArtifactRef>): Session {
        require(session.reachable(index))
        val canonical = ArtifactContext.resolve(session, index, selected).map { it.ref }
        return replace(session, index, session.stages[index].copy(prompt = renderSelected(session, index, canonical),
            includedArtifacts = canonical, initialized = true, promptEdited = false))
    }

    fun updatePrompt(session: Session, text: String): Session {
        val stage = session.stages[session.current]
        if (text == stage.prompt) return session
        return replace(session, session.current, stage.copy(prompt = text, promptEdited = true))
    }
    fun addArtifact(session: Session, text: String, metadata: ArtifactMetadata = ArtifactMetadata()): Session {
        require(text.isNotBlank())
        val stage = session.stages[session.current]
        val variant = stage.activeVariant
        val artifact = Artifact(text, metadata.normalized(), roundId = stage.activeRoundId, sourcePrompt = stage.activePrompt,
            variantId = variant.id, variantName = variant.name)
        return replace(session, session.current, stage.copy(draftArtifacts = stage.draftArtifacts + artifact, outputIds = stage.outputIds?.plus(artifact.id)))
    }

    fun updateArtifact(session: Session, artifactIndex: Int, text: String, metadata: ArtifactMetadata? = null): Session {
        require(text.isNotBlank())
        val stage = session.stages[session.current]
        require(artifactIndex in stage.draftArtifacts.indices)
        return replace(session, session.current, stage.copy(draftArtifacts = stage.draftArtifacts.mapIndexed { i, old ->
            if (i == artifactIndex) old.copy(text = text, metadata = metadata?.normalized() ?: old.metadata) else old
        }))
    }

    fun deleteArtifact(session: Session, artifactIndex: Int): Session {
        val stage = session.stages[session.current]
        require(artifactIndex in stage.draftArtifacts.indices)
        return replace(session, session.current, stage.copy(draftArtifacts = stage.draftArtifacts.filterIndexed { i, _ -> i != artifactIndex }, outputIds = stage.outputIds?.minus(stage.draftArtifacts[artifactIndex].id)))
    }

    fun restoreApproved(session: Session): Session {
        val stage = session.stages[session.current]
        val approved = requireNotNull(stage.approvedArtifacts)
        return replace(session, session.current, stage.copy(draftArtifacts = stage.approvedAllArtifacts ?: approved, rounds = stage.approvedRounds.orEmpty(), activeRoundId = INITIAL_ROUND, outputIds = if (stage.approvedAllArtifacts == null || stage.approvedAllArtifacts == approved) null else approved.map { it.id }.toSet(),
            prompt = stage.approvedPrompt ?: stage.prompt, includedArtifacts = stage.approvedIncludedArtifacts ?: stage.includedArtifacts,
            variantId = stage.approvedVariantId ?: stage.operation.defaultVariantId,
            promptEdited = stage.approvedPromptEdited ?: stage.promptEdited))
    }

    fun willInvalidate(session: Session): Boolean {
        val stage = session.stages[session.current]
        return stage.approvedArtifacts != null && stage.approvedArtifacts != stage.outputs && session.stages.drop(session.current + 1).any { it.initialized }
    }

    fun approve(session: Session, allowInvalidate: Boolean = false): Session {
        val i = session.current
        val stage = session.stages[i]
        require(session.reachable(i) && stage.canApprove)
        require(!willInvalidate(session) || allowInvalidate)
        val changed = stage.approvedArtifacts != null && stage.approvedArtifacts != stage.outputs
        var next = replace(session, i, stage.copy(approvedArtifacts = stage.outputs.toList(), approvedAllArtifacts = stage.draftArtifacts.toList(),
            approvedRounds = stage.rounds.toList(), approvedPrompt = stage.prompt, approvedIncludedArtifacts = stage.includedArtifacts,
            approvedVariantId = stage.variantId, approvedPromptEdited = stage.promptEdited))
        if (changed) next = next.copy(stages = next.stages.mapIndexed { n, old -> if (n > i) Stage(old.operation) else old })
        return if (i < next.stages.lastIndex) initialize(next, i + 1) else next
    }

    fun markdown(session: Session): String = buildString {
        appendLine("# Mentat Studio: ${session.protocolName}")
        appendLine(); appendLine("Статус: ${if (session.complete) "завершена" else "у роботі"}; ${session.approvedCount}/${session.stages.size}")
        appendLine("Ідентифікатор: ${session.id}")
        appendLine(); appendLine("## Завдання"); appendLine()
        if (session.taskTitle.isNotBlank()) { appendLine(session.taskTitle); appendLine() }
        appendLine(session.taskBrief)
        session.stages.forEachIndexed { i, stage ->
            appendLine(); appendLine("## Етап ${i + 1}. ${stage.operation.name}")
            if (!stage.initialized) { appendLine("Не розпочато."); return@forEachIndexed }
            val exportedVariant = stage.operation.variant(stage.approvedVariantId ?: stage.variantId)
            appendLine(); appendLine("### Шаблон · ${exportedVariant.name}"); appendLine(exportedVariant.template)
            appendLine(); appendLine("### Вибрані вхідні артефакти"); appendLine(ArtifactContext.labels(session, i, stage.approvedIncludedArtifacts ?: stage.includedArtifacts))
            appendLine(); appendLine("### ${if (stage.approvedPrompt != null) "Погоджений промпт" else "Промпт (чернетка)"}")
            appendLine(stage.approvedPrompt ?: stage.prompt)
            fun StringBuilder.roundsMarkdown(rounds: List<ExecutionRound>, draft: Boolean = false) {
                rounds.forEachIndexed { n, round ->
                    appendLine(); appendLine("### Раунд ${n + 2}: ${round.title}${if (draft) " (чернетка)" else ""}")
                    appendLine("Варіант операції: ${stage.operation.variant(round.variantId).name}")
                    appendLine("Інструкція: ${round.instruction}")
                    appendLine(round.finalPrompt)
                }
            }
            fun StringBuilder.artifactsMarkdown(all: List<Artifact>, selected: List<Artifact>, rounds: List<ExecutionRound>) {
                val ids = selected.map { it.id }.toSet()
                all.forEachIndexed { ordinal, artifact ->
                    if (artifact.id in ids) {
                        appendLine(); appendLine(artifact.numberedMarkdown(ordinal))
                        val n = if (artifact.roundId == INITIAL_ROUND) 1 else rounds.indexOfFirst { it.id == artifact.roundId } + 2
                        appendLine("\nРаунд: $n")
                        artifact.variantName?.let { appendLine("Варіант операції: $it") }
                        artifact.variantId?.let { appendLine("Ідентифікатор варіанта: $it") }
                    }
                }
            }
            val approvedRounds = stage.approvedRounds.orEmpty()
            roundsMarkdown(if (stage.approvedArtifacts != null) approvedRounds else stage.rounds)
            if (stage.approvedArtifacts != null) {
                val all = stage.approvedAllArtifacts ?: stage.approvedArtifacts
                appendLine(); appendLine("### Затверджені артефакти")
                artifactsMarkdown(all, stage.approvedArtifacts, approvedRounds)
                val internal = all.filter { a -> stage.approvedArtifacts.none { it.id == a.id } }
                if (internal.isNotEmpty()) {
                    appendLine(); appendLine("### Внутрішні артефакти (не передаються далі)")
                    artifactsMarkdown(all, internal, approvedRounds)
                }
            }
            if (stage.approvedArtifacts == null || stage.dirty) {
                if (stage.approvedPrompt != null && (stage.prompt != stage.approvedPrompt || stage.variantId != exportedVariant.id)) {
                    appendLine(); appendLine("### Незатверджений промпт · ${stage.operation.variant(stage.variantId).name}"); appendLine(stage.prompt)
                }
                if (stage.approvedIncludedArtifacts != null && stage.includedArtifacts != stage.approvedIncludedArtifacts) { appendLine(); appendLine("### Вибрані вхідні артефакти (чернетка)"); appendLine(ArtifactContext.labels(session, i, stage.includedArtifacts)) }
                if (stage.approvedArtifacts != null && stage.rounds != approvedRounds) roundsMarkdown(stage.rounds, draft = true)
                appendLine(); appendLine("### Чернетки артефактів")
                if (stage.draftArtifacts.isEmpty()) appendLine("Немає.") else artifactsMarkdown(stage.draftArtifacts, stage.draftArtifacts, stage.rounds)
            }
        }
    }
}

fun seedData(): RuntimeData {
    fun op(id: String, name: String, instructions: String, output: String) = Operation(id, name,
        "Ти виконуєш одну операцію: $name.\n$instructions\n\n## Загальне завдання\n${Runtime.TASK}\n\n## Затверджені попередні артефакти\n${Runtime.PREVIOUS}\n\n## Формат виходу\n$output\nНе вигадуй факти. Позначай припущення та невідомі. Поверни лише результат цього етапу, не виконуй наступні етапи.")
    val ops = listOf(
        op("clarify", "Уточнення завдання", "Визнач мету, критерії успіху, обмеження. Не пропонуй рішень. Якщо щось невідомо, сформулюй питання.", "Мета; критерії успіху; обмеження; відкриті питання."),
        op("knowledge", "Аналіз відомого", "Відокрем встановлені факти від припущень. Вияви прогалини в даних та способи їх заповнення.", "Факти; припущення; невідомі; потрібні дані."),
        IdeaVariants.seed(),
        op("validate", "Валідація альтернатив", "Перевір альтернативи щодо критеріїв, суперечностей, ризиків та здійсненності. Не підмінюй відсутні дані вигадками.", "Порівняння альтернатив; ризики; слабкі місця; невизначеність; рекомендовані перевірки."),
        op("synthesis", "Синтез рішення", "На основі попередніх результатів запропонуй обґрунтоване рішення та план. За потреби дай умовні варіанти залежно від невідомих.", "Рішення; обґрунтування; послідовність дій; критерії перевірки; невирішені питання.")
    )
    return RuntimeData(ops, listOf(Protocol("problem-solving", "Розв'язування проблеми", ops.map { it.id })), emptyList())
}

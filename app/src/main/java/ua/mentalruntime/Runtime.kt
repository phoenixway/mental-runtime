package ua.mentalruntime

import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

data class Operation(val id: String = newId(), val name: String, val template: String)
data class Protocol(val id: String = newId(), val name: String, val operationIds: List<String>)
data class Stage(
    val operation: Operation,
    val prompt: String = "",
    val draft: String = "",
    val approved: String? = null,
    val approvedPrompt: String? = null,
    val included: List<Int> = emptyList(),
    val initialized: Boolean = false,
    val approvedIncluded: List<Int>? = null
) {
    val dirty get() = approved != null && (approved != draft || approvedPrompt != prompt || approvedIncluded != included)
}
data class Session(
    val id: String = newId(), val task: String, val protocolName: String,
    val stages: List<Stage>, val current: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
) {
    val complete get() = stages.all { it.approved != null }
    val approvedCount get() = stages.count { it.approved != null }
    fun reachable(index: Int) = index in stages.indices && stages.take(index).all { it.approved != null }
}
data class RuntimeData(val operations: List<Operation>, val protocols: List<Protocol>, val sessions: List<Session>)

object Runtime {
    const val TASK = "{{task}}"
    const val PREVIOUS = "{{previous_artifacts}}"
    val defaultTemplate = "Виконай описану нижче операцію.\n\nЗавдання:\n$TASK\n\nКонтекст попередніх етапів:\n$PREVIOUS\n\nОчікуваний артефакт:\n"
    fun validTemplate(template: String) = TASK in template && PREVIOUS in template

    fun start(data: RuntimeData, protocol: Protocol, task: String): Session {
        require(task.isNotBlank() && protocol.operationIds.isNotEmpty())
        val stages = protocol.operationIds.map { id -> Stage(data.operations.first { it.id == id }) }
        return initialize(Session(task = task.trim(), protocolName = protocol.name, stages = stages), 0)
    }

    fun context(session: Session, index: Int, included: List<Int>): String {
        require(included.all { it in 0 until index && session.stages[it].approved != null })
        return included.distinct().sorted().joinToString("\n\n") { i ->
            "### Етап ${i + 1}. ${session.stages[i].operation.name}\n${session.stages[i].approved}"
        }.ifEmpty { "(Немає вибраних попередніх артефактів.)" }
    }

    fun render(session: Session, index: Int, included: List<Int>): String {
        val previous = context(session, index, included)
        // Single pass: placeholder-looking strings inside task/artifacts are literal data.
        return Regex("\\{\\{(?:task|previous_artifacts)\\}\\}").replace(session.stages[index].operation.template) {
            if (it.value == TASK) session.task else previous
        }
    }

    fun replace(session: Session, index: Int, stage: Stage): Session =
        session.copy(stages = session.stages.mapIndexed { i, old -> if (i == index) stage else old })

    fun initialize(session: Session, index: Int): Session {
        require(session.reachable(index))
        val stage = session.stages[index]
        if (stage.initialized) return session.copy(current = index)
        val included = (0 until index).toList()
        return replace(session, index, stage.copy(prompt = render(session, index, included), included = included, initialized = true)).copy(current = index)
    }

    fun rebuild(session: Session, index: Int, included: List<Int>): Session {
        require(session.reachable(index))
        return replace(session, index, session.stages[index].copy(prompt = render(session, index, included), included = included.distinct().sorted(), initialized = true))
    }

    fun updatePrompt(session: Session, text: String) = replace(session, session.current, session.stages[session.current].copy(prompt = text))
    fun updateDraft(session: Session, text: String) = replace(session, session.current, session.stages[session.current].copy(draft = text))

    fun willInvalidate(session: Session): Boolean {
        val stage = session.stages[session.current]
        return stage.approved != null && stage.approved != stage.draft && session.stages.drop(session.current + 1).any { it.initialized }
    }

    fun approve(session: Session, allowInvalidate: Boolean = false): Session {
        val i = session.current
        val stage = session.stages[i]
        require(session.reachable(i) && stage.draft.isNotBlank() && stage.prompt.isNotBlank())
        require(!willInvalidate(session) || allowInvalidate)
        val changed = stage.approved != null && stage.approved != stage.draft
        var next = replace(session, i, stage.copy(approved = stage.draft, approvedPrompt = stage.prompt, approvedIncluded = stage.included))
        if (changed) next = next.copy(stages = next.stages.mapIndexed { n, old -> if (n > i) Stage(old.operation) else old })
        return if (i < next.stages.lastIndex) initialize(next, i + 1) else next
    }

    fun markdown(session: Session): String = buildString {
        appendLine("# Ментальний рантайм: ${session.protocolName}")
        appendLine(); appendLine("Статус: ${if (session.complete) "завершена" else "у роботі"}; ${session.approvedCount}/${session.stages.size}")
        appendLine("Ідентифікатор: ${session.id}")
        appendLine(); appendLine("## Завдання"); appendLine(); appendLine(session.task)
        session.stages.forEachIndexed { i, stage ->
            appendLine(); appendLine("## Етап ${i + 1}. ${stage.operation.name}")
            if (!stage.initialized) { appendLine("Не розпочато."); return@forEachIndexed }
            appendLine(); appendLine("### Шаблон"); appendLine(stage.operation.template)
            appendLine(); appendLine("### Вибрані попередні етапи"); appendLine((stage.approvedIncluded ?: stage.included).joinToString { (it + 1).toString() }.ifEmpty { "Немає" })
            appendLine(); appendLine("### ${if (stage.approvedPrompt != null) "Погоджений промпт" else "Промпт (чернетка)"}")
            appendLine(stage.approvedPrompt ?: stage.prompt)
            if (stage.approved != null) { appendLine(); appendLine("### Затверджений артефакт"); appendLine(stage.approved) }
            if (stage.approved == null || stage.dirty) {
                if (stage.approvedPrompt != null && stage.prompt != stage.approvedPrompt) { appendLine(); appendLine("### Незатверджений промпт"); appendLine(stage.prompt) }
                if (stage.approvedIncluded != null && stage.included != stage.approvedIncluded) { appendLine(); appendLine("### Вибрані попередні етапи (чернетка)"); appendLine(stage.included.joinToString { (it + 1).toString() }.ifEmpty { "Немає" }) }
                appendLine(); appendLine("### Чернетка артефакту"); appendLine(stage.draft)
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
        op("ideas", "Генерація альтернатив", "Запропонуй різні підходи, включно з простими та нетиповими. Не обирай переможця.", "Нумеровані альтернативи: принцип, переваги, недоліки, передумови."),
        op("validate", "Валідація альтернатив", "Перевір альтернативи щодо критеріїв, суперечностей, ризиків та здійсненності. Не підмінюй відсутні дані вигадками.", "Порівняння альтернатив; ризики; слабкі місця; невизначеність; рекомендовані перевірки."),
        op("synthesis", "Синтез рішення", "На основі попередніх результатів запропонуй обґрунтоване рішення та план. За потреби дай умовні варіанти залежно від невідомих.", "Рішення; обґрунтування; послідовність дій; критерії перевірки; невирішені питання.")
    )
    return RuntimeData(ops, listOf(Protocol("problem-solving", "Розв'язування проблеми", ops.map { it.id })), emptyList())
}

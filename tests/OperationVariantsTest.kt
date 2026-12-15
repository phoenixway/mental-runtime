package ua.mentalruntime

fun main() {
    val data = seedData()
    val ideas = data.operations.single { it.id == "ideas" }
    check(ideas.variants.size == 6 && ideas.defaultVariant.name == "Універсальний")
    check(ideas.variants.map { it.template }.toSet().size == ideas.variants.size)
    check(ideas.variants.all { Runtime.validTemplate(it.template) })

    val legacy = Operation("ideas", "Власна операція", Runtime.defaultTemplate + "Власна інструкція")
    val filled = IdeaVariants.addTo(legacy)
    check(filled.defaultVariant == legacy.defaultVariant && filled.name == legacy.name)
    check(filled.variants.drop(1) == ideas.variants && !IdeaVariants.canAdd(filled))
    check(IdeaVariants.addTo(filled) == filled)
    val customized = filled.copy(variants = filled.variants.map { it.copy(description = "Мій опис") })
    check(IdeaVariants.addTo(customized) == customized)

    val protocol = Protocol(name = "Variants", operationIds = listOf("clarify", ideas.id, "synthesis"))
    val first = ideas.defaultVariant
    val second = ideas.variants[1]
    val third = ideas.variants[2]
    var session = Runtime.start(data, protocol, "Мета {{previous_artifacts}}")
    session = Runtime.addArtifact(session, "SELECTED_INPUT")
    session = Runtime.addArtifact(session, "EXCLUDED_INPUT")
    session = Runtime.approve(session)
    val ref = ArtifactContext.available(session, 1).first().ref
    session = Runtime.rebuildSelected(session, 1, listOf(ref))
    val initialPrompt = session.stages[1].prompt
    check("Залиши оцінку" in initialPrompt)
    session = RoundRuntime.updatePrompt(session, initialPrompt + "\nРучна правка")
    check(session.stages[1].activePromptEdited)
    val initialEdited = session.stages[1].prompt
    session = Runtime.addArtifact(session, "BASE_ARTIFACT")
    val baseArtifact = session.stages[1].draftArtifacts.single()
    check(baseArtifact.variantId == first.id && baseArtifact.variantName == first.name)
    check(baseArtifact.sourcePrompt == initialEdited && baseArtifact.roundId == INITIAL_ROUND)

    session = RoundRuntime.configure(session, null, "Сильна модель", "Додай дві ідеї", RoundRuntime.defaults(session), second.id)
    val firstRound = session.stages[1].activeRound!!
    check(firstRound.variantId == second.id && "приховане припущення" in firstRound.finalPrompt)
    check(listOf("Додай дві ідеї", "SELECTED_INPUT", "BASE_ARTIFACT").all { it in firstRound.finalPrompt })
    check("EXCLUDED_INPUT" !in firstRound.finalPrompt)
    check(session.stages[1].prompt == initialEdited)
    session = RoundRuntime.updatePrompt(session, firstRound.finalPrompt + "\nПравка раунду")
    session = Runtime.addArtifact(session, "ROUND_ARTIFACT")
    val roundArtifact = session.stages[1].draftArtifacts.last()
    check(roundArtifact.variantId == second.id && roundArtifact.variantName == second.name)
    check(roundArtifact.roundId == firstRound.id && roundArtifact.sourcePrompt!!.endsWith("Правка раунду"))

    session = RoundRuntime.configure(session, null, "Ще ідеї", "Запропонуй нові", setOf(ref))
    val inherited = session.stages[1].activeRound!!
    check(inherited.variantId == second.id)
    session = RoundRuntime.select(session, firstRound.id)
    check(session.stages[1].activePromptEdited)
    check(RoundRuntime.changeVariant(session, second.id) == session)
    session = RoundRuntime.changeVariant(session, third.id)
    val switchedRound = session.stages[1].activeRound!!
    check(switchedRound.id == firstRound.id && switchedRound.variantId == third.id)
    check(firstRound.contextRefs == switchedRound.contextRefs && firstRound.instruction == switchedRound.instruction)
    check(!switchedRound.promptEdited && "Правка раунду" !in switchedRound.finalPrompt)
    check("три ідеї" in switchedRound.finalPrompt && "BASE_ARTIFACT" in switchedRound.finalPrompt)
    check("EXCLUDED_INPUT" !in switchedRound.finalPrompt && "ROUND_ARTIFACT" !in switchedRound.finalPrompt)
    check(second.id !in switchedRound.finalPrompt && first.id !in switchedRound.finalPrompt)
    check(session.stages[1].rounds.last() == inherited)
    check(session.stages[1].draftArtifacts == listOf(baseArtifact, roundArtifact))

    session = RoundRuntime.select(session, INITIAL_ROUND)
    check(session.stages[1].prompt == initialEdited)
    session = RoundRuntime.changeVariant(session, second.id)
    check(session.stages[1].includedArtifacts == listOf(ref))
    check("EXCLUDED_INPUT" !in session.stages[1].prompt)
    check("SELECTED_INPUT" in session.stages[1].prompt && "Ручна правка" !in session.stages[1].prompt)
    check(session.stages[1].rounds.first() == switchedRound)
    session = RoundRuntime.selectOutputs(session, setOf(roundArtifact.id))
    session = Runtime.approve(session)
    val downstream = session.stages[2].prompt
    check("ROUND_ARTIFACT" in downstream && "BASE_ARTIFACT" !in downstream && second.id !in downstream)
    val export = Runtime.markdown(session)
    check("Варіант операції: ${second.name}" in export && "Ідентифікатор варіанта: ${second.id}" in export)
    session = Runtime.initialize(session, 1)
    session = RoundRuntime.changeVariant(session, third.id)
    check(session.stages[1].dirty && !Runtime.willInvalidate(session))
    session = Runtime.restoreApproved(session)
    check(session.stages[1].variantId == second.id && !session.stages[1].dirty)
    check(session.stages[2].prompt == downstream)

    val revised = ideas.copy(variants = ideas.variants.map { it.copy(template = Runtime.defaultTemplate + "Змінена бібліотека") })
    val future = Runtime.start(data.copy(operations = data.operations.map { if (it.id == ideas.id) revised else it }), protocol, "Мета")
    check("Змінена бібліотека" in Runtime.renderSelected(future, 1, emptyList()))
    check("Змінена бібліотека" !in Runtime.renderSelected(session, 1, listOf(ref)))
    println("OK: operation variants, snapshots, prompt edits, selective inputs and outputs, provenance, and demo import")
}

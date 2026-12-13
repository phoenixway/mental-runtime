package ua.mentalruntime

/** Stable input identity, scoped to a stage within a session. */
data class ArtifactRef(val stageIndex: Int, val artifactId: String)

data class ContextArtifact(val ref: ArtifactRef, val ordinal: Int, val artifact: Artifact)

object ArtifactContext {
    fun available(session: Session, index: Int): List<ContextArtifact> {
        require(index in session.stages.indices)
        return session.stages.take(index).flatMapIndexed { stageIndex, stage ->
            stage.approvedArtifacts.orEmpty().mapIndexed { ordinal, artifact ->
                ContextArtifact(ArtifactRef(stageIndex, artifact.id), stage.approvedAllArtifacts?.indexOfFirst { it.id == artifact.id }?.takeIf { it >= 0 } ?: ordinal, artifact)
            }
        }
    }

    fun fromStages(session: Session, index: Int, stages: List<Int>): List<ArtifactRef> {
        require(stages.all { it in 0 until index && session.stages[it].approvedArtifacts != null })
        return available(session, index).filter { it.ref.stageIndex in stages }.map { it.ref }
    }

    /** Validate membership and preserve original stage/artifact ordering, not click order. */
    fun resolve(session: Session, index: Int, selected: List<ArtifactRef>): List<ContextArtifact> {
        val all = available(session, index)
        val refs = selected.toSet()
        require(all.map { it.ref }.toSet().containsAll(refs)) { "Недоступний вхідний артефакт" }
        return all.filter { it.ref in refs }
    }

    fun markdown(session: Session, index: Int, selected: List<ArtifactRef>): String =
        resolve(session, index, selected).groupBy { it.ref.stageIndex }.entries.joinToString("\n\n") { (i, artifacts) ->
            "### Етап ${i + 1}. ${session.stages[i].operation.name}\n\n" +
                artifacts.joinToString("\n\n") { it.artifact.numberedMarkdown(it.ordinal) }
        }.ifEmpty { "(Немає вибраних попередніх артефактів.)" }

    fun labels(session: Session, index: Int, selected: List<ArtifactRef>): String =
        resolve(session, index, selected).joinToString("\n") {
            "- Етап ${it.ref.stageIndex + 1}, артефакт ${it.ordinal + 1}: ${it.artifact.displayTitle(it.ordinal)}"
        }.ifEmpty { "Немає" }
}

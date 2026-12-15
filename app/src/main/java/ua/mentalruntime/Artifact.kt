package ua.mentalruntime

/** Optional provenance and user annotation. No network or executor dependency. */
data class ArtifactMetadata(
    val title: String = "",
    val executor: String = "",
    val model: String = "",
    val comment: String = ""
) {
    fun sourceLabel(): String = listOf(executor, model).filter { it.isNotBlank() }.joinToString(" · ")
    fun normalized() = copy(title = title.trim(), executor = executor.trim(), model = model.trim(), comment = comment.trim())
}

/** Immutable snapshots allow draft changes without modifying an approved result. */
data class Artifact(
    val text: String,
    val metadata: ArtifactMetadata = ArtifactMetadata(),
    val id: String = newId(),
    val roundId: String = INITIAL_ROUND,
    val sourcePrompt: String? = null,
    val variantId: String? = null,
    val variantName: String? = null
) {
    fun displayTitle(index: Int) = metadata.title.ifBlank { "Артефакт ${index + 1}" }
    fun numberedMarkdown(index: Int): String = buildString {
        append("#### Артефакт ${index + 1}")
        if (metadata.title.isNotBlank()) append(" — ${metadata.title.replace(Regex("[\\r\\n]+"), " ")}")
        append('\n')
        if (metadata.executor.isNotBlank()) appendLine("Виконавець: ${metadata.executor}")
        if (metadata.model.isNotBlank()) appendLine("Модель: ${metadata.model}")
        if (metadata.comment.isNotBlank()) appendLine("Коментар користувача: ${metadata.comment}")
        if (metadata.executor.isNotBlank() || metadata.model.isNotBlank() || metadata.comment.isNotBlank()) appendLine()
        append(text)
    }
}

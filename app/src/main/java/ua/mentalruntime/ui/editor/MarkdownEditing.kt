package ua.mentalruntime.ui.editor

// Pure text transforms. Offsets are UTF-16 indices, as in Compose TextFieldValue.
internal data class EditResult(val text: String, val start: Int, val end: Int)
internal enum class MarkdownAction { H1, H2, H3, BOLD, ITALIC, CODE, BULLET, NUMBERED }

internal fun applyMarkdown(text: String, selectionStart: Int, selectionEnd: Int, action: MarkdownAction): EditResult {
    val a = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
    val b = maxOf(selectionStart, selectionEnd).coerceIn(a, text.length)
    val wrapper = when (action) {
        MarkdownAction.BOLD -> "**"
        MarkdownAction.ITALIC -> "_"
        MarkdownAction.CODE -> if ('\n' in text.substring(a, b)) "```" else "`"
        else -> null
    }
    if (wrapper != null) {
        val left = if (wrapper == "```") "```\n" else wrapper
        val right = if (wrapper == "```") "\n```" else wrapper
        val newText = text.substring(0, a) + left + text.substring(a, b) + right + text.substring(b)
        return EditResult(newText, a + left.length, b + left.length)
    }
    val lineStart = if (a == 0) 0 else text.lastIndexOf('\n', a - 1) + 1
    // Selection ending at the start of the next line must not format that next line.
    val lastSelected = if (b > a && text[b - 1] == '\n') b - 1 else b
    val lineEnd = text.indexOf('\n', lastSelected).let { if (it == -1) text.length else it }
    val original = text.substring(lineStart, lineEnd)
    val lines = original.split('\n')
    val replaced = lines.mapIndexed { i, line ->
        val prefix = when (action) {
            MarkdownAction.H1 -> "# "; MarkdownAction.H2 -> "## "; MarkdownAction.H3 -> "### "
            MarkdownAction.BULLET -> "- "; MarkdownAction.NUMBERED -> "${i + 1}. "
            else -> ""
        }
        val stripped = line.replaceFirst(Regex("^(?:#{1,6} |[-*+] |\\d+\\. )"), "")
        prefix + stripped
    }.joinToString("\n")
    val result = text.replaceRange(lineStart, lineEnd, replaced)
    return if (a == b) {
        val delta = replaced.length - original.length
        val caret = (a + delta).coerceIn(lineStart, lineStart + replaced.length)
        EditResult(result, caret, caret)
    } else EditResult(result, lineStart, lineStart + replaced.length)
}

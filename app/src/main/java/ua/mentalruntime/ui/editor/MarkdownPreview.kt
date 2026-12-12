package ua.mentalruntime.ui.editor

import ua.mentalruntime.ui.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

// Lightweight, offline subset: headings, emphasis, lists, blockquotes, fenced and inline code.
private val inlinePattern = Regex("(\\*\\*[^*]+\\*\\*|__[^_]+__|`[^`]+`|\\*[^*]+\\*|_[^_]+_)")
private fun inlineMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    var offset = 0
    inlinePattern.findAll(text).forEach { match ->
        append(text.substring(offset, match.range.first))
        val token = match.value
        when {
            token.startsWith("**") || token.startsWith("__") -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(token.substring(2, token.length - 2)) }
            token.startsWith("`") -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append(token.substring(1, token.length - 1)) }
            else -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(token.substring(1, token.length - 1)) }
        }
        offset = match.range.last + 1
    }
    append(text.substring(offset))
}

@Composable internal fun MarkdownPreview(text: String, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    SelectionContainer {
        Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (text.isBlank()) Hint("Немає тексту для перегляду.")
            var code = false
            text.lineSequence().forEach { line ->
                when {
                    line.trimStart().startsWith("```") -> code = !code
                    code -> Text(line, modifier = Modifier.fillMaxWidth().background(c.surfaceVariant, RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 2.dp), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    line.startsWith("### ") -> Text(inlineMarkdown(line.drop(4)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    line.startsWith("## ") -> Text(inlineMarkdown(line.drop(3)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    line.startsWith("# ") -> Text(inlineMarkdown(line.drop(2)), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    line.startsWith("- ") || line.startsWith("* ") -> Text(inlineMarkdown("• " + line.drop(2)))
                    line.startsWith("> ") -> Text(inlineMarkdown(line.drop(2)), modifier = Modifier.padding(start = 12.dp), color = c.onSurfaceVariant, fontStyle = FontStyle.Italic)
                    line.isBlank() -> Spacer(Modifier.height(6.dp))
                    else -> Text(inlineMarkdown(line), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

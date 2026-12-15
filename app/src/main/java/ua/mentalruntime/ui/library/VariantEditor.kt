package ua.mentalruntime.ui.library

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ua.mentalruntime.OperationVariant
import ua.mentalruntime.Runtime
import ua.mentalruntime.ui.FullButton
import ua.mentalruntime.ui.Heading
import ua.mentalruntime.ui.Page
import ua.mentalruntime.ui.editor.MarkdownEditorScreen

@Composable internal fun VariantEditor(
    id: String,
    variant: OperationVariant?,
    onBack: () -> Unit,
    save: (OperationVariant) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(variant?.name.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(variant?.description.orEmpty()) }
    var template by rememberSaveable { mutableStateOf(variant?.template ?: Runtime.defaultTemplate) }
    var editTemplate by rememberSaveable { mutableStateOf(false) }
    val error = templateError(template)

    if (editTemplate) {
        val clipboard = LocalClipboardManager.current
        val context = LocalContext.current
        MarkdownEditorScreen(
            title = "Шаблон варіанта",
            initialText = template,
            initialPreview = false,
            onClose = { editTemplate = false },
            onSave = { text, _ ->
                template = text
                editTemplate = false
            },
            onCopy = { text ->
                clipboard.setText(AnnotatedString(text))
                Toast.makeText(context, "Скопійовано", Toast.LENGTH_SHORT).show()
            },
            onShare = { text ->
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                try {
                    context.startActivity(Intent.createChooser(intent, "Шаблон варіанта"))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, "Не вдалося поширити текст", Toast.LENGTH_SHORT).show()
                }
            },
            insertableTokens = listOf(Runtime.TASK, Runtime.PREVIOUS),
            validationMessage = ::templateError
        )
        return
    }

    OperationEditorPage(if (variant == null) "Новий варіант" else "Редактор варіанта", onBack) {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Назва варіанта") }, singleLine = true)
        OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), label = { Text("Опис (необов’язково)") }, maxLines = 4)
        OutlinedCard(onClick = { editTemplate = true }, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Heading("Редагувати шаблон")
                Text(template, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
        FullButton("Зберегти варіант", name.isNotBlank() && error == null) {
            save(OperationVariant(id, name.trim(), description.trim(), template))
        }
    }
}

internal fun templateError(template: String): String? {
    val missing = listOf(Runtime.TASK, Runtime.PREVIOUS).filterNot { it in template }
    return if (missing.isEmpty()) null else "Додайте до шаблону ${missing.joinToString(" і ")}."
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun OperationEditorPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = onBack)
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(title) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )
    }) { padding ->
        Box(Modifier.padding(padding).imePadding()) { Page(content) }
    }
}

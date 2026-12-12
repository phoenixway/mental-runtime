package ua.mentalruntime.ui.session

import ua.mentalruntime.*
import ua.mentalruntime.Runtime
import ua.mentalruntime.ui.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable internal fun ArtifactsTab(session: Session, onStage: (Int) -> Unit, onCopy: (String) -> Unit) {
    Page {
        Heading("Артефакти сесії")
        Hint("Затверджені результати: ${session.approvedCount} з ${session.stages.size}. Незатверджені чернетки не передаються далі.")
        session.stages.forEachIndexed { i, stage ->
            SessionCard {
                Heading("${i + 1}. ${stage.operation.name}")
                Hint(when { stage.dirty -> "Затверджено · є незатверджені зміни"; stage.approved != null -> "Затверджено"; stage.initialized -> "Чернетка"; else -> "Не розпочато" })
                val text = stage.approved ?: stage.draft
                if (text.isNotBlank()) SelectionContainer { Text(text, maxLines = 8, overflow = TextOverflow.Ellipsis) }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onStage(i) }, enabled = session.reachable(i)) { Text("Відкрити етап") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { onCopy(text) }, enabled = text.isNotBlank()) { Text("Копіювати") }
                }
            }
        }
    }
}

@Composable internal fun TemplateTab(session: Session, onContext: () -> Unit, onCopy: (String) -> Unit) {
    val stage = session.stages[session.current]
    Page {
        Heading(stage.operation.name)
        Hint("Знімок шаблону на момент створення сесії. Зміни в бібліотеці не змінюють цей шаблон.")
        SessionCard {
            Heading("Шаблон операції")
            SelectionContainer { Text(stage.operation.template) }
            OutlinedButton(onClick = { onCopy(stage.operation.template) }, modifier = Modifier.fillMaxWidth()) { Text("Копіювати шаблон") }
        }
        SessionCard {
            Heading("Контекст")
            Hint("Завдання підставляється завжди. Вибрано попередніх артефактів: ${stage.included.size}.")
            stage.included.forEach { i -> Text("${i + 1}. ${session.stages[i].operation.name}") }
            FullButton("Контекст / перебудувати промпт", click = onContext)
        }
    }
}

@Composable internal fun SessionSettingsTab(session: Session, onContext: () -> Unit, onExport: () -> Unit, onShare: () -> Unit, onExit: () -> Unit) {
    Page {
        Heading("Налаштування сесії")
        SessionCard {
            Heading(session.protocolName)
            Text("Етап ${session.current + 1} з ${session.stages.size}")
            Hint("Сесія зберігається локально. Виконавець ШІ не прив'язаний до застосунку.")
            Hint("Ідентифікатор: ${session.id}")
        }
        FullButton("Вибрати контекст промпта", click = onContext)
        OutlinedButton(onClick = onExport, modifier = Modifier.fillMaxWidth()) { Text("Експортувати сесію (.md)") }
        OutlinedButton(onClick = onShare, modifier = Modifier.fillMaxWidth()) { Text("Поширити всю сесію") }
        TextButton(onClick = onExit, modifier = Modifier.fillMaxWidth()) { Text("Повернутися до списку сесій") }
    }
}

@Composable internal fun ContextDialog(session: Session, selection: Set<Int>, onSelection: (Set<Int>) -> Unit, onClose: () -> Unit, onRebuild: () -> Unit) {
    AlertDialog(onDismissRequest = onClose, title = { Text("Контекст промпта") }, text = {
        Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Завдання підставляється завжди. Виберіть затверджені артефакти. Поточні ручні правки промпта буде замінено.")
            if (session.current == 0) Hint("Це перший етап, попередніх результатів немає.")
            (0 until session.current).forEach { i ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(i in selection, { checked -> onSelection(if (checked) selection + i else selection - i) })
                    Text("${i + 1}. ${session.stages[i].operation.name}")
                }
            }
        }
    }, confirmButton = { TextButton(onClick = onRebuild) { Text("Перебудувати") } }, dismissButton = { TextButton(onClick = onClose) { Text("Скасувати") } })
}

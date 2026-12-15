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
        session.stages.forEachIndexed { i, stage ->
            SessionCard {
                Heading("${i + 1}. ${stage.operation.name}")
                Hint(when { stage.dirty -> "Затверджено · є незатверджені зміни"; stage.approvedArtifacts != null -> "Затверджено"; stage.initialized -> "Чернетка"; else -> "Не розпочато" })
                val artifacts = stage.approvedAllArtifacts ?: stage.approvedArtifacts ?: stage.draftArtifacts
                artifacts.forEachIndexed { n, artifact ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(artifact.displayTitle(n), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onCopy(artifact.text) }) { Text("Копіювати") }
                    }
                    if (stage.approvedArtifacts != null) Hint(if (stage.approvedArtifacts.any { it.id == artifact.id }) "Вихідний артефакт" else "Внутрішній артефакт")
                    val source = artifact.metadata.sourceLabel()
                    if (source.isNotBlank()) Hint(source)
                    artifactVariantLabel(artifact)?.let { Hint("Варіант: $it") }
                    if (artifact.metadata.comment.isNotBlank()) Hint(artifact.metadata.comment)
                    SelectionContainer { Text(artifact.text, maxLines = 8, overflow = TextOverflow.Ellipsis) }
                }
                if (artifacts.isEmpty()) Hint("Немає артефактів")
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onStage(i) }, enabled = session.reachable(i)) { Text("Відкрити етап") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { onCopy(Runtime.numberedArtifacts(artifacts)) }, enabled = artifacts.isNotEmpty()) { Text("Копіювати всі") }
                }
            }
        }
    }
}

internal fun artifactVariantLabel(artifact: Artifact): String? =
    artifact.variantName?.takeIf { it.isNotBlank() } ?: artifact.variantId?.takeIf { it.isNotBlank() }

@Composable internal fun TemplateTab(session: Session, onContext: () -> Unit, onCopy: (String) -> Unit) {
    val stage = session.stages[session.current]
    Page {
        Heading(stage.operation.name)
        Hint("Знімок шаблону на момент створення сесії. Зміни в бібліотеці не змінюють цей шаблон.")
        SessionCard {
            Heading("Шаблон операції")
            if (stage.operation.variants.size > 1) Hint(stage.activeVariant.name)
            SelectionContainer { Text(stage.activeVariant.template) }
            OutlinedButton(onClick = { onCopy(stage.activeVariant.template) }, modifier = Modifier.fillMaxWidth()) { Text("Копіювати шаблон") }
        }
        SessionCard {
            Heading("Контекст")
            val active = stage.activeRound
            val refs = active?.contextRefs ?: stage.includedArtifacts
            val inputs = if (active == null) ArtifactContext.available(session, session.current)
                else RoundRuntime.available(session, active.id)
            Hint("Завдання підставляється завжди. Вибрано артефактів: ${refs.size}.")
            if (active != null) { Heading(active.title); Text(active.instruction) }
            inputs.filter { it.ref in refs }.forEach { input ->
                Text("${input.ref.stageIndex + 1}.${input.ordinal + 1} · ${input.artifact.displayTitle(input.ordinal)}")
            }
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


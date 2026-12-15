package ua.mentalruntime.ui.session

import ua.mentalruntime.*
import ua.mentalruntime.ui.Confirm
import ua.mentalruntime.ui.Heading
import ua.mentalruntime.ui.Hint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun RoundEditorScreen(
    session: Session, round: ExecutionRound?, onClose: () -> Unit, onSave: (Session) -> Unit,
    preselectedVariantId: String? = null
) {
    val stage = session.stages[session.current]
    val variants = stage.operation.variants
    val initialVariant = variants.find { it.id == (round?.variantId ?: preselectedVariantId) } ?: stage.activeVariant
    var variantId by rememberSaveable { mutableStateOf(initialVariant.id) }
    val variant = variants.find { it.id == variantId } ?: initialVariant
    val available = RoundRuntime.available(session, round?.id)
    val validRefs = available.map { it.ref }.toSet()
    val initial = (round?.contextRefs?.toSet() ?: RoundRuntime.defaults(session)).intersect(validRefs)
    // Save selection as stable string keys across rotation.
    fun refKey(ref: ArtifactRef) = "${ref.stageIndex}:${ref.artifactId}"
    var keys by rememberSaveable { mutableStateOf(ArrayList(initial.map { refKey(it) })) }
    val initialTitle = round?.title ?: if (preselectedVariantId != null) initialVariant.name else ""
    val initialInstruction = round?.instruction ?: if (preselectedVariantId != null)
        "Виконай завдання за обраним варіантом шаблону." else ""
    var title by rememberSaveable { mutableStateOf(initialTitle) }
    var instruction by rememberSaveable { mutableStateOf(initialInstruction) }
    val selected = validRefs.filter { refKey(it) in keys }.toSet()
    fun choose(refs: Set<ArtifactRef>) { keys = ArrayList(refs.map { refKey(it) }) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    var confirmRebuild by rememberSaveable { mutableStateOf(false) }
    fun close() {
        if (title != initialTitle || instruction != initialInstruction ||
            selected != initial || variant.id != initialVariant.id) confirm = true else onClose()
    }
    fun save() = onSave(RoundRuntime.configure(session, round?.id, title, instruction, selected, variantId = variant.id))
    BackHandler { close() }
    Scaffold(modifier = Modifier.imePadding(), topBar = { TopAppBar(title = { Text(if (round == null) "Новий раунд" else "Налаштування раунду") }, navigationIcon = { IconButton(onClick = { close() }) { Icon(Icons.Outlined.Close, "Закрити") } }) },
        bottomBar = { Surface { Button(onClick = { if (round?.promptEdited == true) confirmRebuild = true else save() },
            enabled = title.isNotBlank() && instruction.isNotBlank(), modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp)) { Text("Сформувати вхідний промпт") } } }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            VariantSelector(variants, variant, onSelect = {
                if (preselectedVariantId != null && title == variant.name) title = it.name
                variantId = it.id
            })
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Назва раунду") }, singleLine = true)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RoundPresets.all.forEach { preset -> AssistChip(onClick = { title = preset.title; instruction = preset.instruction }, label = { Text(preset.title) }) }
            }
            OutlinedTextField(instruction, { instruction = it }, Modifier.fillMaxWidth(), label = { Text("Інструкція виконавцю") }, minLines = 4)
            Heading("Вхідний контекст · ${selected.size}/${available.size}")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { choose(validRefs) }) { Text("Вибрати всі") }
                TextButton(onClick = { choose(emptySet()) }) { Text("Зняти всі") }
            }
            available.groupBy { it.ref.stageIndex }.forEach { (i, group) ->
                val refs = group.map { it.ref }.toSet()
                val n = refs.count { it in selected }
                SessionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TriStateCheckbox(if (n == 0) ToggleableState.Off else if (n == refs.size) ToggleableState.On else ToggleableState.Indeterminate,
                            onClick = { choose(if (n == refs.size) selected - refs else selected + refs) })
                        Text(if (i == session.current) "Поточний етап · ${session.stages[i].operation.name}" else "Етап ${i + 1} · ${session.stages[i].operation.name}", modifier = Modifier.weight(1f))
                    }
                    group.forEach { input ->
                        Row(Modifier.fillMaxWidth().clickable { choose(if (input.ref in selected) selected - input.ref else selected + input.ref) }, verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(input.ref in selected, { checked -> choose(if (checked) selected + input.ref else selected - input.ref) })
                            Column(Modifier.weight(1f)) {
                                Text(input.artifact.displayTitle(input.ordinal))
                                Hint(input.artifact.metadata.sourceLabel())
                                Text(input.artifact.text, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            Hint("Завдання та шаблон вибраного варіанта додаються автоматично. Для зміненого контексту попередніх етапів шаблон буде сформовано заново. Артефакти поточного та пізніших раундів не можуть бути входами цього ж раунду.")
            if (round != null && round.contextRefs.any { it !in validRefs }) Hint("Деякі раніше вибрані артефакти видалено. Старий промпт збережений, але вони не увійдуть у нову версію.")
            if (round != null) Hint("Перебудова замінює ручні правки промпта цього раунду. Вже отримані артефакти не видаляються.")
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Відкинути зміни?") }, confirmButton = { TextButton(onClick = onClose) { Text("Відкинути") } }, dismissButton = { TextButton(onClick = { confirm = false }) { Text("Продовжити") } })
    if (confirmRebuild) Confirm("Сформувати промпт заново?",
        "Ручні правки промпта цього раунду буде втрачено.", "Сформувати", { confirmRebuild = false }) {
        confirmRebuild = false
        save()
    }
}

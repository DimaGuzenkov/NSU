package com.devvault.presentation.entries.editor

import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.devvault.domain.model.EntryType
import com.devvault.presentation.components.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryEditorScreen(vm: EntryEditorViewModel, onFinished: () -> Unit, onSaved: (Long) -> Unit) {
    val s by vm.state.collectAsState()
    var leaving by rememberSaveable { mutableStateOf(false) }
    var tagPicker by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val context = LocalContext.current
    LaunchedEffect(s.openIntent) {
        val intent = s.openIntent ?: return@LaunchedEffect
        vm.consumeIntent()
        try { context.startActivity(intent) }
        catch (_: ActivityNotFoundException) { vm.openingFailed("Не найдено приложение для открытия ссылки или файла") }
        catch (_: SecurityException) { vm.openingFailed("Нет доступа для открытия ссылки или файла") }
        catch (e: Exception) { vm.openingFailed(e.message ?: "Не удалось открыть ссылку или файл") }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { if (it.isNotEmpty()) vm.attach(it, context.contentResolver) }
    LaunchedEffect(s.finished) { if (s.finished) { val id = vm.savedEntryId; if (id != null) onSaved(id) else onFinished() } }
    LaunchedEffect(s.error, leaving) { if (s.error != null && !leaving) listState.scrollToItem(0) }
    val enabled = !s.busy && !s.loading && !vm.alreadySaved
    fun leave() {
        if (s.busy) return
        if (vm.alreadySaved) vm.closeSaved() else if (vm.hasChanges) leaving = true else vm.cancel()
    }
    BackHandler { leave() }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { VaultTopBar(if (vm.entryId == null) "Новая запись" else "Редактирование", onBack = { leave() }, actions = {
            TextButton(onClick = { if (vm.alreadySaved) vm.closeSaved() else vm.save() }, enabled = !s.busy && !s.loading) { Text(if (vm.alreadySaved) "Завершить" else "Сохранить") }
        }) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).imePadding(), state = listState, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (s.busy || s.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            s.error?.let { error -> item { ErrorNotice(error, if (s.loading) vm::load else null) } }
            if (s.pendingSharedUris.isNotEmpty() || s.shareError != null) item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.shareError ?: "Не импортировано файлов: ${s.pendingSharedUris.size}", color = MaterialTheme.colorScheme.error)
                    s.pendingSharedUris.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                    if (s.pendingSharedUris.isNotEmpty()) TextButton(onClick = vm::retrySharedFiles, enabled = enabled) { Text("Повторить импорт") }
                    TextButton(onClick = vm::excludeSharedFiles, enabled = enabled) { Text("Исключить неполученные данные") }
                }
            }
            item {
                if (vm.entryId == null) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EntryType.entries.forEach { type -> FilterChip(selected = s.type == type, enabled = enabled, onClick = { vm.type(type) }, label = { Text(type.label()) }) }
                } else Text(s.type.label(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            when (s.type) {
                EntryType.NOTE -> {
                    item { NoteEditorFields(s, enabled, vm::change) }
                    editorAttachments(s, enabled, vm, onAdd = { launcher.launch(arrayOf("*/*")) })
                }
                EntryType.LINK -> {
                    item { LinkEditorFields(s, enabled, vm::change, vm::openLink) }
                }
                EntryType.FILE -> {
                    fileEditorFields(s, enabled, vm, onAdd = { launcher.launch(arrayOf("*/*")) })
                }
            }
            item {
                FilterChip(selected = s.favorite, onClick = { vm.change { it.copy(favorite = !it.favorite) } }, label = { Text(if (s.favorite) "★ В избранном" else "☆ В избранное") }, enabled = enabled, modifier = Modifier.heightIn(min = 48.dp))
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeading("Теги", "Добавить", enabled) { tagPicker = true }
                    FlowRow(Modifier.animateContentSize(tween(180)), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        s.tagNames.forEach { name -> InputChip(selected = true, enabled = enabled, onClick = { vm.change { it.copy(tagNames = it.tagNames - name) } }, label = { Text("#$name ×") }, modifier = Modifier.heightIn(min = 48.dp)) }
                    }
                    if (s.tagNames.isEmpty()) Text("Добавьте теги, чтобы проще находить запись", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            }
            // Preserve access to attachments on older links as well as notes/files.
            if (s.type == EntryType.LINK) {
                editorAttachments(s, enabled, vm, onAdd = { launcher.launch(arrayOf("*/*")) })
            }
        }
    }
    if (tagPicker) TagPickerSheet(s.suggestions, s.tagNames.toSet(), s.tagInput,
        { value -> vm.change { it.copy(tagInput = value) } },
        { tag -> vm.change { it.copy(tagNames = if (tag.name in it.tagNames) it.tagNames - tag.name else it.tagNames + tag.name, tagInput = "") } },
        { tagPicker = false; vm.change { it.copy(tagInput = "") } }, onCreate = { vm.addTag() })
    if (leaving) UnsavedChangesDialog(
        onDismiss = { leaving = false },
        onSave = { leaving = false; vm.save() },
        onDiscard = { leaving = false; vm.cancel() },
        enabled = enabled,
    )
}

@Composable
private fun UnsavedChangesDialog(
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    enabled: Boolean,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation,
        ) {
            // Wrap the content at normal sizes; allow every action to scroll on small
            // screens and at large font scales instead of reserving a fixed height.
            Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
                Text(
                    "Несохранённые изменения",
                    style = MaterialTheme.typography.headlineSmall,
                    color = AlertDialogDefaults.titleContentColor,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "Вы изменили запись. Сохранить изменения перед выходом?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlertDialogDefaults.textContentColor,
                )
                Spacer(Modifier.height(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onSave, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                        Text("Сохранить и выйти", textAlign = TextAlign.Center)
                    }
                    TextButton(onClick = onDiscard, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                        Text("Выйти без сохранения", textAlign = TextAlign.Center)
                    }
                    TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                        Text("Продолжить редактирование", textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

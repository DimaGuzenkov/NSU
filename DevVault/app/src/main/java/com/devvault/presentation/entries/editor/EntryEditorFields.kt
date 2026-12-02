package com.devvault.presentation.entries.editor

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.devvault.domain.model.EntryType
import com.devvault.presentation.components.*
import com.devvault.presentation.theme.VaultDimensions

@Composable
internal fun EditorTitle(value: String, enabled: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = onChange, label = { Text("Название *") },
        enabled = enabled, textStyle = MaterialTheme.typography.titleMedium,
        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
}

@Composable
internal fun NoteEditorFields(s: EntryEditorState, enabled: Boolean, change: ((EntryEditorState) -> EntryEditorState) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(VaultDimensions.SpaceMedium)) {
        EditorTitle(s.title, enabled) { value -> change { it.copy(title = value) } }
        FilledTextField(value = s.content, onChange = { value -> change { it.copy(content = value) } },
            label = "Содержимое", placeholder = "Начните писать заметку…", enabled = enabled,
            minLines = 12, modifier = Modifier.heightIn(min = VaultDimensions.NoteContentMinHeight))
    }
}

@Composable
internal fun LinkEditorFields(s: EntryEditorState, enabled: Boolean, change: ((EntryEditorState) -> EntryEditorState) -> Unit, onOpen: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(VaultDimensions.SpaceMedium)) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
            Column(Modifier.fillMaxWidth().padding(VaultDimensions.SpaceMedium), verticalArrangement = Arrangement.spacedBy(VaultDimensions.SpaceSmall)) {
                Text("Адрес ссылки", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = s.url, onValueChange = { value -> change { it.copy(url = value) } },
                    label = { Text("URL *") }, placeholder = { Text("https://") }, enabled = enabled,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    textStyle = MaterialTheme.typography.bodyLarge, shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth())
                TextButton(onClick = onOpen, enabled = enabled && s.url.isNotBlank()) { Text("Открыть в браузере") }
            }
        }
        EditorTitle(s.title, enabled) { value -> change { it.copy(title = value) } }
        CommentField(s.content, enabled) { value -> change { it.copy(content = value) } }
    }
}

internal fun LazyListScope.fileEditorFields(s: EntryEditorState, enabled: Boolean, vm: EntryEditorViewModel, onAdd: () -> Unit) {
    item { EditorTitle(s.title, enabled) { value -> vm.change { it.copy(title = value) } } }
    editorAttachments(s, enabled, vm, onAdd)
    item { CommentField(s.content, enabled) { value -> vm.change { it.copy(content = value) } } }
}

@Composable
private fun CommentField(value: String, enabled: Boolean, onChange: (String) -> Unit) {
    FilledTextField(value, onChange, "Комментарий", "Добавьте комментарий (необязательно)", enabled, minLines = 3)
}

@Composable
private fun FilledTextField(value: String, onChange: (String) -> Unit, label: String, placeholder: String,
    enabled: Boolean, minLines: Int, modifier: Modifier = Modifier) {
    TextField(value = value, onValueChange = onChange, label = { Text(label) }, placeholder = { Text(placeholder) },
        enabled = enabled, minLines = minLines, textStyle = MaterialTheme.typography.bodyLarge,
        shape = MaterialTheme.shapes.medium, modifier = modifier.fillMaxWidth(),
        colors = TextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow))
}

internal fun LazyListScope.editorAttachments(s: EntryEditorState, enabled: Boolean, vm: EntryEditorViewModel, onAdd: () -> Unit) {
    val files = s.attachments.filter { it.id !in s.removed }
    val heading = if (s.type == EntryType.FILE) "Файлы" else "Вложения"
    item {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
            Column(Modifier.fillMaxWidth().padding(VaultDimensions.SpaceMedium)) {
                SectionHeading("$heading · ${files.size + s.staged.size}", "Добавить файлы", enabled, onAdd)
                if (files.isEmpty() && s.staged.isEmpty()) Text(
                    if (s.type == EntryType.FILE) "Выберите один или несколько файлов" else "Прикрепите файлы к записи",
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    items(files, key = { "saved:${it.id}" }) { file ->
        AttachmentRow(file.fileName, file.mimeType, file.size, "Удалить", enabled,
            onOpen = { vm.openAttachment(file.id) }) { vm.change { it.copy(removed = it.removed + file.id) } }
    }
    items(s.staged, key = { "draft:${it.token}" }) { file ->
        AttachmentRow(file.fileName, file.mimeType, size = s.stagedSizes[file.token], action = "Убрать", enabled = enabled) { vm.removeStaged(file) }
    }
    item { Text("Файлы хранятся на устройстве. Новые файлы можно открыть после сохранения. Удаление применяется при сохранении записи.",
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

package com.devvault.presentation.entries.detail

import android.content.ActivityNotFoundException
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.devvault.domain.model.Entry
import com.devvault.domain.model.EntryType
import com.devvault.presentation.components.*
import com.devvault.presentation.theme.VaultDimensions

@Composable
fun EntryDetailScreen(vm: EntryDetailViewModel, onBack: () -> Unit, onEdit: (Long) -> Unit) {
    val s by vm.state.collectAsState()
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val entry = s.entry
    LaunchedEffect(s.deleted) { if (s.deleted) onBack() }
    LaunchedEffect(s.openIntent) {
        val intent = s.openIntent ?: return@LaunchedEffect
        vm.consumeIntent()
        try { context.startActivity(intent) }
        catch (_: ActivityNotFoundException) { vm.openingFailed("Не найдено приложение для открытия ссылки или файла") }
        catch (_: SecurityException) { vm.openingFailed("Нет доступа для открытия ссылки или файла") }
        catch (e: Exception) { vm.openingFailed(e.message ?: "Не удалось открыть ссылку или файл") }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { VaultTopBar("Просмотр записи", onBack = { if (!s.busy) onBack() }, actions = {
            if (entry != null) {
                TextButton(onClick = { onEdit(entry.id) }, enabled = !s.busy && !s.cleanupPending) { Text("Изменить") }
                Box {
                    IconButton(onClick = { menu = true }, enabled = !s.busy && !s.cleanupPending) { Icon(Icons.Default.MoreVert, "Действия с записью") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(if (entry.isFavorite) "Убрать из избранного" else "В избранное") }, onClick = { menu = false; vm.toggleFavorite() })
                        DropdownMenuItem(text = { Text("Удалить запись", color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; vm.confirmDelete(true) })
                    }
                }
            }
        }) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            if (s.loading || s.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            s.loadError?.let { error -> item { ErrorNotice(error, vm::retry) } }
            s.error?.let { error -> item { ErrorNotice(error) } }
            if (!s.loading && s.loadError == null && entry == null && !s.deleted) item { EmptyNotice("Запись не найдена", "Возможно, она уже удалена.") }
            if (s.cleanupPending) item { ErrorNotice("Удаление не завершено. Повторите удаление и очистку файлов.", vm::delete) }
            if (entry != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("${entry.type.label()} · ${dateLabel(entry.updatedAt)}${if (entry.isFavorite) " · ★" else ""}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        SelectionContainer { Text(entry.title, style = MaterialTheme.typography.headlineSmall) }
                        if (entry.tags.isNotEmpty()) TagBadges(entry.tags.map { it.name })
                        else Text("Нет тегов", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                when (entry.type) {
                    EntryType.NOTE -> {
                        item { NoteContent(entry.content) }
                        detailAttachments(entry, s.busy, vm::openAttachment)
                    }
                    EntryType.LINK -> {
                        entry.url?.takeIf { it.isNotBlank() }?.let { url -> item {
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, shape = MaterialTheme.shapes.large) {
                                Column(Modifier.fillMaxWidth().padding(VaultDimensions.SpaceMedium), verticalArrangement = Arrangement.spacedBy(VaultDimensions.SpaceSmall)) {
                                    Text("Адрес ссылки", style = MaterialTheme.typography.titleMedium)
                                    SelectionContainer { Text(url, style = MaterialTheme.typography.bodyLarge) }
                                    TextButton(onClick = vm::openLink, enabled = !s.busy) { Text("Открыть в браузере") }
                                }
                            }
                        } }
                        if (entry.content.isNotEmpty()) item { EntryComment(entry.content) }
                        if (entry.attachments.isNotEmpty()) detailAttachments(entry, s.busy, vm::openAttachment)
                    }
                    EntryType.FILE -> {
                        detailAttachments(entry, s.busy, vm::openAttachment)
                        if (entry.content.isNotEmpty()) item { EntryComment(entry.content) }
                    }
                }
            }
        }
    }
    if (s.confirmDelete) AlertDialog(
        onDismissRequest = { if (!s.busy) vm.confirmDelete(false) },
        title = { Text("Удалить запись навсегда?") },
        text = { Text("Запись и все её вложения будут удалены. Отменить это действие нельзя.") },
        confirmButton = { TextButton(onClick = vm::delete, enabled = !s.busy) { Text("Удалить") } },
        dismissButton = { TextButton(onClick = { vm.confirmDelete(false) }, enabled = !s.busy) { Text("Отмена") } },
    )
}

@Composable
private fun NoteContent(content: String) {
    Column(verticalArrangement = Arrangement.spacedBy(VaultDimensions.SpaceSmall)) {
        SectionHeading("Содержимое")
        SelectionContainer { Text(content.ifEmpty { "Заметка пока пуста" }, style = MaterialTheme.typography.bodyLarge) }
    }
}

@Composable
private fun EntryComment(content: String) {
    Column(verticalArrangement = Arrangement.spacedBy(VaultDimensions.SpaceSmall)) {
        Text("Комментарий", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SelectionContainer { Text(content, style = MaterialTheme.typography.bodyLarge) }
    }
}

private fun LazyListScope.detailAttachments(entry: Entry, busy: Boolean, onOpen: (Long) -> Unit) {
    item { SectionHeading("${if (entry.type == EntryType.FILE) "Файлы" else "Вложения"} · ${entry.attachments.size}") }
    if (entry.attachments.isEmpty()) item { Text("Нет вложений", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    items(entry.attachments, key = { it.id }) { file ->
        AttachmentRow(file.fileName, file.mimeType, file.size, "Открыть", !busy) { onOpen(file.id) }
    }
}

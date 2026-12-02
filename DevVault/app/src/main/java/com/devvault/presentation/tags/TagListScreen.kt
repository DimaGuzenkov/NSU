package com.devvault.presentation.tags

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.devvault.presentation.components.*
import java.util.Locale

@Composable
fun TagListScreen(vm: TagListViewModel, onBack: () -> Unit) {
    val s by vm.state.collectAsState()
    val matches = remember(s.tags, s.query) { val query = s.query.trim().lowercase(Locale.ROOT); s.tags.filter { it.tag.name.contains(query) } }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { VaultTopBar("Теги", onBack = { if (!s.busy) onBack() }) },
        floatingActionButton = { ExtendedFloatingActionButton(onClick = vm::startCreate, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Новый тег") }) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { SearchField(s.query, vm::query, "Найти тег") }
            if (s.loading || s.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            s.loadError?.let { error -> item { ErrorNotice(error, vm::retry) } }
            if (s.renameId == null && s.deleteId == null && !s.creating) s.error?.let { error -> item { ErrorNotice(error) } }
            if (!s.loading && s.loadError == null && matches.isEmpty()) item {
                EmptyNotice(if (s.query.isBlank()) "Тегов пока нет" else "Теги не найдены", "Создайте тег или добавьте его при редактировании записи.")
            }
            items(matches, key = { it.tag.id }) { row ->
                var menu by remember { mutableStateOf(false) }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("#${row.tag.name}", style = MaterialTheme.typography.titleMedium)
                            Text("Записей: ${row.entryCount}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box {
                            IconButton(onClick = { menu = true }, enabled = !s.busy) { Icon(Icons.Default.MoreVert, "Действия с тегом ${row.tag.name}") }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text("Переименовать") }, onClick = { menu = false; vm.startRename(row.tag) })
                                DropdownMenuItem(text = { Text("Удалить", color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; vm.startDelete(row.tag) })
                            }
                        }
                    }
                }
            }
        }
    }
    if (s.creating) AlertDialog(
        onDismissRequest = vm::dismissCreate, title = { Text("Новый тег") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = s.createName, onValueChange = vm::createInput, enabled = !s.busy, label = { Text("Название") }, singleLine = true, isError = s.error != null)
                if (s.tags.any { it.tag.name == s.createName.trim().lowercase(Locale.ROOT) }) Text("Такой тег уже существует", color = MaterialTheme.colorScheme.onSurfaceVariant)
                s.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = vm::create, enabled = !s.busy && s.createName.isNotBlank() && s.tags.none { it.tag.name == s.createName.trim().lowercase(Locale.ROOT) }) { Text("Создать") } },
        dismissButton = { TextButton(onClick = vm::dismissCreate, enabled = !s.busy) { Text("Отмена") } },
    )
    if (s.renameId != null) AlertDialog(
        onDismissRequest = vm::dismissRename,
        title = { Text("Переименовать тег") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = s.renameName, onValueChange = vm::renameInput, enabled = !s.busy, label = { Text("Название") }, singleLine = true, isError = s.error != null)
                s.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = vm::rename, enabled = !s.busy) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = vm::dismissRename, enabled = !s.busy) { Text("Отмена") } },
    )
    if (s.deleteId != null) AlertDialog(
        onDismissRequest = vm::dismissDelete,
        title = { Text("Удалить тег «${s.deleteName}»?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val count = s.tags.firstOrNull { it.tag.id == s.deleteId }?.entryCount ?: 0
                Text("Затронуто записей: $count. Тег будет удалён окончательно. Сами записи и их вложения сохранятся.")
                s.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = vm::delete, enabled = !s.busy) { Text("Удалить") } },
        dismissButton = { TextButton(onClick = vm::dismissDelete, enabled = !s.busy) { Text("Отмена") } },
    )
}

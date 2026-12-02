package com.devvault.presentation.entries.list

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.devvault.domain.model.*
import com.devvault.presentation.components.*
import com.devvault.presentation.theme.label
import com.devvault.presentation.theme.VaultDimensions

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryListScreen(vm: EntryListViewModel, storageError: String?, recoverStorage: () -> Unit, onAdd: () -> Unit, onDetail: (Long) -> Unit, onTags: () -> Unit, themeMode: ThemeMode, onTheme: (ThemeMode) -> Unit) {
    val state by vm.state.collectAsState()
    var tagPicker by rememberSaveable { mutableStateOf(false) }
    var tagQuery by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var sorting by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val filtered = state.filter.let { it.query.isNotBlank() || it.type != null || it.favoritesOnly || it.tagIds.isNotEmpty() }
    fun closeSearch() { vm.update(query = ""); searching = false; focusManager.clearFocus() }
    BackHandler(searching) { closeSearch() }
    LaunchedEffect(searching) { if (searching) focus.requestFocus() }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { VaultTopBar(if (searching) "Поиск" else "DevVault", actions = {
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Меню и тема") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Управление тегами") }, onClick = { menu = false; onTags() })
                    HorizontalDivider()
                    ThemeMode.entries.forEach { mode ->
                        DropdownMenuItem(text = { Text("${if (mode == themeMode) "✓ " else ""}Тема: ${mode.label()}") }, onClick = { menu = false; onTheme(mode) })
                    }
                }
            }
        }) },
        floatingActionButton = { ExtendedFloatingActionButton(onClick = onAdd, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Создать") }) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row {
                    SearchField(state.filter.query, { searching = true; vm.update(query = it) }, "Поиск по записям", Modifier.weight(1f).focusRequester(focus).onSearchFocus { searching = true })
                    if (searching) TextButton(onClick = { closeSearch() }) { Text("Отмена") }
                }
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = state.filter.type == null, onClick = { vm.update(type = null) }, label = { Text("Все") })
                    EntryType.entries.forEach { type -> FilterChip(selected = state.filter.type == type, onClick = { vm.update(type = type) }, label = { Text(when (type) { EntryType.LINK -> "Ссылки"; EntryType.NOTE -> "Заметки"; EntryType.FILE -> "Файлы" }) }) }
                    FilterChip(selected = state.filter.favoritesOnly, onClick = { vm.update(favorites = !state.filter.favoritesOnly) }, label = { Text("Избранное") })
                }
            }
            item {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { tagPicker = true }) { Text(if (state.filter.tagIds.isEmpty()) "Фильтр по тегам" else "Теги · ${state.filter.tagIds.size}") }
                    Box {
                        TextButton(onClick = { sorting = true }) { Text(if (state.filter.query.isNotBlank() && state.filter.relevance) "По релевантности ▾" else "${state.filter.sortOrder.label()} ▾") }
                        DropdownMenu(expanded = sorting, onDismissRequest = { sorting = false }) {
                            if (state.filter.query.isNotBlank()) DropdownMenuItem(text = { Text("По релевантности") }, onClick = { vm.relevance(true); sorting = false })
                            SortOrder.entries.forEach { order -> DropdownMenuItem(text = { Text(order.label()) }, onClick = { vm.relevance(false); vm.sort(order); sorting = false }) }
                        }
                    }
                }
            }
            if (state.filter.tagIds.isNotEmpty()) item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.tags.filter { it.id in state.filter.tagIds }.forEach { tag ->
                        InputChip(selected = true, onClick = { vm.update(tagIds = state.filter.tagIds - tag.id) }, label = { Text("#${tag.name} ×") })
                    }
                }
            }
            state.error?.let { error -> item { ErrorNotice(error, vm::retry) } }
            storageError?.let { error -> item { ErrorNotice(error, recoverStorage) } }
            if (state.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (!state.loading && state.error == null && state.entries.isEmpty()) item {
                if (filtered) EmptyNotice("Ничего не найдено", "Измените запрос или сбросьте фильтры.", "Сбросить фильтры") { vm.update(query = "", type = null, tagIds = emptySet(), favorites = false) }
                else EmptyNotice("Здесь пока пусто", "Сохраните первую заметку, ссылку или файл, чтобы ничего не потерять.", "Создать запись", onAdd)
            }
            if (filtered && state.entries.isNotEmpty()) item {
                SectionHeading("Найдено: ${state.entries.size}", "Сбросить") { vm.update(query = "", type = null, tagIds = emptySet(), favorites = false) }
            }
            items(state.entries, key = { it.id }) { entry -> EntryCard(entry) { onDetail(entry.id) } }
        }
    }
    if (tagPicker) TagPickerSheet(state.tags, state.tags.filter { it.id in state.filter.tagIds }.map { it.name }.toSet(), tagQuery, { tagQuery = it }, { tag ->
        vm.update(tagIds = if (tag.id in state.filter.tagIds) state.filter.tagIds - tag.id else state.filter.tagIds + tag.id)
    }, { tagPicker = false })
}

@Composable
private fun EntryCard(entry: Entry, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${entry.type.label()}${if (entry.isFavorite) " · ★ Избранное" else ""}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(entry.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            when (entry.type) {
                EntryType.NOTE -> {
                    Text(entry.content.ifBlank { "Заметка пока пуста" }, maxLines = 4, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                }
                EntryType.LINK -> {
                    entry.url?.let { url ->
                        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                            Text(url, Modifier.fillMaxWidth().padding(VaultDimensions.SpaceMedium), style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (entry.content.isNotBlank()) CommentPreview(entry.content)
                }
                EntryType.FILE -> {
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.fillMaxWidth().padding(VaultDimensions.SpaceMedium), verticalArrangement = Arrangement.spacedBy(VaultDimensions.SpaceSmall)) {
                            Text("Файлы · ${entry.attachments.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            entry.attachments.take(2).forEach { file ->
                                Column {
                                    Text(file.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
                                    Text(listOfNotNull(file.mimeType, sizeLabel(file.size)).joinToString(" · "),
                                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (entry.attachments.size > 2) Text("Ещё файлов: ${entry.attachments.size - 2}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (entry.content.isNotBlank()) CommentPreview(entry.content)
                }
            }
            if (entry.tags.isNotEmpty()) TagBadges(entry.tags.take(4).map { it.name } + if (entry.tags.size > 4) listOf("ещё ${entry.tags.size - 4}") else emptyList())
            Text("${dateLabel(entry.updatedAt)}${if (entry.attachments.isNotEmpty()) " · Вложений: ${entry.attachments.size}" else ""}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CommentPreview(content: String) {
    Text("Комментарий: $content", maxLines = 2, overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun Modifier.onSearchFocus(onFocus: () -> Unit): Modifier = onFocusChanged { if (it.isFocused) onFocus() }

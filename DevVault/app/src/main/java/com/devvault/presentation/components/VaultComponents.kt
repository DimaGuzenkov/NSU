package com.devvault.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.devvault.domain.model.*
import java.text.DateFormat
import java.util.Date
import java.util.Locale

fun EntryType.label() = when (this) { EntryType.LINK -> "Ссылка"; EntryType.NOTE -> "Заметка"; EntryType.FILE -> "Файл" }
fun SortOrder.label() = when (this) { SortOrder.UPDATED_DESC -> "По изменению"; SortOrder.CREATED_DESC -> "По созданию"; SortOrder.TITLE_ASC -> "По названию" }
fun dateLabel(time: Long): String = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault()).format(Date(time))

@Composable
fun VaultTopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).heightIn(min = 64.dp).padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            onBack?.let { IconButton(onClick = it) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } }
            Text(title, Modifier.weight(1f).padding(horizontal = 8.dp), style = MaterialTheme.typography.headlineMedium)
            actions()
        }
    }
}

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    OutlinedTextField(value = value, onValueChange = onChange, singleLine = true, label = { Text(label) },
        leadingIcon = { Icon(Icons.Default.Search, null) },
        trailingIcon = { if (value.isNotEmpty()) IconButton(onClick = { onChange("") }) { Icon(Icons.Default.Close, "Очистить поиск") } },
        shape = MaterialTheme.shapes.large, modifier = modifier.fillMaxWidth())
}

@Composable
fun ErrorNotice(message: String, onRetry: (() -> Unit)? = null) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer, shape = MaterialTheme.shapes.small) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(message, style = MaterialTheme.typography.bodyMedium)
            onRetry?.let { TextButton(onClick = it) { Text("Повторить") } }
        }
    }
}

@Composable
fun EmptyNotice(title: String, message: String, action: String? = null, onAction: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
        action?.let { FilledTonalButton(onClick = onAction) { Text(it) } }
    }
}

@Composable
fun TagBadge(name: String) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer, shape = MaterialTheme.shapes.small) {
        Text("#$name", Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagBadges(names: List<String>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { names.forEach { TagBadge(it) } }
}

@Composable
fun SectionHeading(title: String, action: String? = null, enabled: Boolean = true, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        action?.let { TextButton(onClick = onAction, enabled = enabled) { Text(it) } }
    }
}

@Composable
fun AttachmentRow(name: String, mimeType: String?, size: Long? = null, action: String, enabled: Boolean = true, onOpen: (() -> Unit)? = null, onAction: () -> Unit) {
    val type = when {
        mimeType == "application/pdf" -> "PDF"
        mimeType?.startsWith("image/") == true -> "IMG"
        mimeType?.startsWith("text/") == true -> "TXT"
        else -> name.substringAfterLast('.', "FILE").uppercase(Locale.ROOT).take(5)
    }
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                Icon(DocumentIcon, null, Modifier.padding(10.dp).size(24.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Keep the extension visible even for long names and at large font scales.
                Row(Modifier.semantics(mergeDescendants = true) { contentDescription = name }) {
                    val extension = name.substringAfterLast('.', "").takeIf { it.isNotEmpty() && it != name }
                    Text(if (extension == null) name else name.dropLast(extension.length + 1), Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
                    extension?.let { Text(".$it", maxLines = 1, style = MaterialTheme.typography.bodyLarge) }
                }
                Text(listOfNotNull(type, size?.let(::sizeLabel)).joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column {
                onOpen?.let { open -> TextButton(onClick = open, enabled = enabled,
                    modifier = Modifier.semantics { contentDescription = "Открыть: $name" }) { Text("Открыть") } }
                TextButton(onClick = onAction, enabled = enabled, modifier = Modifier.semantics { contentDescription = "$action: $name" }) { Text(action) }
            }
        }
    }
}
// Monochrome vector; Icon applies the current semantic content color.
private val DocumentIcon = ImageVector.Builder("Document", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
        moveTo(6f, 2f); lineTo(14f, 2f); lineTo(20f, 8f); lineTo(20f, 22f); lineTo(4f, 22f); lineTo(4f, 2f); close()
        moveTo(13f, 3f); lineTo(13f, 9f); lineTo(19f, 9f); lineTo(13f, 3f); close()
    }
}.build()
fun sizeLabel(size: Long) = when {
    size < 1024 -> "$size Б"
    size < 1024 * 1024 -> "${size / 1024} КБ"
    else -> String.format(Locale.getDefault(), "%.1f МБ", size / (1024.0 * 1024))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagPickerSheet(tags: List<Tag>, selected: Set<String>, query: String, onQuery: (String) -> Unit, onToggle: (Tag) -> Unit, onDismiss: () -> Unit, onCreate: (() -> Unit)? = null) {
    val normalized = query.trim().lowercase(Locale.ROOT)
    val matches = tags.filter { it.name.contains(normalized) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeading("Выбрать теги", "Готово", onAction = onDismiss)
            SearchField(query, onQuery, "Найти тег")
            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(matches, key = { it.id }) { tag ->
                    FilterChip(selected = tag.name in selected, onClick = { onToggle(tag) }, label = { Text("#${tag.name}") }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp))
                }
                if (onCreate != null && normalized.isNotEmpty() && tags.none { it.name == normalized } && normalized !in selected) {
                    item { TextButton(onClick = onCreate) { Text("Создать «${query.trim()}»") } }
                }
                if (matches.isEmpty()) item { Text("Совпадений нет", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}

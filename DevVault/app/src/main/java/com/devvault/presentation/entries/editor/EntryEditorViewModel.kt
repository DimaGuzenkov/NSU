package com.devvault.presentation.entries.editor

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devvault.data.local.files.*
import com.devvault.domain.model.*
import com.devvault.domain.repository.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class EntryEditorState(
    val type: EntryType = EntryType.NOTE, val title: String = "", val content: String = "", val url: String = "",
    val favorite: Boolean = false, val tagNames: List<String> = emptyList(), val tagInput: String = "",
    val suggestions: List<Tag> = emptyList(), val attachments: List<Attachment> = emptyList(),
    val staged: List<StagedAttachmentSource> = emptyList(), val stagedSizes: Map<String, Long> = emptyMap(), val removed: Set<Long> = emptySet(),
    val openIntent: Intent? = null,
    val pendingSharedUris: List<String> = emptyList(), val shareError: String? = null,
    val loading: Boolean = false, val busy: Boolean = false, val error: String? = null, val finished: Boolean = false,
)

class EntryEditorViewModel(private val saved: SavedStateHandle, private val entries: EntryRepository, private val tags: TagRepository, private val files: LocalFileStorage) : ViewModel() {
    val entryId = saved.get<Long>("entryId")?.takeIf { it > 0 }
    private val restored = saved.get<Bundle>("draft")
    private val mutable = MutableStateFlow(restored?.let { b -> EntryEditorState(
        type = EntryType.valueOf(b.getString("type") ?: "NOTE"), title = b.getString("title").orEmpty(), content = b.getString("content").orEmpty(),
        url = b.getString("url").orEmpty(), favorite = b.getBoolean("favorite"), tagNames = b.getStringArrayList("tags")?.toList().orEmpty(), tagInput = b.getString("tagInput").orEmpty(),
        removed = b.getLongArray("removed")?.toSet().orEmpty(), staged = b.getStringArrayList("tokens").orEmpty().mapIndexed { i, token ->
            StagedAttachmentSource(token, b.getStringArrayList("names")?.getOrNull(i) ?: "attachment", b.getStringArrayList("mimes")?.getOrNull(i)?.takeIf { it.isNotEmpty() })
        }, stagedSizes = b.getBundle("sizes")?.let { sizes -> sizes.keySet().associateWith { sizes.getLong(it) } }.orEmpty(),
        pendingSharedUris = b.getStringArrayList("sharedUris").orEmpty(), shareError = b.getString("shareError"),
        loading = entryId != null,
    ) } ?: EntryEditorState(loading = entryId != null))
    val state = mutable.asStateFlow()
    // Compare the values that would be saved, ignoring tag/attachment ordering.
    private fun signature(s: EntryEditorState) = arrayListOf(
        s.type.name, s.title.trim(), s.content, s.url.trim().takeIf { s.type == EntryType.LINK }.orEmpty(), s.favorite.toString(), "",
    ).apply {
        val names = s.tagNames + listOfNotNull(s.tagInput.takeIf { it.isNotBlank() })
        addAll(names.map(::normalizeTagName).distinct().sorted().map { "tag:$it" })
        addAll(s.removed.sorted().map { "removed:$it" })
        addAll(s.staged.map { "staged:${it.token}" }.sorted())
        addAll(s.pendingSharedUris.map { "pending:$it" })
    }
    val hasChanges: Boolean get() = !mutable.value.loading && signature(mutable.value) != (saved.get<ArrayList<String>>("baseline") ?: signature(EntryEditorState()))
    val savedEntryId: Long? get() = saved["resultId"]
    init {
        viewModelScope.launch {
            tags.observeTags().catch { mutable.update { s -> s.copy(error = it.message ?: "Не удалось загрузить теги") } }
                .collect { all -> mutable.update { it.copy(suggestions = all) } }
        }
        if (entryId != null) load()
        else if (mutable.value.pendingSharedUris.isNotEmpty()) retrySharedFiles()
    }
    private fun persist() {
        val s = mutable.value
        saved["draft"] = Bundle().apply {
            putString("type", s.type.name); putString("title", s.title); putString("content", s.content); putString("url", s.url); putBoolean("favorite", s.favorite)
            putStringArrayList("sharedUris", ArrayList(s.pendingSharedUris)); putString("shareError", s.shareError)
            putStringArrayList("tags", ArrayList(s.tagNames)); putString("tagInput", s.tagInput); putLongArray("removed", s.removed.toLongArray())
            putBundle("sizes", Bundle().apply { s.stagedSizes.forEach { (token, size) -> putLong(token, size) } })
            putStringArrayList("tokens", ArrayList(s.staged.map { it.token })); putStringArrayList("names", ArrayList(s.staged.map { it.fileName })); putStringArrayList("mimes", ArrayList(s.staged.map { it.mimeType.orEmpty() }))
        }
    }
    fun change(transform: (EntryEditorState) -> EntryEditorState) {
        if (mutable.value.busy || mutable.value.loading || mutable.value.finished || alreadySaved) return
        mutable.update { transform(it).copy(error = null) }; persist()
    }
    fun type(type: EntryType) { if (entryId == null) change { it.copy(type = type) } }
    fun acceptSharedContent(requestId: String, text: String, url: String, uris: List<String>, error: String?): Boolean {
        if (saved.get<String>("shareId") == requestId) return true
        if (entryId != null || mutable.value.busy || mutable.value.finished || alreadySaved) return false
        val s = mutable.value
        val onlyUrl = uris.isEmpty() && url.isNotBlank() && text.trim() == url
        val linkShare = uris.isEmpty() && url.isNotBlank() && Regex("https?://", RegexOption.IGNORE_CASE).findAll(text).count() == 1
        val existing = s.content.isNotBlank() || s.url.isNotBlank() || s.staged.isNotEmpty() || s.pendingSharedUris.isNotEmpty()
        val type = when {
            existing -> EntryType.NOTE
            linkShare -> EntryType.LINK
            text.isNotBlank() -> EntryType.NOTE
            uris.isNotEmpty() -> EntryType.FILE
            else -> EntryType.NOTE
        }
        // Merging a repeated share never replaces existing editor input or hides its URL.
        val content = listOf(s.content, s.url.takeIf { type == EntryType.NOTE && it.isNotBlank() && it !in s.content }.orEmpty(), text.takeUnless { onlyUrl && !existing }.orEmpty())
            .filter { it.isNotBlank() }.joinToString("\n\n")
        mutable.update { it.copy(type = type, content = content, url = if (linkShare && !existing) url else it.url,
            pendingSharedUris = (it.pendingSharedUris + uris).distinct(), shareError = error ?: it.shareError) }
        saved["shareId"] = requestId
        persist()
        if (mutable.value.pendingSharedUris.isNotEmpty()) retrySharedFiles()
        return true
    }
    fun retrySharedFiles() = operation {
        val failures = mutableListOf<String>()
        mutable.value.pendingSharedUris.toList().forEachIndexed { index, value ->
            try {
                val uri = Uri.parse(value)
                require(uri.scheme == "content") { "Ожидается content:// URI" }
                val staged = files.stage(SafAttachmentSource(uri))
                mutable.update { it.copy(staged = it.staged + staged, pendingSharedUris = it.pendingSharedUris - value) }
                persist()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                failures.add("Файл ${index + 1}: ${e.message ?: "нет доступа или ошибка чтения"}")
            }
        }
        mutable.update { it.copy(error = failures.takeIf { it.isNotEmpty() }?.joinToString("\n", postfix = "\nПовторите импорт или исключите недоступные файлы перед сохранением.")) }
    }
    fun excludeSharedFiles() = change { it.copy(pendingSharedUris = emptyList(), shareError = null) }
    fun addTag(name: String = mutable.value.tagInput) {
        try { val normalized = normalizeTagName(name); change { it.copy(tagNames = (it.tagNames + normalized).distinct(), tagInput = "") } }
        catch (e: IllegalArgumentException) { mutable.update { it.copy(error = "Введите название тега") } }
    }
    fun load() {
        if (mutable.value.busy) return
        mutable.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val entry = entries.observeEntry(requireNotNull(entryId)).first() ?: error("Запись не найдена")
                if (!saved.contains("baseline")) saved["baseline"] = signature(EntryEditorState(type = entry.type, title = entry.title, content = entry.content, url = entry.url.orEmpty(), favorite = entry.isFavorite, tagNames = entry.tags.map { it.name }))
                mutable.update { s -> if (saved.contains("draft")) s.copy(attachments = entry.attachments, loading = false)
                    else s.copy(type = entry.type, title = entry.title, content = entry.content, url = entry.url.orEmpty(), favorite = entry.isFavorite, tagNames = entry.tags.map { it.name }, attachments = entry.attachments, loading = false) }
                persist()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(loading = true, error = e.message ?: "Не удалось загрузить запись") } }
        }
    }
    private fun operation(block: suspend () -> Unit) {
        if (mutable.value.busy || mutable.value.finished) return
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: EntrySavedException) {
                saved["saved"] = true
                saved["resultId"] = e.entryId
                mutable.update { it.copy(error = "${e.message}. Нажмите «Завершить» для повторной очистки.") }
            }
            catch (e: Exception) { mutable.update { it.copy(error = e.message ?: "Операция не выполнена") } }
            finally { mutable.update { it.copy(busy = false) }; persist() }
        }
    }
    fun attach(uris: List<Uri>, resolver: ContentResolver) = operation {
        uris.forEach { uri ->
            val staged = files.stage(SafAttachmentSource(uri))
            // Register the staged copy before reading optional display metadata so it
            // remains available for cleanup even if the metadata read is cancelled.
            mutable.update { it.copy(staged = it.staged + staged) }; persist()
            val size = withContext(Dispatchers.IO) {
                try {
                    resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                        val column = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (cursor.moveToFirst() && column >= 0 && !cursor.isNull(column)) cursor.getLong(column).takeIf { it >= 0 } else null
                    }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { null } // Providers may omit or refuse optional metadata.
            }
            if (size != null) mutable.update { it.copy(stagedSizes = it.stagedSizes + (staged.token to size)) }
        }
    }
    fun removeStaged(source: StagedAttachmentSource) = operation {
        files.discard(listOf(source)); mutable.update { it.copy(staged = it.staged - source, stagedSizes = it.stagedSizes - source.token) }
    }
    fun openLink() {
        val url = mutable.value.url.trim()
        operation {
            require(validUrl(url)) { "Введите корректный URL с http:// или https://" }
            mutable.update { it.copy(openIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)) }
        }
    }
    fun openAttachment(id: Long) {
        val s = mutable.value
        val attachment = s.attachments.find { it.id == id && it.id !in s.removed } ?: return
        operation {
            val intent = files.openIntent(attachment.localPath, attachment.mimeType)
            mutable.update { it.copy(openIntent = intent) }
        }
    }
    fun consumeIntent() { mutable.update { it.copy(openIntent = null) } }
    fun openingFailed(message: String) { mutable.update { it.copy(error = message) } }
    fun save() {
        if (mutable.value.loading || mutable.value.busy || mutable.value.finished || alreadySaved) return
        val s = mutable.value
        val validation = when {
            s.pendingSharedUris.isNotEmpty() || s.shareError != null -> "Часть отправленных данных не импортирована. Повторите импорт или явно исключите её."
            s.title.isBlank() -> "Введите название"
            s.type == EntryType.LINK && !validUrl(s.url) -> "Введите корректный URL с http:// или https://"
            entryId == null && s.type == EntryType.FILE && s.staged.isEmpty() -> "Добавьте хотя бы один файл"
            else -> null
        }
        if (validation != null) { mutable.update { it.copy(error = validation) }; return }
        operation {
            val names = (s.tagNames + listOfNotNull(s.tagInput.takeIf { it.isNotBlank() }?.let(::normalizeTagName))).distinct()
            val tagIds = names.map { tags.createOrGetTag(it).id }.toSet()
            val resultId = entries.saveEntry(EntryDraft(id = entryId, type = s.type, title = s.title, content = s.content,
                url = s.url.trim().takeIf { s.type == EntryType.LINK }, isFavorite = s.favorite, tagIds = tagIds,
                newAttachments = s.staged, removedAttachmentIds = s.removed))
            saved["resultId"] = resultId
            // A metadata save must never be repeated when only temporary-file cleanup fails.
            saved["saved"] = true
            try {
                files.discardSaved(s.staged)
                mutable.update { it.copy(staged = emptyList(), stagedSizes = emptyMap(), finished = true) }
            }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(finished = false, error = "Запись сохранена. Не удалось очистить временные файлы: ${e.message}") }; saved["saved"] = true }
        }
    }
    fun cancel() = operation {
        files.discard(mutable.value.staged)
        mutable.update { it.copy(staged = emptyList(), stagedSizes = emptyMap(), finished = true) }
    }
    fun closeSaved() = operation { files.recover(); files.discard(mutable.value.staged); mutable.update { it.copy(staged = emptyList(), stagedSizes = emptyMap(), finished = true) } }
    val alreadySaved: Boolean get() = saved["saved"] ?: false
    private fun validUrl(value: String): Boolean = try {
        val uri = java.net.URI(value.trim()); uri.scheme?.lowercase(java.util.Locale.ROOT) in setOf("http", "https") && !uri.host.isNullOrBlank()
    } catch (_: java.net.URISyntaxException) { false }
}

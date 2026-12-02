package com.devvault.data

import androidx.room.withTransaction
import androidx.sqlite.db.SimpleSQLiteQuery
import com.devvault.domain.model.*
import com.devvault.domain.repository.*
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.util.Locale

internal fun EntryRelations.domain() = entry.let { e -> Entry(e.id, EntryType.valueOf(e.type), e.title, e.content, e.url, e.isFavorite, e.createdAt, e.updatedAt, tags.map { Tag(it.id, it.name) }, attachments.map { Attachment(it.id, it.entryId, it.fileName, it.localPath, it.mimeType, it.size) }) }

internal fun entryQuery(filter: EntryFilter): SimpleSQLiteQuery {
    val clauses = mutableListOf("1=1")
    val args = mutableListOf<Any>()
    // Text matching runs on Default below: SQLite NOCASE/simple FTS do not fold Cyrillic.
    // Keep SQL type/tag/favorite filtering and the existing schema unchanged.
    filter.type?.let { clauses += "e.type=?"; args += it.name }
    if (filter.favoritesOnly) clauses += "e.isFavorite=1"
    if (filter.tagIds.isNotEmpty()) {
        clauses += "e.id IN (SELECT entryId FROM entry_tags WHERE tagId IN (${filter.tagIds.joinToString { "?" }}))"
        args.addAll(filter.tagIds)
    }
    val order = when (filter.sortOrder) { SortOrder.UPDATED_DESC -> "e.updatedAt DESC"; SortOrder.CREATED_DESC -> "e.createdAt DESC"; SortOrder.TITLE_ASC -> "e.title COLLATE NOCASE ASC" }
    return SimpleSQLiteQuery("SELECT e.* FROM entries e WHERE ${clauses.joinToString(" AND ")} ORDER BY $order, e.id DESC", args.toTypedArray())
}

class EntryRepositoryImpl(
    private val database: DevVaultDatabase,
    private val files: com.devvault.data.local.files.LocalFileStorage,
) : EntryRepository {
    private val dao = database.dao()
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun observeEntries(filter: EntryFilter) = dao.observeEntries(entryQuery(filter)).mapLatest { list ->
        val query = filter.query.trim().lowercase(Locale.ROOT)
        val matches = list.mapNotNull { row ->
            currentCoroutineContext().ensureActive()
            val rank = when {
                query.isEmpty() || row.entry.title.lowercase(Locale.ROOT).contains(query) -> 0
                row.entry.content.lowercase(Locale.ROOT).contains(query) || row.entry.url.orEmpty().lowercase(Locale.ROOT).contains(query) -> 1
                row.tags.any { it.name.lowercase(Locale.ROOT).contains(query) } -> 2
                else -> return@mapNotNull null
            }
            rank to row.domain()
        }
        (if (query.isNotEmpty() && filter.relevance) matches.sortedBy { it.first } else matches).map { it.second }
    }.flowOn(Dispatchers.Default)
    override fun observeEntry(id: Long) = dao.observeEntry(id).map { it?.domain() }
    override fun observeAttachments(entryId: Long) = observeEntry(entryId).map { it?.attachments.orEmpty() }
    override suspend fun saveEntry(entryDraft: EntryDraft): Long {
        var committedId: Long? = null
        try {
            return files.mutate {
                database.withTransaction {
                    val d = entryDraft
                    require(d.title.isNotBlank()) { "Title is required" }
                    require(d.type != EntryType.LINK || !d.url.isNullOrBlank()) { "URL is required" }
                    require(d.id != null || d.type != EntryType.FILE || d.newAttachments.isNotEmpty()) { "File is required" }
                    val old = d.id?.let { requireNotNull(dao.entry(it)) { "Entry not found" } }
                    require(old == null || old.type == d.type.name) { "Entry type cannot change" }
                    val now = System.currentTimeMillis()
                    val row = EntryEntity(d.id ?: 0, d.type.name, d.title.trim(), d.content, d.url, d.isFavorite, old?.createdAt ?: now, now)
                    val id = if (old == null) dao.insert(row) else { dao.update(row); old.id }
                    dao.clearTags(id)
                    dao.link(d.tagIds.map { EntryTag(id, it) })
                    if (d.removedAttachmentIds.isNotEmpty()) dao.deleteDraftAttachments(id, d.removedAttachmentIds)
                    d.newAttachments.forEach { files.importAttachment(id, it) }
                    id
                }.also {
                    committedId = it
                    files.discardSaved(entryDraft.newAttachments)
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            val id = committedId
            if (id != null) throw EntrySavedException(id, e)
            throw e
        }
    }
    override suspend fun deleteEntry(id: Long) = files.mutate { dao.deleteEntry(id) }
    override suspend fun setFavorite(id: Long, favorite: Boolean) { require(dao.favorite(id, favorite, System.currentTimeMillis()) > 0) { "Entry not found" } }
    override suspend fun addAttachment(entryId: Long, source: AttachmentSource) = addAttachments(entryId, listOf(source))
    override suspend fun addAttachments(entryId: Long, sources: List<AttachmentSource>) {
        if (sources.isEmpty()) return
        var committed = false
        try {
            files.mutate {
                database.withTransaction {
                    requireNotNull(dao.entry(entryId)) { "Entry not found" }
                    sources.forEach { files.importAttachment(entryId, it) }
                }
                committed = true
                files.discardSaved(sources)
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            if (committed) throw EntrySavedException(entryId, failure)
            throw failure
        }
    }
    override suspend fun deleteAttachment(attachmentId: Long) = files.mutate { dao.deleteAttachment(attachmentId) }
}
class TagRepositoryImpl(private val database: DevVaultDatabase) : TagRepository {
    private val dao = database.dao()
    override fun observeTags() = dao.observeTags().map { rows -> rows.map { Tag(it.id, it.name) } }
    override fun observeTagsWithCounts() = dao.counts().map { rows -> rows.map { TagWithCount(Tag(it.tag.id, it.tag.name), it.entryCount) } }
    override fun searchTags(query: String) = observeTags().map { tags -> val q = query.trim().lowercase(java.util.Locale.ROOT); tags.filter { it.name.contains(q) } }
    override suspend fun createOrGetTag(name: String): Tag = database.withTransaction {
        val normalized = normalizeTagName(name)
        dao.insertTag(TagEntity(name = normalized))
        requireNotNull(dao.tag(normalized)).let { Tag(it.id, it.name) }
    }
    override suspend fun renameTag(id: Long, name: String) {
        val normalized = normalizeTagName(name)
        try {
            database.withTransaction {
                val existing = dao.tag(normalized)
                if (existing != null && existing.id != id) throw TagNameConflictException()
                require(dao.rename(id, normalized) > 0) { "Тег не найден" }
            }
        } catch (_: android.database.sqlite.SQLiteConstraintException) {
            throw TagNameConflictException()
        }
    }
    override suspend fun deleteTag(id: Long) = dao.deleteTag(id)
}

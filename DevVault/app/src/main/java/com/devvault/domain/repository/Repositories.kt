package com.devvault.domain.repository

import com.devvault.domain.model.AttachmentSource
import com.devvault.domain.model.Attachment
import com.devvault.domain.model.Entry
import com.devvault.domain.model.EntryDraft
import com.devvault.domain.model.EntryFilter
import com.devvault.domain.model.SortOrder
import com.devvault.domain.model.Tag
import com.devvault.domain.model.TagWithCount
import kotlinx.coroutines.flow.Flow

interface EntryRepository {
    fun observeEntries(filter: EntryFilter): Flow<List<Entry>>
    fun observeEntry(id: Long): Flow<Entry?>
    /** The same attachment list is used by NOTE and FILE entries. */
    fun observeAttachments(entryId: Long): Flow<List<Attachment>>
    suspend fun saveEntry(entryDraft: EntryDraft): Long
    suspend fun deleteEntry(id: Long)
    suspend fun setFavorite(id: Long, favorite: Boolean)
    suspend fun addAttachment(entryId: Long, source: AttachmentSource)
    /**
     * Imports the batch in one metadata transaction, for any entry type.
     * Staged sources are consumed after commit and retained on rollback.
     * EntrySavedException means metadata committed: retry cleanup, not the import.
     */
    suspend fun addAttachments(entryId: Long, sources: List<AttachmentSource>)
    suspend fun deleteAttachment(attachmentId: Long)
}

interface TagRepository {
    fun observeTags(): Flow<List<Tag>>
    fun observeTagsWithCounts(): Flow<List<TagWithCount>>
    fun searchTags(query: String): Flow<List<Tag>>
    suspend fun createOrGetTag(name: String): Tag
    suspend fun renameTag(id: Long, name: String)
    suspend fun deleteTag(id: Long)
}

interface SettingsRepository {
    fun observeSortOrder(): Flow<SortOrder>
    suspend fun setSortOrder(order: SortOrder)
    fun observeThemeMode(): Flow<com.devvault.domain.model.ThemeMode>
    suspend fun setThemeMode(mode: com.devvault.domain.model.ThemeMode)
}

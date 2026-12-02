package com.devvault.domain.model

/** NOTE may have attachments; FILE uses attachments as its primary content. */
enum class EntryType { LINK, NOTE, FILE }
enum class SortOrder { UPDATED_DESC, CREATED_DESC, TITLE_ASC }
enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class Entry(
    val id: Long,
    val type: EntryType,
    val title: String,
    val content: String,
    val url: String?,
    val isFavorite: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val tags: List<Tag>,
    val attachments: List<Attachment>,
)

/** A managed copy, independent of its source URI and entry type. Paths may be shared. */
data class Attachment(
    val id: Long,
    val entryId: Long,
    val fileName: String,
    val localPath: String,
    val mimeType: String?,
    val size: Long,
)

data class Tag(val id: Long, val name: String)
data class TagWithCount(val tag: Tag, val entryCount: Long)

data class EntryFilter(
    val query: String = "",
    val type: EntryType? = null,
    // An entry matches when it has at least one selected tag.
    val tagIds: Set<Long> = emptySet(),
    val favoritesOnly: Boolean = false,
    val sortOrder: SortOrder = SortOrder.UPDATED_DESC,
    val relevance: Boolean = true,
)

/** New attachments are imported when the draft is saved. */
data class EntryDraft(
    val id: Long? = null,
    val type: EntryType,
    val title: String,
    val content: String = "",
    val url: String? = null,
    val isFavorite: Boolean = false,
    val tagIds: Set<Long> = emptySet(),
    val newAttachments: List<AttachmentSource> = emptyList(),
    val removedAttachmentIds: Set<Long> = emptySet(),
)

/** Identifies a file selected by a platform adapter without exposing Android types. */
interface AttachmentSource

/** Metadata was committed; retry cleanup instead of saving the draft again. */
class EntrySavedException(val entryId: Long, cause: Exception) : Exception("Запись сохранена, но очистка файлов не завершена", cause)

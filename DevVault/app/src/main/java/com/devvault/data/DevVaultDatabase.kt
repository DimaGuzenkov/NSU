package com.devvault.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "entries")
data class EntryEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val type: String, val title: String, val content: String, val url: String?, val isFavorite: Boolean, val createdAt: Long, val updatedAt: Long)
@Entity(tableName = "tags", indices = [Index(value = ["name"], unique = true)])
data class TagEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)
@Entity(tableName = "attachments", foreignKeys = [ForeignKey(entity = EntryEntity::class, parentColumns = ["id"], childColumns = ["entryId"], onDelete = ForeignKey.CASCADE)], indices = [Index("entryId")])
data class AttachmentEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val entryId: Long, val fileName: String, val localPath: String, val mimeType: String?, val size: Long)
@Entity(tableName = "entry_tags", primaryKeys = ["entryId", "tagId"], foreignKeys = [ForeignKey(entity = EntryEntity::class, parentColumns = ["id"], childColumns = ["entryId"], onDelete = ForeignKey.CASCADE), ForeignKey(entity = TagEntity::class, parentColumns = ["id"], childColumns = ["tagId"], onDelete = ForeignKey.CASCADE)], indices = [Index("tagId")])
data class EntryTag(val entryId: Long, val tagId: Long)
@Fts4(contentEntity = EntryEntity::class)
@Entity(tableName = "entries_fts")
data class EntryFts(val title: String, val content: String)
data class EntryRelations(@Embedded val entry: EntryEntity, @Relation(parentColumn = "id", entityColumn = "id", associateBy = Junction(value = EntryTag::class, parentColumn = "entryId", entityColumn = "tagId")) val tags: List<TagEntity>, @Relation(parentColumn = "id", entityColumn = "entryId") val attachments: List<AttachmentEntity>)
data class TagCount(@Embedded val tag: TagEntity, val entryCount: Long)

@Dao
interface VaultDao {
    @Insert suspend fun insertAttachment(attachment: AttachmentEntity): Long
    @Query("DELETE FROM attachments WHERE id IN (:ids) AND entryId=:entryId") suspend fun deleteDraftAttachments(entryId: Long, ids: Set<Long>)
    @Query("SELECT localPath FROM attachments") suspend fun attachmentPaths(): List<String>
    @Query("DELETE FROM attachments WHERE id=:id") suspend fun deleteAttachment(id: Long)
    @Transaction @RawQuery(observedEntities = [EntryEntity::class, EntryFts::class, TagEntity::class, EntryTag::class, AttachmentEntity::class])
    fun observeEntries(query: androidx.sqlite.db.SupportSQLiteQuery): Flow<List<EntryRelations>>
    @Transaction @Query("SELECT * FROM entries WHERE id=:id") fun observeEntry(id: Long): Flow<EntryRelations?>
    @Query("SELECT * FROM entries WHERE id=:id") suspend fun entry(id: Long): EntryEntity?
    @Insert suspend fun insert(entry: EntryEntity): Long
    @Update suspend fun update(entry: EntryEntity)
    @Query("DELETE FROM entries WHERE id=:id") suspend fun deleteEntry(id: Long)
    @Query("UPDATE entries SET isFavorite=:favorite, updatedAt=:time WHERE id=:id") suspend fun favorite(id: Long, favorite: Boolean, time: Long): Int
    @Query("DELETE FROM entry_tags WHERE entryId=:id") suspend fun clearTags(id: Long)
    @Insert suspend fun link(tags: List<EntryTag>)
    @Query("SELECT * FROM tags ORDER BY name") fun observeTags(): Flow<List<TagEntity>>
    @Query("SELECT tags.*, COUNT(entry_tags.entryId) AS entryCount FROM tags LEFT JOIN entry_tags ON tags.id=entry_tags.tagId GROUP BY tags.id ORDER BY tags.name") fun counts(): Flow<List<TagCount>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertTag(tag: TagEntity): Long
    @Query("SELECT * FROM tags WHERE name=:name") suspend fun tag(name: String): TagEntity?
    @Query("UPDATE tags SET name=:name WHERE id=:id") suspend fun rename(id: Long, name: String): Int
    @Query("DELETE FROM tags WHERE id=:id") suspend fun deleteTag(id: Long)
}
@Database(entities = [EntryEntity::class, TagEntity::class, AttachmentEntity::class, EntryTag::class, EntryFts::class], version = 1, exportSchema = false)
abstract class DevVaultDatabase : RoomDatabase() { abstract fun dao(): VaultDao }


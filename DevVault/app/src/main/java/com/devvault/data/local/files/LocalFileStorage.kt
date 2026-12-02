package com.devvault.data.local.files

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.devvault.data.AttachmentEntity
import com.devvault.data.DevVaultDatabase
import com.devvault.domain.model.AttachmentSource
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Accept content URIs from SAF or Share Sheet; source files are never modified. */
data class SafAttachmentSource(val uri: Uri) : AttachmentSource

/** Retain these values in editor saved state; discard them when cancelling the editor. */
data class StagedAttachmentSource(val token: String, val fileName: String, val mimeType: String?) : AttachmentSource

class LocalFileStorage(context: Context, private val database: DevVaultDatabase) {
    private val context = context.applicationContext
    private val root = File(this.context.filesDir, "attachments")
    private val staging = File(this.context.cacheDir, "attachment_drafts")
    private val mutex = Mutex()
    private val stagingMutex = Mutex()

    // All repository mutations and recovery share this lock. Recovery cannot race an import.
    suspend fun <T> mutate(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        mutex.withLock {
            cleanupOrphans()
            try {
                block()
            } catch (failure: Throwable) {
                try {
                    withContext(NonCancellable) { cleanupOrphans() }
                } catch (cleanupFailure: Throwable) {
                    failure.addSuppressed(cleanupFailure)
                }
                throw failure
            }.also { withContext(NonCancellable) { cleanupOrphans() } }
        }
    }

    /** Retry at application startup and before/after mutations, including failed saves. */
    suspend fun recover() = withContext(Dispatchers.IO) { mutex.withLock { cleanupOrphans() } }

    private suspend fun cleanupOrphans() {
        val referenced = database.dao().attachmentPaths().toSet()
        stagingMutex.withLock {
            if (staging.exists()) {
                val drafts = staging.listFiles() ?: throw IOException("Cannot list attachment drafts")
                // New imports keep their token as the permanent name. This also recovers
                // a crash after Room committed but before the saved draft was discarded.
                val pending = drafts.filter { it.name.endsWith(".discard") }
                deleteCopies(drafts.filter { it.name.endsWith(".part") || it.name in referenced } +
                    pending.map { child(staging, it.name.removeSuffix(".discard")) })
                deleteCopies(pending)
            }
        }
        if (!root.exists()) return
        val files = root.listFiles() ?: throw IOException("Cannot list attachment storage")
        // A legacy path can be referenced by several rows: retain it until the last is gone.
        deleteCopies(files.filter { it.name !in referenced })
    }

    suspend fun stage(source: SafAttachmentSource): StagedAttachmentSource {
        var created: StagedAttachmentSource? = null
        try {
            return withContext(Dispatchers.IO) {
                stagingMutex.withLock { stageCopy(source).also { created = it } }
            }
        } catch (failure: Throwable) {
            // withContext can be cancelled while delivering the completed copy to its caller.
            try {
                withContext(NonCancellable) { created?.let { discard(listOf(it)) } }
            } catch (cleanupFailure: Throwable) {
                failure.addSuppressed(cleanupFailure)
            }
            throw failure
        }
    }

    private suspend fun stageCopy(source: SafAttachmentSource): StagedAttachmentSource {
        val resolver = context.contentResolver
        var name = "attachment"
        require(source.uri.scheme == "content") { "Expected a content URI" }
        try {
            resolver.query(source.uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (column >= 0) name = cursor.getString(column)?.takeIf { it.isNotBlank() } ?: name
                }
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { /* Optional metadata must not prevent reading the stream. */ }
        ensureDirectory(staging)
        val target = File(staging, UUID.randomUUID().toString())
        val partial = File(staging, "${target.name}.part")
        try {
            val mime = try { resolver.getType(source.uri)?.takeIf { it.isNotBlank() } }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { null }
            val input = resolver.openInputStream(source.uri) ?: throw IOException("Cannot read selected file")
            input.use { copyToDisk(it, partial) }
            currentCoroutineContext().ensureActive()
            if (!partial.renameTo(target)) throw IOException("Cannot finish attachment import")
            return StagedAttachmentSource(target.name, name, mime)
        } catch (failure: Throwable) {
            try { deleteCopies(listOf(partial, target)) } catch (cleanupFailure: Throwable) { failure.addSuppressed(cleanupFailure) }
            throw failure
        }
    }

    suspend fun discard(sources: List<StagedAttachmentSource>): Unit = withContext(Dispatchers.IO) {
        stagingMutex.withLock {
            var failure: Exception? = null
            sources.distinctBy { it.token }.forEach { source ->
                try {
                    val file = child(staging, source.token)
                    val discarded = child(staging, "${source.token}.discard")
                    // Persist intent first, so failed deletion is retryable after restart.
                    if (file.exists()) {
                        if (!discarded.exists()) discarded.outputStream().use { it.fd.sync() }
                        deleteCopy(file)
                    }
                    deleteCopy(discarded)
                } catch (error: Exception) {
                    if (failure == null) failure = error else failure?.addSuppressed(error)
                }
            }
            failure?.let { throw it }
            Unit
        }
    }

    // Called only inside mutate; a failed metadata transaction leaves an orphan for recovery.
    internal suspend fun importAttachment(entryId: Long, source: AttachmentSource) {
        val temporary = source is SafAttachmentSource
        val staged = when (source) {
            is SafAttachmentSource -> stage(source)
            is StagedAttachmentSource -> source
            else -> throw IllegalArgumentException("Unsupported attachment source")
        }
        var failure: Throwable? = null
        try {
            ensureDirectory(root)
            val target = child(root, staged.token)
            stagingMutex.withLock {
                // Reusing the same token in a batch references one physical copy.
                // Orphan recovery retains it while any attachment row owns it.
                if (!target.isFile) {
                    child(staging, staged.token).inputStream().use { input -> copyToDisk(input, target) }
                }
            }
            database.dao().insertAttachment(AttachmentEntity(
                entryId = entryId, fileName = staged.fileName, localPath = target.name,
                mimeType = staged.mimeType, size = target.length(),
            ))
        } catch (error: Throwable) {
            failure = error
            throw error
        } finally {
            if (temporary) {
                try { withContext(NonCancellable) { discard(listOf(staged)) } }
                catch (cleanupFailure: Throwable) {
                    val original = failure
                    if (original != null) original.addSuppressed(cleanupFailure) else throw cleanupFailure
                }
            }
        }
    }

    /** Call after a successful save. Staged sources remain available if saving fails. */
    suspend fun discardSaved(sources: List<AttachmentSource>) = discard(sources.filterIsInstance<StagedAttachmentSource>())

    suspend fun openIntent(localPath: String, mimeType: String?): Intent = withContext(Dispatchers.IO) {
        val file = child(root, localPath)
        if (!file.isFile) throw IOException("Attachment file is missing")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        Intent(Intent.ACTION_VIEW).setDataAndType(uri, mimeType ?: "application/octet-stream")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    private fun child(directory: File, name: String): File {
        require(name.isNotBlank() && name != "." && name != ".." && '/' !in name && '\\' !in name) { "Invalid attachment path" }
        return File(directory, name)
    }

    private fun ensureDirectory(directory: File) {
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create attachment storage")
    }

    private fun deleteCopy(file: File) {
        if (file.exists() && !file.delete()) throw IOException("Cannot remove attachment copy: ${file.name}")
    }

    private fun deleteCopies(files: List<File>) {
        var failure: IOException? = null
        files.forEach { file ->
            try { deleteCopy(file) } catch (error: IOException) {
                if (failure == null) failure = error else failure?.addSuppressed(error)
            }
        }
        failure?.let { throw it }
    }

    /** Bounded memory, cooperative cancellation, and durable bytes before Room can commit. */
    private suspend fun copyToDisk(input: InputStream, target: File) {
        target.outputStream().use { output ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = input.read(buffer)
                if (count < 0) break
                output.write(buffer, 0, count)
            }
            output.fd.sync()
        }
    }
}

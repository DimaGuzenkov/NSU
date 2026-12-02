package com.devvault.presentation.entries.detail

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devvault.data.local.files.LocalFileStorage
import com.devvault.domain.model.Entry
import com.devvault.domain.repository.EntryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class EntryDetailState(
    val entry: Entry? = null,
    val loading: Boolean = true,
    val loadError: String? = null,
    val error: String? = null,
    val busy: Boolean = false,
    val confirmDelete: Boolean = false,
    val cleanupPending: Boolean = false,
    val deleted: Boolean = false,
    val openIntent: Intent? = null,
)

class EntryDetailViewModel(
    private val saved: SavedStateHandle,
    private val entries: EntryRepository,
    private val files: LocalFileStorage,
) : ViewModel() {
    private val id = requireNotNull(saved.get<Long>("entryId"))
    private val mutable = MutableStateFlow(EntryDetailState(
        confirmDelete = saved["confirmDelete"] ?: false,
        cleanupPending = saved["cleanupPending"] ?: false,
    ))
    val state = mutable.asStateFlow()
    private var observation: Job? = null

    init { retry() }

    fun retry() {
        observation?.cancel()
        mutable.update { it.copy(loading = true, loadError = null) }
        observation = viewModelScope.launch {
            entries.observeEntry(id).catch { error ->
                mutable.update { it.copy(loading = false, loadError = error.message ?: "Не удалось загрузить запись") }
            }.collect { entry -> mutable.update { it.copy(entry = entry, loading = false, loadError = null) } }
        }
    }

    fun confirmDelete(show: Boolean) {
        if (mutable.value.busy) return
        saved["confirmDelete"] = show
        mutable.update { it.copy(confirmDelete = show) }
    }

    private fun operation(block: suspend () -> Unit) {
        if (mutable.value.busy || mutable.value.deleted) return
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(error = e.message ?: "Операция не выполнена") } }
            finally { mutable.update { it.copy(busy = false) } }
        }
    }

    fun toggleFavorite() {
        val entry = mutable.value.entry ?: return
        operation { entries.setFavorite(id, !entry.isFavorite) }
    }

    fun delete() {
        if (!mutable.value.confirmDelete && !mutable.value.cleanupPending) return
        operation {
            saved["confirmDelete"] = false
            saved["cleanupPending"] = true
            mutable.update { it.copy(confirmDelete = false, cleanupPending = true) }
            // Repeating delete also retries orphan cleanup if metadata was already removed.
            entries.deleteEntry(id)
            saved["cleanupPending"] = false
            mutable.update { it.copy(deleted = true, cleanupPending = false) }
        }
    }

    fun openLink() {
        val url = mutable.value.entry?.url ?: return
        operation {
            val parsed = java.net.URI(url.trim())
            require(parsed.scheme?.lowercase(Locale.ROOT) in setOf("http", "https") && !parsed.host.isNullOrBlank()) { "Некорректный URL ссылки" }
            mutable.update { it.copy(openIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url.trim())).addCategory(Intent.CATEGORY_BROWSABLE)) }
        }
    }

    fun openAttachment(attachmentId: Long) {
        val attachment = mutable.value.entry?.attachments?.find { it.id == attachmentId } ?: return
        operation {
            val intent = files.openIntent(attachment.localPath, attachment.mimeType)
            mutable.update { it.copy(openIntent = intent) }
        }
    }

    fun consumeIntent() { mutable.update { it.copy(openIntent = null) } }
    fun openingFailed(message: String) { mutable.update { it.copy(error = message) } }
}

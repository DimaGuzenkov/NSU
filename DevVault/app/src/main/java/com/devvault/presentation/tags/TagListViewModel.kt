package com.devvault.presentation.tags

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devvault.domain.model.Tag
import com.devvault.domain.model.TagNameConflictException
import com.devvault.domain.model.TagWithCount
import com.devvault.domain.model.normalizeTagName
import com.devvault.domain.repository.TagRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TagListState(
    val tags: List<TagWithCount> = emptyList(),
    val loading: Boolean = true,
    val busy: Boolean = false,
    val loadError: String? = null,
    val error: String? = null,
    val renameId: Long? = null,
    val renameName: String = "",
    val deleteId: Long? = null,
    val deleteName: String = "",
    val query: String = "",
    val creating: Boolean = false,
    val createName: String = "",
)

class TagListViewModel(private val saved: SavedStateHandle, private val tags: TagRepository) : ViewModel() {
    private val mutable = MutableStateFlow(TagListState(
        renameId = saved["renameId"], renameName = saved["renameName"] ?: "",
        deleteId = saved["deleteId"], deleteName = saved["deleteName"] ?: "",
        query = saved["query"] ?: "", creating = saved["creating"] ?: false, createName = saved["createName"] ?: "",
    ))
    val state = mutable.asStateFlow()
    private var observation: Job? = null
    init { retry() }

    fun query(value: String) { saved["query"] = value; mutable.update { it.copy(query = value) } }
    fun startCreate() { if (mutable.value.busy) return; saved["creating"] = true; mutable.update { it.copy(creating = true, error = null) } }
    fun createInput(value: String) { if (mutable.value.busy) return; saved["createName"] = value; mutable.update { it.copy(createName = value, error = null) } }
    fun dismissCreate() {
        if (mutable.value.busy) return
        saved["creating"] = false; saved["createName"] = ""
        mutable.update { it.copy(creating = false, createName = "", error = null) }
    }
    fun create() {
        val name = try { normalizeTagName(mutable.value.createName) }
        catch (_: IllegalArgumentException) { mutable.update { it.copy(error = "Введите название тега") }; return }
        operation {
            tags.createOrGetTag(name)
            saved["creating"] = false; saved["createName"] = ""
            mutable.update { it.copy(creating = false, createName = "") }
        }
    }

    fun retry() {
        observation?.cancel()
        mutable.update { it.copy(loading = true, loadError = null) }
        observation = viewModelScope.launch {
            tags.observeTagsWithCounts().catch { e -> mutable.update { it.copy(loading = false, loadError = e.message ?: "Не удалось загрузить теги") } }
                .collect { rows -> mutable.update { it.copy(tags = rows, loading = false, loadError = null) } }
        }
    }

    fun startRename(tag: Tag) {
        if (mutable.value.busy) return
        saved["renameId"] = tag.id; saved["renameName"] = tag.name
        mutable.update { it.copy(renameId = tag.id, renameName = tag.name, error = null) }
    }
    fun renameInput(name: String) {
        if (mutable.value.busy) return
        saved["renameName"] = name
        mutable.update { it.copy(renameName = name, error = null) }
    }
    fun dismissRename() {
        if (mutable.value.busy) return
        saved["renameId"] = null; saved["renameName"] = ""
        mutable.update { it.copy(renameId = null, renameName = "", error = null) }
    }
    fun startDelete(tag: Tag) {
        if (mutable.value.busy) return
        saved["deleteId"] = tag.id; saved["deleteName"] = tag.name
        mutable.update { it.copy(deleteId = tag.id, deleteName = tag.name, error = null) }
    }
    fun dismissDelete() {
        if (mutable.value.busy) return
        saved["deleteId"] = null; saved["deleteName"] = ""
        mutable.update { it.copy(deleteId = null, deleteName = "", error = null) }
    }
    private fun operation(block: suspend () -> Unit) {
        if (mutable.value.busy) return
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (_: TagNameConflictException) { mutable.update { it.copy(error = "Тег с таким названием уже существует") } }
            catch (e: Exception) { mutable.update { it.copy(error = e.message ?: "Не удалось изменить тег") } }
            finally { mutable.update { it.copy(busy = false) } }
        }
    }
    fun rename() {
        val s = mutable.value
        val id = s.renameId ?: return
        val normalized = try { normalizeTagName(s.renameName) }
        catch (_: IllegalArgumentException) { mutable.update { it.copy(error = "Введите название тега") }; return }
        operation {
            tags.renameTag(id, normalized)
            saved["renameId"] = null; saved["renameName"] = ""
            mutable.update { it.copy(renameId = null, renameName = "") }
        }
    }
    fun delete() {
        val id = mutable.value.deleteId ?: return
        operation {
            tags.deleteTag(id)
            saved["deleteId"] = null; saved["deleteName"] = ""
            mutable.update { it.copy(deleteId = null, deleteName = "") }
        }
    }
}

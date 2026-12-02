package com.devvault.presentation.entries.list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devvault.domain.model.*
import com.devvault.domain.repository.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

data class EntryListState(val entries: List<Entry> = emptyList(), val tags: List<Tag> = emptyList(), val filter: EntryFilter = EntryFilter(), val loading: Boolean = true, val error: String? = null)

@OptIn(ExperimentalCoroutinesApi::class)
class EntryListViewModel(private val saved: SavedStateHandle, private val entries: EntryRepository, private val settings: SettingsRepository, tags: TagRepository) : ViewModel() {
    private val filter = MutableStateFlow(EntryFilter(
        query = saved["query"] ?: "", type = saved.get<String>("type")?.let(EntryType::valueOf),
        tagIds = saved.get<LongArray>("tags")?.toSet() ?: emptySet(), favoritesOnly = saved["favorites"] ?: false,
        relevance = saved["relevance"] ?: true,
    ))
    private val retry = MutableStateFlow(0)
    private val errors = MutableStateFlow<String?>(null)
    private val results = combine(filter, retry) { f, _ -> f }.flatMapLatest { f ->
        if (f.query.isNotBlank()) delay(280)
        entries.observeEntries(f).map { EntryListState(entries = it, filter = f, loading = false) }
            .onStart { emit(EntryListState(filter = f)) }
            .catch { emit(EntryListState(filter = f, loading = false, error = it.message ?: "Не удалось загрузить записи")) }
    }
    private val tagState = retry.flatMapLatest {
        tags.observeTags().onEach { available ->
            val remaining = filter.value.tagIds.intersect(available.map { it.id }.toSet())
            if (remaining != filter.value.tagIds) update(tagIds = remaining)
        }.map { it to (null as String?) }
            .catch { emit(emptyList<Tag>() to (it.message ?: "Не удалось загрузить теги")) }
    }
    val state = combine(results, tagState, errors, filter) { list, tagResult, error, current ->
        list.copy(filter = current, entries = if (list.filter == current) list.entries else emptyList(),
            loading = list.loading || list.filter != current, tags = tagResult.first, error = error ?: list.error ?: tagResult.second)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EntryListState())
    init {
        viewModelScope.launch {
            retry.flatMapLatest { settings.observeSortOrder().catch { errors.value = it.message ?: "Не удалось прочитать сортировку" } }
                .collect { order -> filter.update { it.copy(sortOrder = order) } }
        }
    }
    fun update(query: String = filter.value.query, type: EntryType? = filter.value.type, tagIds: Set<Long> = filter.value.tagIds, favorites: Boolean = filter.value.favoritesOnly) {
        saved["query"] = query; saved["type"] = type?.name; saved["tags"] = tagIds.toLongArray(); saved["favorites"] = favorites
        filter.update { it.copy(query = query, type = type, tagIds = tagIds, favoritesOnly = favorites) }
    }
    fun sort(order: SortOrder) { viewModelScope.launch {
        try { settings.setSortOrder(order); errors.value = null }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { errors.value = e.message ?: "Не удалось сохранить сортировку" }
    } }
    fun relevance(selected: Boolean) { saved["relevance"] = selected; filter.update { it.copy(relevance = selected) } }
    fun retry() { errors.value = null; retry.value++ }
}

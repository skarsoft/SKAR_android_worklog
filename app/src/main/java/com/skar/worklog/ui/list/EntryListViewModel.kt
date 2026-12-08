package com.skar.worklog.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.insertSeparators
import androidx.paging.map
import com.skar.worklog.data.Entry
import com.skar.worklog.data.EntryFilter
import com.skar.worklog.data.EntryRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class EntryListViewModel(private val repository: EntryRepository) : ViewModel() {

    private val _filter = MutableStateFlow(EntryFilter())
    val filter: StateFlow<EntryFilter> = _filter.asStateFlow()

    val items: Flow<PagingData<ListItem>> = _filter
        // Typing is debounced; chip toggles and clearing apply at once.
        .debounce { if (it.query.isBlank()) 0L else 250L }
        .map { it.copy(query = it.query.trim()) }
        .distinctUntilChanged()
        .flatMapLatest { filter ->
            val zone = ZoneId.systemDefault()
            repository.paged(filter, zone).map { page ->
                page.map<_, ListItem> { ListItem.Row(it) }
                    .insertSeparators { before, after ->
                        dayHeaderBetween(
                            (before as? ListItem.Row)?.entry,
                            (after as? ListItem.Row)?.entry,
                            zone,
                        )?.let { ListItem.Header(it) }
                    }
            }
        }
        .cachedIn(viewModelScope)

    /** Started tasks not yet ended, for the Running strip. Updates only when entries change. */
    val running: StateFlow<List<Entry>> = repository.runningTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun endTask(id: Long) {
        viewModelScope.launch { repository.endTask(id) }
    }

    fun reopenTask(id: Long) {
        viewModelScope.launch { repository.reopenTask(id) }
    }

    fun setQuery(query: String) = _filter.update { it.copy(query = query) }

    fun setDateRange(from: LocalDate?, to: LocalDate?) = _filter.update { it.copy(from = from, to = to) }

    fun setWithLocation(value: Boolean) = _filter.update { it.copy(withLocation = value) }

    fun clearFilter() {
        _filter.value = EntryFilter()
    }
}

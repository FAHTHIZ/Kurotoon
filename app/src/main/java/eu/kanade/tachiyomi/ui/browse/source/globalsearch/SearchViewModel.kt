package eu.kanade.tachiyomi.ui.browse.source.globalsearch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.produceState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.MangasPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import kurotoon.domain.manga.model.toDomainManga
import kurotoon.search.SourceCall
import tachiyomi.core.common.preference.toggle
import tachiyomi.domain.manga.interactor.GetManga
import tachiyomi.domain.manga.interactor.NetworkToLocalManga
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.source.local.isLocal
import kotlin.time.TimeSource

abstract class SearchViewModel(
    initialState: State = State(),
    sourcePreferences: SourcePreferences,
    private val sourceManager: SourceManager,
    private val extensionManager: ExtensionManager,
    private val networkToLocalManga: NetworkToLocalManga,
    private val getManga: GetManga,
    private val preferences: SourcePreferences,
) : ViewModel() {

    /** Manga ids the reader hid from results; migration search shows everything. */
    protected open fun hiddenSeriesIds(): Set<String> = emptySet()

    val state: StateFlow<State>
        field = MutableStateFlow<State>(initialState)

    // Subclasses can't touch the backing field (Kotlin forbids a visibility modifier on one),
    // so state writes from them go through here.
    protected fun updateState(function: (State) -> State) {
        state.update(function)
    }

    private val coroutineDispatcher = Dispatchers.IO.limitedParallelism(5)
    private var searchJob: Job? = null

    private val enabledLanguages = sourcePreferences.enabledLanguages.get()
    private val disabledSources = sourcePreferences.disabledSources.get()
    protected val pinnedSources = sourcePreferences.pinnedSources.get()

    private var lastQuery: String? = null
    private var lastSourceFilter: SourceFilter? = null

    protected var extensionFilter: String? = null

    open val sortComparator = { map: Map<Source, SearchItemResult> ->
        compareBy<Source>(
            { (map[it] as? SearchItemResult.Success)?.isEmpty ?: true },
            { "${it.id}" !in pinnedSources },
            { "${it.name.lowercase()} (${it.lang})" },
        )
    }

    init {
        viewModelScope.launch {
            preferences.globalSearchFilterState.changes().collectLatest { onlyShowHasResults ->
                state.update { it.copy(onlyShowHasResults = onlyShowHasResults) }
            }
        }
    }

    @Composable
    fun getManga(initialManga: Manga): androidx.compose.runtime.State<Manga> {
        return produceState(initialValue = initialManga) {
            getManga.subscribe(initialManga.url, initialManga.source)
                .filterNotNull()
                .collectLatest { manga ->
                    value = manga
                }
        }
    }

    open suspend fun getEnabledSources(): List<Source> {
        return sourceManager.getAll()
            .filter { (it.lang in enabledLanguages || it.isLocal()) && "${it.id}" !in disabledSources }
            .sortedWith(
                compareBy(
                    { "${it.id}" !in pinnedSources },
                    { "${it.name.lowercase()} (${it.lang})" },
                ),
            )
    }

    private suspend fun getSelectedSources(): List<Source> {
        val enabledSources = getEnabledSources()

        val filter = extensionFilter
        if (filter.isNullOrEmpty()) {
            return enabledSources
        }

        return extensionManager.getLoadedExtensions()
            .filter { it.pkgName == filter }
            .flatMap { it.sources }
            .filter { it in enabledSources }
    }

    fun updateSearchQuery(query: String?) {
        state.update { it.copy(searchQuery = query) }
    }

    fun setSourceFilter(filter: SourceFilter) {
        state.update { it.copy(sourceFilter = filter) }
        search()
    }

    fun toggleFilterResults() {
        preferences.globalSearchFilterState.toggle()
    }

    /** Called once for each new search that actually runs. */
    protected open fun onSearch() = Unit

    /** The order to ask [sources] in; the shown order is [sortComparator]'s either way. */
    protected open fun askOrder(sources: List<Source>): List<Source> = sources

    /** Called with how a source's first page went, timed from when it was actually asked. */
    protected open fun onSourceAnswered(source: Source, ok: Boolean, millis: Long) = Unit

    fun search() {
        val query = state.value.searchQuery
        val sourceFilter = state.value.sourceFilter

        if (query.isNullOrBlank()) return

        val sameQuery = this.lastQuery == query
        if (sameQuery && this.lastSourceFilter == sourceFilter) return

        this.lastQuery = query
        this.lastSourceFilter = sourceFilter
        onSearch()

        // Everything one search starts (the first round and any retries) lives under one job, so a new
        // query cancels all of it and a late answer can never land in the next search's results
        searchJob?.cancel()
        val job = SupervisorJob(viewModelScope.coroutineContext[Job])
        searchJob = job

        viewModelScope.launch(Dispatchers.IO + job) {
            val sources = getSelectedSources()

            // Reuse previous results if possible
            if (sameQuery) {
                val existingResults = state.value.items
                updateItems(
                    sources
                        .associateWith { existingResults[it] ?: SearchItemResult.Loading },
                )
            } else {
                updateItems(
                    sources
                        .associateWith { SearchItemResult.Loading },
                )
            }

            supervisorScope {
                askOrder(sources.filter { state.value.items[it] is SearchItemResult.Loading })
                    .forEach { source -> launch { searchSource(source, query) } }
            }
        }
    }

    /** Asks [source] again; used by the Retry on a source that failed or timed out. */
    fun retry(source: Source) {
        retry(listOf(source))
    }

    /** Asks every source that failed this search again, leaving the ones that answered alone. */
    fun retryFailed() {
        retry(state.value.items.filterValues { it is SearchItemResult.Error }.keys.toList())
    }

    private fun retry(sources: List<Source>) {
        val query = lastQuery ?: return
        val job = searchJob?.takeIf { it.isActive } ?: return
        if (sources.isEmpty()) return
        sources.forEach { updateItem(it, SearchItemResult.Loading) }
        sources.forEach { source ->
            viewModelScope.launch(Dispatchers.IO + job) { searchSource(source, query) }
        }
    }

    /**
     * One source's first page for [query]. A source gets [SourceCall.TIMEOUT] to answer so one slow site
     * can't keep the whole search “still asking”; it ends as a timed-out error that can be retried.
     */
    private suspend fun searchSource(source: Source, query: String) {
        // The clock starts once the source is actually asked, not while it waits for a free slot
        val result = withContext(coroutineDispatcher) {
            val asked = TimeSource.Monotonic.markNow()
            SourceCall.ask { source.getSearchManga(1, query, source.getFilterList()) }
                .also { onSourceAnswered(source, it.isSuccess, asked.elapsedNow().inWholeMilliseconds) }
        }.mapCatching { page -> toLocal(source, page) to page.hasNextPage }
        currentCoroutineContext().ensureActive()
        updateItem(
            source,
            result.fold(
                onSuccess = { (titles, hasNext) -> SearchItemResult.Success(titles, hasNextPage = hasNext) },
                onFailure = { SearchItemResult.Error(it) },
            ),
        )
    }

    private suspend fun toLocal(source: Source, page: MangasPage): List<Manga> {
        val hidden = hiddenSeriesIds()
        return page.mangas
            .map { it.toDomainManga(source.id) }
            .distinctBy { it.url }
            .let { networkToLocalManga(it) }
            .filter { it.favorite || it.id.toString() !in hidden }
    }

    /**
     * Asks every source that said it has more for its next page and adds what comes back to its
     * list, skipping titles it already showed. A source that fails here keeps what it had and just
     * stops offering more, so scrolling never turns a good row into an error.
     */
    fun loadMore() {
        val query = lastQuery ?: return
        val job = searchJob?.takeIf { it.isActive } ?: return
        if (state.value.loadingMore) return
        val more = state.value.items.filterValues { it is SearchItemResult.Success && it.hasNextPage }
        if (more.isEmpty()) return
        state.update { it.copy(loadingMore = true) }
        viewModelScope.launch(Dispatchers.IO + job) {
            try {
                supervisorScope {
                    more.forEach { (source, current) ->
                        launch { loadNextPage(source, current as SearchItemResult.Success, query) }
                    }
                }
            } finally {
                state.update { it.copy(loadingMore = false) }
            }
        }
    }

    private suspend fun loadNextPage(source: Source, current: SearchItemResult.Success, query: String) {
        val next = current.page + 1
        val result = withContext(coroutineDispatcher) {
            SourceCall.ask { source.getSearchManga(next, query, source.getFilterList()) }
        }.mapCatching { page -> toLocal(source, page) to page.hasNextPage }
        currentCoroutineContext().ensureActive()
        state.update { currentState ->
            val latest = currentState.items[source] as? SearchItemResult.Success ?: return@update currentState
            val updated = result.fold(
                onSuccess = { (titles, hasNext) ->
                    val seen = latest.result.mapTo(HashSet()) { it.url }
                    val added = titles.filter { it.url !in seen }
                    // A page of only repeats means the source is looping; stop asking it
                    latest.copy(
                        result = latest.result + added,
                        page = next,
                        hasNextPage = hasNext && added.isNotEmpty(),
                    )
                },
                onFailure = { latest.copy(hasNextPage = false) },
            )
            val newItems = currentState.items + (source to updated)
            currentState.copy(items = newItems.toSortedMap(sortComparator(newItems)))
        }
    }

    private fun updateItems(items: Map<Source, SearchItemResult>) {
        state.update {
            it.copy(
                items = items
                    .toSortedMap(sortComparator(items)),
            )
        }
    }

    private fun updateItem(source: Source, result: SearchItemResult) {
        state.update { currentState ->
            val newItems = currentState.items + (source to result)
            currentState.copy(
                items = newItems.toSortedMap(sortComparator(newItems)),
            )
        }
    }

    fun setMigrateDialog(currentId: Long, target: Manga) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = getManga.await(currentId) ?: return@launch
            state.update { it.copy(dialog = Dialog.Migrate(target, current)) }
        }
    }

    fun clearDialog() {
        state.update { it.copy(dialog = null) }
    }

    @Immutable
    data class State(
        val from: Manga? = null,
        val searchQuery: String? = null,
        val sourceFilter: SourceFilter = SourceFilter.PinnedOnly,
        val onlyShowHasResults: Boolean = false,
        val items: Map<Source, SearchItemResult> = mapOf(),
        val dialog: Dialog? = null,
        val loadingMore: Boolean = false,
    ) {
        val progress: Int = items.count { it.value !is SearchItemResult.Loading }
        val failed: Int = items.count { it.value is SearchItemResult.Error }

        /** Sources that answered and said they have another page. */
        val withMore: Int = items.count { (it.value as? SearchItemResult.Success)?.hasNextPage == true }
        val total: Int = items.size
        val filteredItems = items.filter { (_, result) -> result.isVisible(onlyShowHasResults) }
    }

    sealed interface Dialog {
        data class Migrate(val target: Manga, val current: Manga) : Dialog
    }
}

enum class SourceFilter {
    All,
    PinnedOnly,
}

sealed interface SearchItemResult {
    data object Loading : SearchItemResult

    data class Error(
        val throwable: Throwable,
    ) : SearchItemResult

    data class Success(
        val result: List<Manga>,
        val page: Int = 1,
        val hasNextPage: Boolean = false,
    ) : SearchItemResult {
        val isEmpty: Boolean
            get() = result.isEmpty()
    }

    fun isVisible(onlyShowHasResults: Boolean): Boolean {
        return !onlyShowHasResults || (this is Success && !this.isEmpty)
    }
}

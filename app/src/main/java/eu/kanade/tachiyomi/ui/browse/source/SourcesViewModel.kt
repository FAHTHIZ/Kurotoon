package eu.kanade.tachiyomi.ui.browse.source

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.source.interactor.GetEnabledSources
import eu.kanade.domain.source.interactor.ToggleSource
import eu.kanade.domain.source.interactor.ToggleSourcePin
import eu.kanade.presentation.browse.SourceUiModel
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kurotoon.prefs.KuroPreferences
import kurotoon.search.SourceHealth
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.source.model.Pin
import tachiyomi.domain.source.model.Source
import tachiyomi.domain.source.service.SourceManager
import java.util.TreeMap
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class SourcesViewModel(
    private val getEnabledSources: GetEnabledSources,
    private val toggleSource: ToggleSource,
    private val toggleSourcePin: ToggleSourcePin,
    private val kuroPreferences: KuroPreferences,
    private val sourceManager: SourceManager,
) : ViewModel() {

    private val _events = Channel<Event>(Int.MAX_VALUE)
    val events = _events.receiveAsFlow()

    private val dialog = MutableStateFlow<Dialog?>(null)
    private val query = MutableStateFlow("")

    // Each list entry is keyed "source-<key>"; a source the repository lists twice would crash it.
    private val enabledSources = getEnabledSources.subscribe()
        .map { sources -> sources.distinctBy { it.key() } }
        .catch {
            logcat(LogPriority.ERROR, it)
            _events.send(Event.FailedFetchingSources)
        }

    val state: StateFlow<State> = combine(
        enabledSources,
        dialog,
        query,
        kuroPreferences.recentSearches.changes(),
        kuroPreferences.sourceHealth.changes(),
    ) { sources, dialog, query, recent, health ->
        State(
            dialog = dialog,
            isLoading = false,
            items = toSourceUiModels(sources.filter { query.isBlank() || it.matches(query, homeOf(it.id)) }),
            sourceCount = sources.size,
            query = query,
            recentSearches = recent,
            health = health.mapValues { (_, samples) -> SourceHealth.status(samples) },
        )
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), State())

    private fun toSourceUiModels(sources: List<Source>): List<SourceUiModel> {
        val map = TreeMap<String, MutableList<Source>> { d1, d2 ->
            // Sources without a lang defined will be placed at the end
            when {
                d1 == LAST_USED_KEY && d2 != LAST_USED_KEY -> -1
                d2 == LAST_USED_KEY && d1 != LAST_USED_KEY -> 1
                d1 == PINNED_KEY && d2 != PINNED_KEY -> -1
                d2 == PINNED_KEY && d1 != PINNED_KEY -> 1
                d1 == "" && d2 != "" -> 1
                d2 == "" && d1 != "" -> -1
                else -> d1.compareTo(d2)
            }
        }
        val byLang = sources.groupByTo(map) {
            when {
                it.isUsedLast -> LAST_USED_KEY
                Pin.Actual in it.pin -> PINNED_KEY
                else -> it.lang
            }
        }

        return byLang.flatMap {
            listOf(
                SourceUiModel.Header(it.key),
                *it.value.map { source ->
                    SourceUiModel.Item(source)
                }.toTypedArray(),
            )
        }
    }

    fun toggleSource(source: Source) {
        toggleSource.await(source)
    }

    fun togglePin(source: Source) {
        toggleSourcePin.await(source)
    }

    fun clearRecentSearches() {
        kuroPreferences.recentSearches.delete()
    }

    private suspend fun homeOf(id: Long): String? = (sourceManager.get(id) as? HttpSource)?.baseUrl

    fun setQuery(query: String) {
        this.query.value = query
    }

    fun showSourceDialog(source: Source) {
        dialog.update { Dialog(source) }
    }

    fun closeDialog() {
        dialog.update { null }
    }

    sealed interface Event {
        data object FailedFetchingSources : Event
    }

    data class Dialog(val source: Source)

    @Immutable
    data class State(
        val dialog: Dialog? = null,
        val isLoading: Boolean = true,
        val items: List<SourceUiModel> = listOf(),
        /** Installed sources before [query] narrows them. */
        val sourceCount: Int = items.count { it is SourceUiModel.Item },
        val query: String = "",
        val recentSearches: List<String> = emptyList(),
        /** Sources universal search found slow or failing lately, by id. */
        val health: Map<Long, SourceHealth.Status> = emptyMap(),
    ) {
        val isEmpty = sourceCount == 0
        val showFilter = query.isNotEmpty() || sourceCount >= FILTER_THRESHOLD
    }

    companion object {
        const val PINNED_KEY = "pinned"
        const val LAST_USED_KEY = "last_used"
        private const val FILTER_THRESHOLD = 6
    }
}

/**
 * Name, language code, id or site address contains every word of [query], ignoring case. A pasted
 * address like "https://www.hitomi.la/" is trimmed to its host first.
 */
internal fun Source.matches(query: String, home: String? = null): Boolean {
    val words = query.trim().split(' ').filter { it.isNotBlank() }.map(::hostOf)
    if (words.isEmpty()) return true
    val haystack = "$name $lang $id ${home.orEmpty()}"
    return words.all { haystack.contains(it, ignoreCase = true) }
}

private fun hostOf(word: String): String = word
    .removePrefix("https://")
    .removePrefix("http://")
    .removePrefix("www.")
    .substringBefore('/')
    .ifBlank { word }

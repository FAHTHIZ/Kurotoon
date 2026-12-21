package eu.kanade.presentation.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.browse.components.GlobalSearchCardRow
import eu.kanade.presentation.browse.components.GlobalSearchErrorResultItem
import eu.kanade.presentation.browse.components.GlobalSearchLoadingResultItem
import eu.kanade.presentation.browse.components.GlobalSearchResultItem
import eu.kanade.presentation.browse.components.GlobalSearchToolbar
import eu.kanade.presentation.library.components.MangaComfortableGridItem
import eu.kanade.presentation.util.formattedMessage
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SearchItemResult
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SearchViewModel
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourceFilter
import eu.kanade.tachiyomi.util.system.LocaleHelper
import kurotoon.catalogue.SourceTagIndex
import kurotoon.library.LibraryDuplicates
import kurotoon.search.SourceHealth
import kurotoon.search.UnifiedSearch
import kurotoon.ui.browse.RecentSearchRow
import kurotoon.ui.browse.TagBrowseRow
import kurotoon.ui.browse.UnifiedSearchResults
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun GlobalSearchScreen(
    state: SearchViewModel.State,
    navigateUp: () -> Unit,
    onChangeSearchQuery: (String?) -> Unit,
    onSearch: (String) -> Unit,
    onChangeSearchFilter: (SourceFilter) -> Unit,
    onToggleResults: () -> Unit,
    getManga: @Composable (Manga) -> State<Manga>,
    onClickSource: (Source) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
    recentSearches: List<String> = emptyList(),
    onRecentSearch: (String) -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    libraryTags: List<String> = emptyList(),
    sourceTags: List<SourceTagIndex.Tag> = emptyList(),
    onTag: (String) -> Unit = {},
    merged: Boolean = false,
    onToggleMerged: ((Boolean) -> Unit)? = null,
    library: List<Manga> = emptyList(),
    onRetrySource: ((Source) -> Unit)? = null,
    onRetryFailed: (() -> Unit)? = null,
    onLoadMore: (() -> Unit)? = null,
    yourLibrary: List<Manga> = emptyList(),
    healthOf: (Long) -> SourceHealth.Status = { SourceHealth.Status.Unknown },
) {
    val typed = state.searchQuery.orEmpty().trim()
    // Your own series answer as you type, before any source is asked
    val libraryMatches = remember(yourLibrary, typed) {
        val wanted = LibraryDuplicates.keyOf(typed)
        if (wanted.length < MIN_LIBRARY_QUERY) {
            emptyList()
        } else {
            yourLibrary.asSequence()
                .filter { LibraryDuplicates.keyOf(it.title).contains(wanted) }
                .distinctBy { LibraryDuplicates.keyOf(it.title) }
                .sortedByDescending { UnifiedSearch.relevance(LibraryDuplicates.keyOf(it.title), wanted) }
                .take(LIBRARY_MATCHES)
                .toList()
        }
    }
    val tagMatches = remember(sourceTags, typed) {
        SourceTagIndex.matching(sourceTags, typed, if (typed.isEmpty()) IDLE_TAGS else MATCH_TAGS).map { it.name }
    }
    Scaffold(
        topBar = { scrollBehavior ->
            GlobalSearchToolbar(
                searchQuery = state.searchQuery,
                progress = state.progress,
                total = state.total,
                navigateUp = navigateUp,
                onChangeSearchQuery = onChangeSearchQuery,
                onSearch = onSearch,
                hideSourceFilter = false,
                sourceFilter = state.sourceFilter,
                onChangeSearchFilter = onChangeSearchFilter,
                onlyShowHasResults = state.onlyShowHasResults,
                onToggleResults = onToggleResults,
                scrollBehavior = scrollBehavior,
                merged = merged.takeIf { onToggleMerged != null },
                onToggleMerged = { onToggleMerged?.invoke(it) },
            )
        },
    ) { paddingValues ->
        if (state.items.isEmpty() &&
            (
                recentSearches.isNotEmpty() || libraryTags.isNotEmpty() || tagMatches.isNotEmpty() ||
                    libraryMatches.isNotEmpty()
                )
        ) {
            Column(modifier = Modifier.padding(paddingValues).padding(top = 8.dp)) {
                if (libraryMatches.isNotEmpty()) {
                    GlobalSearchResultItem(
                        title = stringResource(MR.strings.kurotoon_search_inLibrary),
                        subtitle = stringResource(MR.strings.kurotoon_search_pressSearch),
                        onClick = null,
                    ) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(libraryMatches, key = { it.id }) { manga ->
                                Box(modifier = Modifier.width(96.dp)) {
                                    MangaComfortableGridItem(
                                        title = manga.title,
                                        titleMaxLines = 2,
                                        coverData = manga.asMangaCover(),
                                        onClick = { onClickItem(manga) },
                                        onLongClick = { onLongClickItem(manga) },
                                    )
                                }
                            }
                        }
                    }
                }
                RecentSearchRow(
                    recent = recentSearches,
                    onSearch = onRecentSearch,
                    onClear = onClearRecentSearches,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                )
                if (typed.isEmpty()) {
                    TagBrowseRow(
                        tags = libraryTags,
                        onTag = onTag,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    )
                }
                TagBrowseRow(
                    tags = tagMatches,
                    onTag = onTag,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    title = stringResource(MR.strings.kurotoon_browse_sourceTags, sourceTags.size),
                )
            }
            return@Scaffold
        }
        if (merged && onToggleMerged != null) {
            UnifiedSearchResults(
                items = state.items,
                query = typed,
                library = library,
                contentPadding = paddingValues,
                getManga = getManga,
                onClickItem = onClickItem,
                onShowBySource = { onToggleMerged(false) },
                onRetryFailed = onRetryFailed,
                withMore = state.withMore,
                loadingMore = state.loadingMore,
                onLoadMore = onLoadMore,
                header = {
                    TagBrowseRow(
                        tags = tagMatches,
                        onTag = onTag,
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        title = stringResource(MR.strings.kurotoon_browse_matchingTags),
                    )
                },
            )
            return@Scaffold
        }
        GlobalSearchContent(
            items = state.filteredItems,
            contentPadding = paddingValues,
            header = {
                if (typed.isNotEmpty()) {
                    TagBrowseRow(
                        tags = tagMatches,
                        onTag = onTag,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        title = stringResource(MR.strings.kurotoon_browse_matchingTags),
                    )
                }
                CombinedResultsRow(
                    items = state.items,
                    getManga = getManga,
                    onClickItem = onClickItem,
                    onLongClickItem = onLongClickItem,
                )
            },
            getManga = getManga,
            onClickSource = onClickSource,
            onClickItem = onClickItem,
            onLongClickItem = onLongClickItem,
            onRetrySource = onRetrySource,
            healthOf = healthOf,
        )
    }
}

@Composable
internal fun GlobalSearchContent(
    items: Map<Source, SearchItemResult>,
    contentPadding: PaddingValues,
    getManga: @Composable (Manga) -> State<Manga>,
    onClickSource: (Source) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
    fromSourceId: Long? = null,
    header: (@Composable () -> Unit)? = null,
    onRetrySource: ((Source) -> Unit)? = null,
    healthOf: (Long) -> SourceHealth.Status = { SourceHealth.Status.Unknown },
) {
    val slow = stringResource(MR.strings.kurotoon_sources_slow)
    val failing = stringResource(MR.strings.kurotoon_sources_failing)
    LazyColumn(
        contentPadding = contentPadding,
    ) {
        if (header != null) item(key = "tag-header") { header() }
        items.forEach { (source, result) ->
            item(key = source.id) {
                GlobalSearchResultItem(
                    title = fromSourceId?.let {
                        "▶ ${source.name}".takeIf { source.id == fromSourceId }
                    } ?: source.name,
                    subtitle = listOfNotNull(
                        LocaleHelper.getLocalizedDisplayName(source.lang),
                        when (healthOf(source.id)) {
                            SourceHealth.Status.Slow -> slow
                            SourceHealth.Status.Failing -> failing
                            else -> null
                        },
                    ).joinToString(" · "),
                    onClick = { onClickSource(source) },
                    modifier = Modifier.animateItem(),
                ) {
                    when (result) {
                        SearchItemResult.Loading -> {
                            GlobalSearchLoadingResultItem()
                        }
                        is SearchItemResult.Success -> {
                            GlobalSearchCardRow(
                                titles = result.result,
                                getManga = getManga,
                                onClick = onClickItem,
                                onLongClick = onLongClickItem,
                            )
                        }
                        is SearchItemResult.Error -> {
                            GlobalSearchErrorResultItem(
                                message = with(LocalContext.current) { result.throwable.formattedMessage },
                                onRetry = onRetrySource?.let { retry -> { retry(source) } },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The same series found on two or more sources, shown once each with a ×N badge, ahead of the
 * per-source rows. The copy already in the library is preferred, then the first source to answer.
 */
@Composable
private fun CombinedResultsRow(
    items: Map<Source, SearchItemResult>,
    getManga: @Composable (Manga) -> State<Manga>,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
) {
    val combined = remember(items) {
        items.values.asSequence()
            .filterIsInstance<SearchItemResult.Success>()
            .flatMap { it.result.asSequence() }
            .groupBy { LibraryDuplicates.keyOf(it.title) }
            .filterKeys { it.isNotEmpty() }
            .values
            .map { group -> group.distinctBy { it.source } }
            .filter { it.size > 1 }
            .sortedByDescending { it.size }
            .take(COMBINED_LIMIT)
            .map { group -> (group.firstOrNull { it.favorite } ?: group.first()) to group.size }
    }
    if (combined.isEmpty()) return
    val counts = remember(combined) { combined.associate { (manga, count) -> manga.id to count } }
    GlobalSearchResultItem(
        title = stringResource(MR.strings.kurotoon_search_combined),
        subtitle = stringResource(MR.strings.kurotoon_search_combinedSummary),
        onClick = null,
    ) {
        GlobalSearchCardRow(
            titles = combined.map { it.first },
            getManga = getManga,
            onClick = onClickItem,
            onLongClick = onLongClickItem,
            sourceCount = { counts[it.id] ?: 0 },
        )
    }
}

private const val COMBINED_LIMIT = 20
private const val LIBRARY_MATCHES = 12
private const val MIN_LIBRARY_QUERY = 2
private const val IDLE_TAGS = 30
private const val MATCH_TAGS = 16

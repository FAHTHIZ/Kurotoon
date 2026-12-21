package eu.kanade.tachiyomi.ui.browse.source.globalsearch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.presentation.browse.GlobalSearchScreen
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceScreen
import eu.kanade.tachiyomi.ui.manga.MangaScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kurotoon.app.di.appGraph
import kurotoon.catalogue.SourceTagIndex
import kurotoon.library.LibraryTags
import kurotoon.search.SourceHealth
import kurotoon.ui.catalogue.TagEverywhereScreen
import kurotoon.ui.util.OnBackOnline
import tachiyomi.domain.manga.model.Manga
import tachiyomi.presentation.core.screens.LoadingScreen

class GlobalSearchScreen(
    val searchQuery: String = "",
    private val extensionFilter: String? = null,
) : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow

        val viewModel =
            assistedMetroViewModel<GlobalSearchViewModel, GlobalSearchViewModel.Factory> {
                create(initialQuery = searchQuery, initialExtensionFilter = extensionFilter)
            }
        val state by viewModel.state.collectAsState()
        val recent by viewModel.recentSearches.collectAsState(emptyList())
        val context = LocalContext.current
        val merged by viewModel.merged.collectAsState(viewModel.mergedNow)
        val library by produceState(emptyList<Manga>()) {
            value = runCatching {
                withContext(Dispatchers.IO) { context.appGraph.getLibraryManga.await() }.map { it.manga }
            }.getOrDefault(emptyList())
        }
        val libraryTags = remember(library) {
            LibraryTags.top(library.map { it.genre }, LIBRARY_TAGS).map { it.name }
        }
        val sourceTags by remember {
            SourceTagIndex.watch(context.appGraph.sourceManager, context.appGraph.sourcePreferences)
        }.collectAsState(emptyList())
        var showSingleLoadingScreen by remember {
            mutableStateOf(searchQuery.isNotEmpty() && !extensionFilter.isNullOrEmpty() && state.total == 1)
        }

        if (showSingleLoadingScreen) {
            LoadingScreen()

            LaunchedEffect(state.items) {
                when (val result = state.items.values.singleOrNull()) {
                    SearchItemResult.Loading -> return@LaunchedEffect
                    is SearchItemResult.Success -> {
                        val manga = result.result.singleOrNull()
                        if (manga != null) {
                            navigator.replace(MangaScreen(manga.id, true))
                        } else {
                            // Backoff to result screen
                            showSingleLoadingScreen = false
                        }
                    }
                    else -> showSingleLoadingScreen = false
                }
            }
        } else {
            // Sources that failed while offline are asked again once the connection is back
            OnBackOnline(viewModel::retryFailed)
            GlobalSearchScreen(
                state = state,
                navigateUp = navigator::pop,
                onChangeSearchQuery = viewModel::updateSearchQuery,
                onSearch = { viewModel.search() },
                getManga = { viewModel.getManga(it) },
                onChangeSearchFilter = viewModel::setSourceFilter,
                onToggleResults = viewModel::toggleFilterResults,
                onClickSource = {
                    navigator.push(BrowseSourceScreen(it.id, state.searchQuery))
                },
                onClickItem = { navigator.push(MangaScreen(it.id, true)) },
                onLongClickItem = { navigator.push(MangaScreen(it.id, true)) },
                recentSearches = recent,
                onRecentSearch = viewModel::searchRecent,
                onClearRecentSearches = viewModel::clearRecentSearches,
                libraryTags = libraryTags,
                sourceTags = sourceTags,
                onTag = { navigator.push(TagEverywhereScreen(it)) },
                merged = merged,
                onToggleMerged = viewModel::setMerged,
                // Library matches only join the merged grid once a search has run
                library = if (state.items.isEmpty()) emptyList() else library,
                onRetrySource = viewModel::retry,
                onRetryFailed = viewModel::retryFailed,
                onLoadMore = viewModel::loadMore,
                yourLibrary = library,
                healthOf = { viewModel.sourceHealth[it] ?: SourceHealth.Status.Unknown },
            )
        }
    }
}

private const val LIBRARY_TAGS = 12

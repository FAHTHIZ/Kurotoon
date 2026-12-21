package kurotoon.ui.home

import tachiyomi.domain.source.model.Source
import tachiyomi.source.local.LocalSource

/**
 * The ids of the first [limit] catalogue sources, each once.
 *
 * GetEnabledSources lists the last used source a second time (as its "last used" entry, for the
 * Browse list), so the same id can appear twice. Screens that key their rows by source id must not
 * see it twice: a lazy list with two "source-<id>" keys throws and crashes the app.
 */
internal fun distinctCatalogueSourceIds(sources: List<Source>, limit: Int = Int.MAX_VALUE): List<Long> =
    sources.asSequence()
        .map { it.id }
        .filterNot { it == LocalSource.ID }
        .distinct()
        .take(limit)
        .toList()

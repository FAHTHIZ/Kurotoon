package kurotoon.ui.home

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.domain.source.model.Source
import tachiyomi.source.local.LocalSource

class HomeSourcesTest {

    private fun source(id: Long, usedLast: Boolean = false) =
        Source(id = id, lang = "en", name = "s$id", supportsLatest = true, isStub = false, isUsedLast = usedLast)

    @Test
    fun `the last used source listed twice yields one id`() {
        // GetEnabledSources lists the last used source first as its own entry, then again in its group.
        // Home and Tag everywhere key rows "source-<id>", so a repeat crashed the lazy list (0.24.0).
        val sources = listOf(source(690123758188633713L, usedLast = true), source(1), source(690123758188633713L))
        val ids = distinctCatalogueSourceIds(sources)
        ids shouldBe listOf(690123758188633713L, 1L)
        ids.map { "source-$it" }.toSet().size shouldBe ids.size
    }

    @Test
    fun `the limit counts distinct catalogue sources and skips local`() {
        val sources =
            listOf(source(5, usedLast = true), source(LocalSource.ID), source(5), source(6), source(7), source(8))
        distinctCatalogueSourceIds(sources, limit = 3) shouldBe listOf(5L, 6L, 7L)
    }
}

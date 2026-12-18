package kurotoon.domain.extension

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class StoreIndexTest {

    private val base = "https://raw.githubusercontent.com/keiyoushi/extensions/repo"

    @Test
    fun `legacy index points at the new index files`() {
        StoreIndex.successors("$base/index.min.json") shouldBe listOf("$base/index.pb", "$base/index.json")
    }

    @Test
    fun `saved legacy store address points at the new index files`() {
        StoreIndex.successors("$base/repo.json") shouldBe listOf("$base/index.pb", "$base/index.json")
    }

    @Test
    fun `query strings are dropped`() {
        StoreIndex.successors("$base/index.min.json?raw=true") shouldBe listOf("$base/index.pb", "$base/index.json")
    }

    @Test
    fun `current index files have no successors`() {
        StoreIndex.successors("$base/index.pb").shouldBeEmpty()
        StoreIndex.successors("$base/index.json").shouldBeEmpty()
        StoreIndex.successors("https://example.org/store").shouldBeEmpty()
    }
}

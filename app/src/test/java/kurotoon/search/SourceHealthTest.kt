package kurotoon.search

import io.kotest.matchers.shouldBe
import kurotoon.search.SourceHealth.Sample
import kurotoon.search.SourceHealth.Status
import org.junit.jupiter.api.Test

class SourceHealthTest {

    private fun ok(ms: Long) = Sample(true, ms)
    private val fail = Sample(false, 0)

    @Test
    fun `too few samples is unknown`() {
        SourceHealth.status(listOf(ok(100), ok(100))) shouldBe Status.Unknown
        SourceHealth.status(null) shouldBe Status.Unknown
    }

    @Test
    fun `mostly failing is failing, mostly fast is good, slow median is slow`() {
        SourceHealth.status(listOf(fail, fail, ok(100))) shouldBe Status.Failing
        SourceHealth.status(listOf(ok(500), ok(900), fail)) shouldBe Status.Good
        SourceHealth.status(listOf(ok(9_000), ok(12_000), ok(800))) shouldBe Status.Slow
    }

    @Test
    fun `record keeps the newest ten`() {
        var history = emptyMap<Long, List<Sample>>()
        repeat(15) { history = SourceHealth.record(history, 7, ok(it.toLong())) }
        history.getValue(7).size shouldBe SourceHealth.KEEP
        history.getValue(7).first().millis shouldBe 5
    }

    @Test
    fun `fast sources are asked first and failing ones last`() {
        val history = mapOf(
            1L to listOf(fail, fail, fail),
            2L to listOf(ok(9_000), ok(9_000), ok(9_000)),
            3L to listOf(ok(400), ok(500), ok(450)),
            5L to listOf(ok(200), ok(250), ok(300)),
        )
        SourceHealth.askOrder(listOf(1L, 2L, 3L, 4L, 5L), { it }, history) shouldBe listOf(5L, 3L, 4L, 2L, 1L)
    }

    @Test
    fun `encode and decode round trip and survive junk`() {
        val history = mapOf(1L to listOf(ok(120), fail), 99L to listOf(ok(5)))
        SourceHealth.decode(SourceHealth.encode(history)) shouldBe history
        SourceHealth.decode("") shouldBe emptyMap()
        SourceHealth.decode("x:1/2;3:9/1,1/40;4:") shouldBe mapOf(3L to listOf(ok(40)))
    }
}

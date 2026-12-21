package kurotoon.search

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.io.IOException
import java.net.SocketTimeoutException
import kotlin.time.Duration.Companion.seconds

class SourceCallTest {

    @Test
    fun `an answer comes back as success`() = runTest {
        SourceCall.ask { "page" }.getOrNull() shouldBe "page"
    }

    @Test
    fun `a source that never answers times out`() = runTest {
        val result = SourceCall.ask(timeout = 5.seconds) { awaitCancellation() }
        result.exceptionOrNull().shouldBeInstanceOf<SocketTimeoutException>()
    }

    @Test
    fun `a slow answer inside the limit still counts`() = runTest {
        SourceCall.ask(timeout = 5.seconds) {
            delay(4.seconds)
            1
        }.getOrNull() shouldBe 1
    }

    @Test
    fun `a source error is a failure, not a crash`() = runTest {
        SourceCall.ask { throw IOException("down") }.exceptionOrNull().shouldBeInstanceOf<IOException>()
    }

    @Test
    fun `cancelling the screen is not reported as a failed source`() = runTest {
        shouldThrow<CancellationException> {
            SourceCall.ask { throw CancellationException("left the screen") }
        }
    }
}

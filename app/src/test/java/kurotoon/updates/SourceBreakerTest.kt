package kurotoon.updates

import eu.kanade.tachiyomi.network.HttpException
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class SourceBreakerTest {

    @Test
    fun `opens after three network failures in a row`() {
        val breaker = SourceBreaker()
        repeat(2) { breaker.onFailure(UnknownHostException("site.example")) }
        breaker.isOpen shouldBe false
        breaker.onFailure(SocketTimeoutException())
        breaker.isOpen shouldBe true
    }

    @Test
    fun `a success in between resets the count`() {
        val breaker = SourceBreaker()
        repeat(2) { breaker.onFailure(HttpException(503)) }
        breaker.onSuccess()
        repeat(2) { breaker.onFailure(HttpException(503)) }
        breaker.isOpen shouldBe false
    }

    @Test
    fun `problems with one series don't count against the source`() {
        val breaker = SourceBreaker()
        repeat(2) { breaker.onFailure(HttpException(502)) }
        breaker.onFailure(HttpException(404))
        breaker.onFailure(IllegalStateException("No chapters found"))
        breaker.onFailure(HttpException(500))
        breaker.isOpen shouldBe false
    }

    @Test
    fun `blocked and rate limited mean the source is refusing`() {
        SourceBreaker.isSourceDown(HttpException(403)) shouldBe true
        SourceBreaker.isSourceDown(HttpException(429)) shouldBe true
        SourceBreaker.isSourceDown(HttpException(404)) shouldBe false
    }
}

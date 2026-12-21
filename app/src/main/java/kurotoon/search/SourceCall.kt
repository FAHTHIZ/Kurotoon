package kurotoon.search

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import java.net.SocketTimeoutException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * One request to one source, for screens that ask many sources at once (universal search, Home
 * rows, a tag on every source). The source gets [timeout] to answer so one slow site can't leave a
 * row loading forever, and the outcome is a [Result] that is never a cancellation: when the screen
 * cancels the request, the cancellation is rethrown instead of being shown as a failed source.
 */
object SourceCall {

    /** How long one source gets to answer before it counts as timed out. */
    val TIMEOUT: Duration = 20.seconds

    suspend fun <T> ask(timeout: Duration = TIMEOUT, block: suspend () -> T): Result<T> = try {
        Result.success(withTimeout(timeout) { block() })
    } catch (e: TimeoutCancellationException) {
        Result.failure(SocketTimeoutException("No answer in ${timeout.inWholeSeconds}s").apply { initCause(e) })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

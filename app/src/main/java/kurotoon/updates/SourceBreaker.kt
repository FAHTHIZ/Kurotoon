package kurotoon.updates

import eu.kanade.tachiyomi.network.HttpException
import java.io.IOException

/**
 * Stops a library update from hammering a source that is down.
 *
 * A source's series update one after another. When the site is unreachable each of them waits out
 * its own network timeout, so one dead source can hold an update slot for many minutes and keep the
 * rest of the library waiting. After [threshold] series in a row fail with the source itself at
 * fault (no connection, timed out, blocked, server error), the rest of that source's series are
 * skipped for this run and reported as skipped. Any success resets the count, and per-series
 * problems such as "No chapters found" never count.
 *
 * One instance per source per run; not shared between threads.
 */
class SourceBreaker(private val threshold: Int = DEFAULT_THRESHOLD) {

    private var inARow = 0

    /** True once the source has failed [threshold] times in a row. */
    val isOpen: Boolean get() = inARow >= threshold

    fun onSuccess() {
        inARow = 0
    }

    fun onFailure(error: Throwable) {
        if (isSourceDown(error)) inARow++ else inARow = 0
    }

    companion object {
        const val DEFAULT_THRESHOLD = 3

        /** Errors that say the site is unreachable or refusing, rather than that one series is broken. */
        fun isSourceDown(error: Throwable): Boolean = when (error) {
            is HttpException -> error.code == 403 || error.code == 429 || error.code in 500..599
            // Unknown host, refused connection, timeouts and TLS failures are all IOExceptions
            is IOException -> true
            else -> error::class.simpleName == "CloudflareBypassException"
        }
    }
}

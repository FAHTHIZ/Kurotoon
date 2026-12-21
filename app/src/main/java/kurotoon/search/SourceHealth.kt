package kurotoon.search

/**
 * How each source has been doing lately, learnt from universal searches.
 *
 * Every answer (or failure) is remembered as one [Sample], keeping the last [KEEP] per source.
 * Universal search asks sources that usually answer fast first, so the merged grid fills sooner,
 * and Browse marks a source that is often slow or failing. Nothing here leaves the phone.
 */
object SourceHealth {

    data class Sample(val ok: Boolean, val millis: Long)

    enum class Status { Unknown, Good, Slow, Failing }

    const val KEEP = 10

    /** Fewer samples than this and a source is still [Status.Unknown]. */
    private const val MIN_SAMPLES = 3

    /** Median answer time above which a source counts as slow. */
    const val SLOW_MILLIS = 6_000L

    /** [history] with [sample] added for [sourceId], keeping only the newest [KEEP]. */
    fun record(history: Map<Long, List<Sample>>, sourceId: Long, sample: Sample): Map<Long, List<Sample>> =
        history + (sourceId to (history[sourceId].orEmpty() + sample).takeLast(KEEP))

    fun status(samples: List<Sample>?): Status {
        if (samples == null || samples.size < MIN_SAMPLES) return Status.Unknown
        val failures = samples.count { !it.ok }
        if (failures * 2 > samples.size) return Status.Failing
        val median = medianMillis(samples) ?: return Status.Unknown
        return if (median > SLOW_MILLIS) Status.Slow else Status.Good
    }

    /** Median time of the successful answers, or null with none. */
    fun medianMillis(samples: List<Sample>): Long? {
        val times = samples.filter { it.ok }.map { it.millis }.sorted()
        if (times.isEmpty()) return null
        return times[times.size / 2]
    }

    /**
     * [sources] in the order to ask them: good and unknown ones first (fastest median first, unknown
     * after the known-good), then slow, then failing. Ties keep their original order.
     */
    fun <T> askOrder(sources: List<T>, idOf: (T) -> Long, history: Map<Long, List<Sample>>): List<T> =
        sources.withIndex().sortedWith(
            compareBy<IndexedValue<T>>(
                {
                    when (status(history[idOf(it.value)])) {
                        Status.Good -> 0
                        Status.Unknown -> 1
                        Status.Slow -> 2
                        Status.Failing -> 3
                    }
                },
                { history[idOf(it.value)]?.let(::medianMillis) ?: Long.MAX_VALUE },
                { it.index },
            ),
        ).map { it.value }

    /** "id:1/850,0/0;id2:…" — compact, and unknown parts are skipped rather than failing the lot. */
    fun encode(history: Map<Long, List<Sample>>): String = history.entries.joinToString(";") { (id, samples) ->
        "$id:" + samples.joinToString(",") { "${if (it.ok) 1 else 0}/${it.millis}" }
    }

    fun decode(raw: String): Map<Long, List<Sample>> = raw.split(';').mapNotNull { entry ->
        val id = entry.substringBefore(':', "").toLongOrNull() ?: return@mapNotNull null
        val samples = entry.substringAfter(':').split(',').mapNotNull { part ->
            val ok = part.substringBefore('/', "")
            val millis = part.substringAfter('/', "").toLongOrNull()
            if (millis == null || (ok != "0" && ok != "1")) null else Sample(ok == "1", millis)
        }
        if (samples.isEmpty()) null else id to samples.takeLast(KEEP)
    }.toMap()
}

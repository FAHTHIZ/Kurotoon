package kurotoon.domain.extension

/**
 * Where a store's index lives after it moves from the legacy pair (`index.min.json` + `repo.json`) to the single
 * index file (`index.pb`, or `index.json` as plain JSON). Keiyoushi made that move in late 2026, and links,
 * backups and saved stores still point at the old files.
 */
object StoreIndex {

    private val LEGACY_FILES = listOf("index.min.json", "repo.json")
    private val CURRENT_FILES = listOf("index.pb", "index.json")

    /** The new index addresses to try, in order, when [url] points at a legacy file; empty otherwise. */
    fun successors(url: String): List<String> {
        val path = url.substringBefore('?').substringBefore('#')
        val file = path.substringAfterLast('/')
        if (file !in LEGACY_FILES) return emptyList()
        val base = path.removeSuffix(file)
        return CURRENT_FILES.map { base + it }
    }
}

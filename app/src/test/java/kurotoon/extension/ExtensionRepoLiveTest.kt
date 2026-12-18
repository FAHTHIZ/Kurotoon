package kurotoon.extension

import eu.kanade.tachiyomi.network.NetworkHelper
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf
import kurotoon.data.extension.service.ExtensionStoreService
import kurotoon.domain.extension.model.ExtensionStore
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

/**
 * Adds the community repo the way a user would, by its old index.min.json url (now gone, so this also covers the
 * move to index.pb) and by the new index.pb link, and checks the extension list that comes back. Hits the network, so it only runs with KUROTOON_NETWORK_TESTS=1.
 */
class ExtensionRepoLiveTest {

    private val service = ExtensionStoreService(
        network = mockk<NetworkHelper> { every { client } returns OkHttpClient() },
        json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        },
        protoBuf = ProtoBuf,
    )

    @Test
    fun `keiyoushi repo resolves and lists real extensions`() = runBlocking {
        assumeTrue(System.getenv("KUROTOON_NETWORK_TESTS") == "1")
        val url = "https://raw.githubusercontent.com/keiyoushi/extensions/repo/index.min.json"

        val store = service.fetch(url).getOrThrow()
        println("Store: ${store.name} (${store.indexUrl}), legacy=${store.isLegacy}")

        val extensions = service.getExtensions(store).getOrThrow()
        val sources = extensions.flatMap { it.sources }
        println("Extensions: ${extensions.size}, sources: ${sources.size}")
        println(
            "Languages: ${extensions.groupingBy {
                it.lang
            }.eachCount().entries.sortedByDescending { it.value }.take(8)}",
        )
        listOf("MangaDex", "Comick", "Asura Scans", "Webtoons.com", "Bato.to", "MangaPark").forEach { name ->
            val hit = extensions.firstOrNull { ext -> ext.sources.any { it.name.equals(name, ignoreCase = true) } }
            println(
                "  $name -> ${hit?.let {
                    "${it.pkgName} v${it.versionName}, ${it.sources.size} sources"
                } ?: "not listed"}",
            )
        }

        assertTrue(extensions.size > 100, "expected the full catalogue, got ${extensions.size}")
        assertTrue(extensions.none { it.name.contains("Update to Mihon", ignoreCase = true) })
        assertTrue(extensions.all { it.apkUrl.startsWith("http") })

        val current = service.fetch("https://raw.githubusercontent.com/keiyoushi/extensions/repo/index.pb").getOrThrow()
        assertTrue(service.getExtensions(current).getOrThrow().size > 100)

        // A store saved before the move still lists its extensions, and a refresh moves it to the new index
        val saved = ExtensionStore(
            indexUrl = "https://raw.githubusercontent.com/keiyoushi/extensions/repo/repo.json",
            name = "Keiyoushi",
            badgeLabel = "KEI",
            signingKey = current.signingKey,
            contact = ExtensionStore.Contact(website = "https://keiyoushi.github.io", discord = null),
            isLegacy = true,
            extensionListUrl = null,
        )
        assertTrue(service.getExtensions(saved).getOrThrow().size > 100)
        assertTrue(service.fetch(saved.indexUrl).getOrThrow().indexUrl.endsWith("/index.pb"))
    }
}

package tachiyomi.data.release

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ReleaseFromTagUrlTest {

    private val repo = "FAHTHIZ/Kurotoon"

    @Test
    fun `the tag comes from the redirect target and assets follow the release workflow names`() {
        val release = ReleaseServiceImpl.releaseFromTagUrl(repo, "https://github.com/$repo/releases/tag/v0.24.1")!!
        release.version shouldBe "v0.24.1"
        release.releaseLink shouldBe "https://github.com/$repo/releases/tag/v0.24.1"
        release.assets.map { it.name } shouldBe listOf(
            "kurotoon-v0.24.1-arm64-v8a.apk",
            "kurotoon-v0.24.1-armeabi-v7a.apk",
            "kurotoon-v0.24.1-x86_64.apk",
            "kurotoon-v0.24.1-x86.apk",
            "kurotoon-v0.24.1-universal.apk",
        )
        release.assets.first().downloadLink shouldBe
            "https://github.com/$repo/releases/download/v0.24.1/kurotoon-v0.24.1-arm64-v8a.apk"
    }

    @Test
    fun `addresses that are not a release tag give nothing`() {
        // No release yet: /releases/latest redirects to the releases list
        ReleaseServiceImpl.releaseFromTagUrl(repo, "https://github.com/$repo/releases").shouldBeNull()
        ReleaseServiceImpl.releaseFromTagUrl(repo, "https://github.com/login?return_to=x").shouldBeNull()
    }
}

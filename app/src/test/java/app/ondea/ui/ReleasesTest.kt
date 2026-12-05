package app.ondea.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The release list, the app version and the store changelogs must agree, or "What's new" shows nothing. */
class ReleasesTest {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "fastlane").isDirectory }

    @Test
    fun everyReleaseHasNotesInEveryLanguage() {
        val langs = File(root, "fastlane/metadata/android").listFiles()!!.filter { it.isDirectory }
        assertEquals(5, langs.size)
        for (lang in langs) for (r in Releases.all) {
            val f = File(lang, "changelogs/${r.code}.txt")
            assertTrue("missing $f", f.isFile && f.readText().isNotBlank())
        }
    }

    @Test
    fun theLatestReleaseIsTheAppVersion() {
        val gradle = File(root, "app/build.gradle.kts").readText()
        val code = Regex("""versionCode = (\d+)""").find(gradle)!!.groupValues[1].toInt()
        val name = Regex("""versionName = "([^"]+)"""").find(gradle)!!.groupValues[1]
        assertEquals(code, Releases.all.last().code)
        assertEquals(name, Releases.all.last().name)
        assertEquals((1..code).toList(), Releases.all.map { it.code })
    }

    @Test
    fun unseenVersions() {
        assertEquals(emptyList<Releases.Release>(), Releases.unseen(lastSeen = 5, current = 5))
        // Not set yet (update from a version before this feature): only the latest.
        assertEquals(listOf(5), Releases.unseen(lastSeen = 0, current = 5).map { it.code })
        // Skipped versions: all of them.
        assertEquals(listOf(4, 5), Releases.unseen(lastSeen = 3, current = 5).map { it.code })
    }
}

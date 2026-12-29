package app.hushpod.startup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The build ignores a profile rule that matches nothing. After the package was renamed, every rule
 * for the app's own code was ignored, and nothing showed it.
 */
class BaselineProfileTest {

    @Test
    fun `every rule for the app names a package or a file that exists`() {
        val rules = File("src/main/baseline-prof.txt").readLines()
            .filterNot { it.startsWith("#") }
            .mapNotNull { Regex("^[HSP]*L(app/[^*;$-]*)").find(it)?.groupValues?.get(1) }
        assertTrue("no rules for the app", rules.isNotEmpty())

        val sources = File("src/main/java").walkTopDown().filter { it.extension == "kt" }.toList()
        val packages = sources.map { it.parentFile.relativeTo(File("src/main/java")).path + "/" }.toSet()
        val declared = sources.flatMap { file ->
            val folder = file.parentFile.relativeTo(File("src/main/java")).path
            Regex("(?:class|object|interface) (\\w+)").findAll(file.readText())
                .map { "$folder/${it.groupValues[1]}" }.toList() + "$folder/${file.nameWithoutExtension}Kt"
        }

        val unknown = rules.filterNot { rule ->
            if (rule.endsWith("/")) packages.any { it.startsWith(rule) } else declared.any { it.startsWith(rule) }
        }
        assertEquals(emptyList<String>(), unknown)
    }
}

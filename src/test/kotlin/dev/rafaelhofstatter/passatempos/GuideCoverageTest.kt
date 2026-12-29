package dev.rafaelhofstatter.passatempos

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GuideCoverageTest {
    private val resources = File(System.getProperty("passatempos.resources", "src/main/resources"))
    private val assets = resources.resolve("assets/passatempos")
    private val guide = assets.resolve("guides/passatempos/guide")

    private fun ids(dir: File) = dir.walkTopDown().filter { it.extension == "json" }
        .map { it.relativeTo(dir).invariantSeparatorsPath.removeSuffix(".json") }.toSet()

    @Test
    fun bilingualWiki() {
        // Files under parts/ are pieces of animated scenes, not items a player can hold.
        val items = ids(assets.resolve("items")).filterNot { it.startsWith("parts/") }.toSet()
        val recipes = ids(resources.resolve("data/passatempos/recipe"))
        assertTrue(items.isNotEmpty() && recipes.isNotEmpty())
        val pages = guide.listFiles()!!.filter { it.extension == "md" }.map { it.name }.toSet()
        for (dir in listOf(guide, guide.resolve("_pt_br"))) {
            val files = dir.listFiles()!!.filter { it.extension == "md" }.associateBy { it.name }
            assertEquals(pages, files.keys, dir.path)
            val links = mutableMapOf<String, Set<String>>()
            val covered = mutableSetOf<String>()
            val shown = mutableSetOf<String>()
            for ((name, file) in files) {
                val source = file.readText()
                val header = source.substringBefore("\n---")
                val body = source.substringAfter("\n---", "")
                assertTrue("  icon: " in header && "\n# " in body, file.path)
                fun matches(pattern: String, text: String) =
                    Regex(pattern).findAll(text).map { it.groupValues[1] }.toSet()
                val bound = matches("""(?m)^  - passatempos:(\S+)$""", header.substringAfter("item_ids:", ""))
                if (bound.isNotEmpty()) {
                    assertTrue(body.lineSequence().any { it.firstOrNull()?.isLetter() == true && it.length > 40 }, file.path)
                }
                covered += bound
                shown += matches("""<Recipe id="passatempos:([^"]+)"\s*/>""", body)
                links[name] = matches("""\]\(([^)#]+\.md)\)""", body)
                assertTrue(pages.containsAll(links.getValue(name)), file.path)
            }
            val reached = mutableSetOf<String>()
            fun visit(name: String) {
                if (reached.add(name)) links.getValue(name).forEach { visit(it) }
            }
            visit("index.md")
            assertEquals(pages, reached, dir.path)
            assertEquals(items, covered, dir.path)
            assertEquals(recipes, shown, dir.path)
        }
    }
}

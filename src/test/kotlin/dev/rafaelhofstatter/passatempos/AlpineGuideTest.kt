package dev.rafaelhofstatter.passatempos

import java.io.File
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.registries.BuiltInRegistries
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AlpineGuideTest {
    @Test
    fun guideScenesMatchActualStructures() {
        val root = File(System.getProperty("passatempos.resources"), "assets/passatempos/guides/passatempos/guide")
        for (coop in Blueprint.Project.values()) {
            val page = coop.name.lowercase() + if (coop.hall()) "_controller.md" else ".md"
            val blocks = Blueprint.steps(coop, BlockPos.ZERO, Direction.SOUTH).map { step ->
                val p = step.pos()
                val state = step.state()
                val id = BuiltInRegistries.BLOCK.getKey(state.block)
                val props = state.properties.sortedBy { it.name }.joinToString("") {
                    " p:${it.name}=\"${state.getValue(it).toString().lowercase()}\""
                }
                """  <Block id="$id"$props x="${p.x}" y="${p.y}" z="${p.z}" />"""
            }
            for (folder in listOf("", "_pt_br/")) {
                val scene = root.resolve(folder + page).readText()
                    .substringAfter("<GameScene").substringBefore("</GameScene>")
                assertEquals(blocks, scene.lines().filter { it.contains("<Block ") }, folder + page)
            }
        }
    }
}

package dev.rafaelhofstatter.passatempos

import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.world.level.block.CropBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import net.neoforged.neoforge.client.event.RenderGuiEvent
import kotlin.math.roundToInt

object WheatOverlay {
    fun percent(age: Int) = (age * 100.0 / CropBlock.MAX_AGE).roundToInt()

    fun details(state: BlockState): List<Component> {
        if (!state.hasProperty(WheatQuality.PROPERTY)) return emptyList()
        val quality = state.getValue(WheatQuality.PROPERTY)
        return listOf(
            Component.translatable("passatempos.quality.${quality.serializedName}").withColor(quality.color),
            Component.translatable("passatempos.growth", percent(state.getValue(CropBlock.AGE)))
        )
    }

    fun render(event: RenderGuiEvent.Post) {
        val game = Minecraft.getInstance()
        if (game.options.hideGui || game.screen != null) return
        val hit = game.hitResult as? BlockHitResult ?: return
        if (hit.type != HitResult.Type.BLOCK) return
        val state = game.level?.getBlockState(hit.blockPos) ?: return
        val details = details(state)
        if (details.isEmpty()) return

        val graphics = event.guiGraphics
        val lines = listOf(state.block.name) + details
        val font = game.font
        val x = graphics.guiWidth() / 2
        val y = graphics.guiHeight() / 2 + 16
        val radius = lines.maxOf { font.width(it) } / 2 + 7
        val spacing = font.lineHeight + 2
        graphics.fill(x - radius, y - 5, x + radius, y + spacing * lines.size + 2, 0xC018171F.toInt())
        lines.forEachIndexed { index, line ->
            graphics.centeredText(font, line, x, y + index * spacing, -1)
        }
    }
}

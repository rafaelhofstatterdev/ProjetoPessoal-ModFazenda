package dev.rafaelhofstatter.passatempos

import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.world.level.block.CropBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import net.neoforged.neoforge.client.event.RenderGuiEvent
import kotlin.math.roundToInt

object CropOverlay {
    fun percent(age: Int, maximum: Int) = (age * 100.0 / maximum).roundToInt()

    fun details(state: BlockState): List<Component> {
        if (!state.hasProperty(CropQuality.PROPERTY)) return emptyList()
        val crop = state.block as CropBlock
        val quality = state.getValue(CropQuality.PROPERTY)
        return listOf(
            Component.translatable("passatempos.quality.${quality.serializedName}").withColor(quality.color),
            Component.translatable("passatempos.growth", percent(crop.getAge(state), crop.maxAge))
        )
    }

    fun details(state: BlockState, level: net.minecraft.world.level.BlockGetter, pos: net.minecraft.core.BlockPos): List<Component> {
        if (state.block is PumpkinVine.Fruit) {
            val root = pos.relative(state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING))
            val vine = level.getBlockState(root)
            return if (vine.block == Garden.PUMPKIN.get()) details(vine, level, root) else emptyList()
        }
        val lines = details(state)
        if (lines.isEmpty() && !state.hasProperty(Dressing.SOIL)) return lines
        val kind = Dressing.at(level, Dressing.soilPos(state, pos))
        return if (kind == Dressing.NONE) lines else lines + kind.label()
    }

    fun render(event: RenderGuiEvent.Post) {
        val game = Minecraft.getInstance()
        if (game.options.hideGui || game.screen != null) return
        val target = (game.hitResult as? net.minecraft.world.phys.EntityHitResult)?.entity
        if (target != null && Livestock.supported(target)) {
            draw(game, event, listOf(target.name) + Livestock.details(target))
            return
        }
        val hit = game.hitResult as? BlockHitResult ?: return
        if (hit.type != HitResult.Type.BLOCK) return
        val level = game.level ?: return
        val state = level.getBlockState(hit.blockPos)
        val details = details(state, level, hit.blockPos)
        if (details.isEmpty()) return

        draw(game, event, listOf(state.block.name) + details)
    }

    private fun draw(game: Minecraft, event: RenderGuiEvent.Post, lines: List<Component>) {
        val graphics = event.guiGraphics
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

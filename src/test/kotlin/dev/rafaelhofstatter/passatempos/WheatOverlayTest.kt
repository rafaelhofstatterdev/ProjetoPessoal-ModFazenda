package dev.rafaelhofstatter.passatempos

import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.CropBlock
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WheatOverlayTest {
    @Test
    fun growthRoundsToNearestPercentAtEveryStage() {
        assertEquals(listOf(0, 14, 29, 43, 57, 71, 86, 100),
            (0..CropBlock.MAX_AGE).map(WheatOverlay::percent))
    }

    @Test
    fun onlyWheatShowsQualityAndGrowth() {
        assertTrue(WheatOverlay.details(Blocks.CARROTS.defaultBlockState()).isEmpty())
        assertTrue(WheatOverlay.details(Blocks.AIR.defaultBlockState()).isEmpty())
        for (quality in SeedQuality.entries) {
            val wheat = Blocks.WHEAT.defaultBlockState().setValue(WheatQuality.PROPERTY, quality)
            val lines = WheatOverlay.details(wheat)
            assertEquals(2, lines.size)
            assertEquals(quality.color, lines.first().style.color?.value)
        }
    }
}

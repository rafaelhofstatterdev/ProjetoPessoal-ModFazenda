package dev.rafaelhofstatter.passatempos

import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.CropBlock
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CropOverlayTest {
    @Test
    fun growthRoundsToNearestPercentAtEveryStage() {
        assertEquals(listOf(0, 14, 29, 43, 57, 71, 86, 100),
            (0..CropBlock.MAX_AGE).map { CropOverlay.percent(it, 7) })
    }

    @Test
    fun onlySupportedCropsShowsQualityAndGrowth() {
        assertEquals(listOf(0, 33, 67, 100), (0..3).map { CropOverlay.percent(it, 3) })
        assertTrue(CropOverlay.details(Blocks.AIR.defaultBlockState()).isEmpty())
        for (quality in SeedQuality.entries) {
            val wheat = Blocks.WHEAT.defaultBlockState().setValue(CropQuality.PROPERTY, quality)
            val lines = CropOverlay.details(wheat)
            assertEquals(2, lines.size)
            assertEquals(quality.color, lines.first().style.color?.value)
        }
    }
}

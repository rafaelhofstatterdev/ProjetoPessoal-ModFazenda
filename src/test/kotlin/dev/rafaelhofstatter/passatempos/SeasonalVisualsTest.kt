package dev.rafaelhofstatter.passatempos

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SeasonalVisualsTest {
    @Test fun rarePaletteAndApproach() {
        assertEquals(5, (0 until 100).count { Meadow.variety(it) == 3 })
        val player = net.minecraft.world.phys.Vec3.ZERO
        val near = player.add(1.0, 0.0, 0.0)
        val far = near.scale(2.0)
        assertEquals(far, Meadow.flee(far, player))
        val escaped = Meadow.flee(near, player)
        org.junit.jupiter.api.Assertions.assertTrue(escaped.x > near.x && escaped.y > near.y)
    }

    @Test fun insectActivityFollowsSunsetAndDawn() {
        for (day in listOf(0L, 14L, 55L, 56L)) {
            val start = day * 24000
            assertEquals(true, Meadow.daylight(start + 11999))
            assertEquals(false, Meadow.daylight(start + 12000))
            assertEquals(false, Meadow.daylight(start + 22999))
            assertEquals(true, Meadow.daylight(start + 23000))
        }
    }

    @Test fun blendPreservesAlphaAndInterpolatesEachChannel() {
        val original = 0xff105080.toInt()
        val target = 0xf09020
        assertEquals(original, SeasonalVisuals.blend(original, target, 0))
        assertEquals(0xff807050.toInt(), SeasonalVisuals.blend(original, target, 50))
        assertEquals(0xfff09020.toInt(), SeasonalVisuals.blend(original, target, 100))
        assertEquals(0x807050, SeasonalVisuals.blend(0x105080, target, 50))
    }
}

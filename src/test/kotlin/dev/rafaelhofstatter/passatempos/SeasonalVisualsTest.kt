package dev.rafaelhofstatter.passatempos

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SeasonalVisualsTest {
    @Test fun blendPreservesAlphaAndInterpolatesEachChannel() {
        val original = 0xff105080.toInt()
        val target = 0xf09020
        assertEquals(original, SeasonalVisuals.blend(original, target, 0))
        assertEquals(0xff807050.toInt(), SeasonalVisuals.blend(original, target, 50))
        assertEquals(0xfff09020.toInt(), SeasonalVisuals.blend(original, target, 100))
        assertEquals(0x807050, SeasonalVisuals.blend(0x105080, target, 50))
    }
}

package dev.rafaelhofstatter.passatempos

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class EntranceTest {
    @Test fun playerDoorsStartAtGradeWithTwoClearBlocksInFront() {
        for (dir in Direction.Plane.HORIZONTAL) for (coop in listOf(true, false)) {
            val steps = Blueprint.steps(coop, BlockPos.ZERO, dir).associateBy { it.pos() }
            for (column in if (coop) -1..-1 else 0..1) for (height in 0..1) {
                val pos = BlockPos.ZERO.relative(dir.clockWise, column).above(height)
                val leaf = steps.getValue(pos).state()
                assertTrue(leaf.`is`(Greenhouse.DOOR.get()))
                assertEquals(coop, leaf.getValue(SlidingDoor.COOP_ENTRY))
                assertEquals(height == 1, leaf.getValue(SlidingDoor.TOP))
                assertFalse(steps.containsKey(pos.relative(dir.opposite)))
                assertFalse(steps.containsKey(pos.relative(dir)))
            }
        }
    }
}

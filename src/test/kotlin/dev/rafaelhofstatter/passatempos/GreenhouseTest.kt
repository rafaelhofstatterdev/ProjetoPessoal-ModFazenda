package dev.rafaelhofstatter.passatempos

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.DoorBlock
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class GreenhouseTest {
    @Test
    fun oakShellClosesEveryColumnAndKeepsFourClearLayers() {
        for (dir in Direction.Plane.HORIZONTAL) {
            val cells = Greenhouse.OAK_SHELL
            val plan = cells.associateBy { it.at(BlockPos.ZERO, dir) }
            assertEquals(cells.size, plan.size)
            assertEquals(4, cells.count { it.part() == Greenhouse.Part.SLIDER })
            assertEquals(1, cells.count { it.part() == Greenhouse.Part.OAK_CONTROL })
            val center = BlockPos.ZERO.relative(dir, 6)
            for (x in -6..6) for (z in -6..6) {
                val column = (0..7).mapNotNull { plan[center.offset(x, it, z)] }
                val roof = column.last()
                assertEquals(Greenhouse.Part.ROOF, roof.part())
                assertEquals(4 + (6 - kotlin.math.abs(roof.x())) / 2, roof.y())
                assertEquals(if (x in -5..5 && z in -5..5) 1 else roof.y() + 1, column.size)
            }
            for (cell in cells) {
                val state = cell.state(dir)
                assertTrue(cell.matches(state, dir))
                assertFalse(cell.matches(Blocks.AIR.defaultBlockState(), dir))
                if (cell.part() == Greenhouse.Part.SLIDER) {
                    for (phase in 0..4) assertTrue(cell.matches(state.setValue(SlidingDoor.SLIDE, phase), dir))
                }
            }
        }
    }

    @Test
    fun shellLeavesFourClearLayersInEveryOrientation() {
        for (dir in Direction.Plane.HORIZONTAL) {
            val center = BlockPos.ZERO.relative(dir, 6)
            val plan = Greenhouse.SHELL.associateBy { it.at(BlockPos.ZERO, dir) }
            assertEquals(361, plan.size)
            assertEquals(361, Greenhouse.SHELL.size)
            assertEquals(Greenhouse.Part.CONTROL, plan.getValue(BlockPos.ZERO).part())
            for (y in 0..4) for (x in -6..6) for (z in -6..6) {
                val pos = center.offset(x, y, z)
                val interior = x in -5..5 && z in -5..5
                assertEquals(!interior || y == 4, pos in plan)
                assertEquals(interior && y == 0, Greenhouse.inside(center, pos))
            }
        }
    }

    @Test
    fun openDoorsAreValidButGapsAndWrongHalvesAreNot() {
        val dir = Direction.WEST
        val lower = Greenhouse.SHELL.single { it.part() == Greenhouse.Part.LOWER }
        val upper = Greenhouse.SHELL.single { it.part() == Greenhouse.Part.UPPER }
        assertTrue(lower.matches(lower.state(dir).setValue(DoorBlock.OPEN, true), dir))
        assertTrue(upper.matches(upper.state(dir).setValue(DoorBlock.OPEN, true), dir))
        assertFalse(upper.matches(lower.state(dir), dir))
        assertFalse(lower.matches(Blocks.AIR.defaultBlockState(), dir))
    }

    @Test
    fun extraQuarterIsAppliedAfterFertilizer() {
        val random = RandomSource.create(42L)
        for (base in listOf(1, 2, 5)) {
            val sum = (1..40000).sumOf {
                val current = base + base / 2 + if (base % 2 == 1 && random.nextBoolean()) 1 else 0
                Greenhouse.boosted(current, random)
            }
            assertEquals(base * 1.5 * 1.25, sum / 40000.0, 0.025)
        }
    }
}

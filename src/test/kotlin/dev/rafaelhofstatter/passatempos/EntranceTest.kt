package dev.rafaelhofstatter.passatempos

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class EntranceTest {
    @Test fun playerDoorsStartAtGradeWithTwoClearBlocksInFront() {
        for (dir in Direction.Plane.HORIZONTAL) for (project in Blueprint.Project.values()) {
            val coop = project == Blueprint.Project.COOP
            val steps = Blueprint.steps(project, BlockPos.ZERO, dir).associateBy { it.pos() }
            val site = CoopLayout(BlockPos.ZERO, dir)
            assertEquals(site.control(), Greenhouse.controllerAt(BlockPos.ZERO, dir))
            for ((pos, part) in steps) {
                val offset = pos.x * dir.clockWise.stepX + pos.z * dir.clockWise.stepZ
                val depth = pos.x * dir.stepX + pos.z * dir.stepZ
                if (depth > 0 && project != Blueprint.Project.GREENHOUSE) continue
                val mirror = steps.getValue(site.at(-offset, pos.y, depth))
                assertEquals(part.state().block, mirror.state().block, "$project $dir $pos")
            }
            if (project == Blueprint.Project.MINE) continue // The gnomes' tunnel has no player door.
            for (column in if (coop) 0..0 else -1..1) for (height in 0..1) {
                val pos = BlockPos.ZERO.relative(dir.clockWise, column).above(height)
                val leaf = steps.getValue(pos).state()
                assertTrue(leaf.`is`(Greenhouse.DOOR.get()))
                assertEquals(coop, leaf.getValue(SlidingDoor.COOP_ENTRY))
                assertEquals(!coop && column == 0, leaf.getValue(SlidingDoor.MIDDLE))
                assertEquals(height == 1, leaf.getValue(SlidingDoor.TOP))
                assertFalse(steps.containsKey(pos.relative(dir.opposite)))
                assertFalse(steps.containsKey(pos.relative(dir)))
            }
        }
    }
}

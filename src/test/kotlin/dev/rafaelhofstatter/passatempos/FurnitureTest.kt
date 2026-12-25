package dev.rafaelhofstatter.passatempos

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FurnitureTest {
    @Test fun eachCornerSelectsItsOwnServingEvenAtNegativeCoordinates() {
        val table = Rural.TABLE.get()
        val cart = Rural.CART.get()
        for (pos in listOf(BlockPos.ZERO, BlockPos(-15, 80, -47))) {
            val corners = listOf(.25, .75).flatMap { z ->
                listOf(.25, .75).map { x ->
                    val point = Vec3.atLowerCornerOf(pos).add(x, .8125, z)
                    BlockHitResult(point, Direction.UP, pos, false)
                }
            }
            assertEquals(listOf(0, 1, 2, 3), corners.map { table.slot(pos, it) })
            assertEquals(setOf(0), corners.map { cart.slot(pos, it) }.toSet())
        }
    }

    @Test fun furnitureCapacities() {
        val barrel = Rural.BARREL.get()
        assertEquals(27, barrel.newBlockEntity(BlockPos.ZERO, barrel.defaultBlockState())!!.containerSize)
        for (block in listOf(Rural.TABLE.get(), Rural.CART.get(), Rural.CRATE.get(), Rural.SIGN.get())) {
            val display = block.newBlockEntity(BlockPos.ZERO, block.defaultBlockState())
            assertEquals(if (block == Rural.TABLE.get()) 4 else 1, display!!.items.size)
        }
    }
}

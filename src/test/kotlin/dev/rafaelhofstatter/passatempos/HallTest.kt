package dev.rafaelhofstatter.passatempos

import net.minecraft.core.*
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.SimpleContainer
import net.minecraft.world.item.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class HallTest {
    private fun bind(item: Item) {
        val registry = BuiltInRegistries.ITEM
        registry.getOrThrow(registry.getResourceKey(item).orElseThrow()).bindComponents(DataComponents.COMMON_ITEM_COMPONENTS)
    }

    @Test fun everyHallFitsDeskAndReturnsTheCompleteKit() {
        for (project in listOf(Blueprint.Project.STABLE, Blueprint.Project.BARN)) {
            val bill = Blueprint.required(project)
            if (project == Blueprint.Project.STABLE) {
                assertEquals(8,bill[SeedShop.BED.get().asItem()])
                assertEquals(24,bill[Items.OAK_FENCE])
                assertEquals(1,bill[Items.OAK_FENCE_GATE])
                assertEquals(1,bill[SeedShop.TROUGH.get().asItem()])
            } else {
                assertEquals(4,bill[SeedShop.SILO.get().asItem()])
                assertEquals(8,bill[SeedShop.CRATE.get().asItem()])
            }
            for (item in bill.keys + listOf(project.item(), Items.PAPER, Items.INK_SAC)) bind(item)
            val desk = SimpleContainer(DeskMenu.SIZE)
            val inventory = SimpleContainer(36)
            for ((item,count) in bill) {
                assertTrue(DeskMenu.accepts(ItemStack(item)))
                for (offset in 0 until count step 64)
                    assertTrue(desk.addItem(ItemStack(item,minOf(64,count-offset))).isEmpty)
            }
            inventory.setItem(0,ItemStack(Items.PAPER,4))
            inventory.setItem(1,ItemStack(Items.INK_SAC))
            assertEquals("done",DeskMenu.assemble(inventory.items,desk,project))
            assertEquals(1,inventory.countItem(project.item()))
            for ((item,count) in bill) assertEquals(count,inventory.countItem(item))
            for (dir in Direction.Plane.HORIZONTAL) {
                val steps = Blueprint.steps(project,BlockPos.ZERO,dir)
                assertEquals(bill.values.sum(),steps.map { it.pos() }.distinct().size)
                assertEquals(steps.size-1,HallLayout.order(project,dir).size)
            }
        }
    }

    @Test fun fourTowersLeaveTheAisleAndHopperInputsClear() {
        for (dir in Direction.Plane.HORIZONTAL) {
            val site = CoopLayout(BlockPos.ZERO, dir)
            val parts = Blueprint.steps(Blueprint.Project.BARN, BlockPos.ZERO, dir).associateBy { it.pos() }
            for (sign in listOf(-1, 1)) for (row in listOf(4, 10)) {
                val port = site.at(sign * 2, 0, row)
                assertTrue(parts.getValue(port).state().`is`(SeedShop.SILO.get()))
                assertFalse(parts.containsKey(port.above()))
                assertFalse(parts.containsKey(site.at(sign, 0, row)))
                for (x in 2..4) for (z in row-1..row+1) for (y in 0..6) {
                    val pos = site.at(sign * x, y, z)
                    if (pos != port && pos != port.above())
                        assertTrue(parts.getValue(pos).state().`is`(Greenhouse.BEAM.get()))
                }
            }
        }
    }

    @Test fun namedPlacesFaceTheAisleAndFencesAreOptional() {
        for (dir in Direction.Plane.HORIZONTAL) for (stable in listOf(true, false)) {
            val site = CoopLayout(BlockPos.ZERO, dir)
            val parts = if (stable) HallLayout.parts(Blueprint.Project.STABLE, dir) else CoopLayout.parts(dir)
            val byPos = parts.associateBy { site.at(it.x(), it.y(), it.z()) }
            assertEquals(if (stable) 25 else 17, parts.count { HallLayout.optional(it) })
            val count = if (stable) 8 else 6
            for (i in 0 until count) {
                val pos = if (stable) HallLayout.bed(site, i) else site.nest(i)
                val state = byPos.getValue(pos).state()
                val facing = if (i < count/2) dir.clockWise else dir.counterClockWise
                assertEquals(facing, state.getValue(Greenhouse.INWARD))
                assertFalse(byPos.containsKey(pos.relative(facing)))
            }
        }
    }

    @Test fun siloHoldsOneCropAndUnlocksWhenEmptied() {
        for (item in listOf(Items.WHEAT,Items.CARROT,Items.STONE))
            BuiltInRegistries.ITEM.getOrThrow(BuiltInRegistries.ITEM.getResourceKey(item).orElseThrow())
                .bindComponents(DataComponents.COMMON_ITEM_COMPONENTS)
        val silo = HallInventory(BlockPos.ZERO,SeedShop.SILO.get().defaultBlockState())
        assertFalse(silo.canPlaceItem(0,ItemStack(Items.STONE)))
        repeat(64) { assertEquals(64,silo.deposit(ItemStack(Items.WHEAT,64))) }
        assertEquals(4096,silo.total())
        assertEquals(0,silo.deposit(ItemStack(Items.WHEAT)))
        assertEquals(0,silo.deposit(ItemStack(Items.CARROT)))
        repeat(64) { assertEquals(64,silo.take(64).count) }
        assertEquals(1,silo.deposit(ItemStack(Items.CARROT)))
        assertEquals(27,HallInventory(BlockPos.ZERO,SeedShop.CRATE.get().defaultBlockState()).containerSize)
    }
}

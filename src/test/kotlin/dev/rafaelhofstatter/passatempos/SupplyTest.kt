package dev.rafaelhofstatter.passatempos

import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class SupplyTest {
    private val corn get() = Garden.variety("corn").produce().get()
    private val rice get() = Garden.variety("rice").produce().get()
    private val soy get() = Garden.variety("soybean").produce().get()

    @BeforeEach fun bind() {
        val registry = BuiltInRegistries.ITEM
        for (item in listOf(corn, rice, soy, Items.WHEAT, Items.CARROT, Items.WHEAT_SEEDS, Garden.FEED.get()))
            registry.getOrThrow(registry.getResourceKey(item).orElseThrow()).bindComponents(DataComponents.COMMON_ITEM_COMPONENTS)
    }
    private fun silo(item: Item, count: Int) = HallInventory(BlockPos.ZERO, SeedShop.SILO.get().defaultBlockState()).also { it.deposit(ItemStack(item, count)) }
    private fun crate(vararg stacks: ItemStack) = HallInventory(BlockPos.ZERO, SeedShop.CRATE.get().defaultBlockState()).also { c -> stacks.forEachIndexed { i, s -> c.setItem(i, s) } }
    private fun trough() = HallInventory(BlockPos.ZERO, SeedShop.TROUGH.get().defaultBlockState())
    private fun feeder() = CoopStorage(BlockPos.ZERO, SeedShop.FEED.get().defaultBlockState())

    @Test fun rangeGrowsWithEachPulley() {
        assertEquals(listOf(32, 48, 64), (0..Supply.MAX_LEVEL).map(Supply::range))
        val barn = BlockPos(-10, 70, 5)
        for (level in 0..Supply.MAX_LEVEL) {
            val r = Supply.range(level)
            assertTrue(Supply.reaches(barn, barn.offset(r, 16, -r), level))
            assertFalse(Supply.reaches(barn, barn.offset(r + 1, 0, 0), level))
            assertFalse(Supply.reaches(barn, barn.offset(0, 17, 0), level))
        }
    }

    @Test fun troughTakesOnlyWheatAndStopsAtSixteen() {
        val wheat = silo(Items.WHEAT, 64)
        val box = trough()
        assertEquals(0, Supply.fill(box, listOf(silo(corn, 64), silo(Items.CARROT, 64))))
        assertEquals(16, Supply.fill(box, listOf(silo(corn, 64), wheat)))
        assertEquals(48, wheat.total())
        assertEquals(0, Supply.fill(box, listOf(wheat)))
        box.take(6)
        assertEquals(6, Supply.fill(box, listOf(wheat)))
        assertEquals(42, wheat.total())
    }

    @Test fun feederTakesGrainFromSilosButNeverSeedsFromCrates() {
        val box = feeder()
        val seeds = crate(ItemStack(Items.WHEAT_SEEDS, 32), ItemStack(corn, 32))
        assertEquals(0, Supply.fill(box, listOf(seeds, silo(Items.WHEAT, 64))))
        val rich = crate(ItemStack(Items.WHEAT_SEEDS, 32), ItemStack(Garden.FEED.get(), 5))
        val grain = silo(rice, 3)
        val beans = silo(soy, 64)
        assertEquals(16, Supply.fill(box, listOf(rich, grain, beans)))
        assertEquals(32, Supply.count(rich))
        assertEquals(0, grain.total())
        assertEquals(56, beans.total())
        assertTrue(box.getItem(box.seed()).`is`(Garden.FEED.get()))
        assertFalse(box.canPlaceItem(0, ItemStack(Items.CARROT)))
    }

    @Test fun fullFeederLosesNothing() {
        val box = feeder()
        for (i in 0..8) box.setItem(i, ItemStack(Items.WHEAT_SEEDS))
        val beans = silo(soy, 64)
        assertEquals(0, Supply.fill(box, listOf(beans)))
        assertEquals(64, beans.total())
    }
}

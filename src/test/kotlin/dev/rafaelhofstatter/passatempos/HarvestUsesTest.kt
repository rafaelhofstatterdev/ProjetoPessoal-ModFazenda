package dev.rafaelhofstatter.passatempos

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class HarvestUsesTest {
    private val hops get() = Garden.variety("hops").produce().get()

    @BeforeEach fun bind() {
        val registry = BuiltInRegistries.ITEM
        for (item in listOf(hops, Items.WHEAT, Items.GLASS_BOTTLE, Items.CARROT, Items.WHEAT_SEEDS, Garden.BEER.get(), Garden.FEED.get()))
            registry.getOrThrow(registry.getResourceKey(item).orElseThrow()).bindComponents(DataComponents.COMMON_ITEM_COMPONENTS)
    }

    private fun barrel() = BeerBarrel.Brew(BlockPos.ZERO, Rural.BREWERY.get().defaultBlockState())
    private fun fill(brew: BeerBarrel.Brew, hopsCount: Int, wheat: Int, bottles: Int) {
        brew.add(0, ItemStack(hops, hopsCount))
        brew.add(1, ItemStack(Items.WHEAT, wheat))
        brew.add(2, ItemStack(Items.GLASS_BOTTLE, bottles))
    }

    @Test fun fullBarrelSealsAndNeedsAWholeDay() {
        val brew = barrel()
        fill(brew, 64, 64, 64)
        assertEquals(4, brew.portions())
        brew.advance(5000)
        assertEquals(BeerBarrel.SEALED, brew.stage())
        assertFalse(brew.canPlaceItem(0, ItemStack(hops)))
        assertFalse(brew.canTakeItemThroughFace(0, brew.getItem(0), Direction.DOWN))
        brew.advance(5000 + 23999)
        assertEquals(BeerBarrel.SEALED, brew.stage())
        brew.advance(5000 + 24000)
        assertEquals(BeerBarrel.READY, brew.stage())
        assertEquals(4, brew.getItem(3).count)
        assertTrue((0..2).all { brew.getItem(it).isEmpty })
        assertTrue(brew.canTakeItemThroughFace(3, brew.getItem(3), Direction.DOWN))
        brew.removeItem(3, 4)
        brew.advance(30000)
        assertEquals(BeerBarrel.OPEN, brew.stage())
    }

    @Test fun smallBatchKeepsLeftoversAndSurvivesClockRewind() {
        val brew = barrel()
        fill(brew, 3, 2, 4)
        assertEquals(2, brew.portions())
        brew.advance(0)
        assertEquals(BeerBarrel.OPEN, brew.stage())
        brew.seal(90000)
        brew.advance(100)
        brew.advance(24099)
        assertEquals(BeerBarrel.SEALED, brew.stage())
        brew.advance(24100)
        assertEquals(listOf(1, 0, 2, 2), (0..3).map { brew.getItem(it).count })
        assertEquals(0, brew.add(0, ItemStack(hops)))
    }

    @Test fun barrelOnlyTakesItsIngredients() {
        val brew = barrel()
        assertFalse((0..3).any { brew.canPlaceItem(it, ItemStack(Items.CARROT)) })
        assertTrue(brew.canPlaceItemThroughFace(0, ItemStack(hops), Direction.UP))
        assertFalse(brew.canPlaceItemThroughFace(0, ItemStack(hops), Direction.DOWN))
        assertEquals(2, SalesBoxEntity.price(ItemStack(Garden.BEER.get())))
    }

    @Test fun soyFeedIsWorthMoreButStillOncePerDay() {
        val feed = ItemStack(Garden.FEED.get())
        val bond = Livestock.Bond.NONE.feed(1, feed)
        assertEquals(25, bond.points())
        assertEquals(bond, bond.feed(1, feed))
        assertEquals(40, bond.feed(2, ItemStack(Items.WHEAT)).points())
        val trough = HallInventory(BlockPos.ZERO, SeedShop.TROUGH.get().defaultBlockState())
        assertTrue(trough.canPlaceItem(0, feed))
        val feeder = CoopStorage(BlockPos.ZERO, SeedShop.FEED.get().defaultBlockState())
        assertTrue(feeder.canPlaceItem(0, feed))
        feeder.setItem(0, ItemStack(Items.WHEAT_SEEDS, 8))
        feeder.setItem(5, feed)
        assertEquals(5, feeder.seed())
    }
}

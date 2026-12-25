package dev.rafaelhofstatter.passatempos

import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class CoffeeTest {
    @Test fun drinksUseCorrectInputsAndReturnBuckets() {
        val drinks = listOf(Garden.BREW, Garden.ESPRESSO, Garden.LATTE, Garden.MOCHA)
        val items = BuiltInRegistries.ITEM
        for (item in drinks.map { it.get() } + listOf(Garden.GROUND.get(), Garden.CUP.get(), Garden.CLAY_CUP.get(), Items.BOWL, Items.BUCKET,
            Items.WATER_BUCKET, Items.MILK_BUCKET, Items.COCOA_BEANS)) {
            items.getOrThrow(items.getResourceKey(item).orElseThrow()).bindComponents(DataComponents.COMMON_ITEM_COMPONENTS)
        }
        val work = CoffeeStation.Work(BlockPos.ZERO, SeedShop.MAKER.get().defaultBlockState())
        assertFalse(work.canPlaceItem(2, ItemStack(Items.BOWL)))
        assertFalse(work.canPlaceItem(2, ItemStack(Garden.CLAY_CUP.get())))
        assertTrue(work.canPlaceItem(2, ItemStack(Garden.CUP.get())))
        work.setItem(0, ItemStack(Garden.GROUND.get(), 5))
        work.setItem(1, ItemStack(Items.WATER_BUCKET))
        work.setItem(2, ItemStack(Garden.CUP.get(), 4))
        assertFalse(work.start(4))
        assertFalse(work.start(3))
        assertTrue(work.start(0))
        work.removeItem(2,4)
        work.advance()
        assertEquals(5, work.getItem(0).count)
        assertEquals(0, work.remaining)
        work.setItem(2, ItemStack(Garden.CUP.get(),4))
        for ((index, drink) in drinks.withIndex()) {
            if (index == 2) work.setItem(3, ItemStack(Items.MILK_BUCKET))
            if (index == 3) work.setItem(3, ItemStack(Items.COCOA_BEANS))
            assertTrue(work.start(index))
            assertFalse(work.start(index))
            repeat(80) { work.advance() }
            if (index == 2) assertEquals(Items.BUCKET, work.getItem(3).item)
            val result = work.removeItem(4,1)
            assertEquals(drink.get(), result.item)
            assertEquals(if (index == 0) 4 else 2, SalesBoxEntity.price(result))
            assertEquals(3-index, work.charge)
        }
        assertEquals(Items.BUCKET, work.getItem(1).item)
        assertTrue(work.getItem(0).isEmpty && work.getItem(2).isEmpty && work.getItem(3).isEmpty)
    }
}

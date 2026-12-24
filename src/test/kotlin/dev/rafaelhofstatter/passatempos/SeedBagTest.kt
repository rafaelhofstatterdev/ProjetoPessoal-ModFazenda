package dev.rafaelhofstatter.passatempos

import com.mojang.serialization.JsonOps
import net.minecraft.core.RegistryAccess
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.SimpleContainer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SeedBagTest {
    @BeforeAll
    fun prepareItems() {
        val registry = BuiltInRegistries.ITEM
        for (item in Passatempos.seeds + SeedShop.BAG.get()) {
            registry.getOrThrow(registry.getResourceKey(item).orElseThrow()).bindComponents(DataComponents.COMMON_ITEM_COMPONENTS)
        }
    }

    @Test
    fun sortingAndSaveKeepSelectionAndCounts() {
        val contents = SimpleContainer(SeedBag.SIZE)
        val purple = ItemStack(Passatempos.carrotSeeds.get(), 37)
        purple.set(Passatempos.seedQuality.get(), SeedQuality.PURPLE)
        contents.setItem(0, purple)
        contents.setItem(3, ItemStack(Passatempos.carrotSeeds.get(), 7))
        contents.setItem(9, purple.copy())
        contents.setItem(26, ItemStack(Items.WHEAT_SEEDS, 5))
        val index = SeedBag.organize(contents, purple)
        assertEquals(2, index)
        val bag = ItemStack(SeedShop.BAG.get())
        SeedBag.save(bag, contents, index)
        val registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)
        val ops = registries.createSerializationContext(JsonOps.INSTANCE)
        val json = ItemStack.CODEC.encodeStart(ops, bag).orThrow
        val loaded = ItemStack.CODEC.parse(ops, json).orThrow
        val items = SeedBag.read(loaded)
        assertEquals(index, SeedBag.selected(loaded))
        assertEquals(listOf(5, 7, 64, 10), items.items.filterNot { it.isEmpty }.map { it.count })
        assertTrue(ItemStack.isSameItemSameComponents(purple, items.getItem(index)))
        assertEquals(-1, SeedBag.organize(items, ItemStack(Items.BEETROOT_SEEDS)))
    }

    @Test
    fun fullBagKeepsAllTwentySevenStacks() {
        val contents = SimpleContainer(SeedBag.SIZE)
        repeat(27) { contents.setItem(it, ItemStack(Items.WHEAT_SEEDS, 64)) }
        val bag = ItemStack(SeedShop.BAG.get())
        SeedBag.save(bag, contents, SeedBag.organize(contents, contents.getItem(26)))
        assertEquals(1728, SeedBag.read(bag).countItem(Items.WHEAT_SEEDS))
    }
}

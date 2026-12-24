package dev.rafaelhofstatter.passatempos

import com.mojang.serialization.JsonOps
import net.minecraft.core.RegistryAccess
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.CropBlock
import net.minecraft.world.level.block.state.BlockState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@org.junit.jupiter.api.TestInstance(org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS)
class SeedQualityTest {
    @org.junit.jupiter.api.BeforeAll
    fun prepareItems() {
        val items = BuiltInRegistries.ITEM
        for (item in listOf(Items.WHEAT_SEEDS, Items.WHEAT)) {
            items.getOrThrow(items.getResourceKey(item).orElseThrow()).bindComponents(DataComponents.COMMON_ITEM_COMPONENTS)
        }
    }

    @Test
    fun onlySeedsInheritQualityAfterWorldReload() {
        val wheat = Blocks.WHEAT.defaultBlockState()
        assertEquals(SeedQuality.GRAY, wheat.getValue(WheatQuality.PROPERTY))
        assertTrue(!Blocks.CARROTS.defaultBlockState().hasProperty(WheatQuality.PROPERTY))
        for (quality in SeedQuality.entries) {
            val component = Passatempos.seedQuality.get()
            val seed = ItemStack(Items.WHEAT_SEEDS)
            if (quality != SeedQuality.GRAY) seed.set(component, quality)
            val planted = WheatQuality.plant(wheat, seed)
            val saved = BlockState.CODEC.encodeStart(JsonOps.INSTANCE, planted).orThrow
            val loaded = BlockState.CODEC.parse(JsonOps.INSTANCE, saved).orThrow
            assertEquals(quality, loaded.getValue(WheatQuality.PROPERTY))
            for (age in 0..7) {
                val crop = loaded.setValue(CropBlock.AGE, age)
                val seeds = ItemStack(Items.WHEAT_SEEDS, 3)
                val grain = ItemStack(Items.WHEAT)
                WheatQuality.harvest(crop, mutableListOf(seeds, grain), false) { 99 }
                assertEquals(3, seeds.count)
                assertTrue(ItemStack.isSameItemSameComponents(seed, seeds))
                assertTrue(ItemStack.isSameItemSameComponents(ItemStack(Items.WHEAT), grain))
            }
        }
    }

    @Test
    fun seedStacksKeepTheirQualityAcrossSaveAndLoad() {
        // The headless test loader stops before the normal world data reload.
        val registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)
        val ops = registries.createSerializationContext(JsonOps.INSTANCE)
        val stacks = SeedQuality.entries.map { quality ->
            ItemStack(Items.WHEAT_SEEDS, 8).apply {
                if (quality != SeedQuality.GRAY) set(Passatempos.seedQuality.get(), quality)
            }
        }

        for (stack in stacks) {
            val saved = ItemStack.CODEC.encodeStart(ops, stack).orThrow
            val loaded = ItemStack.CODEC.parse(ops, saved).orThrow
            assertEquals(8, loaded.count)
            assertTrue(ItemStack.isSameItemSameComponents(stack, loaded))
            assertEquals(1, stacks.count { ItemStack.isSameItemSameComponents(it, loaded) })
        }
    }

    @Test
    fun oneRollPerSeedWithExactThresholdsAndNoDoublePromotion() {
        val component = Passatempos.seedQuality.get()
        for ((quality, expected) in listOf(SeedQuality.GRAY to 10, SeedQuality.YELLOW to 1)) {
            val state = Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7)
                .setValue(WheatQuality.PROPERTY, quality)
            val grain = ItemStack(Items.WHEAT)
            val drops = mutableListOf(ItemStack(Items.WHEAT_SEEDS, 1), grain,
                ItemStack(Items.WHEAT_SEEDS, 50), ItemStack(Items.WHEAT_SEEDS, 49),
                ItemStack(Items.WHEAT_SEEDS, 50), ItemStack(Items.WHEAT_SEEDS, 50))
            var rolls = 0
            WheatQuality.harvest(state, drops, false) { rolls++ }
            assertEquals(200, rolls)
            assertTrue(drops.none { it.isEmpty })
            assertTrue(ItemStack.isSameItemSameComponents(ItemStack(Items.WHEAT), grain))
            val totals = drops.filter { it.item == Items.WHEAT_SEEDS }
                .groupBy { it.get(component) ?: SeedQuality.GRAY }
                .mapValues { (_, stacks) -> stacks.sumOf { it.count } }
            assertEquals(mapOf(quality to 200 - expected, SeedQuality.entries[quality.ordinal + 1] to expected), totals)
        }
    }

    @Test
    fun onlyMatureNonCreativeWheatGetsExtraGrain() {
        assertEquals(200, WheatQuality.ROLL_BOUND)
        for ((quality, multiplier) in SeedQuality.entries.zip(listOf(1, 2, 5))) {
            for (age in 0..7) for (creative in listOf(false, true)) {
                val crop = Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, age)
                    .setValue(WheatQuality.PROPERTY, quality)
                val drops = mutableListOf(ItemStack(Items.WHEAT, 20), ItemStack(Items.WHEAT_SEEDS, 4))
                WheatQuality.harvest(crop, drops, creative) { 199 }
                val grain = drops.filter { it.item == Items.WHEAT }
                assertEquals(20 * (if (age == 7 && !creative) multiplier else 1), grain.sumOf { it.count })
                assertTrue(grain.all { it.count <= it.maxStackSize && !it.has(Passatempos.seedQuality.get()) })
                assertEquals(4, drops.filter { it.item == Items.WHEAT_SEEDS }.sumOf { it.count })
            }
        }
    }

    @Test
    fun noRollForCreativeImmatureOrPurpleCrops() {
        for (quality in SeedQuality.entries) {
            for (age in 0..7) {
                val state = Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, age)
                    .setValue(WheatQuality.PROPERTY, quality)
                for (creative in listOf(false, true)) {
                    if (age == 7 && quality != SeedQuality.PURPLE && !creative) continue
                    val seeds = ItemStack(Items.WHEAT_SEEDS, 4)
                    WheatQuality.harvest(state, mutableListOf(seeds), creative) { error("Unexpected roll") }
                    assertEquals(quality, seeds.get(Passatempos.seedQuality.get()) ?: SeedQuality.GRAY)
                    assertEquals(4, seeds.count)
                }
            }
        }
    }
}

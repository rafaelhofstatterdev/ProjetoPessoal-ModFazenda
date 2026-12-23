package dev.rafaelhofstatter.passatempos

import com.mojang.serialization.JsonOps
import net.minecraft.core.RegistryAccess
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SeedQualityTest {
    @Test
    fun seedStacksKeepTheirQualityAcrossSaveAndLoad() {
        // The headless test loader stops before the normal world data reload.
        val registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)
        val items = BuiltInRegistries.ITEM
        val wheatKey = items.getResourceKey(Items.WHEAT_SEEDS).orElseThrow()
        items.getOrThrow(wheatKey).bindComponents(DataComponents.COMMON_ITEM_COMPONENTS)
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
}

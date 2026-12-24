package dev.rafaelhofstatter.passatempos

import com.mojang.serialization.JsonOps
import net.minecraft.core.BlockPos
import net.minecraft.core.RegistryAccess
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.FarmlandBlock
import net.minecraft.world.level.block.LiquidBlock
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class IrrigationTest {
    @Test
    fun squareAreasAreCenteredAndStayOnOneLayer() {
        val center = BlockPos(-16, 65, 15)
        for ((radius, width) in listOf(Irrigation.CAN_RADIUS to 3, Irrigation.SPRINKLER_RADIUS to 11)) {
            val positions = Irrigation.area(center, radius).map { it.immutable() }.toSet()
            assertEquals(width * width, positions.size)
            for (x in -width/2..width/2) for (z in -width/2..width/2) {
                assertTrue(center.offset(x, 0, z) in positions)
            }
        }
    }

    @Test
    fun onlyStillWaterIsASource() {
        assertTrue(Irrigation.isSource(Blocks.WATER.defaultBlockState()))
        assertFalse(Irrigation.isSource(Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 1)))
        assertFalse(Irrigation.isSource(Blocks.LAVA.defaultBlockState()))
        assertFalse(Irrigation.isSource(Blocks.AIR.defaultBlockState()))
    }

    @Test
    fun fullMoistureNeverChangesPlants() {
        for (moisture in 0..7) {
            val soil = Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, moisture)
            val wet = Irrigation.hydrate(soil)
            assertEquals(7, wet.getValue(FarmlandBlock.MOISTURE))
            assertSame(wet, Irrigation.hydrate(wet))
        }
        for (crop in listOf(Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS)) {
            val state = crop.defaultBlockState().setValue(CropQuality.PROPERTY, SeedQuality.PURPLE)
            assertSame(state, Irrigation.hydrate(state))
        }
        assertSame(Blocks.DIRT.defaultBlockState(), Irrigation.hydrate(Blocks.DIRT.defaultBlockState()))
    }

    @Test
    fun chargeSurvivesSavingAndLoading() {
        val can = Irrigation.CAN.get()
        val items = BuiltInRegistries.ITEM
        items.getOrThrow(items.getResourceKey(can).orElseThrow()).bindComponents(DataComponents.COMMON_ITEM_COMPONENTS)
        val ops = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY).createSerializationContext(JsonOps.INSTANCE)
        assertEquals(32, Irrigation.CAPACITY)
        for (amount in listOf(0, 1, 16, 32)) {
            val stack = ItemStack(can)
            stack.set(Irrigation.WATER.get(), amount)
            val saved = ItemStack.CODEC.encodeStart(ops, stack).orThrow
            assertEquals(amount, WateringCan.remaining(ItemStack.CODEC.parse(ops, saved).orThrow))
        }
    }
}

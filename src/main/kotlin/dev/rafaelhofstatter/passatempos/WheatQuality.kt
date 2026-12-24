package dev.rafaelhofstatter.passatempos

import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.EnumProperty

object WheatQuality {
    @JvmField val PROPERTY = EnumProperty.create("passatempos_quality", SeedQuality::class.java)

    @JvmStatic
    fun plant(state: BlockState, stack: ItemStack): BlockState =
        state.setValue(PROPERTY, stack.get(Passatempos.seedQuality.get()) ?: SeedQuality.GRAY)

    fun harvest(state: BlockState, stack: ItemStack) {
        val quality = state.getValue(PROPERTY)
        if (quality != SeedQuality.GRAY && stack.item == Items.WHEAT_SEEDS) {
            stack.set(Passatempos.seedQuality.get(), quality)
        }
    }
}

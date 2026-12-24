package dev.rafaelhofstatter.passatempos

import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.CropBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.EnumProperty

object WheatQuality {
    @JvmField val PROPERTY = EnumProperty.create("passatempos_quality", SeedQuality::class.java)

    @JvmStatic
    fun plant(state: BlockState, stack: ItemStack): BlockState =
        state.setValue(PROPERTY, stack.get(Passatempos.seedQuality.get()) ?: SeedQuality.GRAY)

    // Keep the original stack for unchanged seeds and split only mixed results.
    @JvmStatic
    fun harvest(state: BlockState, drops: MutableList<ItemStack>, creative: Boolean, roll: () -> Int) {
        val quality = state.getValue(PROPERTY)
        val mature = state.getValue(CropBlock.AGE) == CropBlock.MAX_AGE
        val chance = when (quality) {
            SeedQuality.GRAY -> 10
            SeedQuality.YELLOW -> 3
            SeedQuality.PURPLE -> 0
        }
        val component = Passatempos.seedQuality.get()
        // Newly split stacks must never participate in a second roll.
        for (index in drops.indices) {
            val stack = drops[index]
            if (stack.item != Items.WHEAT_SEEDS) continue
            if (quality != SeedQuality.GRAY) stack.set(component, quality)
            if (!mature || creative || chance == 0) continue

            val upgraded = (0 until stack.count).count { roll() < chance }
            if (upgraded == 0) continue
            val improved = if (upgraded == stack.count) stack else stack.split(upgraded).also { drops.add(it) }
            improved.set(component, if (quality == SeedQuality.GRAY) SeedQuality.YELLOW else SeedQuality.PURPLE)
        }
    }
}

package dev.rafaelhofstatter.passatempos

import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.CropBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.EnumProperty

object CropQuality {
    const val ROLL_BOUND = 200 // One ticket is 0.5% per seed.
    @JvmField val PROPERTY = EnumProperty.create("passatempos_quality", SeedQuality::class.java)

    @JvmStatic
    fun plant(state: BlockState, stack: ItemStack): BlockState =
        state.setValue(PROPERTY, stack.get(Passatempos.seedQuality.get()) ?: SeedQuality.GRAY)

    @JvmStatic
    fun seedFor(state: BlockState) = when (state.block) {
        Blocks.CARROTS -> Passatempos.carrotSeeds.get()
        Blocks.POTATOES -> Passatempos.potatoSeeds.get()
        Blocks.BEETROOTS -> Items.BEETROOT_SEEDS
        Blocks.WHEAT -> Items.WHEAT_SEEDS
        Garden.PUMPKIN.get() -> Items.PUMPKIN_SEEDS
        else -> Garden.variety(state.block).seed().get()
    }

    // Keep the original stack for unchanged seeds and split only mixed results.
    @JvmStatic
    fun harvest(state: BlockState, drops: MutableList<ItemStack>, creative: Boolean, dressing: Dressing = Dressing.NONE, roll: () -> Int) {
        val quality = state.getValue(PROPERTY)
        val mature = (state.block as CropBlock).isMaxAge(state)
        val seed = seedFor(state)
        val food = when (state.block) {
            Blocks.CARROTS -> Items.CARROT
            Blocks.POTATOES -> Items.POTATO
            Blocks.BEETROOTS -> Items.BEETROOT
            Blocks.WHEAT -> Items.WHEAT
            Garden.PUMPKIN.get() -> Items.PUMPKIN
            else -> Garden.variety(state.block).produce().get()
        }
        if (food == Items.CARROT || food == Items.POTATO) {
            // Vanilla roots yield one base item plus the same binomial pool as wheat seeds.
            // Use that pool before any food multiplier, including its Fortune bonus.
            val roots = drops.sumOf { if (it.item == food) it.count else 0 }
            if (!mature) drops.removeIf { it.item == food }
            if (roots > 0) drops.add(ItemStack(seed, if (mature) (roots - 1).coerceAtLeast(1) else 1))
        }
        val chance = quality.upgradeTickets * (if (dressing == Dressing.EVOLUTION) 2 else 1)
        val component = Passatempos.seedQuality.get()
        // Newly split stacks must never participate in a second roll.
        for (index in drops.indices) {
            val stack = drops[index]
            if (mature && !creative && stack.item == food && (quality.multiplier > 1 || dressing == Dressing.YIELD)) {
                var remaining = stack.count * quality.multiplier
                if (dressing == Dressing.YIELD) {
                    val extra = if (remaining % 2 == 1 && roll() < ROLL_BOUND / 2) 1 else 0
                    remaining += remaining / 2 + extra
                }
                val limit = stack.maxStackSize.coerceAtLeast(1)
                while (remaining > limit) {
                    drops.add(stack.copyWithCount(limit))
                    remaining -= limit
                }
                stack.count = remaining
            }
            if (stack.item != seed) continue
            if (quality != SeedQuality.GRAY) stack.set(component, quality)
            if (!mature || creative || chance == 0) continue

            val upgraded = (0 until stack.count).count { roll() < chance }
            if (upgraded == 0) continue
            val improved = if (upgraded == stack.count) stack else stack.split(upgraded).also { drops.add(it) }
            improved.set(component, if (quality == SeedQuality.GRAY) SeedQuality.YELLOW else SeedQuality.PURPLE)
        }
    }
}

package dev.rafaelhofstatter.passatempos

import net.minecraft.core.registries.Registries
import net.minecraft.util.StringRepresentable
import net.minecraft.world.item.CreativeModeTabs
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.common.Mod
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent
import net.neoforged.neoforge.registries.DeferredRegister

const val MOD_ID = "passatempos"

enum class SeedQuality(private val id: String, val color: Int, val multiplier: Int, val upgradeTickets: Int) : StringRepresentable {
    GRAY("gray", 0xC2C6CE, 1, 10),
    YELLOW("yellow", 0xFFD23C, 2, 1),
    PURPLE("purple", 0xC282FF, 5, 0);

    override fun getSerializedName() = id
}

@Mod(MOD_ID)
class Passatempos(bus: IEventBus) {
    companion object {
        private val components = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID)
        val seedQuality = components.registerComponentType<SeedQuality>("seed_quality") {
            it.persistent(StringRepresentable.fromEnum(SeedQuality::values))
        }
    }

    init {
        components.register(bus)
        WheatLootModifier.register(bus)
        bus.addListener(BuildCreativeModeTabContentsEvent::class.java, ::addSeeds)
    }

    private fun addSeeds(event: BuildCreativeModeTabContentsEvent) {
        if (event.tabKey != CreativeModeTabs.NATURAL_BLOCKS) return

        // Ordinary wheat seeds already represent gray quality, including in existing worlds.
        for (quality in listOf(SeedQuality.YELLOW, SeedQuality.PURPLE)) {
            val seeds = ItemStack(Items.WHEAT_SEEDS)
            seeds.set(seedQuality.get(), quality)
            event.accept(seeds)
        }
    }
}

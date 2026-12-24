package dev.rafaelhofstatter.passatempos

import net.minecraft.core.registries.Registries
import net.minecraft.util.StringRepresentable
import net.minecraft.world.item.CreativeModeTabs
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.common.Mod
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.level.BlockDropsEvent
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent
import net.neoforged.neoforge.registries.DeferredRegister

const val MOD_ID = "passatempos"

enum class SeedQuality(private val id: String, val color: Int) : StringRepresentable {
    GRAY("gray", 0xC2C6CE),
    YELLOW("yellow", 0xFFD23C),
    PURPLE("purple", 0xC282FF);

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
        NeoForge.EVENT_BUS.addListener(BlockDropsEvent::class.java) { event ->
            if (event.state.hasProperty(WheatQuality.PROPERTY)) {
                event.drops.forEach { WheatQuality.harvest(event.state, it.item) }
            }
        }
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

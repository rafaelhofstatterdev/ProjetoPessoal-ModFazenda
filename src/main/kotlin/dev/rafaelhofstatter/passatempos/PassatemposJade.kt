package dev.rafaelhofstatter.passatempos

import net.minecraft.resources.Identifier
import net.minecraft.world.level.block.CropBlock
import snownee.jade.api.*
import snownee.jade.api.config.IPluginConfig

@WailaPlugin
class PassatemposJade : IWailaPlugin {
    override fun registerClient(registration: IWailaClientRegistration) {
        registration.registerBlockComponent(CropProvider, CropBlock::class.java)
        registration.registerBlockComponent(CropProvider, PumpkinVine.Fruit::class.java)
        registration.registerBlockComponent(CropProvider, RiceCrop.Bed::class.java)
        registration.registerBlockComponent(CropProvider, net.minecraft.world.level.block.FarmlandBlock::class.java)
    }

    private object CropProvider : IBlockComponentProvider {
        override fun getUid(): Identifier = Identifier.fromNamespaceAndPath(MOD_ID, "wheat")
        override fun getDefaultPriority() = 1000

        override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
            val details = CropOverlay.details(accessor.blockState, accessor.level, accessor.position)
            if (details.isEmpty()) return
            // Jade supplies the title. Replace its progress line even at maturity.
            tooltip.remove(JadeIds.MC_CROP_PROGRESS)
            details.forEach { tooltip.add(it) }
        }
    }
}

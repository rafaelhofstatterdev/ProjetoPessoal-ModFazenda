package dev.rafaelhofstatter.passatempos

import net.minecraft.resources.Identifier
import net.minecraft.world.level.block.CropBlock
import snownee.jade.api.*
import snownee.jade.api.config.IPluginConfig

@WailaPlugin
class PassatemposJade : IWailaPlugin {
    override fun registerClient(registration: IWailaClientRegistration) {
        registration.registerBlockComponent(WheatProvider, CropBlock::class.java)
    }

    private object WheatProvider : IBlockComponentProvider {
        override fun getUid(): Identifier = Identifier.fromNamespaceAndPath(MOD_ID, "wheat")
        override fun getDefaultPriority() = 1000

        override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
            val details = WheatOverlay.details(accessor.blockState)
            if (details.isEmpty()) return
            // Jade supplies the title. Replace its progress line even at maturity.
            tooltip.remove(JadeIds.MC_CROP_PROGRESS)
            details.forEach { tooltip.add(it) }
        }
    }
}

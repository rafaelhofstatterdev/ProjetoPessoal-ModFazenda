package dev.rafaelhofstatter.passatempos

import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.common.Mod
import net.neoforged.fml.ModList
import net.neoforged.neoforge.client.event.RenderGuiEvent
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent

@Mod(value = MOD_ID, dist = [Dist.CLIENT])
class PassatemposClient(bus: IEventBus) {
    private val star = listOf(
        "   #   ",
        "  #*#  ",
        "##***##",
        "#*****#",
        " #***# ",
        " #*#*# ",
        " #   # ",
    )

    init {
        bus.addListener(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent::class.java, SeedScreens::register)
        bus.addListener(RegisterItemDecorationsEvent::class.java, ::registerStar)
        NeoForge.EVENT_BUS.addListener(ItemTooltipEvent::class.java, ::showQuality)
        if (!ModList.get().isLoaded("jade")) {
            NeoForge.EVENT_BUS.addListener(RenderGuiEvent.Post::class.java, CropOverlay::render)
        }
    }

    private fun ItemStack.quality() = get(Passatempos.seedQuality.get()) ?: SeedQuality.GRAY

    private fun registerStar(event: RegisterItemDecorationsEvent) {
        for (item in Passatempos.seeds) event.register(item) { graphics, _, stack, x, y ->
            val color = stack.quality().color or 0xFF000000.toInt()
            star.forEachIndexed { row, line ->
                line.forEachIndexed { column, pixel ->
                    if (pixel != ' ') {
                        val tint = if (pixel == '#') 0xFF382D39.toInt() else color
                        graphics.fill(x + column, y + row, x + column + 1, y + row + 1, tint)
                    }
                }
            }
            false
        }
    }

    private fun showQuality(event: ItemTooltipEvent) {
        if (event.itemStack.item == SeedShop.BAG.get()) {
            val selected = SeedBag.selected(event.itemStack)
            if (selected in 0 until SeedBag.SIZE) {
                val seed = SeedBag.read(event.itemStack).getItem(selected)
                if (!seed.isEmpty) {
                    event.toolTip.add(Component.translatable("passatempos.bag.active", seed.hoverName)
                        .withColor(seed.quality().color))
                }
            }
            event.toolTip.add(Component.translatable("passatempos.bag.hint").withColor(0xA9BF95))
            return
        }
        if (event.itemStack.item !in Passatempos.seeds) return
        val quality = event.itemStack.quality()
        event.toolTip.add(Component.translatable("passatempos.quality.${quality.serializedName}").withColor(quality.color))
    }
}

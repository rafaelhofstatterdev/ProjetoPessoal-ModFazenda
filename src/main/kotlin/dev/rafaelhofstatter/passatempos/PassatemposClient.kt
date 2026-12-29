package dev.rafaelhofstatter.passatempos

import net.minecraft.client.Minecraft
import net.minecraft.core.particles.DustParticleOptions
import net.minecraft.world.item.Item
import net.minecraft.world.level.ClipContext
import net.minecraft.world.phys.HitResult
import net.neoforged.neoforge.client.event.ClientTickEvent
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
class PassatemposClient(bus: IEventBus, container: net.neoforged.fml.ModContainer) {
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
        SeasonalVisuals.register(container)
        bus.addListener(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers::class.java, CoffeeRenderer::register)
        bus.addListener(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers::class.java, RuralRenderer::register)
        bus.addListener(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers::class.java, CoopRenderer::register)
        bus.addListener(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers::class.java, GnomeRenderer::register)
        bus.addListener(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers::class.java, MarketRenderer::register)
        bus.addListener(net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent::class.java, GreenhouseRenderer::register)
        bus.addListener(net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent::class.java, NoteScreen::register)
        bus.addListener(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent::class.java, SeedScreens::register)
        bus.addListener(RegisterItemDecorationsEvent::class.java, ::registerStar)
        NeoForge.EVENT_BUS.addListener(ItemTooltipEvent::class.java, ::showQuality)
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post::class.java, ::previewIrrigation)
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered::class.java, BlueprintPreview::input)
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post::class.java, BlueprintPreview::tick)
        NeoForge.EVENT_BUS.addListener(RenderGuiEvent.Post::class.java, BlueprintPreview::hud)
        NeoForge.EVENT_BUS.addListener(RenderGuiEvent.Post::class.java, CalendarScreen::hud)
        if (!ModList.get().isLoaded("jade")) {
            NeoForge.EVENT_BUS.addListener(RenderGuiEvent.Post::class.java, CropOverlay::render)
        }
    }

    private fun ItemStack.quality() = get(Passatempos.seedQuality.get()) ?: SeedQuality.GRAY

    private fun registerStar(event: RegisterItemDecorationsEvent) {
        for (item in Passatempos.seeds + Livestock.products()) event.register(item) { graphics, _, stack, x, y ->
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

    private fun previewIrrigation(event: ClientTickEvent.Post) {
        val game = Minecraft.getInstance()
        val player = game.player ?: return
        val level = game.level ?: return
        if (game.screen != null || game.isPaused || level.gameTime % 6 != 0L ||
            !player.isHolding(Irrigation.SPRINKLER.get().asItem())) return
        val hit = Item.getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY)
        val center = hit.blockPos
        if (hit.type != HitResult.Type.BLOCK || !Irrigation.isSource(level.getBlockState(center)) ||
            !level.getBlockState(center.above()).isAir) return
        val radius = Irrigation.SPRINKLER_RADIUS
        val marker = DustParticleOptions(0x55DFFF, 0.8f)
        for (pos in Irrigation.area(center, radius)) {
            if (maxOf(kotlin.math.abs(pos.x - center.x), kotlin.math.abs(pos.z - center.z)) == radius) {
                level.addParticle(marker, pos.x + 0.5, pos.y + 1.15, pos.z + 0.5, 0.0, 0.0, 0.0)
            }
        }
    }

    private fun showQuality(event: ItemTooltipEvent) {
        FoodDiary.tooltip(event)
        if (Livestock.product(event.itemStack.item)) {
            val grade = event.itemStack.quality()
            event.toolTip.add(Component.translatable("passatempos.quality."+grade.serializedName).withColor(grade.color))
            return
        }
        if (event.itemStack.item == Greenhouse.PLAN.get()) {
            event.toolTip.add(Component.translatable("greenhouse.passatempos.hint"))
            event.toolTip.add(Component.translatable("greenhouse.passatempos.size").withColor(0x95ddae))
            return
        }
        if (event.itemStack.item == CompostBin.BIN.get().asItem()) {
            event.toolTip.add(Component.translatable("compost.passatempos.hint"))
            return
        }
        if (event.itemStack.item == Irrigation.CAN.get()) {
            event.toolTip.add(WateringCan.status(event.itemStack).copy().withColor(0x55DFFF))
            event.toolTip.add(Component.translatable("passatempos.can.hint"))
            return
        }
        if (event.itemStack.item == Irrigation.SPRINKLER.get().asItem()) {
            event.toolTip.add(Component.translatable("passatempos.sprinkler.hint").withColor(0x55DFFF))
            return
        }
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
        event.toolTip.add(Seasons.schedule(Passatempos.seeds.indexOf(event.itemStack.item)).copy().withColor(0xe8be86))
        val hint = when (event.itemStack.item) {
            net.minecraft.world.item.Items.PUMPKIN_SEEDS -> "pumpkin"
            else -> when (val plant = (event.itemStack.item as? net.minecraft.world.item.BlockItem)?.block) {
                is RiceCrop -> "rice"
                is CornBlock -> when (plant.species) { "corn" -> null; "cane" -> "cane"; else -> "trellis" }
                else -> null
            }
        }
        if (hint != null) event.toolTip.add(Component.translatable("passatempos.plant.$hint").withColor(0x95ddae))
        val quality = event.itemStack.quality()
        event.toolTip.add(Component.translatable("passatempos.quality.${quality.serializedName}").withColor(quality.color))
    }
}

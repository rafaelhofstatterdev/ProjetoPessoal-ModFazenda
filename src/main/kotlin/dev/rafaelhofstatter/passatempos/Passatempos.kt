package dev.rafaelhofstatter.passatempos

import net.minecraft.core.registries.Registries
import net.minecraft.util.StringRepresentable
import net.minecraft.world.item.CreativeModeTabs
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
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
        private val items = DeferredRegister.createItems(MOD_ID)
        private fun seed(name: String, crop: Block) = items.registerItem(name) { properties ->
            object : BlockItem(crop, properties.useItemDescriptionPrefix()) {
                // Keep the original block-item mapping for other mods.
                override fun registerBlocks(map: MutableMap<Block, Item>, item: Item) = Unit
            }
        }
        val carrotSeeds = seed("carrot_seeds", Blocks.CARROTS)
        val potatoSeeds = seed("potato_seeds", Blocks.POTATOES)
        val seeds by lazy { listOf(Items.WHEAT_SEEDS, Items.BEETROOT_SEEDS, carrotSeeds.get(), potatoSeeds.get()) + Garden.CROPS.take(12).map { it.seed().get() } + Items.PUMPKIN_SEEDS + Garden.CROPS.drop(12).map { it.seed().get() } }

        private val components = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID)
        val seedQuality = components.registerComponentType<SeedQuality>("seed_quality") {
            it.persistent(StringRepresentable.fromEnum(SeedQuality::values))
        }
    }

    init {
        items.register(bus)
        SeedShop.register(bus)
        Rural.register(bus)
        FoodDiary.register(bus)
        Livestock.register(bus)
        CompostBin.register(bus)
        Greenhouse.register(bus)
        Irrigation.register(bus)
        Garden.register(bus)
        components.register(bus)
        CropLootModifier.register(bus)
        bus.addListener(BuildCreativeModeTabContentsEvent::class.java, ::addSeeds)
    }

    private fun addSeeds(event: BuildCreativeModeTabContentsEvent) {
        if (event.tabKey == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(SeedShop.BAG.get())
        if (event.tabKey == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(FoodDiary.BOOK.get())
        if (event.tabKey == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(SeedShop.STALL.get())
        if (event.tabKey == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(SeedShop.CALENDAR.get())
        if (event.tabKey == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(SeedShop.BOX.get())
        if (event.tabKey == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(SeedShop.DESK.get())
        if (event.tabKey == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(SeedShop.ADMIN.get())
        if (event.tabKey == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(SeedShop.ORDERS.get())
        if (event.tabKey == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(CompostBin.BIN.get())
        if (event.tabKey == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(Greenhouse.PLAN.get())
            event.accept(SeedShop.COOP_PLAN.get())
            event.accept(SeedShop.STABLE_PLAN.get())
            event.accept(SeedShop.BARN_PLAN.get())
            event.accept(GnomeMine.PLAN.get())
            GnomeMine.ALL.forEach { event.accept(it.get()) }
            listOf(SeedShop.STABLE, SeedShop.BARN, SeedShop.SILO, SeedShop.CRATE, SeedShop.TROUGH).forEach { event.accept(it.get()) }
            listOf(SeedShop.COOP, SeedShop.BED, SeedShop.NEST, SeedShop.FEED, SeedShop.EGGS).forEach { event.accept(it.get()) }
            event.accept(Supply.PULLEY.get())
            event.accept(Garden.TRELLIS.get())
            event.accept(Garden.PADDY.get())
            event.accept(Greenhouse.GABLED.get())
            event.accept(Greenhouse.BEAM.get())
            event.accept(Greenhouse.PANEL.get())
            event.accept(Greenhouse.TILE.get())
            event.accept(Greenhouse.DOOR.get())
        }
        if (event.tabKey == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(CompostBin.GROWTH.get())
            event.accept(CompostBin.YIELD.get())
            event.accept(CompostBin.EVOLUTION.get())
        }
        if (event.tabKey == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(Irrigation.CAN.get())
        if (event.tabKey == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(Irrigation.SPRINKLER.get())
        if (event.tabKey == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            Rural.ALL.forEach { event.accept(it.get()) }
            Prize.ALL.forEach { event.accept(it.get()) }
            GnomeGift.KEEPSAKES.forEach { event.accept(it.get()) }
            MarketTrader.GOODS.forEach { event.accept(it.get()) }
            event.accept(SeedShop.ROASTER.get())
            event.accept(SeedShop.MILL.get())
            event.accept(SeedShop.MAKER.get())
        }
        if (event.tabKey == CreativeModeTabs.FOOD_AND_DRINKS) {
            Kitchen.MENU.forEach { event.accept(it.prep().get()); event.accept(it.food().get()) }
            event.accept(Garden.BREW.get())
            event.accept(Garden.ESPRESSO.get())
            event.accept(Garden.LATTE.get())
            event.accept(Garden.MOCHA.get())
            event.accept(Garden.BEER.get())
            Garden.CROPS.take(12).forEach { event.accept(it.produce().get()) }
            event.accept(Garden.ROASTED.get())
            event.accept(Garden.SALAD.get())
        }
        if (event.tabKey == CreativeModeTabs.INGREDIENTS) {
            Garden.CROPS.drop(12).take(3).forEach { event.accept(it.produce().get()) }
            event.accept(Garden.FEED.get())
            event.accept(Linen.FABRIC.get())
            event.accept(Linen.TABLECLOTH.get())
            event.accept(Garden.ROASTED_COFFEE.get())
            event.accept(Garden.GROUND.get())
            event.accept(Garden.CLAY_CUP.get())
            event.accept(Garden.CUP.get())
        }
        if (event.tabKey != CreativeModeTabs.NATURAL_BLOCKS) return

        for (item in seeds) {
            if (item != Items.WHEAT_SEEDS && item != Items.BEETROOT_SEEDS && item != Items.PUMPKIN_SEEDS) event.accept(item)
            for (quality in listOf(SeedQuality.YELLOW, SeedQuality.PURPLE)) {
                event.accept(ItemStack(item).apply { set(seedQuality.get(), quality) })
            }
        }
    }
}

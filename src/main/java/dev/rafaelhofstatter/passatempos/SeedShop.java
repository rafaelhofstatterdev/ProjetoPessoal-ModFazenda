package dev.rafaelhofstatter.passatempos;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.SimpleContainer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.*;

public final class SeedShop {
    private static final String ID = PassatemposKt.MOD_ID;
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    private static final DeferredRegister.DataComponents DATA = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ID);

    public static final DeferredBlock<WallCalendar> CALENDAR = BLOCKS.registerBlock("wall_calendar", WallCalendar::new);
    static final DeferredHolder<MenuType<?>, MenuType<WallCalendar.Menu>> CALENDAR_MENU = MENUS.register("wall_calendar",
        () -> new MenuType<>((id, inv) -> new WallCalendar.Menu(id, ContainerLevelAccess.NULL), FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredBlock<SeedStall> STALL = BLOCKS.registerBlock("seed_stall", SeedStall::new);
    public static final DeferredItem<SeedBag> BAG = ITEMS.registerItem("seed_bag", SeedBag::new);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SELECTED =
        DATA.registerComponentType("selected_seed", b -> b.persistent(Codec.intRange(0, 26)).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<MenuType<?>, MenuType<BagMenu>> BAG_MENU = MENUS.register("seed_bag",
        () -> IMenuTypeExtension.create((id, inv, buf) -> new BagMenu(id, inv, buf.readVarInt())));
    public static final DeferredHolder<MenuType<?>, MenuType<StallMenu>> STALL_MENU = MENUS.register("seed_stall",
        () -> new MenuType<>((id, inv) -> new StallMenu(id, inv, ContainerLevelAccess.NULL), FeatureFlags.DEFAULT_FLAGS));

    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    public static final DeferredBlock<SalesBox> BOX = BLOCKS.registerBlock("sales_box", SalesBox::new);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SalesBoxEntity>> BOX_TYPE =
        TYPES.register("sales_box", () -> new BlockEntityType<>(SalesBoxEntity::new, BOX.get()));
    static final DeferredHolder<MenuType<?>, MenuType<SalesMenu>> SALES_MENU = MENUS.register("sales_box",
        () -> new MenuType<>((id, inv) -> new SalesMenu(id, inv, new SimpleContainer(28)), FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredBlock<HallBlock> STABLE = BLOCKS.registerBlock("stable_controller", HallBlock::new);
    public static final DeferredBlock<HallBlock> BARN = BLOCKS.registerBlock("barn_controller", HallBlock::new);
    public static final DeferredBlock<HallBlock> SILO = BLOCKS.registerBlock("grain_silo", HallBlock::new);
    public static final DeferredBlock<HallBlock> CRATE = BLOCKS.registerBlock("storage_crate", HallBlock::new);
    public static final DeferredBlock<HallBlock> TROUGH = BLOCKS.registerBlock("cattle_trough", HallBlock::new);
    public static final DeferredItem<Blueprint> STABLE_PLAN = ITEMS.registerItem("stable_plan", Blueprint::new);
    public static final DeferredItem<Blueprint> BARN_PLAN = ITEMS.registerItem("barn_plan", Blueprint::new);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HallInventory>> HALL_INVENTORY =
        TYPES.register("hall_inventory", () -> new BlockEntityType<>(HallInventory::new, SILO.get(), CRATE.get(), TROUGH.get()));

    public static final DeferredBlock<Coop> COOP = BLOCKS.registerBlock("coop_controller", Coop::new);
    public static final DeferredBlock<Coop> BED = BLOCKS.registerBlock("straw_bed", Coop::new);
    public static final DeferredBlock<Coop> NEST = BLOCKS.registerBlock("chicken_nest", Coop::new);
    public static final DeferredBlock<Coop> FEED = BLOCKS.registerBlock("coop_feeder", Coop::new);
    public static final DeferredBlock<Coop> EGGS = BLOCKS.registerBlock("egg_basket", Coop::new);
    public static final DeferredItem<Blueprint> COOP_PLAN = ITEMS.registerItem("coop_plan", Blueprint::new);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CoopStorage>> COOP_TYPE =
        TYPES.register("coop", () -> new BlockEntityType<>(CoopStorage::new, COOP.get(), BED.get(), NEST.get(), FEED.get(), EGGS.get(), STABLE.get(), BARN.get()));
    static final DeferredHolder<MenuType<?>, MenuType<CoopMenu>> COOP_MENU = MENUS.register("coop",
        () -> IMenuTypeExtension.create((id, inv, buf) -> new CoopMenu(id, buf)));
    public static final DeferredBlock<FarmDesk> ADMIN = BLOCKS.registerBlock("farm_desk", FarmDesk::new);
    static final DeferredHolder<MenuType<?>, MenuType<FarmDesk.Menu>> ADMIN_MENU = MENUS.register("farm_desk",
        () -> IMenuTypeExtension.create((id, inv, buf) -> new FarmDesk.Menu(id, buf)));
    static final DeferredBlock<OrderBoard> ORDERS = BLOCKS.registerBlock("order_board", OrderBoard::new);
    static final DeferredHolder<MenuType<?>, MenuType<OrderBoard.Menu>> ORDER_MENU = MENUS.register("order_board",
        () -> IMenuTypeExtension.create(OrderBoard.Menu::new));
    public static final DeferredBlock<DrawingDesk> DESK = BLOCKS.registerBlock("drawing_desk", DrawingDesk::new);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DrawingDeskEntity>> DESK_TYPE =
        TYPES.register("drawing_desk", () -> new BlockEntityType<>(DrawingDeskEntity::new, DESK.get()));
    static final DeferredHolder<MenuType<?>, MenuType<DeskMenu>> DESK_MENU = MENUS.register("drawing_desk",
        () -> new MenuType<>((id, inv) -> new DeskMenu(id, inv, new SimpleContainer(DeskMenu.SIZE)), FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredBlock<CoffeeStation> ROASTER = BLOCKS.registerBlock("roaster", p -> new CoffeeStation(p, 0));
    public static final DeferredBlock<CoffeeStation> MILL = BLOCKS.registerBlock("coffee_mill", p -> new CoffeeStation(p, 1));
    public static final DeferredBlock<CoffeeStation> MAKER = BLOCKS.registerBlock("coffee_maker", p -> new CoffeeStation(p, 2));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CoffeeStation.Work>> COFFEE_TYPE =
        TYPES.register("coffee_station", () -> new BlockEntityType<>(CoffeeStation.Work::new, ROASTER.get(), MILL.get(), MAKER.get()));
    static final DeferredHolder<MenuType<?>, MenuType<CoffeeMenu>> COFFEE_MENU = MENUS.register("coffee_station",
        () -> IMenuTypeExtension.create((id, inv, buf) -> new CoffeeMenu(id, inv, new SimpleContainer(5), buf.readVarInt())));

    public static List<Item> seeds() {
        return Passatempos.Companion.getSeeds();
    }

    public static void register(IEventBus bus) {
        ITEMS.registerSimpleBlockItem(CALENDAR);
        ITEMS.registerSimpleBlockItem(STALL);
        ITEMS.registerSimpleBlockItem(BOX);
        ITEMS.registerSimpleBlockItem(DESK);
        ITEMS.registerSimpleBlockItem(ADMIN);
        ITEMS.registerSimpleBlockItem(ORDERS);
        List.of(STABLE,BARN,SILO,CRATE,TROUGH).forEach(ITEMS::registerSimpleBlockItem);
        List.of(COOP,BED,NEST,FEED,EGGS).forEach(ITEMS::registerSimpleBlockItem);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Coop::death);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(StableRoutine::death);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(RoostGoal::join);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Coop::sneakOnNest);
        bus.addListener(Coop::network);
        bus.addListener(FarmDesk::network);
        ITEMS.registerSimpleBlockItem(ROASTER);
        ITEMS.registerSimpleBlockItem(MILL);
        ITEMS.registerSimpleBlockItem(MAKER);
        BLOCKS.register(bus);
        TYPES.register(bus);
        ITEMS.register(bus);
        DATA.register(bus);
        MENUS.register(bus);
    }
}

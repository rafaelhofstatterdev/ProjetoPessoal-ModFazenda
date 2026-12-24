package dev.rafaelhofstatter.passatempos;

import com.mojang.serialization.Codec;
import java.util.List;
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

    public static final DeferredBlock<SeedStall> STALL = BLOCKS.registerBlock("seed_stall", SeedStall::new);
    public static final DeferredItem<SeedBag> BAG = ITEMS.registerItem("seed_bag", SeedBag::new);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SELECTED =
        DATA.registerComponentType("selected_seed", b -> b.persistent(Codec.intRange(0, 26)).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<MenuType<?>, MenuType<BagMenu>> BAG_MENU = MENUS.register("seed_bag",
        () -> IMenuTypeExtension.create((id, inv, buf) -> new BagMenu(id, inv, buf.readVarInt())));
    public static final DeferredHolder<MenuType<?>, MenuType<StallMenu>> STALL_MENU = MENUS.register("seed_stall",
        () -> new MenuType<>((id, inv) -> new StallMenu(id, inv, ContainerLevelAccess.NULL), FeatureFlags.DEFAULT_FLAGS));

    public static List<Item> seeds() {
        return Passatempos.Companion.getSeeds();
    }

    public static void register(IEventBus bus) {
        ITEMS.registerSimpleBlockItem(STALL);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        DATA.register(bus);
        MENUS.register(bus);
    }
}

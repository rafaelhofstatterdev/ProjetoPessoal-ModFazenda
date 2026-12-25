package dev.rafaelhofstatter.passatempos;

import com.mojang.serialization.Codec;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.registries.*;

public final class FoodDiary extends Item {
    private static final String ID = PassatemposKt.MOD_ID;
    private static final Identifier BONUS = Identifier.fromNamespaceAndPath(ID, "food_variety");
    private static final DeferredRegister<AttachmentType<?>> DATA = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    public static final DeferredItem<FoodDiary> BOOK = Rural.ITEMS.registerItem("food_diary", FoodDiary::new);
    static final DeferredHolder<MenuType<?>, MenuType<Menu>> MENU = MENUS.register("food_diary",
        () -> new MenuType<>((id, inv) -> new Menu(id), FeatureFlags.DEFAULT_FLAGS));
    static final DeferredHolder<AttachmentType<?>, AttachmentType<List<String>>> TASTED = DATA.register("tasted", () ->
        AttachmentType.<List<String>>builder(() -> List.of()).serialize(Codec.STRING.listOf().fieldOf("foods"))
            .copyOnDeath().sync((holder, player) -> holder == player, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())).build());

    private FoodDiary(Properties p) { super(p.stacksTo(1)); }

    public static void register(IEventBus bus) {
        DATA.register(bus);
        MENUS.register(bus);
        NeoForge.EVENT_BUS.addListener(FoodDiary::finish);
        NeoForge.EVENT_BUS.addListener(FoodDiary::login);
        NeoForge.EVENT_BUS.addListener(FoodDiary::respawn);
    }

    private static class Catalog {
        static final List<Item> VANILLA = List.of(Items.CARROT, Items.POTATO, Items.BEETROOT, Items.BAKED_POTATO,
            Items.BREAD, Items.PUMPKIN_PIE, Items.BEETROOT_SOUP, Items.GOLDEN_CARROT, Items.COOKIE,
            Items.RABBIT_STEW, Items.POISONOUS_POTATO);
        static final List<Item> ALL = BuiltInRegistries.ITEM.stream().filter(FoodDiary::eligible).toList();
    }

    static List<Item> foods() { return Catalog.ALL; }
    static boolean eligible(Item item) {
        var id = BuiltInRegistries.ITEM.getKey(item);
        if (!id.getNamespace().equals(ID) && !Catalog.VANILLA.contains(item)) return false;
        var use = item.components().get(DataComponents.CONSUMABLE);
        return use != null && use.animation() == ItemUseAnimation.EAT && item.components().has(DataComponents.FOOD);
    }
    static String key(Item item) { return BuiltInRegistries.ITEM.getKey(item).toString(); }
    static int points(int count) { return count / 3; }
    static int remaining(int count) { return 3 - count % 3; }

    private static void finish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var item = event.getItem().getItem();
        if (!eligible(item)) return;
        var previous = player.getData(TASTED.get());
        if (previous.contains(key(item))) return;
        var entries = new ArrayList<>(previous);
        entries.add(key(item));
        player.setData(TASTED.get(), List.copyOf(entries));
        if (points(entries.size()) > points(previous.size())) {
            restore(player);
            player.heal(1);
            player.sendOverlayMessage(Component.translatable("diary.passatempos.gain").withColor(0xff9980));
        } else player.sendOverlayMessage(Component.translatable("diary.passatempos.next", remaining(entries.size())));
    }

    private static void login(PlayerEvent.PlayerLoggedInEvent event) { restore(event.getEntity()); }
    private static void respawn(PlayerEvent.PlayerRespawnEvent event) { restore(event.getEntity()); }
    private static void restore(Player player) {
        int bonus = points(player.getData(TASTED.get()).size());
        var health = player.getAttribute(Attributes.MAX_HEALTH);
        if (bonus > 0) health.addOrReplacePermanentModifier(new AttributeModifier(BONUS, bonus, AttributeModifier.Operation.ADD_VALUE));
        else health.removeModifier(BONUS);
    }

    public static void tooltip(ItemTooltipEvent event) {
        var player = event.getEntity();
        if (player == null || !eligible(event.getItemStack().getItem())) return;
        var entries = player.getData(TASTED.get());
        boolean seen = entries.contains(key(event.getItemStack().getItem()));
        event.getToolTip().add(Component.translatable(seen ? "diary.passatempos.seen" : "diary.passatempos.new")
            .withColor(seen ? 0x94d694 : 0xffd580));
        event.getToolTip().add(Component.translatable("diary.passatempos.next", remaining(entries.size())).withColor(0xd6bda4));
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) player.openMenu(new SimpleMenuProvider((id, inv, p) -> new Menu(id), getName(player.getItemInHand(hand))));
        return InteractionResult.SUCCESS;
    }
    static final class Menu extends AbstractContainerMenu {
        Menu(int id) { super(MENU.get(), id); }
        @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
        @Override public boolean stillValid(Player player) { return true; }
    }
}

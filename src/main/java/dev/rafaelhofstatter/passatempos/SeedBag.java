package dev.rafaelhofstatter.passatempos;

import java.util.Comparator;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

public final class SeedBag extends Item {
    static final int SIZE = 27;

    SeedBag(Properties properties) {
        super(properties.stacksTo(1).component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
    }

    static SimpleContainer read(ItemStack bag) {
        var contents = new SimpleContainer(SIZE);
        bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(contents.getItems());
        return contents;
    }

    static int selected(ItemStack bag) {
        return bag.getOrDefault(SeedShop.SELECTED.get(), -1);
    }

    static int quality(ItemStack stack) {
        return stack.getOrDefault(Passatempos.Companion.getSeedQuality().get(), SeedQuality.GRAY).ordinal();
    }

    // Merge identical stacks and track the selected variety, not its previous grid position.
    static int organize(SimpleContainer contents, ItemStack selection) {
        var stacks = contents.getItems().stream().filter(s -> !s.isEmpty())
            .sorted(Comparator.comparingInt((ItemStack s) -> SeedShop.seeds().indexOf(s.getItem()))
                .thenComparingInt(SeedBag::quality)).toList();
        contents.clearContent();
        for (var stack : stacks) contents.addItem(stack);
        for (int i = 0; i < SIZE; i++) {
            if (!selection.isEmpty() && ItemStack.isSameItemSameComponents(selection, contents.getItem(i))) return i;
        }
        return -1;
    }

    static void save(ItemStack bag, SimpleContainer contents, int selected) {
        bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents.getItems()));
        if (selected < 0) bag.remove(SeedShop.SELECTED.get());
        else bag.set(SeedShop.SELECTED.get(), selected);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer server) {
            int index = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
            server.openMenu(new SimpleMenuProvider((id, inv, owner) -> new BagMenu(id, inv, index),
                player.getItemInHand(hand).getHoverName()), buf -> buf.writeVarInt(index));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        var player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        var level = ctx.getLevel();
        var pos = ctx.getClickedPos();
        var bag = ctx.getItemInHand();
        int index = selected(bag);
        if (ctx.isSecondaryUseActive() || index < 0 || index >= SIZE || ctx.getClickedFace() != Direction.UP
                || (!level.getBlockState(pos).is(Blocks.FARMLAND) && !level.getBlockState(pos).is(Garden.PADDY.get()))) {
            return use(level, player, ctx.getHand());
        }
        var contents = read(bag);
        var seed = contents.getItem(index);
        if (!SeedShop.seeds().contains(seed.getItem()) || !(seed.getItem() instanceof BlockItem plant))
            return use(level, player, ctx.getHand());
        var selection = seed.copyWithCount(1);
        var hit = new BlockHitResult(ctx.getClickLocation(), Direction.UP, pos, ctx.isInside());
        var result = plant.place(new BlockPlaceContext(player, ctx.getHand(), seed, hit));
        if (result.consumesAction()) save(bag, contents, organize(contents, selection));
        return result;
    }
}

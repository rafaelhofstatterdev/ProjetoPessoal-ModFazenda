package dev.rafaelhofstatter.passatempos;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;

public final class Blueprint extends Item {
    Blueprint(Properties properties) { super(properties.stacksTo(1)); }

    record Site(BlockPos front, Direction inward) {}

    static Site pinned(ItemStack plan, Level level) {
        var tag = plan.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!tag.getStringOr("dimension", "").equals(level.dimension().identifier().toString())) return null;
        var facing = Direction.byName(tag.getStringOr("inward", ""));
        if (facing == null || facing.getAxis().isVertical()) return null;
        return new Site(BlockPos.of(tag.getLongOr("front", 0)), facing);
    }

    private static void unpin(ItemStack plan) {
        CustomData.update(DataComponents.CUSTOM_DATA, plan, tag -> {
            tag.remove("dimension");
            tag.remove("front");
            tag.remove("inward");
        });
    }

    static boolean clear(Level level, Greenhouse.Cell cell, BlockPos pos) {
        return level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos) && level.hasChunkAt(pos)
            && level.isEmptyBlock(pos) && level.isUnobstructed(null, Shapes.create(new AABB(pos)))
            && (cell.part() != Greenhouse.Part.SLIDER || cell.y() != 0 ||
                level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP));
    }

    static Map<Item, Integer> required() {
        var items = GreenhouseBuild.materials(0);
        items.put(Greenhouse.GABLED.get().asItem(), 1);
        return items;
    }

    static int available(List<ItemStack> inventory, Item item) {
        int count = 0;
        for (var stack : inventory) if (stack.is(item)) count += stack.getCount();
        return count;
    }

    static void take(List<ItemStack> inventory, Map<Item, Integer> bill) {
        bill.forEach((item, count) -> {
            int needed = count;
            for (var stack : inventory) {
                if (!stack.is(item)) continue;
                int amount = Math.min(needed, stack.getCount());
                stack.shrink(amount);
                needed -= amount;
                if (needed == 0) break;
            }
        });
    }

    @Override public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getPlayer() == null) return InteractionResult.PASS;
        var target = ctx.getClickedFace() == Direction.UP ? ctx.getClickedPos().above() : null;
        return click(ctx.getLevel(), ctx.getPlayer(), ctx.getItemInHand(), target);
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return click(level, player, player.getItemInHand(hand), null);
    }

    static InteractionResult click(Level level, Player player, ItemStack plan, BlockPos target) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            unpin(plan);
            player.sendOverlayMessage(Component.translatable("plan.passatempos.cancel"));
            return InteractionResult.SUCCESS;
        }
        var site = pinned(plan, level);
        if (site == null) {
            if (target == null) return fail(player, "hint");
            CustomData.update(DataComponents.CUSTOM_DATA, plan, tag -> {
                tag.putLong("front", target.asLong());
                tag.putString("inward", player.getDirection().getSerializedName());
                tag.putString("dimension", level.dimension().identifier().toString());
            });
            player.sendOverlayMessage(Component.translatable("plan.passatempos.pin"));
            return InteractionResult.SUCCESS;
        }
        if (!player.blockPosition().closerThan(site.front, 24)) return fail(player, "far");
        for (var cell : Greenhouse.OAK_SHELL) {
            var pos = cell.at(site.front, site.inward);
            if (!clear(server, cell, pos) || !server.mayInteract(player, pos) || !player.mayUseItemAt(pos, Direction.UP, plan))
                return fail(player, "blocked", pos.toShortString());
        }
        var inventory = player.getInventory().getNonEquipmentItems();
        var bill = required();
        boolean paid = !player.hasInfiniteMaterials();
        if (paid) for (var entry : bill.entrySet()) {
            int missing = entry.getValue() - available(inventory, entry.getKey());
            if (missing > 0) return fail(player, "missing", missing, entry.getKey().getDefaultInstance().getHoverName());
        }
        var anchor = Greenhouse.controllerAt(site.front, site.inward);
        var controller = Greenhouse.GABLED.get().defaultBlockState().setValue(Greenhouse.INWARD, site.inward);
        if (!server.setBlockAndUpdate(anchor, controller) || !(server.getBlockEntity(anchor) instanceof GreenhouseBuild build))
            return fail(player, "blocked", anchor.toShortString());
        if (paid) take(inventory, bill);
        unpin(plan);
        plan.consume(1, player);
        player.getInventory().setChanged();
        build.begin(paid);
        player.sendOverlayMessage(Component.translatable("plan.passatempos.start"));
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult fail(Player player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable("plan.passatempos." + key, args).withColor(0xff7165));
        return InteractionResult.FAIL;
    }
}

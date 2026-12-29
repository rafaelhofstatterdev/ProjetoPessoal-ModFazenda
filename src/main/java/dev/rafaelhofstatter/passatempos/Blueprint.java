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

    /** roof is the greenhouse column of a sloped panel, or null for a full cube preview. */
    record Step(BlockPos pos, net.minecraft.world.level.block.state.BlockState state, boolean support, Integer roof, boolean frame) {}

    enum Project {
        GREENHOUSE, COOP, STABLE, BARN, MINE;
        /** Built from the shared layout of {@link HallLayout}. */
        boolean hall() { return this == STABLE || this == BARN || this == MINE; }
        /** Height of the controller above the ground. */
        int controlY() { return this == MINE ? GnomeMine.CONTROL_Y : CoopLayout.CONTROL_Y; }
        Item item() {
            return switch (this) {
                case GREENHOUSE -> Greenhouse.PLAN.get();
                case COOP -> SeedShop.COOP_PLAN.get();
                case STABLE -> SeedShop.STABLE_PLAN.get();
                case BARN -> SeedShop.BARN_PLAN.get();
                case MINE -> GnomeMine.PLAN.get();
            };
        }
        static Project of(ItemStack stack) {
            for (var project : values()) if (stack.is(project.item())) return project;
            throw new IllegalArgumentException("Unknown blueprint");
        }
    }

    static Map<Item,Integer> required(Project project) {
        if (!project.hall()) return required(project == Project.COOP);
        var bill = new LinkedHashMap<Item,Integer>();
        if (project != Project.MINE) for (var block : List.of(Greenhouse.BEAM.get(),Greenhouse.TILE.get(),Greenhouse.DOOR.get(),HallLayout.controller(project)))
            bill.put(block.asItem(),0);
        for (var p : HallLayout.parts(project,Direction.NORTH))
            bill.merge(p.state().getBlock().asItem(),1,Integer::sum);
        return bill;
    }

    static List<Step> steps(Project project, BlockPos front, Direction inward) {
        if (!project.hall()) return steps(project == Project.COOP,front,inward);
        var site = new CoopLayout(front,inward);
        return HallLayout.parts(project,inward).stream().map(p -> new Step(site.at(p.x(),p.y(),p.z()), p.state(),
            p.y()==0, p.y()>=3 && p.state().is(Greenhouse.TILE.get()) ? p.x() : null,
            p.state().is(Greenhouse.BEAM.get()))).toList();
    }

    static List<Step> steps(boolean coop, BlockPos front, Direction inward) {
        if (coop) {
            var site = new CoopLayout(front, inward);
            return CoopLayout.parts(inward).stream().map(p -> new Step(site.at(p.x(), p.y(), p.z()), p.state(),
                p.y() == 0, p.y() >= 3 && p.state().is(Greenhouse.TILE.get()) ? p.x() : null,
                p.state().is(SeedShop.COOP.get()) || p.state().is(Greenhouse.BEAM.get()))).toList();
        }
        return Greenhouse.OAK_SHELL.stream().map(cell -> new Step(cell.at(front, inward), cell.state(inward),
            cell.part() == Greenhouse.Part.SLIDER && cell.y() == 0,
            cell.part() == Greenhouse.Part.ROOF ? cell.x() : null,
            cell.part() == Greenhouse.Part.BEAM || cell.part() == Greenhouse.Part.OAK_CONTROL)).toList();
    }

    static boolean clear(Level level, BlockPos pos, boolean support) {
        return level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos) && level.hasChunkAt(pos)
            && level.isEmptyBlock(pos) && level.isUnobstructed(null, Shapes.create(new AABB(pos)))
            && (!support || level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP));
    }

    static Map<Item, Integer> required() {
        var items = GreenhouseBuild.materials(0);
        items.put(Greenhouse.GABLED.get().asItem(), 1);
        return items;
    }

    static Map<Item, Integer> required(boolean coop) {
        return coop ? CoopLayout.bill() : required();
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
        var project = Project.of(plan);
        boolean coop = project != Project.GREENHOUSE;
        for (var step : steps(project, site.front, site.inward)) {
            var pos = step.pos;
            if (!clear(server, pos, step.support) || !server.mayInteract(player, pos) || !player.mayUseItemAt(pos, Direction.UP, plan))
                return fail(player, "blocked", pos.toShortString());
        }
        var inventory = player.getInventory().getNonEquipmentItems();
        var bill = required(project);
        boolean paid = !player.hasInfiniteMaterials();
        if (paid) for (var entry : bill.entrySet()) {
            int missing = entry.getValue() - available(inventory, entry.getKey());
            if (missing > 0) return fail(player, "missing", missing, entry.getKey().getDefaultInstance().getHoverName());
        }
        var layout = new CoopLayout(site.front, site.inward);
        var anchor = coop ? layout.at(0, project.controlY(), 0) : Greenhouse.controllerAt(site.front, site.inward);
        var controller = coop
            ? (project.hall() ? HallLayout.controller(project) : SeedShop.COOP.get()).defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, site.inward.getOpposite())
            : Greenhouse.GABLED.get().defaultBlockState().setValue(Greenhouse.INWARD, site.inward);
        if (!server.setBlockAndUpdate(anchor, controller)) return fail(player, "blocked", anchor.toShortString());
        var entity = server.getBlockEntity(anchor);
        if (!(entity instanceof GreenhouseBuild || entity instanceof CoopStorage)) return fail(player, "blocked", anchor.toShortString());
        if (paid) take(inventory, bill);
        unpin(plan);
        plan.consume(1, player);
        player.getInventory().setChanged();
        if (entity instanceof GreenhouseBuild build) build.begin(paid);
        else ((CoopStorage) entity).begin(paid);
        player.sendOverlayMessage(Component.translatable("plan.passatempos.start"));
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult fail(Player player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable("plan.passatempos." + key, args).withColor(0xff7165));
        return InteractionResult.FAIL;
    }
}

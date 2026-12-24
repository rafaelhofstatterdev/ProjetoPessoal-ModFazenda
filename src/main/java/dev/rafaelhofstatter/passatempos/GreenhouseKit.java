package dev.rafaelhofstatter.passatempos;

import java.util.LinkedHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class GreenhouseKit extends Item {
    GreenhouseKit(Properties properties) { super(properties.stacksTo(1)); }

    @Override public InteractionResult useOn(UseOnContext ctx) {
        var player = ctx.getPlayer();
        if (player == null || ctx.getClickedFace() != Direction.UP) return InteractionResult.PASS;
        if (!(ctx.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        var origin = ctx.getClickedPos().above();
        var inward = ctx.getHorizontalDirection();
        var plan = new LinkedHashMap<BlockPos, BlockState>();
        for (var cell : Greenhouse.OAK_SHELL) {
            var pos = cell.at(origin, inward);
            var state = cell.state(inward);
            if (!level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.hasChunkAt(pos)
                || !level.mayInteract(player, pos) || !player.mayUseItemAt(pos, Direction.UP, ctx.getItemInHand())
                || !level.isEmptyBlock(pos) || !level.isUnobstructed(null, net.minecraft.world.phys.shapes.Shapes.create(new AABB(pos)))
                || (cell.part() == Greenhouse.Part.SLIDER && cell.y() == 0 && !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP))) {
                player.sendOverlayMessage(Component.translatable("greenhouse.passatempos.blocked", pos.toShortString()));
                return InteractionResult.FAIL;
            }
            plan.put(pos, state);
        }
        // Finish both door halves before allowing neighbor shape updates.
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (var entry : plan.entrySet()) {
            if (!level.setBlock(entry.getKey(), entry.getValue(), flags)) {
                for (var placed : plan.entrySet()) {
                    if (placed.getKey().equals(entry.getKey())) break;
                    level.setBlock(placed.getKey(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), flags);
                }
                return InteractionResult.FAIL;
            }
        }
        var controller = Greenhouse.controllerAt(origin, inward);
        Greenhouse.inspect(level, controller, level.getBlockState(controller), player);
        ctx.getItemInHand().consume(1, player);
        return InteractionResult.SUCCESS;
    }
}

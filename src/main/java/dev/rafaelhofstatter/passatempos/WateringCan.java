package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.HitResult;

public final class WateringCan extends Item {
    WateringCan(Properties properties) {
        super(properties.stacksTo(1).component(Irrigation.WATER.get(), 0));
    }

    public static int remaining(ItemStack stack) {
        return stack.getOrDefault(Irrigation.WATER.get(), 0);
    }

    public static Component status(ItemStack stack) {
        return Component.translatable("passatempos.can.water", remaining(stack), Irrigation.CAPACITY);
    }

    @Override public boolean isBarVisible(ItemStack stack) { return true; }
    @Override public int getBarWidth(ItemStack stack) {
        return Math.ceilDiv(13 * remaining(stack), Irrigation.CAPACITY);
    }
    @Override public int getBarColor(ItemStack stack) { return 0x41C6FF; }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        var hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) return InteractionResult.PASS;
        return refill(level, hit.getBlockPos(), player, player.getItemInHand(hand));
    }

    private InteractionResult refill(Level level, BlockPos pos, Player player, ItemStack stack) {
        if (!Irrigation.isSource(level.getBlockState(pos)) || !level.mayInteract(player, pos))
            return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            stack.set(Irrigation.WATER.get(), Irrigation.CAPACITY);
            player.sendOverlayMessage(status(stack));
            server.sendParticles(ParticleTypes.SPLASH, pos.getX()+0.5, pos.getY()+1, pos.getZ()+0.5,
                12, 0.2, 0.06, 0.2, 0.05);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        var level = ctx.getLevel();
        var pos = ctx.getClickedPos();
        var player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        var stack = ctx.getItemInHand();
        var target = level.getBlockState(pos);
        if (Irrigation.isSource(target)) return refill(level, pos, player, stack);
        if (target.getBlock() instanceof CornBlock tall && tall.upper) pos = pos.below();
        if (target.getBlock() instanceof CropBlock) pos = pos.below();
        if (!level.getBlockState(pos).is(Blocks.FARMLAND)) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            if (remaining(stack) <= 0) {
                player.sendOverlayMessage(Component.translatable("passatempos.can.empty"));
            } else if (Irrigation.water(server, pos, Irrigation.CAN_RADIUS, player)) {
                if (!player.hasInfiniteMaterials()) stack.set(Irrigation.WATER.get(), remaining(stack) - 1);
                player.sendOverlayMessage(status(stack));
            } else {
                player.sendOverlayMessage(Component.translatable("passatempos.can.wet"));
            }
        }
        return InteractionResult.SUCCESS;
    }
}

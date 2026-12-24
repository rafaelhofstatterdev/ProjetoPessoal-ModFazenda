package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public final class Fertilizer extends Item {
    final Dressing kind;

    Fertilizer(Properties properties, Dressing kind) {
        super(properties);
        this.kind = kind;
    }

    @Override public InteractionResult useOn(UseOnContext ctx) {
        var level = ctx.getLevel();
        var player = ctx.getPlayer();
        var hit = ctx.getClickedPos();
        var pos = Dressing.soilPos(level.getBlockState(hit), hit);
        var soil = level.getBlockState(pos);
        if (!soil.hasProperty(Dressing.SOIL)) return InteractionResult.PASS;
        if (player == null || !level.mayInteract(player, pos)) return InteractionResult.FAIL;
        if (soil.getValue(Dressing.SOIL) != Dressing.NONE) {
            if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("fertilizer.passatempos.busy"));
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel server && server.setBlock(pos, soil.setValue(Dressing.SOIL, kind), 2)) {
            ctx.getItemInHand().consume(1, player);
            server.sendParticles(new DustParticleOptions(kind.color, 1.2f), pos.getX()+0.5, pos.getY()+1.1,
                pos.getZ()+0.5, 24, 0.26, 0.12, 0.26, 0.02);
            player.sendOverlayMessage(kind.label());
        }
        return InteractionResult.SUCCESS;
    }
}

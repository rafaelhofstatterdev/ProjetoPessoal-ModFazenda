package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class SalesBox extends Block implements net.minecraft.world.level.block.EntityBlock {
    SalesBox(Properties properties) {
        super(properties.strength(2.0F).sound(SoundType.WOOD).noOcclusion());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof SalesBoxEntity box) player.openMenu(box);
        return InteractionResult.SUCCESS;
    }

    @Override
    public SalesBoxEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SalesBoxEntity(pos, state);
    }

    @Override
    protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos,
                        net.minecraft.util.RandomSource random) {
        if (level.getBlockEntity(pos) instanceof SalesBoxEntity box) box.sell();
    }
}

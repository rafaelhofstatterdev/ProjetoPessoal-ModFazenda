package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class DrawingDesk extends Block implements net.minecraft.world.level.block.EntityBlock {
    DrawingDesk(Properties properties) {
        super(properties.strength(2.0F).sound(SoundType.WOOD).noOcclusion());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DrawingDeskEntity box) player.openMenu(box);
        return InteractionResult.SUCCESS;
    }

    @Override
    public DrawingDeskEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DrawingDeskEntity(pos, state);
    }

    @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
            net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext ctx) {
        return Block.box(0, 0, 0, 16, 15, 16);
    }
}

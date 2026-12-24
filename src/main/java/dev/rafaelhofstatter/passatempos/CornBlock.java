package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class CornBlock extends Garden.Vegetable {
    final boolean upper;

    CornBlock(Properties properties, boolean upper) {
        super(properties);
        this.upper = upper;
    }

    private boolean room(Level level, BlockPos pos) {
        return !upper && level.isInWorldBounds(pos.above()) && level.isEmptyBlock(pos.above());
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return !upper && level.isEmptyBlock(pos.above()) && super.isValidBonemealTarget(level, pos, state);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!room(level, pos)) return;
        super.randomTick(state, level, pos, random);
        finish(level, pos);
    }

    @Override
    public void growCrops(Level level, BlockPos pos, BlockState state) {
        if (!room(level, pos)) return;
        super.growCrops(level, pos, state);
        finish(level, pos);
    }

    private void finish(Level level, BlockPos pos) {
        var base = level.getBlockState(pos);
        if (base.is(this) && isMaxAge(base) && room(level, pos)) {
            level.setBlockAndUpdate(pos.above(), Garden.TOP.get().getStateForAge(MAX_AGE)
                .setValue(CropQuality.PROPERTY, base.getValue(CropQuality.PROPERTY)));
        }
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!upper) return super.canSurvive(state, level, pos);
        var base = level.getBlockState(pos.below());
        return base.is(Garden.CROPS.getFirst().crop().get()) && isMaxAge(base);
    }

    // Only the base owns the loot table. Removing the top breaks that base once.
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos other, BlockState neighbor, RandomSource random) {
        if (!upper && side == Direction.UP && isMaxAge(state) && !neighbor.is(Garden.TOP.get()))
            return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, level, ticks, pos, side, other, neighbor, random);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (upper && player.preventsBlockDrops() && !level.isClientSide() && canSurvive(state, level, pos))
            level.setBlock(pos.below(), Blocks.AIR.defaultBlockState(), 35);
        return super.playerWillDestroy(level, pos, state, player);
    }
}

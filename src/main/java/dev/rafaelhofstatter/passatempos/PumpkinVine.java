package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;

// Only the root owns loot. The fruit points back at it so adjacent vines cannot share a harvest.
final class PumpkinVine extends Garden.Vegetable {
    PumpkinVine(Properties p) { super(p); }

    private static Direction space(LevelReader level, BlockPos pos) {
        for (var dir : Direction.Plane.HORIZONTAL) {
            var next = pos.relative(dir);
            if (level.isEmptyBlock(next) && (level.getBlockState(next.below()).is(Blocks.FARMLAND)
                || level.getBlockState(next.below()).isFaceSturdy(level, next.below(), Direction.UP))) return dir;
        }
        return null;
    }

    @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.randomTick(state, level, pos, random);
        finish(level, pos);
    }

    @Override public void growCrops(Level level, BlockPos pos, BlockState state) {
        super.growCrops(level, pos, state);
        finish(level, pos);
    }

    private void finish(Level level, BlockPos pos) {
        var vine = level.getBlockState(pos);
        if (!vine.is(this) || !isMaxAge(vine)) return;
        var side = space(level, pos);
        if (side == null) level.setBlock(pos, vine.setValue(AGE, 6), 2);
        else level.setBlockAndUpdate(pos.relative(side), Garden.FRUIT.get().defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, side.getOpposite()));
    }

    static final class Fruit extends Block {
        Fruit(Properties p) { super(p.noLootTable().strength(1).sound(SoundType.WOOD).pushReaction(PushReaction.DESTROY)); }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(BlockStateProperties.HORIZONTAL_FACING);
        }

        private BlockPos root(BlockState state, BlockPos pos) {
            return pos.relative(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
        }

        @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                BlockPos pos, Direction side, BlockPos other, BlockState neighbor, RandomSource random) {
            if (other.equals(root(state,pos)) && (!neighbor.is(Garden.PUMPKIN.get()) || neighbor.getValue(AGE) != 7))
                return Blocks.AIR.defaultBlockState();
            return state;
        }

        @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
            if (player.preventsBlockDrops() && !level.isClientSide() && level.getBlockState(root(state,pos)).is(Garden.PUMPKIN.get()))
                level.setBlock(root(state,pos), Blocks.AIR.defaultBlockState(), 35);
            return super.playerWillDestroy(level,pos,state,player);
        }

        @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
            var root = root(state,pos);
            var vine = level.getBlockState(root);
            if (vine.is(Garden.PUMPKIN.get()) && vine.getValue(AGE) == 7) level.destroyBlock(root, true);
        }
    }
}

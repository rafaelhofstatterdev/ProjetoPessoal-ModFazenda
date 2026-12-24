package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;

final class RiceCrop extends Garden.Vegetable {
    RiceCrop(Properties properties) { super(properties); }

    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(Garden.PADDY.get()) && hasSufficientLight(level, pos);
    }

    static final class Bed extends Block {
        Bed(Properties properties) { super(properties.strength(0.7f).sound(SoundType.MUD)); }
        @Override public net.minecraft.util.TriState canSustainPlant(BlockState state,
                BlockGetter level, BlockPos pos, net.minecraft.core.Direction side, BlockState plant) {
            return plant.is(this) ? net.minecraft.util.TriState.TRUE
                : net.minecraft.util.TriState.DEFAULT;
        }
        @Override public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) { return true; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(Dressing.SOIL);
        }
    }
}

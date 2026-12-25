package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.StateDefinition;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class CornBlock extends Garden.Vegetable {
    final boolean upper;

    final String species;

    CornBlock(Properties properties, boolean upper, String species) {
        super(properties);
        this.upper = upper;
        this.species = species;
    }

    Garden.Vegetable base() {
        return Garden.CROPS.stream().map(v -> v.crop().get())
            .filter(b -> b instanceof CornBlock c && c.species.equals(species)).findFirst().orElseThrow();
    }

    private CornBlock top() {
        return switch (species) {
            case "hops" -> Garden.HOPS_TOP.get();
            case "cane" -> Garden.CANE_TOP.get();
            case "bean" -> Garden.BEAN_TOP.get();
            case "cucumber" -> Garden.CUCUMBER_TOP.get();
            default -> Garden.TOP.get();
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HORIZONTAL_FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return orient(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    private BlockState orient(BlockState state, LevelReader level, BlockPos pos) {
        if (species.equals("corn") || species.equals("cane") || !state.is(this)) return state;
        if (upper) {
            var below = level.getBlockState(pos.below());
            return below.is(base()) ? state.setValue(HORIZONTAL_FACING, below.getValue(HORIZONTAL_FACING)) : state;
        }
        var direction = supportDirection(level, pos);
        return direction == null ? state : state.setValue(HORIZONTAL_FACING, direction);
    }

    private Direction supportDirection(LevelReader level, BlockPos pos) {

        if (species.equals("cane")) {
            for (var dir : Direction.Plane.HORIZONTAL)
                if (level.getFluidState(pos.below().relative(dir)).is(net.minecraft.tags.FluidTags.WATER)) return dir;
            return null;
        }
        for (var dir : Direction.Plane.HORIZONTAL)
            if (level.getBlockState(pos.relative(dir)).is(Garden.TRELLIS.get())) return dir;
        return null;
    }

    private boolean tall(BlockState state) {
        return getAge(state) >= (species.equals("corn") ? MAX_AGE : 4);
    }

    private boolean room(Level level, BlockPos pos) {
        return !upper && (!species.equals("cane") || supportDirection(level, pos) != null) && level.isInWorldBounds(pos.above()) && (level.isEmptyBlock(pos.above()) || level.getBlockState(pos.above()).is(top()));
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return !upper && (!species.equals("cane") || supportDirection(level, pos) != null) && (level.isEmptyBlock(pos.above()) || level.getBlockState(pos.above()).is(top())) && super.isValidBonemealTarget(level, pos, state);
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

    void finish(Level level, BlockPos pos) {
        var base = level.getBlockState(pos);
        if (base.is(this) && tall(base) && room(level, pos)) {
            level.setBlockAndUpdate(pos.above(), top().getStateForAge(getAge(base))
                .setValue(HORIZONTAL_FACING, base.getValue(HORIZONTAL_FACING))
                .setValue(CropQuality.PROPERTY, base.getValue(CropQuality.PROPERTY)));
        }
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!upper) return (species.equals("corn") || supportDirection(level, pos) != null) && super.canSurvive(state, level, pos);
        var base = level.getBlockState(pos.below());
        return base.is(base()) && tall(base);
    }

    // Only the base owns the loot table. Removing the top breaks that base once.
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos other, BlockState neighbor, RandomSource random) {
        if (!upper && side == Direction.UP && tall(state) && !neighbor.is(top()))
            return Blocks.AIR.defaultBlockState();
        return orient(super.updateShape(state, level, ticks, pos, side, other, neighbor, random), level, pos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (upper && player.preventsBlockDrops() && !level.isClientSide() && canSurvive(state, level, pos))
            level.setBlock(pos.below(), Blocks.AIR.defaultBlockState(), 35);
        return super.playerWillDestroy(level, pos, state, player);
    }
}

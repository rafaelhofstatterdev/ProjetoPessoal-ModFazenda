package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.*;

public final class SlidingDoor extends Block {
    static final BooleanProperty RIGHT = BooleanProperty.create("right");
    static final BooleanProperty TOP = BooleanProperty.create("top");
    static final IntegerProperty SLIDE = IntegerProperty.create("slide", 0, 4);

    SlidingDoor(Properties p) {
        super(p.strength(1.5f).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.BLOCK));
        registerDefaultState(defaultBlockState().setValue(SLIDE, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(Greenhouse.INWARD, RIGHT, TOP, SLIDE);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) { return Greenhouse.replacement(ctx, this); }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!level.isClientSide() && !old.is(this) && !state.getValue(RIGHT) && !state.getValue(TOP))
            level.scheduleTick(pos, this, 1);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        var facing = state.getValue(Greenhouse.INWARD);
        var second = pos.relative(facing.getClockWise());
        var opening = new AABB(pos).minmax(new AABB(second.above()));
        var sensor = opening.inflate(2, 0.25, 2);
        boolean near = level.players().stream().anyMatch(p -> !p.isSpectator() && p.isAlive()
            && sensor.intersects(p.getBoundingBox()));
        boolean blocked = !level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
            opening.inflate(0.2), e -> e.isAlive() && !e.isSpectator()).isEmpty();
        int slide = state.getValue(SLIDE);
        var coop = Coop.control(level, second.relative(facing.getClockWise()));
        boolean returning = coop != null && coop.entryUntil > level.getGameTime()
            && Coop.layout(coop).front().equals(second);
        int next = Math.clamp(slide + (near || blocked || returning ? 1 : -1), 0, 4);
        for (var part : BlockPos.betweenClosed(pos, second.above())) {
            var leaf = level.getBlockState(part);
            if (leaf.is(this) && leaf.getValue(Greenhouse.INWARD) == facing && leaf.getValue(SLIDE) != next)
                level.setBlock(part, leaf.setValue(SLIDE, next), Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, this, next == slide ? 4 : 1);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        int shift = state.getValue(SLIDE) * 4;
        if (shift == 16) return Shapes.empty();
        int start = state.getValue(RIGHT) ? shift : 0, end = state.getValue(RIGHT) ? 16 : 16 - shift;
        return switch (state.getValue(Greenhouse.INWARD)) {
            case NORTH -> Block.box(start, 0, 13, end, 16, 16);
            case SOUTH -> Block.box(16-end, 0, 0, 16-start, 16, 3);
            case EAST -> Block.box(0, 0, start, 3, 16, end);
            default -> Block.box(13, 0, 16-end, 16, 16, 16-start);
        };
    }
}

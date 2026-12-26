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
    static final BooleanProperty COOP_ENTRY = BooleanProperty.create("coop_entry");
    static final BooleanProperty MIDDLE = BooleanProperty.create("middle");
    static final BooleanProperty RIGHT = BooleanProperty.create("right");
    static final BooleanProperty TOP = BooleanProperty.create("top");
    static final IntegerProperty SLIDE = IntegerProperty.create("slide", 0, 4);

    SlidingDoor(Properties p) {
        super(p.strength(1.5f).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.BLOCK));
        registerDefaultState(defaultBlockState().setValue(SLIDE, 0).setValue(COOP_ENTRY,false).setValue(MIDDLE,false).setValue(RIGHT,false).setValue(TOP,false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(Greenhouse.INWARD, RIGHT, TOP, SLIDE, COOP_ENTRY, MIDDLE);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) { return Greenhouse.replacement(ctx, this); }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!level.isClientSide() && !old.is(this) && !state.getValue(MIDDLE) && state.getValue(RIGHT)==state.getValue(COOP_ENTRY) && !state.getValue(TOP))
            level.scheduleTick(pos, this, 1);
    }

    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level,
            BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hit) {
        if (!state.getValue(COOP_ENTRY) || state.getValue(RIGHT)) return net.minecraft.world.InteractionResult.PASS;
        if (!level.isClientSide()) {
            var base = state.getValue(TOP) ? pos.below() : pos;
            int slide = state.getValue(SLIDE)==0 ? 4 : 0;
            for (int i=0;i<2;i++) {
                var leaf = level.getBlockState(base.above(i));
                if (leaf.is(this) && leaf.getValue(COOP_ENTRY) && !leaf.getValue(RIGHT)
                    && leaf.getValue(TOP)==(i==1) && leaf.getValue(Greenhouse.INWARD)==state.getValue(Greenhouse.INWARD))
                    level.setBlock(base.above(i), leaf.setValue(SLIDE,slide), Block.UPDATE_CLIENTS);
            }
        }
        return net.minecraft.world.InteractionResult.SUCCESS;
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        var facing = state.getValue(Greenhouse.INWARD);
        if (state.getValue(COOP_ENTRY)) {
            if (!state.getValue(RIGHT)) return;
            var coop = Coop.control(level,pos.relative(facing,6).above(2));
            boolean returning = coop != null && coop.entryUntil > level.getGameTime()
                && Coop.layout(coop).at(0,0,6).equals(pos);
            boolean nearby = !level.getEntitiesOfClass(net.minecraft.world.entity.animal.chicken.Chicken.class,
                new AABB(pos).inflate(1.25,0.25,1.25)).isEmpty();
            int slide = returning || nearby ? 4 : 0;
            if (slide != state.getValue(SLIDE)) level.setBlock(pos,state.setValue(SLIDE,slide),Block.UPDATE_CLIENTS);
            level.scheduleTick(pos,this,4);
            return;
        }
        var second = pos.relative(facing.getClockWise(),2);
        var opening = new AABB(pos).minmax(new AABB(second.above()));
        var sensor = opening.inflate(2, 0.25, 2);
        boolean near = level.players().stream().anyMatch(p -> !p.isSpectator() && p.isAlive()
            && sensor.intersects(p.getBoundingBox()));
        boolean blocked = !level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
            opening.inflate(0.2), e -> e.isAlive() && !e.isSpectator()).isEmpty();
        int slide = state.getValue(SLIDE);
        int next = Math.clamp(slide + (near || blocked ? 1 : -1), 0, 4);
        for (var part : BlockPos.betweenClosed(pos, second.above())) {
            var leaf = level.getBlockState(part);
            if (leaf.is(this) && !leaf.getValue(COOP_ENTRY) && leaf.getValue(Greenhouse.INWARD) == facing && leaf.getValue(SLIDE) != next)
                level.setBlock(part, leaf.setValue(SLIDE, next), Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, this, next == slide ? 4 : 1);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        // A thin closed leaf is considered traversable by ground navigation.
        if (state.getValue(COOP_ENTRY) && state.getValue(SLIDE)==0) return Shapes.block();
        int shift = state.getValue(SLIDE) * 4;
        if (shift == 16) {
            // Keep the hinged leaf selectable so the player can close it again.
            if (!state.getValue(COOP_ENTRY) || state.getValue(RIGHT)) return Shapes.empty();
            return switch (state.getValue(Greenhouse.INWARD)) {
                case NORTH -> Block.box(0,0,0,2,16,16);
                case SOUTH -> Block.box(14,0,0,16,16,16);
                case EAST -> Block.box(0,0,0,16,16,2);
                default -> Block.box(0,0,14,16,16,16);
            };
        }
        if (state.getValue(MIDDLE)) return shift>=8 ? Shapes.empty() : Shapes.block();
        int start = state.getValue(RIGHT) ? shift : 0, end = state.getValue(RIGHT) ? 16 : 16 - shift;
        return switch (state.getValue(Greenhouse.INWARD)) {
            case NORTH -> Block.box(start, 0, 13, end, 16, 16);
            case SOUTH -> Block.box(16-end, 0, 0, 16-start, 16, 3);
            case EAST -> Block.box(0, 0, start, 3, 16, end);
            default -> Block.box(13, 0, 16-end, 16, 16, 16-start);
        };
    }
}

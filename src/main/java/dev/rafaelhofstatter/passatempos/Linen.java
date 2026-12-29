package dev.rafaelhofstatter.passatempos;

import java.util.Map;
import net.minecraft.core.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredItem;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** Homemade cotton furnishings. */
final class Linen {
    static final BooleanProperty CLOTH = BooleanProperty.create("cloth");
    static final BooleanProperty ROD = BooleanProperty.create("rod");
    static final BooleanProperty HEM = BooleanProperty.create("hem");
    static final DeferredItem<Item> FABRIC = Rural.ITEMS.registerItem("cotton_fabric", Item::new);
    static final DeferredItem<Item> TABLECLOTH = Rural.ITEMS.registerItem("tablecloth", Item::new);

    /** Loads the item registrations above. */
    static void init() {}

    static final class Curtain extends Rural.Facing {
        private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(0, 0, 13, 16, 16, 16));
        Curtain(Properties p) {
            super(p.noCollision());
            registerDefaultState(defaultBlockState().setValue(OPEN, false).setValue(ROD, true).setValue(HEM, true));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(OPEN, ROD, HEM);
        }
        private boolean pairs(BlockState state, BlockState other) {
            return other.is(this) && other.getValue(HORIZONTAL_FACING) == state.getValue(HORIZONTAL_FACING);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            var face = ctx.getClickedFace();
            var above = ctx.getLevel().getBlockState(ctx.getClickedPos().above());
            var state = defaultBlockState();
            if (face.getAxis().isHorizontal()) state = state.setValue(HORIZONTAL_FACING, face);
            else if (above.is(this)) state = state.setValue(HORIZONTAL_FACING, above.getValue(HORIZONTAL_FACING));
            else state = super.getStateForPlacement(ctx);
            if (!canSurvive(state, ctx.getLevel(), ctx.getClickedPos())) return null;
            state = state.setValue(HEM, !pairs(state, ctx.getLevel().getBlockState(ctx.getClickedPos().below())));
            return pairs(state, above) ? state.setValue(ROD, false).setValue(OPEN, above.getValue(OPEN)) : state;
        }
        // Windows are the usual backing, so any solid-looking block is enough.
        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            var wall = level.getBlockState(pos.relative(state.getValue(HORIZONTAL_FACING).getOpposite()));
            return !wall.canBeReplaced() && !wall.is(this) || pairs(state, level.getBlockState(pos.above()));
        }
        @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                Direction side, BlockPos other, BlockState neighbor, RandomSource random) {
            if (!canSurvive(state, level, pos)) return Blocks.AIR.defaultBlockState();
            if (side == Direction.UP) return state.setValue(ROD, !pairs(state, neighbor));
            return side == Direction.DOWN ? state.setValue(HEM, !pairs(state, neighbor)) : state;
        }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext ctx) {
            return SHAPES.get(s.getValue(HORIZONTAL_FACING));
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide()) {
                boolean open = !state.getValue(OPEN);
                var top = pos.mutable();
                while (pairs(state, level.getBlockState(top.above()))) top.move(Direction.UP);
                for (var part = level.getBlockState(top); pairs(state, part); part = level.getBlockState(top.move(Direction.DOWN)))
                    level.setBlock(top, part.setValue(OPEN, open), Block.UPDATE_CLIENTS);
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, .6f, open ? 1.2f : 1);
            }
            return InteractionResult.SUCCESS;
        }
    }

    static final class Cushion extends Bench {
        Cushion(Properties p) { super(p.sound(SoundType.WOOL)); }
        @Override double height() { return .3; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext ctx) {
            return Block.box(2, 0, 2, 14, 5, 14);
        }
    }

    /** The farm table keeps its serving corners and can wear a cloth. */
    static final class Table extends Rural.Display {
        Table(Properties p) {
            super(p, true);
            registerDefaultState(defaultBlockState().setValue(CLOTH, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(CLOTH);
        }
        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(TABLECLOTH.get())) return super.useItemOn(stack, state, level, pos, player, hand, hit);
            if (!state.getValue(CLOTH) && !level.isClientSide()) {
                level.setBlockAndUpdate(pos, state.setValue(CLOTH, true));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, .8f, 1);
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty() || !state.getValue(CLOTH))
                return super.useWithoutItem(state, level, pos, player, hit);
            if (!level.isClientSide()) {
                level.setBlockAndUpdate(pos, state.setValue(CLOTH, false));
                player.getInventory().placeItemBackInInventory(new ItemStack(TABLECLOTH.get()));
                level.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, .8f, 1);
            }
            return InteractionResult.SUCCESS;
        }
    }
}

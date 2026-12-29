package dev.rafaelhofstatter.passatempos;

import java.util.List;
import java.util.Map;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** Decorations that only the order board hands out, in unlocking order. */
class Prize extends Rural.Facing {
    static final DeferredBlock<Wall> GARLAND = Rural.BLOCKS.registerBlock("harvest_garland", Wall::new);
    static final DeferredBlock<Prize> LANTERN = Rural.BLOCKS.registerBlock("garden_lantern",
        p -> new Prize(p.lightLevel(s -> 15), Block.box(4,0,4,12,16,12)));
    static final DeferredBlock<Prize> BATH = Rural.BLOCKS.registerBlock("bird_bath",
        p -> new Prize(p.sound(SoundType.STONE), Block.box(2,0,2,14,14,14)));
    static final DeferredBlock<Prize> PUMPKIN = Rural.BLOCKS.registerBlock("prize_pumpkin",
        p -> new Prize(p, Block.box(1,0,1,15,15,15)));
    static final DeferredBlock<Vane> VANE = Rural.BLOCKS.registerBlock("rooster_vane", Vane::new);
    static final List<DeferredBlock<? extends Block>> ALL = List.of(GARLAND, LANTERN, BATH, PUMPKIN, VANE);

    /** Loads the block registrations above. */
    static void init() {}

    private final VoxelShape shape;
    Prize(Properties p, VoxelShape shape) {
        super(p);
        this.shape = shape;
    }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext ctx) { return shape; }

    /** The rooster can be turned by hand. */
    static final class Vane extends Prize {
        Vane(Properties p) { super(p, Block.box(5,0,5,11,16,11)); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
            if (!level.isClientSide()) level.setBlockAndUpdate(pos, s.setValue(HORIZONTAL_FACING, s.getValue(HORIZONTAL_FACING).getClockWise()));
            return InteractionResult.SUCCESS;
        }
    }

    static final class Wall extends Rural.Facing {
        private final Map<Direction, VoxelShape> shapes;
        Wall(Properties p) { this(p, Block.box(1, 1, 12, 15, 15, 16)); }
        Wall(Properties p, VoxelShape north) {
            super(p.noCollision());
            shapes = Shapes.rotateHorizontal(north);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            var face = ctx.getClickedFace();
            if (!face.getAxis().isHorizontal()) return null;
            var state = defaultBlockState().setValue(HORIZONTAL_FACING, face);
            return canSurvive(state, ctx.getLevel(), ctx.getClickedPos()) ? state : null;
        }
        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return !level.getBlockState(pos.relative(state.getValue(HORIZONTAL_FACING).getOpposite())).canBeReplaced();
        }
        @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                Direction side, BlockPos other, BlockState neighbor, RandomSource random) {
            return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
        }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext ctx) {
            return shapes.get(s.getValue(HORIZONTAL_FACING));
        }
    }
}

package dev.rafaelhofstatter.passatempos;

import java.util.Map;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public final class WallCalendar extends Block {
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(1, 0, 14, 15, 16, 16));

    WallCalendar(Properties p) {
        super(p.strength(0.6f).sound(SoundType.WOOD).noOcclusion().noCollision());
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var face = context.getClickedFace();
        return face.getAxis().isHorizontal() ? defaultBlockState().setValue(HORIZONTAL_FACING, face) : null;
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(HORIZONTAL_FACING));
    }

    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return WallTorchBlock.canSurvive(level, pos, state.getValue(HORIZONTAL_FACING));
    }

    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos other, BlockState neighbor, RandomSource random) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) player.openMenu(new SimpleMenuProvider((id, inv, owner) ->
            new Menu(id, ContainerLevelAccess.create(level, pos)), getName()));
        return InteractionResult.SUCCESS;
    }

    static final class Menu extends AbstractContainerMenu {
        private final ContainerLevelAccess access;

        Menu(int id, ContainerLevelAccess access) {
            super(SeedShop.CALENDAR_MENU.get(), id);
            this.access = access;
        }

        @Override public boolean stillValid(Player player) {
            return stillValid(access, player, SeedShop.CALENDAR.get());
        }

        @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    }
}

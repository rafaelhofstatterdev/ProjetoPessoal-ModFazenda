package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.*;

public final class RoofPanel extends TransparentBlock {
    enum Profile implements StringRepresentable {
        WINDOW, LOW, HIGH, RIDGE, LOW_END, HIGH_END, RIDGE_END;
        public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    static final EnumProperty<Profile> PROFILE = EnumProperty.create("profile", Profile.class);

    RoofPanel(Properties p) {
        this(p, SoundType.GLASS);
    }

    RoofPanel(Properties p, SoundType sound) {
        super(p.strength(0.6f).noOcclusion().sound(sound));
        registerDefaultState(defaultBlockState().setValue(PROFILE, Profile.WINDOW).setValue(Greenhouse.INWARD, Direction.NORTH));
    }

    static BlockState roof(int x, int z, Direction inward) {
        boolean end = z == 0 || z == 12;
        Profile profile = x == 0 ? (end ? Profile.RIDGE_END : Profile.RIDGE)
            : x % 2 == 0 ? (end ? Profile.LOW_END : Profile.LOW) : (end ? Profile.HIGH_END : Profile.HIGH);
        return Greenhouse.PANEL.get().defaultBlockState().setValue(PROFILE, profile)
            .setValue(Greenhouse.INWARD, x < 0 ? inward : inward.getOpposite());
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PROFILE, Greenhouse.INWARD);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return Greenhouse.replacement(ctx, this);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(PROFILE)) {
            case WINDOW -> Shapes.block();
            case LOW, LOW_END -> Block.box(0, 0, 0, 16, 9, 16);
            case HIGH -> Block.box(0, 7, 0, 16, 16, 16);
            case HIGH_END -> Shapes.block();
            case RIDGE, RIDGE_END -> {
                // The odd-width coop reaches the ridge half a block above the last course.
                if (!state.is(Greenhouse.TILE.get())) yield Block.box(0, 0, 0, 16, 6, 16);
                yield Block.box(0, state.getValue(PROFILE) == Profile.RIDGE_END ? 0 : 8, 0, 16, 14, 16);
            }
        };
    }
}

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
        WINDOW, SLOPE, END, EDGE, RIDGE, CAP;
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

    static BlockState roof(int x, int z, int radius, Direction inward) {
        boolean edge = z==-1 || z==2*radius+1;
        boolean end = z==0 || z==2*radius;
        Profile profile = x==0 ? (edge ? Profile.CAP : Profile.RIDGE)
            : edge ? Profile.EDGE : end && Math.abs(x)<=radius ? Profile.END : Profile.SLOPE;
        return (radius==3 ? Greenhouse.TILE : Greenhouse.PANEL).get().defaultBlockState()
            .setValue(PROFILE,profile).setValue(Greenhouse.INWARD,x<0 ? inward : inward.getOpposite());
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
            case SLOPE, END, EDGE -> Shapes.block();
            case RIDGE, CAP -> Block.box(0,0,0,16,9,16);
        };
    }
}

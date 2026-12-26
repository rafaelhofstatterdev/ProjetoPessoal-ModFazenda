package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.*;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.*;

final class AlpineBeam extends Block {
    enum Form implements StringRepresentable {
        POST, STONE, WALL, LINTEL, LEFT, RIGHT, FLOWERS, LAMP, LOGS, RAMP, DECK, RAIL, CANOPY, STRUT, HORSESHOE, SHEAF, STRAW, SILO_WALL, SILO_CAP, ROUND_LEFT, ROUND_RIGHT, CAP_LEFT, CAP_RIGHT;
        public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    static final EnumProperty<Form> FORM = EnumProperty.create("form", Form.class);

    AlpineBeam(Properties p) {
        super(p.strength(2).sound(SoundType.WOOD).noOcclusion()
            .lightLevel(s -> s.getValue(FORM) == Form.LAMP ? 14 : 0));
        registerDefaultState(stateDefinition.any().setValue(FORM, Form.POST).setValue(Greenhouse.INWARD, Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORM, Greenhouse.INWARD);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return Greenhouse.replacement(ctx, this);
    }
    static BlockState of(Form form, Direction dir) {
        return Greenhouse.BEAM.get().defaultBlockState().setValue(FORM, form).setValue(Greenhouse.INWARD, dir);
    }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (s.getValue(FORM)) {
            case STRAW -> Block.box(0,0,0,16,4,16);
            case DECK -> Block.box(0,0,0,16,6,16);
            case RAMP -> Block.box(0,0,0,16,3,16);
            case RAIL -> Block.box(0,0,0,16,12,16);
            case LAMP -> Block.box(4,1,4,12,16,12);
            case CANOPY -> Block.box(0,0,0,16,5,16);
            case STRUT -> Block.box(3,0,3,13,16,13);
            default -> Shapes.block();
        };
    }
    @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return s.getValue(FORM) == Form.RAMP ? Shapes.empty() : getShape(s,level,pos,ctx);
    }
}

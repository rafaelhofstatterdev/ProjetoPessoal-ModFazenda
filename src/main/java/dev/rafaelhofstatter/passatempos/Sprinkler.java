package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class Sprinkler extends Block {
    private static final VoxelShape SHAPE = Block.column(10, 0, 14);
    private static final int INTERVAL = 40;

    Sprinkler(Properties properties) {
        super(properties.strength(1.5f).sound(SoundType.COPPER).noOcclusion());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return Irrigation.isSource(ctx.getLevel().getBlockState(ctx.getClickedPos().below()))
            ? defaultBlockState() : null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        if (!level.isClientSide() && !oldState.is(this)) level.scheduleTick(pos, this, 1);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        var source = pos.below();
        if (Irrigation.isSource(level.getBlockState(source))) {
            Irrigation.water(level, source, Irrigation.SPRINKLER_RADIUS, null);
            level.blockEvent(pos, this, 1, 0);
        }
        level.scheduleTick(pos, this, INTERVAL);
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int event, int data) {
        if (event != 1) return super.triggerEvent(state, level, pos, event, data);
        // Send one block event per cycle. The client draws the spray locally.
        if (level.isClientSide()) {
            for (int i = 0; i < 24; i++) {
                double angle = i * Math.PI / 12;
                double speed = 0.12 + level.getRandom().nextDouble() * 0.31;
                level.addParticle(ParticleTypes.SPLASH, pos.getX()+0.5, pos.getY()+0.9, pos.getZ()+0.5,
                    Math.cos(angle)*speed, 0, Math.sin(angle)*speed);
            }
        }
        return true;
    }
}

package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

class Bench extends Rural.Facing {
    Bench(Properties p) { super(p); }
    double height() { return .5; }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(HORIZONTAL_FACING).getStepX() == 0
            ? box(0,0,3,16,8,13) : box(3,0,0,13,8,16);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isPassenger() || player.isSpectator()) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            if (!level.noCollision(player, new AABB(pos).move(0,.5,0).inflate(-.05,0,-.05))
                || !level.getEntitiesOfClass(Seat.class, new AABB(pos)).isEmpty()) return InteractionResult.FAIL;
            Seat seat = new Seat(Rural.SEAT.get(), level);
            seat.setPos(pos.getX()+.5, pos.getY()+height(), pos.getZ()+.5);
            if (server.addFreshEntity(seat) && !player.startRiding(seat)) seat.discard();
        }
        return InteractionResult.SUCCESS;
    }

    // Minecraft requires a serializable mount. Discard empty seats even after a world reload.
    static final class Seat extends Entity {
        Seat(EntityType<Seat> type, Level level) {
            super(type, level);
            noPhysics = true;
            setInvisible(true);
        }
        @Override public void tick() {
            super.tick();
            if (!level().isClientSide() && (!isVehicle() || !(level().getBlockState(blockPosition()).getBlock() instanceof Bench))) {
                ejectPassengers();
                discard();
            }
        }
        @Override public Vec3 getPassengerRidingPosition(Entity passenger) { return position(); }
        @Override public Vec3 getDismountLocationForPassenger(LivingEntity passenger) { return position(); }
        @Override protected void defineSynchedData(SynchedEntityData.Builder data) {}
        @Override protected void readAdditionalSaveData(ValueInput input) {}
        @Override protected void addAdditionalSaveData(ValueOutput output) {}
        @Override public boolean hurtServer(ServerLevel l, DamageSource source, float damage) { return false; }
    }
}

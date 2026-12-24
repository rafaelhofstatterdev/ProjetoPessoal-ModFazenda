package dev.rafaelhofstatter.passatempos.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import dev.rafaelhofstatter.passatempos.Seasons;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.rafaelhofstatter.passatempos.Dressing;
import dev.rafaelhofstatter.passatempos.Greenhouse;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import dev.rafaelhofstatter.passatempos.CropQuality;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CropBlock.class)
abstract class CropBlockMixin {
    @Inject(method = "createBlockStateDefinition", at = @At("TAIL"))
    private void passatempos$define(StateDefinition.Builder<Block, BlockState> builder, CallbackInfo ci) {
        // Block registry constants are still being constructed here.
        switch (((Block)(Object)this).getDescriptionId()) {
            case "block.minecraft.wheat", "block.minecraft.carrots", "block.minecraft.potatoes" ->
                builder.add(CropQuality.PROPERTY);
        }
    }

    @Inject(method = "isValidBonemealTarget", at = @At("HEAD"), cancellable = true)
    private void passatempos$checkSeason(LevelReader level, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> ci) {
        if (level instanceof ServerLevel server && Seasons.paused(state, server, pos)) ci.setReturnValue(false);
    }

    @Inject(method = "growCrops", at = @At("HEAD"), cancellable = true)
    private void passatempos$pauseGrowth(Level level, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (level instanceof ServerLevel server && Seasons.paused(state, server, pos)) ci.cancel();
    }

    // Repeat the normal light, soil and NeoForge checks for each growth attempt.
    @WrapMethod(method = "randomTick")
    private void passatempos$naturalGrowth(BlockState state, ServerLevel level, BlockPos pos,
                                            RandomSource random, Operation<Void> original) {
        if (Seasons.paused(state, level, pos)) return;
        int attempts = state.hasProperty(CropQuality.PROPERTY)
            ? state.getValue(CropQuality.PROPERTY).getMultiplier() : 1;
        if (state.hasProperty(CropQuality.PROPERTY)) {
            attempts = Dressing.growth(attempts, level, pos, random);
            attempts = Greenhouse.growth(level, pos, attempts, random);
        }
        original.call(state, level, pos, random);
        for (int i = 1; i < attempts; i++) {
            BlockState current = level.getBlockState(pos);
            if (current.getBlock() != state.getBlock() || ((CropBlock) current.getBlock()).isMaxAge(current)) break;
            original.call(current, level, pos, random);
        }
    }

    @ModifyExpressionValue(method = "growCrops", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/CropBlock;getBonemealAgeIncrease(Lnet/minecraft/world/level/Level;)I"))
    private int passatempos$boneMeal(int increase, @Local(argsOnly = true) BlockState state,
            @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        return state.hasProperty(CropQuality.PROPERTY)
            ? Dressing.growth(increase * state.getValue(CropQuality.PROPERTY).getMultiplier(), level, pos, level.getRandom())
            : increase;
    }

    @ModifyExpressionValue(method = "getCloneItemStack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/CropBlock;getBaseSeedId()Lnet/minecraft/world/level/ItemLike;"))
    private net.minecraft.world.level.ItemLike passatempos$pickSeed(net.minecraft.world.level.ItemLike item,
            @Local(argsOnly = true) BlockState state) {
        return state.hasProperty(CropQuality.PROPERTY) ? CropQuality.seedFor(state) : item;
    }

    // Both growth paths rebuild the state from the default, losing extra properties.
    @ModifyExpressionValue(method = {"randomTick", "growCrops"}, require = 2,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/CropBlock;getStateForAge(I)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState passatempos$grow(BlockState next, @Local(argsOnly = true) BlockState previous) {
        var facing = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
        if (previous.hasProperty(facing) && next.hasProperty(facing))
            next = next.setValue(facing, previous.getValue(facing));
        return previous.hasProperty(CropQuality.PROPERTY)
            ? next.setValue(CropQuality.PROPERTY, previous.getValue(CropQuality.PROPERTY)) : next;
    }
}

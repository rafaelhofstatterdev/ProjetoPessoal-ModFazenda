package dev.rafaelhofstatter.passatempos.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import dev.rafaelhofstatter.passatempos.WheatQuality;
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
        // Blocks.WHEAT is still being constructed here.
        if ("block.minecraft.wheat".equals(((Block)(Object)this).getDescriptionId())) {
            builder.add(WheatQuality.PROPERTY);
        }
    }

    // Repeat the normal light, soil and NeoForge checks for each growth attempt.
    @WrapMethod(method = "randomTick")
    private void passatempos$naturalGrowth(BlockState state, ServerLevel level, BlockPos pos,
                                            RandomSource random, Operation<Void> original) {
        int attempts = state.hasProperty(WheatQuality.PROPERTY)
            ? state.getValue(WheatQuality.PROPERTY).getMultiplier() : 1;
        original.call(state, level, pos, random);
        for (int i = 1; i < attempts; i++) {
            BlockState current = level.getBlockState(pos);
            if (current.getBlock() != state.getBlock() || current.getValue(CropBlock.AGE) >= CropBlock.MAX_AGE) break;
            original.call(current, level, pos, random);
        }
    }

    @ModifyExpressionValue(method = "growCrops", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/CropBlock;getBonemealAgeIncrease(Lnet/minecraft/world/level/Level;)I"))
    private int passatempos$boneMeal(int increase, @Local(argsOnly = true) BlockState state) {
        return state.hasProperty(WheatQuality.PROPERTY)
            ? increase * state.getValue(WheatQuality.PROPERTY).getMultiplier() : increase;
    }

    // Both growth paths rebuild the state from the default, losing extra properties.
    @ModifyExpressionValue(method = {"randomTick", "growCrops"}, require = 2,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/CropBlock;getStateForAge(I)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState passatempos$grow(BlockState next, @Local(argsOnly = true) BlockState previous) {
        return previous.hasProperty(WheatQuality.PROPERTY)
            ? next.setValue(WheatQuality.PROPERTY, previous.getValue(WheatQuality.PROPERTY)) : next;
    }
}

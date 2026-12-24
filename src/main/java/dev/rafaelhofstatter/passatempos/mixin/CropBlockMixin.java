package dev.rafaelhofstatter.passatempos.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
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

    // Both growth paths rebuild the state from the default, losing extra properties.
    @ModifyExpressionValue(method = {"randomTick", "growCrops"}, require = 2,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/CropBlock;getStateForAge(I)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState passatempos$grow(BlockState next, @Local(argsOnly = true) BlockState previous) {
        return previous.hasProperty(WheatQuality.PROPERTY)
            ? next.setValue(WheatQuality.PROPERTY, previous.getValue(WheatQuality.PROPERTY)) : next;
    }
}

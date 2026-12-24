package dev.rafaelhofstatter.passatempos.mixin;

import dev.rafaelhofstatter.passatempos.CropQuality;
import net.minecraft.world.level.block.BeetrootBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeetrootBlock.class)
abstract class BeetrootBlockMixin {
    // Beetroot declares its own age property without calling CropBlock.
    @Inject(method = "createBlockStateDefinition", at = @At("TAIL"))
    private void passatempos$define(StateDefinition.Builder<Block, BlockState> builder, CallbackInfo ci) {
        builder.add(CropQuality.PROPERTY);
    }
}

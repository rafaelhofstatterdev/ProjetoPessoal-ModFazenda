package dev.rafaelhofstatter.passatempos.mixin;

import dev.rafaelhofstatter.passatempos.Dressing;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FarmlandBlock.class)
abstract class FarmlandMixin {
    @Inject(method = "createBlockStateDefinition", at = @At("TAIL"))
    private void passatempos$soil(StateDefinition.Builder<Block, BlockState> builder, CallbackInfo ci) {
        builder.add(Dressing.SOIL);
    }
}

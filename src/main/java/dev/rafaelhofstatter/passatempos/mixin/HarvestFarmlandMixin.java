package dev.rafaelhofstatter.passatempos.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.rafaelhofstatter.passatempos.CropQuality;
import net.minecraft.world.entity.ai.behavior.HarvestFarmland;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HarvestFarmland.class)
abstract class HarvestFarmlandMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/Block;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState passatempos$replant(BlockState state, @Local ItemStack seed) {
        if (state.is(net.minecraft.world.level.block.Blocks.PUMPKIN_STEM))
            state = dev.rafaelhofstatter.passatempos.Garden.PUMPKIN.get().defaultBlockState();
        return state.hasProperty(CropQuality.PROPERTY) ? CropQuality.plant(state, seed) : state;
    }
}

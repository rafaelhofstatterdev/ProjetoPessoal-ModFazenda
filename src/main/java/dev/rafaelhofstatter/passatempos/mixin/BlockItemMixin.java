package dev.rafaelhofstatter.passatempos.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.rafaelhofstatter.passatempos.CropQuality;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockItem.class)
abstract class BlockItemMixin {
    @ModifyReturnValue(method = "getPlacementState", at = @At("RETURN"))
    private BlockState passatempos$plant(BlockState state, BlockPlaceContext context) {
        if (state != null && state.is(net.minecraft.world.level.block.Blocks.SUGAR_CANE)) return null;
        if (state != null && state.is(net.minecraft.world.level.block.Blocks.PUMPKIN_STEM))
            state = dev.rafaelhofstatter.passatempos.Garden.PUMPKIN.get().defaultBlockState();
        if (state == null || !state.hasProperty(CropQuality.PROPERTY)) return state;
        var stack = context.getItemInHand();
        return stack.getItem() == CropQuality.seedFor(state) ? CropQuality.plant(state, stack) : null;
    }
}

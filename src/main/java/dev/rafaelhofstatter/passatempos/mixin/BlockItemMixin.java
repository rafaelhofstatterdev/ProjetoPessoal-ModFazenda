package dev.rafaelhofstatter.passatempos.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.rafaelhofstatter.passatempos.WheatQuality;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockItem.class)
abstract class BlockItemMixin {
    @ModifyReturnValue(method = "getPlacementState", at = @At("RETURN"))
    private BlockState passatempos$plant(BlockState state, BlockPlaceContext context) {
        return state != null && state.hasProperty(WheatQuality.PROPERTY)
            ? WheatQuality.plant(state, context.getItemInHand()) : state;
    }
}

package dev.rafaelhofstatter.passatempos.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.rafaelhofstatter.passatempos.SeasonalVisuals;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ColorResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientLevel.class)
abstract class SeasonTintMixin {
    @ModifyReturnValue(method = "calculateBlockTint", at = @At("RETURN"))
    private int passatempos$tint(int original, BlockPos pos, ColorResolver resolver) {
        return SeasonalVisuals.tint((ClientLevel)(Object)this, pos, resolver, original);
    }
}

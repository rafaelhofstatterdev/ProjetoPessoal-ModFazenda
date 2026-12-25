package dev.rafaelhofstatter.passatempos.mixin;

import dev.rafaelhofstatter.passatempos.Livestock;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin({AbstractCow.class,Goat.class})
abstract class MilkMixin {
    @ModifyArg(method="mobInteract", at=@At(value="INVOKE", target="Lnet/minecraft/world/item/ItemUtils;createFilledResult(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;"), index=2)
    private ItemStack passatempos$milk(ItemStack milk) {
        return Livestock.grade((Entity)(Object)this,milk);
    }
}

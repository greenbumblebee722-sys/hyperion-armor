package com.hyperion.mixin;

import com.hyperion.Armor;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.inventory.ShulkerBoxSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// shulker slots are blocked too, so the pieces can't be smuggled into an ender chest
@Mixin({Slot.class, ShulkerBoxSlot.class})
public class EnderSlotMixin {
    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void hyperion$block(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Slot slot = (Slot) (Object) this;
        if (Armor.isHyperion(stack)
                && (slot.container instanceof PlayerEnderChestContainer || slot instanceof ShulkerBoxSlot)) {
            cir.setReturnValue(false);
        }
    }
}

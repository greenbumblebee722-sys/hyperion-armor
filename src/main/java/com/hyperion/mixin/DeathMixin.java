package com.hyperion.mixin;

import com.hyperion.Armor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public class DeathMixin {
    // drops the artifacts even when keepInventory is on
    @Inject(method = "die", at = @At("HEAD"))
    private void hyperion$drop(DamageSource source, CallbackInfo ci) {
        ServerPlayer p = (ServerPlayer) (Object) this;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (Armor.isHyperion(s)) {
                p.getInventory().setItem(i, ItemStack.EMPTY);
                p.drop(s, true, false);
            }
        }
    }
}

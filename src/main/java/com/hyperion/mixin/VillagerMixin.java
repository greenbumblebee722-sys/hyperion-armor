package com.hyperion.mixin;

import com.hyperion.Armor;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
public class VillagerMixin {
    @Inject(method = "updateSpecialPrices", at = @At("TAIL"))
    private void hyperion$oneEmerald(Player player, CallbackInfo ci) {
        if (!Armor.HELMET.worn(player)) return;
        for (MerchantOffer offer : ((Villager) (Object) this).getOffers()) {
            if (offer.getBaseCostA().is(Items.EMERALD)) offer.addToSpecialPriceDiff(-1000);
        }
    }
}

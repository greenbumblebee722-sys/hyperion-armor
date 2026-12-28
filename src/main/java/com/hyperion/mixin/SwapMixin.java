package com.hyperion.mixin;

import com.hyperion.Abilities;
import com.hyperion.Armor;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public class SwapMixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "handlePlayerAction", at = @At("HEAD"), cancellable = true)
    private void hyperion$flare(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        // HEAD also runs on the network thread; only act on the server thread
        if (!player.level().getServer().isSameThread()) return;
        if (packet.getAction() == ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND
                && player.isShiftKeyDown() && !player.isSpectator() && Armor.fullSet(player)) {
            Abilities.solarFlare(player);
            ci.cancel();
        }
    }
}

package de.touchdeck.mc.mixin;

import de.touchdeck.mc.TouchDeckClient;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only notes when the server sends its time (for the TPS estimate). */
@Mixin(ClientPacketListener.class)
public class TimeMixin {
    @Inject(method = "handleSetTime", at = @At("RETURN"))
    private void touchdeck$time(ClientboundSetTimePacket packet, CallbackInfo ci) {
        TouchDeckClient.onServerTime();
    }
}

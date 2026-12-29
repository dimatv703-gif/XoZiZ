package su.catlean.mixins.addon;

import dev.dimatv703.zizaclient.addon.DerpModule;
import dev.dimatv703.zizaclient.addon.AuraZModule;

import dev.dimatv703.zizaclient.addon.DerpModule;
import dev.dimatv703.zizaclient.addon.AuraZModule;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerDerpMixin {
    @Shadow private float yRotLast;
    @Shadow private float xRotLast;

    // Make vanilla's sendPosition detect a rotation change when AuraZ has a
    // silent angle queued. The getter redirects below then supply the spoofed
    // angles to the actual movement packet; vanilla restores its last-angle
    // bookkeeping to those same spoofed values at the end of sendPosition.
    // The player's real yRot/xRot (and therefore the local camera) are untouched.
    @Inject(method = "sendPosition", at = @At("HEAD"))
    private void clicktp$forceRotationPacket(CallbackInfo ci) {
        Float auraYaw = AuraZModule.packetYawOrNull();
        Float auraPitch = AuraZModule.packetPitchOrNull();
        if (auraYaw != null && auraPitch != null) {
            this.yRotLast = auraYaw + 1.0F;
            this.xRotLast = auraPitch + 1.0F;
        }
    }

    @Redirect(
        method = {"sendPosition", "tick"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getYRot()F"
        )
    )
    private float clicktp$spoofYaw(LocalPlayer player) {
        Float auraYaw = AuraZModule.packetYawOrNull();
        if (auraYaw != null) return auraYaw;
        return DerpModule.enabledForPackets ? DerpModule.spoofYaw : player.getYRot();
    }

    @Redirect(
        method = {"sendPosition", "tick"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getXRot()F"
        )
    )
    private float clicktp$spoofPitch(LocalPlayer player) {
        Float auraPitch = AuraZModule.packetPitchOrNull();
        if (auraPitch != null) return auraPitch;
        return DerpModule.enabledForPackets ? DerpModule.spoofPitch : player.getXRot();
    }

    @Inject(method = "sendPosition", at = @At("RETURN"))
    private void clicktp$attackAfterRotationPacket(CallbackInfo ci) {
        AuraZModule.onMovementPacketSent();
    }
}

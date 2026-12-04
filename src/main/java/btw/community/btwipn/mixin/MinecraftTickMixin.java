package btw.community.btwipn.mixin;

import btw.community.btwipn.BtwIpnClientMod;
import net.minecraft.src.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drives ClickActionQueue on every client tick (Minecraft.runTick).
 */
@Mixin(Minecraft.class)
public abstract class MinecraftTickMixin {

    @Inject(method = "runTick", at = @At("TAIL"))
    private void btwipn$onClientTick(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        BtwIpnClientMod.getQueue().onClientTick(mc);
        BtwIpnClientMod.getAutoRefill().onClientTick(mc);
    }
}

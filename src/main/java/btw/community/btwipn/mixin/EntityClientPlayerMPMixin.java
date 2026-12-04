package btw.community.btwipn.mixin;

import btw.community.btwipn.BtwIpnClientMod;
import net.minecraft.src.EntityClientPlayerMP;
import net.minecraft.src.EntityItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Intercepts manual Q / Ctrl+Q item drops so Auto-Refill never triggers after dropping an item.
 */
@Mixin(EntityClientPlayerMP.class)
public abstract class EntityClientPlayerMPMixin {

    @Inject(method = "dropOneItem", at = @At("HEAD"))
    private void btwipn$onDropOneItem(boolean dropFullStack, CallbackInfoReturnable<EntityItem> cir) {
        BtwIpnClientMod.getAutoRefill().onPlayerDropItem();
    }
}

package btw.community.btwipn.mixin;

import btw.community.btwipn.ui.InventoryOverlayController;
import net.minecraft.src.GuiContainer;
import net.minecraft.src.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Injects compact inventory action buttons, locked-slot visuals, tooltips, and safe click handling
 * into GuiContainer without hardcoding screen coordinates or mutating ItemStack arrays directly.
 */
@Mixin(GuiContainer.class)
public abstract class GuiContainerMixin extends GuiScreen {

    @Inject(
            method = "drawScreen",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/src/GuiContainer;drawGuiContainerForegroundLayer(II)V",
                    shift = At.Shift.AFTER
            )
    )
    private void btwipn$drawForegroundOverlay(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        InventoryOverlayController.renderForegroundOverlay((GuiContainer) (Object) this, this.mc, mouseX, mouseY);
    }

    @Inject(method = "drawScreen", at = @At("TAIL"))
    private void btwipn$drawButtonTooltips(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        InventoryOverlayController.renderButtonTooltips((GuiContainer) (Object) this, this.mc, mouseX, mouseY);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void btwipn$onMouseClicked(int mouseX, int mouseY, int mouseButton, CallbackInfo ci) {
        if (InventoryOverlayController.handleMouseClicked((GuiContainer) (Object) this, this.mc, mouseX, mouseY, mouseButton)) {
            ci.cancel();
        }
    }

    @Inject(method = "onGuiClosed", at = @At("HEAD"))
    private void btwipn$onGuiClosed(CallbackInfo ci) {
        InventoryOverlayController.onGuiClosed();
    }
}

package pl.kopia.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kopia.HudText;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void kopia$startReading(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        HudText.start();
    }

    @Inject(
            method = "renderOverlayMessage(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
            at = @At("HEAD")
    )
    private void kopia$beginActionBar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        HudText.beginActionBar();
    }

    @Inject(
            method = "renderOverlayMessage(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
            at = @At("RETURN")
    )
    private void kopia$endActionBar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        HudText.endActionBar();
    }
}

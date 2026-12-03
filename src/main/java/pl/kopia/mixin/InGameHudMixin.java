package pl.kopia.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kopia.HudText;
import pl.kopia.ScreenCopy;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void kopia$startReading(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        ScreenCopy.captureBeforeHud(context);
        HudText.start();
    }

    @Inject(
            method = "renderTitleAndSubtitle(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
            at = @At("HEAD")
    )
    private void kopia$captureBeforeTitleSubtitle(DrawContext context, RenderTickCounter tickCounter,
                                                  CallbackInfo ci) {
        ScreenCopy.captureBeforeTitleSubtitle(context);
    }
}

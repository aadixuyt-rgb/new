package pl.kopia.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.player.PlayerEntity;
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
        ScreenCopy.beginHudFrame();
        ScreenCopy.captureBeforeHud(context);
        HudText.start();
    }

    @Inject(
            method = "renderArmor(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/entity/player/PlayerEntity;IIII)V",
            at = @At("HEAD")
    )
    private static void kopia$beginArmorMask(DrawContext context, PlayerEntity player,
                                             int first, int second, int third, int fourth,
                                             CallbackInfo ci) {
        ScreenCopy.beginHudMaskRecording();
    }

    @Inject(
            method = "renderArmor(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/entity/player/PlayerEntity;IIII)V",
            at = @At("RETURN")
    )
    private static void kopia$endArmorMask(DrawContext context, PlayerEntity player,
                                           int first, int second, int third, int fourth,
                                           CallbackInfo ci) {
        ScreenCopy.endHudMaskRecording();
    }

    @Inject(
            method = "renderHealthBar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/entity/player/PlayerEntity;IIIIFIIIZ)V",
            at = @At("HEAD")
    )
    private void kopia$beginHealthMask(DrawContext context, PlayerEntity player,
                                       int x, int y, int lines, int regeneratingHeartIndex,
                                       float maxHealth, int lastHealth, int health,
                                       int absorption, boolean blinking, CallbackInfo ci) {
        ScreenCopy.beginHudMaskRecording();
    }

    @Inject(
            method = "renderHealthBar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/entity/player/PlayerEntity;IIIIFIIIZ)V",
            at = @At("RETURN")
    )
    private void kopia$endHealthMask(DrawContext context, PlayerEntity player,
                                     int x, int y, int lines, int regeneratingHeartIndex,
                                     float maxHealth, int lastHealth, int health,
                                     int absorption, boolean blinking, CallbackInfo ci) {
        ScreenCopy.endHudMaskRecording();
    }

    @Inject(
            method = "drawHeart(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/gui/hud/InGameHud$HeartType;IIZZZ)V",
            at = @At("HEAD")
    )
    private void kopia$recordHeart(DrawContext context, InGameHud.HeartType type,
                                   int x, int y, boolean hardcore, boolean blinking,
                                   boolean half, CallbackInfo ci) {
        ScreenCopy.recordHudMask(x, y, 9, 9);
    }

    @Inject(
            method = "renderExperienceLevel(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
            at = @At("HEAD")
    )
    private void kopia$beginLevelMask(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        ScreenCopy.beginHudMaskRecording();
    }

    @Inject(
            method = "renderExperienceLevel(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
            at = @At("RETURN")
    )
    private void kopia$endLevelMask(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        ScreenCopy.endHudMaskRecording();
    }

    @Inject(
            method = "renderHeldItemTooltip(Lnet/minecraft/client/gui/DrawContext;)V",
            at = @At("HEAD")
    )
    private void kopia$beginItemNameMask(DrawContext context, CallbackInfo ci) {
        ScreenCopy.beginHudMaskRecording();
    }

    @Inject(
            method = "renderHeldItemTooltip(Lnet/minecraft/client/gui/DrawContext;)V",
            at = @At("RETURN")
    )
    private void kopia$endItemNameMask(DrawContext context, CallbackInfo ci) {
        ScreenCopy.endHudMaskRecording();
    }
}

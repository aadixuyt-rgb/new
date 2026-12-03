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

    // Rejestrujemy wyłącznie tekstury rysowane podczas renderowania pancerza.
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

    // Rejestrujemy wyłącznie rzędy serc rysowane przez metodę paska zdrowia.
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

    // Ukrywamy pasek glodu tylko w kopii ekranu.
    @Inject(
            method = "renderFood(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/entity/player/PlayerEntity;II)V",
            at = @At("HEAD")
    )
    private void kopia$beginFoodMask(DrawContext context, PlayerEntity player,
                                     int top, int right, CallbackInfo ci) {
        ScreenCopy.beginHudMaskRecording();
    }

    @Inject(
            method = "renderFood(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/entity/player/PlayerEntity;II)V",
            at = @At("RETURN")
    )
    private void kopia$endFoodMask(DrawContext context, PlayerEntity player,
                                   int top, int right, CallbackInfo ci) {
        ScreenCopy.endHudMaskRecording();
    }

    // Ukrywamy wyłącznie nazwę przedmiotu pokazywaną po zmianie trzymanego itemu.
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

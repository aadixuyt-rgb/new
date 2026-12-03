package pl.kopia.mixin;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kopia.HudText;
import pl.kopia.ScreenCopy;

import java.util.function.Function;

@Mixin(DrawContext.class)
public abstract class DrawContextMixin {
    @Inject(
            method = "drawTextWithBackground(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIII)I",
            at = @At("HEAD")
    )
    private void kopia$captureTextWithBackground(TextRenderer renderer, Text text, int x, int y,
                                                 int width, int color, CallbackInfoReturnable<Integer> cir) {
        if (text == null) return;
        OrderedText ordered = text.asOrderedText();
        int textX = x + (width - renderer.getWidth(ordered)) / 2;
        HudText.add((DrawContext) (Object) this, ordered, textX, y, color, true);
    }

    @Inject(
            method = "drawGuiTexture(Ljava/util/function/Function;Lnet/minecraft/util/Identifier;IIII)V",
            at = @At("HEAD")
    )
    private void kopia$recordGuiTexture(Function<Identifier, RenderLayer> renderLayers,
                                        Identifier sprite, int x, int y, int width, int height,
                                        CallbackInfo ci) {
        ScreenCopy.recordHudMask(x, y, width, height);
    }

    @Inject(
            method = "drawGuiTexture(Ljava/util/function/Function;Lnet/minecraft/util/Identifier;IIIII)V",
            at = @At("HEAD")
    )
    private void kopia$recordGuiTextureTinted(Function<Identifier, RenderLayer> renderLayers,
                                              Identifier sprite, int x, int y, int width, int height,
                                              int color, CallbackInfo ci) {
        ScreenCopy.recordHudMask(x, y, width, height);
    }

    @Inject(
            method = "drawGuiTexture(Ljava/util/function/Function;Lnet/minecraft/util/Identifier;IIIIIIII)V",
            at = @At("HEAD")
    )
    private void kopia$recordGuiTextureRegion(Function<Identifier, RenderLayer> renderLayers,
                                              Identifier sprite,
                                              int textureWidth, int textureHeight, int u, int v,
                                              int x, int y, int width, int height, CallbackInfo ci) {
        ScreenCopy.recordHudMask(x, y, width, height);
    }

    @Inject(
            method = "drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)I",
            at = @At("HEAD")
    )
    private void kopia$captureShadowString(TextRenderer renderer, String text, int x, int y,
                                           int color, CallbackInfoReturnable<Integer> cir) {
        captureString(renderer, text, x, y, color, true);
    }

    @Inject(
            method = "drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)I",
            at = @At("HEAD")
    )
    private void kopia$captureShadowText(TextRenderer renderer, Text text, int x, int y,
                                         int color, CallbackInfoReturnable<Integer> cir) {
        captureText(renderer, text, x, y, color, true);
    }

    @Inject(
            method = "drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;III)I",
            at = @At("HEAD")
    )
    private void kopia$captureShadowOrdered(TextRenderer renderer, OrderedText text, int x, int y,
                                            int color, CallbackInfoReturnable<Integer> cir) {
        captureOrdered(renderer, text, x, y, color, true);
    }

    @Inject(
            method = "drawText(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;IIIZ)I",
            at = @At("HEAD")
    )
    private void kopia$captureString(TextRenderer renderer, String text, int x, int y,
                                     int color, boolean shadow, CallbackInfoReturnable<Integer> cir) {
        captureString(renderer, text, x, y, color, shadow);
    }

    @Inject(
            method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I",
            at = @At("HEAD")
    )
    private void kopia$captureText(TextRenderer renderer, Text text, int x, int y,
                                   int color, boolean shadow, CallbackInfoReturnable<Integer> cir) {
        captureText(renderer, text, x, y, color, shadow);
    }

    @Inject(
            method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;IIIZ)I",
            at = @At("HEAD")
    )
    private void kopia$captureOrdered(TextRenderer renderer, OrderedText text, int x, int y,
                                      int color, boolean shadow, CallbackInfoReturnable<Integer> cir) {
        captureOrdered(renderer, text, x, y, color, shadow);
    }

    @Inject(
            method = "drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)V",
            at = @At("HEAD")
    )
    private void kopia$captureCenteredString(TextRenderer renderer, String text, int centerX, int y,
                                             int color, CallbackInfo ci) {
        if (text != null) captureString(renderer, text, centerX - renderer.getWidth(text) / 2,
                y, color, true);
    }

    @Inject(
            method = "drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)V",
            at = @At("HEAD")
    )
    private void kopia$captureCenteredText(TextRenderer renderer, Text text, int centerX, int y,
                                           int color, CallbackInfo ci) {
        if (text != null) captureText(renderer, text, centerX - renderer.getWidth(text) / 2,
                y, color, true);
    }

    @Inject(
            method = "drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;III)V",
            at = @At("HEAD")
    )
    private void kopia$captureCenteredOrdered(TextRenderer renderer, OrderedText text, int centerX, int y,
                                              int color, CallbackInfo ci) {
        if (text != null) captureOrdered(renderer, text, centerX - renderer.getWidth(text) / 2,
                y, color, true);
    }

    private void captureString(TextRenderer renderer, String text, int x, int y,
                               int color, boolean shadow) {
        if (text == null || text.isEmpty()) return;
        captureOrdered(renderer, Text.literal(text).asOrderedText(), x, y, color, shadow);
    }

    private void captureText(TextRenderer renderer, Text text, int x, int y,
                             int color, boolean shadow) {
        if (text != null) captureOrdered(renderer, text.asOrderedText(), x, y, color, shadow);
    }

    private void captureOrdered(TextRenderer renderer, OrderedText text, int x, int y,
                                int color, boolean shadow) {
        if (text != null) {
            HudText.add((DrawContext) (Object) this, text, x, y, color, shadow);
        }
    }
}

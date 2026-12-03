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
    private void kopia$readActionBar(TextRenderer renderer, Text text, int x, int y,
                                     int width, int color, CallbackInfoReturnable<Integer> cir) {
        if (text == null) return;

        if (HudText.isTargetActionBar(text)) {
            OrderedText ordered = text.asOrderedText();
            int textX = x + (width - renderer.getWidth(ordered)) / 2;
            HudText.add((DrawContext) (Object) this, ordered, textX, y, color, true);
        } else {
            // Pozostale komunikaty z tlem ukrywamy w kopii.
            ScreenCopy.recordHudTextMask(x, y - 1, width, renderer.fontHeight + 3);
        }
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
    private void kopia$recordShadowString(TextRenderer renderer, String text, int x, int y,
                                          int color, CallbackInfoReturnable<Integer> cir) {
        recordString(renderer, text, x, y);
    }

    @Inject(
            method = "drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)I",
            at = @At("HEAD")
    )
    private void kopia$recordShadowText(TextRenderer renderer, Text text, int x, int y,
                                        int color, CallbackInfoReturnable<Integer> cir) {
        if (text != null) recordText(renderer, text, x, y);
    }

    @Inject(
            method = "drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;III)I",
            at = @At("HEAD")
    )
    private void kopia$recordShadowOrdered(TextRenderer renderer, OrderedText text, int x, int y,
                                           int color, CallbackInfoReturnable<Integer> cir) {
        if (text != null) recordOrdered(renderer, text, x, y);
    }

    @Inject(
            method = "drawText(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;IIIZ)I",
            at = @At("HEAD")
    )
    private void kopia$recordString(TextRenderer renderer, String text, int x, int y,
                                    int color, boolean shadow, CallbackInfoReturnable<Integer> cir) {
        recordString(renderer, text, x, y);
    }

    @Inject(
            method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I",
            at = @At("HEAD")
    )
    private void kopia$recordText(TextRenderer renderer, Text text, int x, int y,
                                  int color, boolean shadow, CallbackInfoReturnable<Integer> cir) {
        if (text != null) recordText(renderer, text, x, y);
    }

    @Inject(
            method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;IIIZ)I",
            at = @At("HEAD")
    )
    private void kopia$recordOrdered(TextRenderer renderer, OrderedText text, int x, int y,
                                     int color, boolean shadow, CallbackInfoReturnable<Integer> cir) {
        if (text != null) recordOrdered(renderer, text, x, y);
    }

    @Inject(
            method = "drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)V",
            at = @At("HEAD")
    )
    private void kopia$recordCenteredString(TextRenderer renderer, String text, int centerX, int y,
                                            int color, CallbackInfo ci) {
        if (text != null) recordString(renderer, text, centerX - renderer.getWidth(text) / 2, y);
    }

    @Inject(
            method = "drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)V",
            at = @At("HEAD")
    )
    private void kopia$recordCenteredText(TextRenderer renderer, Text text, int centerX, int y,
                                          int color, CallbackInfo ci) {
        if (text != null) recordText(renderer, text, centerX - renderer.getWidth(text) / 2, y);
    }

    @Inject(
            method = "drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;III)V",
            at = @At("HEAD")
    )
    private void kopia$recordCenteredOrdered(TextRenderer renderer, OrderedText text, int centerX, int y,
                                             int color, CallbackInfo ci) {
        if (text != null) recordOrdered(renderer, text, centerX - renderer.getWidth(text) / 2, y);
    }

    private static void recordString(TextRenderer renderer, String text, int x, int y) {
        if (text != null && !text.isEmpty() && !HudText.isTargetActionBar(text)) {
            ScreenCopy.recordHudTextMask(x, y, renderer.getWidth(text), renderer.fontHeight + 2);
        }
    }

    private static void recordText(TextRenderer renderer, Text text, int x, int y) {
        if (text != null && !HudText.isTargetActionBar(text)) {
            ScreenCopy.recordHudTextMask(x, y, renderer.getWidth(text), renderer.fontHeight + 2);
        }
    }

    private static void recordOrdered(TextRenderer renderer, OrderedText text, int x, int y) {
        if (text != null && !HudText.isTargetActionBar(text)) {
            ScreenCopy.recordHudTextMask(x, y, renderer.getWidth(text), renderer.fontHeight + 2);
        }
    }
}

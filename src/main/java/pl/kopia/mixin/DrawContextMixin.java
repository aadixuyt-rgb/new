package pl.kopia.mixin;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kopia.HudText;

@Mixin(DrawContext.class)
public abstract class DrawContextMixin {
    @Inject(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;IIIZ)I", at = @At("HEAD"))
    private void kopia$readString(TextRenderer renderer, String text, int x, int y, int color,
                                  boolean shadow, CallbackInfoReturnable<Integer> cir) {
        if (text != null) {
            HudText.add((DrawContext) (Object) this,
                    OrderedText.styledForwardsVisitedString(text, Style.EMPTY), x, y, color, shadow);
        }
    }

    @Inject(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;IIIZ)I", at = @At("HEAD"))
    private void kopia$readOrdered(TextRenderer renderer, OrderedText text, int x, int y, int color,
                                   boolean shadow, CallbackInfoReturnable<Integer> cir) {
        HudText.add((DrawContext) (Object) this, text, x, y, color, shadow);
    }

    @Inject(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I", at = @At("HEAD"))
    private void kopia$readText(TextRenderer renderer, Text text, int x, int y, int color,
                                boolean shadow, CallbackInfoReturnable<Integer> cir) {
        if (text != null) HudText.add((DrawContext) (Object) this, text.asOrderedText(), x, y, color, shadow);
    }

    @Inject(method = "drawTextWithBackground(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIII)I", at = @At("HEAD"))
    private void kopia$readTextWithBackground(TextRenderer renderer, Text text, int x, int y,
                                              int width, int color, CallbackInfoReturnable<Integer> cir) {
        if (text != null) HudText.add((DrawContext) (Object) this, text.asOrderedText(), x, y, color, true);
    }
}

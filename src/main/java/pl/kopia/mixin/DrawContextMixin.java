package pl.kopia.mixin;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kopia.HudNumbers;

@Mixin(DrawContext.class)
public abstract class DrawContextMixin {
    @Inject(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;IIIZ)I", at = @At("HEAD"))
    private void kopia$readString(TextRenderer renderer, String text, int x, int y, int color,
                                  boolean shadow, CallbackInfoReturnable<Integer> cir) {
        if (text != null) {
            HudNumbers.add((DrawContext) (Object) this, renderer, Formatting.strip(text), x, y);
        }
    }

    @Inject(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;IIIZ)I", at = @At("HEAD"))
    private void kopia$readOrdered(TextRenderer renderer, OrderedText text, int x, int y, int color,
                                   boolean shadow, CallbackInfoReturnable<Integer> cir) {
        StringBuilder plain = new StringBuilder();
        text.accept((index, style, codePoint) -> {
            plain.appendCodePoint(codePoint);
            return true;
        });
        HudNumbers.add((DrawContext) (Object) this, renderer, plain.toString(), x, y);
    }
}

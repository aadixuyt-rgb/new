package pl.kopia.mixin;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kopia.HudText;

@Mixin(DrawContext.class)
public abstract class DrawContextMixin {
    @Inject(
            method = "drawTextWithBackground(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIII)I",
            at = @At("HEAD")
    )
    private void kopia$readActionBar(TextRenderer renderer, Text text, int x, int y,
                                     int width, int color, CallbackInfoReturnable<Integer> cir) {
        if (text == null) return;
        OrderedText ordered = text.asOrderedText();
        int textX = x + (width - renderer.getWidth(ordered)) / 2;
        HudText.add((DrawContext) (Object) this, ordered, textX, y, color, true);
    }
}

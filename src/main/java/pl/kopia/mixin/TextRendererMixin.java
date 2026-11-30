package pl.kopia.mixin;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kopia.HudText;

/** Przez te dwie metody przechodza napisy gry i modow uzywajacych czcionki gry. */
@Mixin(TextRenderer.class)
public abstract class TextRendererMixin {
    @Inject(method = "drawInternal(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/font/TextRenderer$TextLayerType;IIZ)I",
            at = @At("HEAD"))
    private void kopia$readString(String text, float x, float y, int color, boolean shadow, Matrix4f matrix,
                                  VertexConsumerProvider consumers, TextRenderer.TextLayerType layer,
                                  int background, int light, boolean mirror,
                                  CallbackInfoReturnable<Integer> cir) {
        if (text != null) {
            HudText.add(OrderedText.styledForwardsVisitedString(text, Style.EMPTY), x, y, color, shadow, matrix);
        }
    }

    @Inject(method = "drawInternal(Lnet/minecraft/text/OrderedText;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/font/TextRenderer$TextLayerType;IIZ)I",
            at = @At("HEAD"))
    private void kopia$readOrdered(OrderedText text, float x, float y, int color, boolean shadow, Matrix4f matrix,
                                   VertexConsumerProvider consumers, TextRenderer.TextLayerType layer,
                                   int background, int light, boolean swapZIndex,
                                   CallbackInfoReturnable<Integer> cir) {
        HudText.add(text, x, y, color, shadow, matrix);
    }
}

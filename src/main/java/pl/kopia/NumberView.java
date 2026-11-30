package pl.kopia;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Rysuje sama liczbe z zaznaczonego miejsca - bez tla i bez reszty obrazu. */
public final class NumberView {
    private NumberView() {}

    public static void draw(DrawContext context, Region r) {
        TextRenderer renderer = MinecraftClient.getInstance().textRenderer;
        float screenW = context.getScaledWindowWidth();
        float screenH = context.getScaledWindowHeight();
        float x1 = r.x * screenW;
        float y1 = r.y * screenH;
        float width = r.srcW * r.scale * screenW;
        float height = r.srcH * r.scale * screenH;
        String value = HudNumbers.in(r.srcX * screenW, r.srcY * screenH,
                r.srcW * screenW, r.srcH * screenH);

        // 26 x 10 to miejsce na najdluzsza liczbe, np. 88.8
        float size = Math.min(width / 26f, height / 10f);
        context.getMatrices().push();
        context.getMatrices().translate(x1 + width / 2f, y1 + height / 2f, 0f);
        context.getMatrices().scale(size, size, 1f);
        context.drawText(renderer, value, -renderer.getWidth(value) / 2, -4, 0xFFFFFFFF, true);
        context.getMatrices().pop();
    }
}

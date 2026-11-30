package pl.kopia;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Zapamietuje napisy HUD z biezacej klatki i rysuje zaznaczona czesc jednego z nich. */
public final class HudText {
    private static final List<Line> LINES = new ArrayList<>();
    private static boolean collecting;

    /** Napis: pozycja na ekranie, skala, kolor, tresc i klucz na liscie */
    private record Line(float x, float y, float scaleX, float scaleY,
                        int color, boolean shadow, OrderedText text, String key) {}

    /** Pojedynczy znak i jego przesuniecie wewnatrz napisu */
    private record Glyph(float offset, OrderedText text) {}

    private HudText() {}

    public static void start() {
        LINES.clear();
        collecting = true;
    }

    public static void stop() {
        collecting = false;
    }

    public static void add(OrderedText text, float x, float y, int color, boolean shadow, Matrix4f matrix) {
        if (!collecting) return;
        StringBuilder plain = new StringBuilder();
        text.accept((index, style, codePoint) -> {
            plain.appendCodePoint(codePoint);
            return true;
        });
        if (plain.toString().isBlank()) return;

        Vector3f pos = matrix.transformPosition(x, y, 0f, new Vector3f());
        LINES.add(new Line(pos.x, pos.y, matrix.m00(), matrix.m11(), color, shadow, text,
                TextFilter.register(plain.toString())));
    }

    /**
     * Rysuje znaki, ktore leza w prostokacie i naleza do napisow wybranych na liscie.
     */
    public static void draw(DrawContext context, Region r) {
        TextRenderer renderer = MinecraftClient.getInstance().textRenderer;
        float screenW = context.getScaledWindowWidth();
        float screenH = context.getScaledWindowHeight();
        float left = r.srcX * screenW;
        float top = r.srcY * screenH;
        float right = left + r.srcW * screenW;
        float bottom = top + r.srcH * screenH;

        for (Line line : LINES) {
            if (!TextFilter.isVisible(line.key)) continue;
            float middle = line.y + 4f * line.scaleY;
            if (middle < top || middle > bottom) continue;

            List<Glyph> inside = new ArrayList<>();
            float[] cursor = {0f};
            line.text.accept((index, style, codePoint) -> {
                OrderedText glyph = OrderedText.styled(codePoint, style);
                int width = renderer.getWidth(glyph);
                float center = line.x + (cursor[0] + width / 2f) * line.scaleX;
                if (center >= left && center <= right && !Character.isWhitespace(codePoint)) {
                    inside.add(new Glyph(cursor[0], glyph));
                }
                cursor[0] += width;
                return true;
            });
            for (Glyph glyph : inside) {
                float sourceX = line.x + glyph.offset * line.scaleX;
                context.getMatrices().push();
                context.getMatrices().translate(
                        r.x * screenW + (sourceX - left) * r.scale,
                        r.y * screenH + (line.y - top) * r.scale,
                        0f);
                context.getMatrices().scale(line.scaleX * r.scale, line.scaleY * r.scale, 1f);
                context.drawText(renderer, glyph.text, 0, 0, line.color, line.shadow);
                context.getMatrices().pop();
            }
        }
    }
}

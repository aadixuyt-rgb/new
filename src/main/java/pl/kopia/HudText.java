package pl.kopia;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Zbiera wyłącznie teksty, których treść pochodzi z pakietów paska akcji serwera. */
public final class HudText {
    private static final List<Line> LINES = new ArrayList<>();
    private static boolean collecting;
    private static boolean frozen;

    private record Line(String key, float x, float y, float scaleX, float scaleY,
                        int color, boolean shadow, OrderedText text) {}

    private HudText() {}

    public static void start() {
        if (frozen) {
            collecting = false;
            return;
        }
        LINES.clear();
        collecting = true;
    }

    public static void stop() {
        collecting = false;
    }

    /** Zachowuje komunikaty paska akcji z chwili rozpoczecia zaznaczania. */
    public static void freeze() {
        frozen = true;
        collecting = false;
    }

    public static void unfreeze() {
        frozen = false;
        collecting = false;
    }

    public static void add(DrawContext context, OrderedText text, int x, int y, int color, boolean shadow) {
        if (!collecting || frozen || text == null) return;

        StringBuilder plain = new StringBuilder();
        text.accept((index, style, codePoint) -> {
            plain.appendCodePoint(codePoint);
            return true;
        });

        // Tekst jest dodawany tylko wtedy, gdy identyczny wzorzec otrzymano
        // wcześniej z pakietu OverlayMessageS2CPacket (pasek akcji serwera).
        String key = ServerMessages.findKey(plain.toString());
        if (key == null) return;

        Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();
        Vector3f pos = matrix.transformPosition(x, y, 0f, new Vector3f());
        LINES.add(new Line(key, pos.x, pos.y, matrix.m00(), matrix.m11(),
                color, shadow, text));
    }

    /** Rysuje oryginalny, nieprzerabiany komunikat paska akcji w zaznaczonym obszarze. */
    public static void draw(DrawContext context, Region region) {
        TextRenderer renderer = MinecraftClient.getInstance().textRenderer;
        float screenW = context.getScaledWindowWidth();
        float screenH = context.getScaledWindowHeight();

        float left = region.srcX * screenW;
        float top = region.srcY * screenH;
        float right = left + region.srcW * screenW;
        float bottom = top + region.srcH * screenH;

        int clipLeft = (int) Math.floor(region.x * screenW);
        int clipTop = (int) Math.floor(region.y * screenH);
        int clipRight = (int) Math.ceil((region.x + region.srcW * region.scale) * screenW);
        int clipBottom = (int) Math.ceil((region.y + region.srcH * region.scale) * screenH);

        context.enableScissor(clipLeft, clipTop, clipRight, clipBottom);
        try {
            for (Line line : LINES) {
                float textWidth = renderer.getWidth(line.text) * line.scaleX;
                float sourceX2 = line.x + textWidth;
                float sourceLeft = Math.min(line.x, sourceX2);
                float sourceRight = Math.max(line.x, sourceX2);

                float lineHeight = renderer.fontHeight * Math.abs(line.scaleY);
                float sourceY2 = line.y + lineHeight;
                float sourceTop = Math.min(line.y, sourceY2);
                float sourceBottom = Math.max(line.y, sourceY2);

                // Wyswietlaj tylko caly komunikat znajdujacy sie wewnatrz kwadratu.
                // Nie pokazuj fragmentow sasiednich wiadomosci przy krawedzi.
                if (sourceLeft < left || sourceRight > right
                        || sourceTop < top || sourceBottom > bottom) {
                    continue;
                }

                float destinationX = region.x * screenW + (line.x - left) * region.scale;
                float destinationY = region.y * screenH + (line.y - top) * region.scale;

                context.getMatrices().push();
                context.getMatrices().translate(destinationX, destinationY, 0f);
                context.getMatrices().scale(line.scaleX * region.scale,
                        line.scaleY * region.scale, 1f);
                context.drawText(renderer, line.text, 0, 0, line.color, line.shadow);
                context.getMatrices().pop();
            }
        } finally {
            context.disableScissor();
        }
    }
}

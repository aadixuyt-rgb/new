package pl.kopia;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Zbiera teksty pochodzace z pakietow podtytulow serwera. */
public final class HudText {
    private static final List<Line> LINES = new ArrayList<>();
    private static boolean collecting;
    private static boolean frozen;

    private record Line(String key, String plain, float x, float y, float scaleX, float scaleY,
                        int color, boolean shadow, OrderedText text) {}
    private record Glyph(float offset, OrderedText text) {}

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

    /** Zachowuje teksty z chwili rozpoczecia zaznaczania. */
    public static void freeze() {
        frozen = true;
        collecting = false;
    }

    /** Wznawia zbieranie tekstow po zakonczeniu zaznaczania. */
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

        String value = plain.toString();
        String key = ServerMessages.findKey(value);
        if (key == null) return;

        Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();
        Vector3f pos = matrix.transformPosition(x, y, 0f, new Vector3f());
        LINES.add(new Line(key, value, pos.x, pos.y, matrix.m00(), matrix.m11(),
                color, shadow, text));
    }

    /**
     * Rysuje tylko cale linie podtytulow znajdujace sie wewnatrz obszaru zrodlowego.
     * Tekst przed pierwsza spacja (np. nick) pozostaje w ramce, a pozostala czesc
     * (np. wartosc i serce) jest wyswietlana nad nickiem, wyrownana do lewej.
     */
    public static void draw(DrawContext context, Region region) {
        TextRenderer renderer = MinecraftClient.getInstance().textRenderer;
        float screenW = context.getScaledWindowWidth();
        float screenH = context.getScaledWindowHeight();

        float left = region.srcX * screenW;
        float top = region.srcY * screenH;
        float right = left + region.srcW * screenW;
        float bottom = top + region.srcH * screenH;

        for (Line line : LINES) {
            int separator = firstWhitespace(line.plain);
            int valueStart = separator;
            if (valueStart >= 0) {
                while (valueStart < line.plain.length()
                        && Character.isWhitespace(line.plain.charAt(valueStart))) {
                    valueStart++;
                }
            }
            final int suffixStart = valueStart;

            List<Glyph> nameGlyphs = new ArrayList<>();
            List<Glyph> valueGlyphs = new ArrayList<>();
            float[] cursor = {0f};
            int[] charCursor = {0};

            line.text.accept((index, style, codePoint) -> {
                OrderedText glyph = OrderedText.styled(codePoint, style);
                int glyphWidth = renderer.getWidth(glyph);
                int charLength = Character.charCount(codePoint);

                if (separator < 0 || charCursor[0] < separator) {
                    nameGlyphs.add(new Glyph(cursor[0], glyph));
                } else if (charCursor[0] >= suffixStart) {
                    // Zachowaj spacje wewnatrz koncowki, ale pomin separator nick/wartosc.
                    valueGlyphs.add(new Glyph(cursor[0], glyph));
                }

                cursor[0] += glyphWidth;
                charCursor[0] += charLength;
                return true;
            });

            float sourceX2 = line.x + cursor[0] * line.scaleX;
            float sourceLeft = Math.min(line.x, sourceX2);
            float sourceRight = Math.max(line.x, sourceX2);
            float lineY2 = line.y + renderer.fontHeight * line.scaleY;
            float lineTop = Math.min(line.y, lineY2);
            float lineBottom = Math.max(line.y, lineY2);

            // Caly komunikat musi byc w kwadracie. Nie pokazuj urwanych fragmentow
            // sasiednich podtytulow, ktore tylko dotykaja krawedzi zaznaczenia.
            if (sourceLeft < left || sourceRight > right || lineTop < top || lineBottom > bottom) {
                continue;
            }

            float destinationX = region.x * screenW + (line.x - left) * region.scale;
            float destinationY = region.y * screenH + (line.y - top) * region.scale;
            float scaleX = line.scaleX * region.scale;
            float scaleY = line.scaleY * region.scale;

            drawGlyphs(context, renderer, nameGlyphs, destinationX, destinationY,
                    0f, scaleX, scaleY, line.color, line.shadow);

            if (!valueGlyphs.isEmpty()) {
                float valueAnchor = valueGlyphs.get(0).offset;
                float valueY = destinationY - renderer.fontHeight * Math.abs(scaleY);
                drawGlyphs(context, renderer, valueGlyphs, destinationX, valueY,
                        valueAnchor, scaleX, scaleY, line.color, line.shadow);
            }
        }
    }

    private static int firstWhitespace(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.isWhitespace(value.charAt(i))) return i;
        }
        return -1;
    }

    private static void drawGlyphs(DrawContext context, TextRenderer renderer, List<Glyph> glyphs,
                                   float destinationX, float destinationY, float anchor,
                                   float scaleX, float scaleY, int color, boolean shadow) {
        for (Glyph glyph : glyphs) {
            context.getMatrices().push();
            context.getMatrices().translate(
                    destinationX + (glyph.offset - anchor) * scaleX,
                    destinationY, 0f);
            context.getMatrices().scale(scaleX, scaleY, 1f);
            context.drawText(renderer, glyph.text, 0, 0, color, shadow);
            context.getMatrices().pop();
        }
    }
}

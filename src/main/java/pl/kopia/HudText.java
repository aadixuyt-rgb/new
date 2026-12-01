package pl.kopia;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Zbiera tylko te linie, ktore odpowiadaja tekstom otrzymanym w pakietach serwera. */
public final class HudText {
    private static final List<Line> LINES = new ArrayList<>();
    private static boolean collecting;

    private record Line(String key, String plain, float x, float y, float scaleX, float scaleY,
                        int color, boolean shadow, OrderedText text) {}
    private record Glyph(float offset, OrderedText text) {}

    private HudText() {}

    public static void start() {
        LINES.clear();
        collecting = true;
    }

    public static void stop() {
        collecting = false;
    }

    public static void add(DrawContext context, OrderedText text, int x, int y, int color, boolean shadow) {
        if (!collecting || text == null) return;

        StringBuilder plain = new StringBuilder();
        text.accept((index, style, codePoint) -> {
            plain.appendCodePoint(codePoint);
            return true;
        });

        String value = plain.toString();
        String key = ServerMessages.findKey(value);
        if (key == null) return; // Nie rozpoznano pakietu serwera: lokalny napis jest ignorowany.

        Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();
        Vector3f pos = matrix.transformPosition(x, y, 0f, new Vector3f());
        LINES.add(new Line(key, value, pos.x, pos.y, matrix.m00(), matrix.m11(),
                color, shadow, text));
    }

    /**
     * Pusta wartosc serverMessageKey oznacza wszystkie zarejestrowane teksty
     * serwera, ktore leza w obszarze zrodlowym. Ustawiony klucz ogranicza kopie
     * do jednego komunikatu wybranego dwuklikiem na liscie.
     */
    public static void draw(DrawContext context, Region region) {
        TextRenderer renderer = MinecraftClient.getInstance().textRenderer;
        float screenW = context.getScaledWindowWidth();
        float screenH = context.getScaledWindowHeight();

        // Po przypisaniu konkretnej wiadomości renderuj ją bezpośrednio w kopii.
        // Nie wymagaj, aby oryginalny napis znajdował się w zaznaczonym obszarze
        // ani żeby został przechwycony przez mixin DrawContext w tej samej klatce.
        if (region.serverMessageKey != null) {
            String sample = ServerMessages.sample(region.serverMessageKey);
            int[] range = ServerMessages.selectionRange(region.serverMessageKey, sample);
            if (sample != null && !sample.isBlank() && range != null) {
                String selected = ServerMessages.selectedNumber(region.serverMessageKey, sample);
                if (selected == null) selected = sample.substring(range[0], range[1]);
                else {
                    try {
                        selected = String.format(Locale.ROOT, "%04.1f",
                                Double.parseDouble(selected.replace(',', '.')));
                    } catch (NumberFormatException ignored) {
                        selected = "";
                    }
                }
                if (!selected.isBlank()) {
                    float boxW = Math.max(1f, region.srcW * screenW * region.scale);
                    float boxH = Math.max(1f, region.srcH * screenH * region.scale);
                    float fit = Math.min(1f, boxW / Math.max(1, renderer.getWidth(selected)));
                    float x = region.x * screenW + (boxW - renderer.getWidth(selected) * fit) / 2f;
                    float y = region.y * screenH + (boxH - 9f * fit) / 2f;
                    context.getMatrices().push();
                    context.getMatrices().translate(x, y, 0f);
                    context.getMatrices().scale(fit, fit, 1f);
                    context.drawText(renderer, selected, 0, 0, 0xFFFFFFFF, true);
                    context.getMatrices().pop();
                }
            }
            return;
        }

        float left = region.srcX * screenW;
        float top = region.srcY * screenH;
        float right = left + region.srcW * screenW;
        float bottom = top + region.srcH * screenH;

        for (Line line : LINES) {
            if (region.serverMessageKey != null
                    && !line.key.equals(region.serverMessageKey)) continue;

            int[] range = ServerMessages.selectionRange(line.key, line.plain);
            if (range == null) continue;

            float lineMiddle = line.y + 4f * line.scaleY;
            if (lineMiddle < top || lineMiddle > bottom) continue;

            // Jesli dla tej wiadomosci zapisano liczbe, wyswietl ja jako 00.0.
            String selectedNumber = ServerMessages.selectedNumber(line.key, line.plain);
            if (selectedNumber != null) {
                try {
                    double number = Double.parseDouble(selectedNumber.replace(',', '.'));
                    String formatted = String.format(Locale.ROOT, "%04.1f", number);
                    float prefixWidth = renderer.getWidth(line.plain.substring(0, range[0]));
                    float valueWidth = renderer.getWidth(selectedNumber);
                    float sourceX = line.x + prefixWidth * line.scaleX;
                    float sourceRight = sourceX + valueWidth * line.scaleX;
                    if (sourceX >= left && sourceRight <= right) {
                        context.getMatrices().push();
                        context.getMatrices().translate(
                                region.x * screenW + (sourceX - left) * region.scale,
                                region.y * screenH + (line.y - top) * region.scale, 0f);
                        context.getMatrices().scale(line.scaleX * region.scale,
                                line.scaleY * region.scale, 1f);
                        context.drawText(renderer, formatted, 0, 0, line.color, line.shadow);
                        context.getMatrices().pop();
                    }
                } catch (NumberFormatException ignored) {
                    // Nie rysuj, jesli token nie jest liczba.
                }
                continue;
            }

            List<Glyph> inside = new ArrayList<>();
            float[] cursor = {0f};
            int[] charCursor = {0};
            line.text.accept((index, style, codePoint) -> {
                OrderedText glyph = OrderedText.styled(codePoint, style);
                int glyphWidth = renderer.getWidth(glyph);
                int charLength = Character.charCount(codePoint);
                boolean selected = charCursor[0] < range[1]
                        && charCursor[0] + charLength > range[0];
                float center = line.x + (cursor[0] + glyphWidth / 2f) * line.scaleX;
                if (selected && center >= left && center <= right
                        && !Character.isWhitespace(codePoint)) {
                    inside.add(new Glyph(cursor[0], glyph));
                }
                cursor[0] += glyphWidth;
                charCursor[0] += charLength;
                return true;
            });

            for (Glyph glyph : inside) {
                float sourceX = line.x + glyph.offset * line.scaleX;
                context.getMatrices().push();
                context.getMatrices().translate(
                        region.x * screenW + (sourceX - left) * region.scale,
                        region.y * screenH + (line.y - top) * region.scale, 0f);
                context.getMatrices().scale(line.scaleX * region.scale,
                        line.scaleY * region.scale, 1f);
                context.drawText(renderer, glyph.text, 0, 0, line.color, line.shadow);
                context.getMatrices().pop();
            }
        }
    }
}

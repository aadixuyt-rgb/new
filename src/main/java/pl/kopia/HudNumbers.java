package pl.kopia;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Zbiera liczby typu 3.4 lub 12.5 z napisow rysowanych na HUD-zie w tej klatce. */
public final class HudNumbers {
    /** 1-2 cyfry, kropka, 1 cyfra */
    private static final Pattern NUMBER = Pattern.compile("(?<![\\d.])\\d{1,2}\\.\\d(?!\\.?\\d)");
    private static final List<Found> FOUND = new ArrayList<>();
    private static boolean collecting;

    /** Srodek liczby na ekranie i jej tresc */
    private record Found(float x, float y, String value) {}

    private HudNumbers() {}

    public static void start() {
        FOUND.clear();
        collecting = true;
    }

    public static void stop() {
        collecting = false;
    }

    public static void add(DrawContext context, TextRenderer renderer, String text, int x, int y) {
        if (!collecting || text == null) return;
        Matcher matcher = NUMBER.matcher(text);
        while (matcher.find()) {
            float center = x + renderer.getWidth(text.substring(0, matcher.start()))
                    + renderer.getWidth(matcher.group()) / 2f;
            Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();
            Vector3f pos = matrix.transformPosition(center, y + 4f, 0f, new Vector3f());
            FOUND.add(new Found(pos.x, pos.y, matcher.group()));
        }
    }

    /**
     * Pierwsza liczba narysowana w prostokacie (czyli ta pod spodem,
     * jesli cos ja potem zaslonilo) albo "0".
     */
    public static String in(float x, float y, float w, float h) {
        for (Found f : FOUND) {
            if (f.x >= x && f.x <= x + w && f.y >= y && f.y <= y + h) return f.value;
        }
        return "0";
    }
}

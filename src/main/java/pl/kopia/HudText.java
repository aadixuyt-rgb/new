package pl.kopia;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Zbiera tekst HUD-u podczas rysowania, bez nasłuchiwania pakietów serwera. */
public final class HudText {
    private static final List<CapturedLine> LINES = new ArrayList<>();
    private static final Pattern TARGET = Pattern.compile(
            "^(.+?)\\s+(\\d+(?:[.,]\\d+)?\\s*[♥❤♡💗💖](?:\\uFE0F)?)(.*)$");
    private static final Pattern KEEP_ACTION_BAR = Pattern.compile(
            "(?s).*\\d+(?:[.,]\\d+)?\\s*[♥❤♡💗💖](?:\\uFE0F)?.*");
    private static boolean collecting;
    private static boolean frozen;
    private static boolean replaying;

    private static final class Fragment {
        final String plain;
        final float x, y, scaleX, scaleY, width;
        final int color;
        final boolean shadow;
        final OrderedText text;

        Fragment(String plain, float x, float y, float scaleX, float scaleY,
                 float width, int color, boolean shadow, OrderedText text) {
            this.plain = plain;
            this.x = x;
            this.y = y;
            this.scaleX = scaleX;
            this.scaleY = scaleY;
            this.width = width;
            this.color = color;
            this.shadow = shadow;
            this.text = text;
        }

        float right() {
            return x + width * Math.abs(scaleX);
        }
    }

    private static final class CapturedLine {
        final List<Fragment> fragments = new ArrayList<>();
    }

    private record Part(Fragment fragment, int charStart, float offset) {}
    private record Glyph(float offset, OrderedText text, int color, boolean shadow) {}
    private record BuiltLine(String plain, List<Part> parts, float left, float right,
                             float y, float scaleX, float scaleY) {}

    private HudText() {}

    /** Zostawia wiadomosci, w ktorych liczba jest bezposrednio polaczona z symbolem serca. */
    public static boolean isTargetActionBar(Text text) {
        return text != null && isTargetActionBar(text.getString());
    }

    public static boolean isTargetActionBar(String text) {
        return text != null && KEEP_ACTION_BAR.matcher(text).matches();
    }

    public static boolean isTargetActionBar(OrderedText text) {
        if (text == null) return false;
        StringBuilder plain = new StringBuilder();
        text.accept((index, style, codePoint) -> {
            plain.appendCodePoint(codePoint);
            return true;
        });
        return isTargetActionBar(plain.toString());
    }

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

    public static void freeze() {
        frozen = true;
        collecting = false;
    }

    public static void unfreeze() {
        frozen = false;
        collecting = false;
    }

    /**
     * Maskuje oryginalne piksele wszystkich wierszy tekstu.
     * W draw() ponownie rysujemy tylko wiersze z liczba i sercem.
     */
    public static void recordTextMasks() {
        TextRenderer renderer = MinecraftClient.getInstance().textRenderer;
        for (CapturedLine captured : LINES) {
            BuiltLine line = build(captured);
            int left = (int) Math.floor(line.left());
            int top = (int) Math.floor(line.y());
            int right = (int) Math.ceil(line.right());
            int height = (int) Math.ceil(renderer.fontHeight * Math.abs(line.scaleY())) + 2;
            if (right > left && height > 0) {
                ScreenCopy.recordHudTextMask(left, top - 1, right - left, height);
            }
        }
    }

    public static void add(DrawContext context, OrderedText text, int x, int y, int color, boolean shadow) {
        if (!collecting || frozen || replaying || text == null) return;

        StringBuilder plainBuilder = new StringBuilder();
        text.accept((index, style, codePoint) -> {
            plainBuilder.appendCodePoint(codePoint);
            return true;
        });
        String plain = plainBuilder.toString();
        if (plain.isBlank()) return;

        TextRenderer renderer = MinecraftClient.getInstance().textRenderer;
        Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();
        Vector3f pos = matrix.transformPosition(x, y, 0f, new Vector3f());
        float scaleX = matrix.m00();
        float scaleY = matrix.m11();
        float width = renderer.getWidth(text);
        Fragment fragment = new Fragment(plain, pos.x, pos.y, scaleX, scaleY,
                width, color, shadow, text);

        // Ten sam wiersz może być rysowany kilkoma osobnymi fragmentami tekstu
        // (np. biały nick, odstęp i czerwone "25♥").
        for (CapturedLine line : LINES) {
            if (canJoin(line, fragment)) {
                for (Fragment existing : line.fragments) {
                    if (existing.plain.equals(fragment.plain)
                            && Math.abs(existing.x - fragment.x) < 0.5f
                            && Math.abs(existing.y - fragment.y) < 0.5f) {
                        return;
                    }
                }
                line.fragments.add(fragment);
                return;
            }
        }

        CapturedLine line = new CapturedLine();
        line.fragments.add(fragment);
        LINES.add(line);
    }

    private static boolean canJoin(CapturedLine line, Fragment fragment) {
        float left = Float.MAX_VALUE;
        float right = -Float.MAX_VALUE;
        Fragment first = line.fragments.get(0);
        if (Math.abs(first.y - fragment.y) > 2.0f
                || Math.abs(first.scaleX - fragment.scaleX) > 0.02f
                || Math.abs(first.scaleY - fragment.scaleY) > 0.02f) {
            return false;
        }
        for (Fragment part : line.fragments) {
            left = Math.min(left, part.x);
            right = Math.max(right, part.right());
        }

        float gap = fragment.x > right ? fragment.x - right
                : left > fragment.right() ? left - fragment.right() : 0f;
        return gap <= 24.0f;
    }

    private static BuiltLine build(CapturedLine line) {
        TextRenderer renderer = MinecraftClient.getInstance().textRenderer;
        List<Fragment> sorted = new ArrayList<>(line.fragments);
        sorted.sort(Comparator.comparingDouble(part -> part.x));

        float left = sorted.stream().map(part -> part.x).min(Float::compare).orElse(0f);
        float right = sorted.stream().map(Fragment::right).max(Float::compare).orElse(left);
        Fragment first = sorted.get(0);
        StringBuilder plain = new StringBuilder();
        List<Part> parts = new ArrayList<>();
        Fragment previous = null;

        for (Fragment fragment : sorted) {
            if (previous != null) {
                float gap = fragment.x - previous.right();
                boolean hasSpace = Character.isWhitespace(
                        previous.plain.charAt(previous.plain.length() - 1))
                        || Character.isWhitespace(fragment.plain.charAt(0));
                if (gap > 2.0f && !hasSpace) plain.append(' ');
            }

            int charStart = plain.length();
            float offset = (fragment.x - left) / safeScale(fragment.scaleX);
            parts.add(new Part(fragment, charStart, offset));
            plain.append(fragment.plain);
            previous = fragment;
        }

        return new BuiltLine(plain.toString(), parts, left, right, first.y,
                first.scaleX, first.scaleY);
    }

    public static void draw(DrawContext context, Region region) {
        TextRenderer renderer = MinecraftClient.getInstance().textRenderer;
        float screenW = context.getScaledWindowWidth();
        float screenH = context.getScaledWindowHeight();

        float selectionLeft = region.srcX * screenW;
        float selectionTop = region.srcY * screenH;
        float selectionRight = selectionLeft + region.srcW * screenW;
        float selectionBottom = selectionTop + region.srcH * screenH;

        int clipLeft = (int) Math.floor(region.x * screenW);
        int clipTop = (int) Math.floor(region.y * screenH);
        int clipRight = (int) Math.ceil((region.x + region.srcW * region.scale) * screenW);
        int clipBottom = (int) Math.ceil((region.y + region.srcH * region.scale) * screenH);

        context.enableScissor(clipLeft, clipTop, clipRight, clipBottom);
        replaying = true;
        try {
            for (CapturedLine captured : LINES) {
                BuiltLine line = build(captured);
                if (!isTargetActionBar(line.plain())) continue;
                Matcher target = TARGET.matcher(line.plain);
                boolean moveNumber = KopiaConfig.moveNumberAbove && target.matches();
                int valueStart = moveNumber ? target.start(2) : -1;
                int valueEnd = moveNumber ? target.end(2) : -1;

                // Nie odrzucaj całej wiadomości, gdy zaznaczenie obejmuje tylko jej część.
                // Scissor poniżej przytnie tekst do obszaru kopii.
                float destinationX = region.x * screenW
                        + (line.left - selectionLeft) * region.scale;
                float destinationY = region.y * screenH
                        + (line.y - selectionTop) * region.scale;
                float scaleX = line.scaleX * region.scale;
                float scaleY = line.scaleY * region.scale;

                if (!moveNumber) {
                    drawGlyphs(context, renderer, collectAllGlyphs(line.parts, renderer),
                            destinationX, destinationY, 0f, scaleX, scaleY);
                    continue;
                }

                List<Glyph> nickGlyphs = new ArrayList<>();
                List<Glyph> valueGlyphs = new ArrayList<>();
                List<Glyph> trailingGlyphs = new ArrayList<>();

                for (Part part : line.parts) {
                    Fragment fragment = part.fragment();
                    float[] cursor = {0f};
                    int[] charCursor = {part.charStart()};

                    fragment.text.accept((index, style, codePoint) -> {
                        OrderedText glyph = OrderedText.styled(codePoint, style);
                        float glyphOffset = part.offset() + cursor[0];
                        Glyph value = new Glyph(glyphOffset, glyph, fragment.color, fragment.shadow);
                        if (charCursor[0] < valueStart) {
                            nickGlyphs.add(value);
                        } else if (charCursor[0] < valueEnd) {
                            valueGlyphs.add(value);
                        } else {
                            trailingGlyphs.add(value);
                        }
                        cursor[0] += renderer.getWidth(glyph);
                        charCursor[0] += Character.charCount(codePoint);
                        return true;
                    });
                }

                drawGlyphs(context, renderer, nickGlyphs, destinationX, destinationY,
                        0f, scaleX, scaleY);
                drawGlyphs(context, renderer, trailingGlyphs, destinationX, destinationY,
                        0f, scaleX, scaleY);

                if (!valueGlyphs.isEmpty()) {
                    float valueAnchor = valueGlyphs.get(0).offset();
                    float valueY = destinationY - renderer.fontHeight * Math.abs(scaleY);
                    drawGlyphs(context, renderer, valueGlyphs,
                            destinationX + valueAnchor * scaleX, valueY,
                            valueAnchor, scaleX, scaleY);
                }
            }
        } finally {
            replaying = false;
            context.disableScissor();
        }
    }

    private static List<Glyph> collectAllGlyphs(List<Part> parts, TextRenderer renderer) {
        List<Glyph> glyphs = new ArrayList<>();
        for (Part part : parts) {
            Fragment fragment = part.fragment();
            float[] cursor = {0f};
            fragment.text.accept((index, style, codePoint) -> {
                OrderedText glyph = OrderedText.styled(codePoint, style);
                glyphs.add(new Glyph(part.offset() + cursor[0], glyph,
                        fragment.color, fragment.shadow));
                cursor[0] += renderer.getWidth(glyph);
                return true;
            });
        }
        return glyphs;
    }

    private static float safeScale(float scale) {
        return Math.abs(scale) < 0.0001f ? 1f : scale;
    }

    private static int firstWhitespace(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.isWhitespace(value.charAt(i))) return i;
        }
        return -1;
    }

    private static void drawGlyphs(DrawContext context, TextRenderer renderer, List<Glyph> glyphs,
                                   float destinationX, float destinationY, float anchor,
                                   float scaleX, float scaleY) {
        for (Glyph glyph : glyphs) {
            context.getMatrices().push();
            context.getMatrices().translate(
                    destinationX + (glyph.offset() - anchor) * scaleX,
                    destinationY, 0f);
            context.getMatrices().scale(scaleX, scaleY, 1f);
            context.drawText(renderer, glyph.text(), 0, 0, glyph.color(), glyph.shadow());
            context.getMatrices().pop();
        }
    }
}

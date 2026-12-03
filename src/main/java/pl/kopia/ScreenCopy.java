package pl.kopia;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL30;

/** Przechowuje nieruchoma klatke i przygotowuje kopie bez wybranych elementow HUD-u. */
public final class ScreenCopy {
    private static Framebuffer copy;
    private static Framebuffer beforeHud;
    private static Framebuffer beforeTitleSubtitle;
    private static boolean frozen;

    private ScreenCopy() {}

    /** Zapamietuje obraz swiata przed narysowaniem HUD-u. */
    public static void captureBeforeHud(DrawContext context) {
        captureSnapshot(context, true);
    }

    /** Zapamietuje obraz przed narysowaniem podtytulu, ale juz z pozostala czescia HUD-u. */
    public static void captureBeforeTitleSubtitle(DrawContext context) {
        captureSnapshot(context, false);
    }

    private static void captureSnapshot(DrawContext context, boolean hudSnapshot) {
        if (frozen || !shouldCapture()) return;

        context.draw();
        Framebuffer main = MinecraftClient.getInstance().getFramebuffer();
        ensureFramebuffers(main.textureWidth, main.textureHeight);

        Framebuffer target = hudSnapshot ? beforeHud : beforeTitleSubtitle;
        copyFramebuffer(main, target, main.textureWidth, main.textureHeight);
        main.beginWrite(false);
    }

    private static boolean shouldCapture() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.currentScreen instanceof KopiaScreen || !Regions.LIST.isEmpty();
    }

    public static void capture(DrawContext context) {
        if (frozen) return;
        context.draw();

        Framebuffer main = MinecraftClient.getInstance().getFramebuffer();
        ensureFramebuffers(main.textureWidth, main.textureHeight);
        copyFramebuffer(main, copy, main.textureWidth, main.textureHeight);

        int scaledWidth = context.getScaledWindowWidth();
        int scaledHeight = context.getScaledWindowHeight();
        float centerX = scaledWidth / 2f;

        // Zdrowie i pancerz: lewa polowa paska nad paskiem szybkiego wyboru.
        if (beforeHud != null) {
            restoreRect(beforeHud, copy, scaledWidth, scaledHeight,
                    centerX - 94f, scaledHeight - 55f, centerX, scaledHeight - 27f);

            // Sam numer poziomu, bez usuwania paska doswiadczenia.
            restoreRect(beforeHud, copy, scaledWidth, scaledHeight,
                    centerX - 18f, scaledHeight - 43f, centerX + 18f, scaledHeight - 26f);

            // Nazwa trzymanego przedmiotu wyswietlana nad paskiem.
            restoreRect(beforeHud, copy, scaledWidth, scaledHeight,
                    centerX - 180f, scaledHeight - 73f, centerX + 180f, scaledHeight - 54f);
        }

        // Przywracamy pas podtytulu z klatki zapisanej tuz przed jego narysowaniem.
        // Tytul, celownik i reszta HUD-u pozostaja z oryginalnej klatki.
        if (beforeTitleSubtitle != null) {
            restoreRect(beforeTitleSubtitle, copy, scaledWidth, scaledHeight,
                    centerX - 300f, scaledHeight / 2f + 1f,
                    centerX + 300f, scaledHeight / 2f + 23f);
        }

        main.beginWrite(false);
    }

    private static void ensureFramebuffers(int width, int height) {
        copy = ensure(copy, width, height);
        beforeHud = ensure(beforeHud, width, height);
        beforeTitleSubtitle = ensure(beforeTitleSubtitle, width, height);
    }

    private static Framebuffer ensure(Framebuffer framebuffer, int width, int height) {
        if (framebuffer == null) return new SimpleFramebuffer(width, height, false);
        if (framebuffer.textureWidth != width || framebuffer.textureHeight != height) {
            framebuffer.resize(width, height);
        }
        return framebuffer;
    }

    private static void copyFramebuffer(Framebuffer source, Framebuffer target, int width, int height) {
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, source.fbo);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, target.fbo);
        GlStateManager._glBlitFrameBuffer(0, 0, width, height, 0, 0, width, height,
                GL30.GL_COLOR_BUFFER_BIT, GL30.GL_NEAREST);
    }

    private static void restoreRect(Framebuffer source, Framebuffer target,
                                    int scaledWidth, int scaledHeight,
                                    float x1, float y1, float x2, float y2) {
        if (scaledWidth <= 0 || scaledHeight <= 0) return;

        int width = target.textureWidth;
        int height = target.textureHeight;
        float scaleX = width / (float) scaledWidth;
        float scaleY = height / (float) scaledHeight;

        int left = clamp((int) Math.floor(x1 * scaleX), 0, width);
        int right = clamp((int) Math.ceil(x2 * scaleX), 0, width);
        int top = clamp((int) Math.floor(y1 * scaleY), 0, height);
        int bottom = clamp((int) Math.ceil(y2 * scaleY), 0, height);
        if (right <= left || bottom <= top) return;

        // OpenGL uzywa poczatku ukladu wspolrzednych w lewym dolnym rogu.
        int glBottom = height - bottom;
        int glTop = height - top;

        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, source.fbo);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, target.fbo);
        GlStateManager._glBlitFrameBuffer(left, glBottom, right, glTop,
                left, glBottom, right, glTop, GL30.GL_COLOR_BUFFER_BIT, GL30.GL_NEAREST);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static void freeze() { frozen = true; }
    public static void unfreeze() { frozen = false; }

    /** Wyswietla nieruchomy zrzut calego ekranu podczas zaznaczania obszaru. */
    public static void drawFrozen(DrawContext context) {
        if (copy == null) return;
        float screenW = context.getScaledWindowWidth();
        float screenH = context.getScaledWindowHeight();
        drawTexture(context, 0f, 0f, screenW, screenH, 0f, 1f, 1f, 0f);
    }

    /** Rysuje rzeczywisty wycinek zamrozonej klatki ekranu. */
    public static void draw(DrawContext context, Region region) {
        if (copy == null) return;
        float screenW = context.getScaledWindowWidth();
        float screenH = context.getScaledWindowHeight();

        float x1 = region.x * screenW;
        float y1 = region.y * screenH;
        float x2 = x1 + region.srcW * region.scale * screenW;
        float y2 = y1 + region.srcH * region.scale * screenH;

        float u1 = region.srcX;
        float v1 = 1f - region.srcY;
        float u2 = region.srcX + region.srcW;
        float v2 = 1f - (region.srcY + region.srcH);
        drawTexture(context, x1, y1, x2, y2, u1, v1, u2, v2);
    }

    private static void drawTexture(DrawContext context, float x1, float y1, float x2, float y2,
                                    float u1, float v1, float u2, float v2) {
        context.draw();
        RenderSystem.disableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX);
        RenderSystem.setShaderTexture(0, copy.getColorAttachment());
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();
        BufferBuilder buffer = Tessellator.getInstance()
                .begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        buffer.vertex(matrix, x1, y1, 0).texture(u1, v1);
        buffer.vertex(matrix, x1, y2, 0).texture(u1, v2);
        buffer.vertex(matrix, x2, y2, 0).texture(u2, v2);
        buffer.vertex(matrix, x2, y1, 0).texture(u2, v1);
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.enableBlend();
        RenderSystem.enableDepthTest();
    }
}

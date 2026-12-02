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

/** Przechowuje zamrozona klatke ekranu i kopiuje zaznaczone fragmenty obrazu. */
public final class ScreenCopy {
    private static Framebuffer copy;
    private static boolean frozen;

    private ScreenCopy() {}

    public static void capture(DrawContext context) {
        if (frozen) return;
        context.draw();
        Framebuffer main = MinecraftClient.getInstance().getFramebuffer();
        int w = main.textureWidth;
        int h = main.textureHeight;
        if (copy == null) {
            copy = new SimpleFramebuffer(w, h, false);
        } else if (copy.textureWidth != w || copy.textureHeight != h) {
            copy.resize(w, h);
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.fbo);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.fbo);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h,
                GL30.GL_COLOR_BUFFER_BIT, GL30.GL_NEAREST);
        main.beginWrite(false);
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

    /** Rysuje dokladny wycinek zamrozonej klatki w miejscu kopii. */
    public static void draw(DrawContext context, Region region) {
        if (copy == null) return;
        float screenW = context.getScaledWindowWidth();
        float screenH = context.getScaledWindowHeight();
        float x1 = region.x * screenW;
        float y1 = region.y * screenH;
        float x2 = x1 + region.srcW * screenW * region.scale;
        float y2 = y1 + region.srcH * screenH * region.scale;
        float u1 = region.srcX;
        float u2 = region.srcX + region.srcW;
        float v1 = 1f - region.srcY;
        float v2 = 1f - region.srcY - region.srcH;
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

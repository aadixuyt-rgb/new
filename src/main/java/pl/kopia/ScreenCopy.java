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

/** Zapisuje obraz gry do wlasnego bufora i rysuje wycinki lub czysty tekst serwera. */
public final class ScreenCopy {
    private static Framebuffer copy;

    private ScreenCopy() {}

    public static void capture(DrawContext context) {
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

    public static void draw(DrawContext context, Region r) {
        // Tryb domyslny jest tekstowy: nie kopiuje item name, tracerow ani innych
        // lokalnych elementow HUD. Rysowane sa tylko teksty potwierdzone pakietem serwera.
        if (r.serverTextOnly) {
            HudText.draw(context, r);
            context.draw();
            return;
        }

        if (copy == null) return;
        context.draw();

        float screenW = context.getScaledWindowWidth();
        float screenH = context.getScaledWindowHeight();
        float x1 = r.x * screenW;
        float y1 = r.y * screenH;
        float x2 = x1 + r.srcW * r.scale * screenW;
        float y2 = y1 + r.srcH * r.scale * screenH;

        // Tekstura OpenGL jest odwrocona w pionie.
        float u1 = r.srcX;
        float u2 = r.srcX + r.srcW;
        float v1 = 1f - r.srcY;
        float v2 = 1f - (r.srcY + r.srcH);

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

package pl.kopia;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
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

/** Zapisuje obraz gry do wlasnego bufora i rysuje z niego wycinki. */
public final class ScreenCopy {
    private static Framebuffer copy;

    private ScreenCopy() {}

    public static void capture(DrawContext context) {
        context.draw(); // dorysuj wszystko, co jeszcze czeka w buforze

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

    /** Liczba na ciemnym tle, dopasowana do rozmiaru okienka. */
    private static void drawNumber(DrawContext context, Region r, float x1, float y1, float x2, float y2) {
        TextRenderer renderer = MinecraftClient.getInstance().textRenderer;
        float screenW = context.getScaledWindowWidth();
        float screenH = context.getScaledWindowHeight();
        String value = HudNumbers.in(r.srcX * screenW, r.srcY * screenH,
                r.srcW * screenW, r.srcH * screenH);

        context.fill((int) x1, (int) y1, (int) x2, (int) y2, 0x90000000);

        // 26 x 10 to miejsce na najdluzsza liczbe, np. 88.8
        float size = Math.min((x2 - x1) / 26f, (y2 - y1) / 10f);
        context.getMatrices().push();
        context.getMatrices().translate((x1 + x2) / 2f, (y1 + y2) / 2f, 0f);
        context.getMatrices().scale(size, size, 1f);
        context.drawText(renderer, value, -renderer.getWidth(value) / 2, -4, 0xFFFFFFFF, true);
        context.getMatrices().pop();
        context.draw();
    }

    public static void draw(DrawContext context, Region r) {
        if (copy == null && !r.numberOnly) return;
        context.draw();

        float screenW = context.getScaledWindowWidth();
        float screenH = context.getScaledWindowHeight();
        float x1 = r.x * screenW;
        float y1 = r.y * screenH;
        float x2 = x1 + r.srcW * r.scale * screenW;
        float y2 = y1 + r.srcH * r.scale * screenH;

        // Tekstura OpenGL jest odwrocona w pionie
        float u1 = r.srcX;
        float u2 = r.srcX + r.srcW;
        float v1 = 1f - r.srcY;
        float v2 = 1f - (r.srcY + r.srcH);

        if (r.numberOnly) {
            drawNumber(context, r, x1, y1, x2, y2);
            return;
        }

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

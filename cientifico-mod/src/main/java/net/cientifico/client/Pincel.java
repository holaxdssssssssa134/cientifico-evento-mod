package net.cientifico.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

/**
 * Mini-ayudante para dibujar quads de colores / texturizados en el HUD.
 * Uso:  Pincel.inicio(m); ...vtx()...; Pincel.fin();
 */
final class Pincel {
    private static BufferBuilder bb;
    private static Matrix4f m;

    private Pincel() {}

    /** Quads de color (POSITION_COLOR). */
    static void inicio(Matrix4f matriz) {
        m = matriz;
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        bb = Tessellator.getInstance().getBuffer();
        bb.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
    }

    /** Quads texturizados (POSITION_TEXTURE_COLOR). */
    static void inicioTex(Matrix4f matriz, Identifier textura) {
        m = matriz;
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        RenderSystem.setShaderTexture(0, textura);
        bb = Tessellator.getInstance().getBuffer();
        bb.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
    }

    static void fin() {
        BufferRenderer.drawWithGlobalProgram(bb.end());
        bb = null;
    }

    static void vtx(float x, float y, float r, float g, float b, float a) {
        bb.vertex(m, x, y, 0f).color(r, g, b, a).next();
    }

    static void vtxTex(float x, float y, float u, float v, float r, float g, float b, float a) {
        bb.vertex(m, x, y, 0f).texture(u, v).color(r, g, b, a).next();
    }

    /** Rectangulo de color plano. */
    static void rect(float x0, float y0, float x1, float y1, float r, float g, float b, float a) {
        vtx(x0, y0, r, g, b, a);
        vtx(x1, y0, r, g, b, a);
        vtx(x1, y1, r, g, b, a);
        vtx(x0, y1, r, g, b, a);
    }

    /** Segmento de linea con grosor w. */
    static void seg(float x0, float y0, float x1, float y1, float w,
                    float r, float g, float b, float a) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.001f) return;
        float nx = -dy / len * w * 0.5f;
        float ny = dx / len * w * 0.5f;
        vtx(x0 + nx, y0 + ny, r, g, b, a);
        vtx(x1 + nx, y1 + ny, r, g, b, a);
        vtx(x1 - nx, y1 - ny, r, g, b, a);
        vtx(x0 - nx, y0 - ny, r, g, b, a);
    }
}

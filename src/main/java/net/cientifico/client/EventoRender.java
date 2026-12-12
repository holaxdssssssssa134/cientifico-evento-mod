package net.cientifico.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.Random;
import net.cientifico.CientificoMod;
import net.cientifico.Dialogo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

/**
 * Dibuja toda la animacion del evento (en el HUD, encima del mundo):
 *   1. cielo verde oscuro + espiral que gira (anclada al cielo, sigue a la camara)
 *   2. grieta que se abre en el centro con rayos verdes
 *   3. el Cientifico mutado (skin 2D) asomando por la grieta, con borde brillante
 *   4. destellos de rayo, vineta y subtitulos
 */
public final class EventoRender {
    private static final Identifier TEX_SKIN = CientificoMod.id("textures/gui/cientifico.png");
    private static final Identifier TEX_JERINGA = CientificoMod.id("textures/gui/jeringa.png");

    // espiral
    private static final int BRAZOS = 4;
    private static final int N = 90;
    private static final float[][] AX = new float[BRAZOS][N + 1];
    private static final float[][] AY = new float[BRAZOS][N + 1];
    private static final float[][] ANX = new float[BRAZOS][N + 1];
    private static final float[][] ANY = new float[BRAZOS][N + 1];

    // grieta / lente
    private static final int COL = 48;
    private static final float[] CX = new float[COL + 1];
    private static final float[] TOP = new float[COL + 1];
    private static final float[] BOT = new float[COL + 1];
    private static final float[] R1 = ruido(11);
    private static final float[] R2 = ruido(23);
    private static final float[] R3 = ruido(37);

    // parametros de la figura (para el sombreado por columna)
    private static float lensCx, lensHalf, figAlpha, figBright;

    private EventoRender() {}

    // ------------------------------------------------------------------ utilidades
    private static float sin(double x) { return (float) Math.sin(x); }
    private static float cos(double x) { return (float) Math.cos(x); }
    private static float clamp(float v, float a, float b) { return v < a ? a : (v > b ? b : v); }
    private static float ramp(float t, float a, float b) { return clamp((t - a) / (b - a), 0f, 1f); }
    private static float ease(float x) { return x * x * (3f - 2f * x); }
    private static float lerp(float a, float b, float f) { return a + (b - a) * f; }

    private static float[] ruido(long seed) {
        Random r = new Random(seed);
        float[] a = new float[COL + 1];
        for (int i = 0; i <= COL; i++) {
            a[i] = r.nextFloat() * 2f - 1f;
            if (i > 0) a[i] = 0.62f * a[i - 1] + 0.38f * a[i];
        }
        return a;
    }

    /** 1 en el cielo, baja a 0 al llegar al horizonte (el suelo no se tapa). */
    private static float horiz(float y, float yH, float h) {
        return clamp((yH - y) / (0.12f * h), 0f, 1f);
    }

    // ------------------------------------------------------------------ principal
    public static void render(DrawContext ctx, float tickDelta) {
        EventoCliente.Activo e = EventoCliente.actual();
        if (e == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        Dialogo d = e.dialogo;
        float t = e.tiempo();
        float C = d.inicioCierre();
        float T = d.total();

        // lineas de tiempo (0..1)
        float sky = ease(ramp(t, 0f, 3.2f)) * (1f - ramp(t, C + 2.2f, T));
        float crack = ease(ramp(t, 2.0f, 4.4f)) * (1f - ease(ramp(t, C + 1.6f, C + 3.2f)));
        float open = ease(ramp(t, 4.0f, 6.4f)) * (1f - ease(ramp(t, C, C + 1.8f)));

        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();

        // camara -> posicion del horizonte y del centro de la espiral
        Camera cam = mc.gameRenderer.getCamera();
        float yaw = cam.getYaw();
        float pitch = MathHelper.clamp(cam.getPitch(), -85f, 85f);
        float fov = mc.options.getFov().getValue().floatValue();
        float foc = (h * 0.5f) / (float) Math.tan(Math.toRadians(fov * 0.5));
        float yH = h * 0.5f - (float) Math.tan(Math.toRadians(pitch)) * foc;
        float dyaw = MathHelper.clamp(MathHelper.wrapDegrees(e.yaw0 - yaw), -80f, 80f);
        float vcx = w * 0.5f + (float) Math.tan(Math.toRadians(dyaw)) * foc;
        float dp = MathHelper.clamp(-32f - pitch, -85f, 85f);
        float vcy = h * 0.5f + (float) Math.tan(Math.toRadians(dp)) * foc;

        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();

        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // 1) cielo + espiral
        if (sky > 0.01f) {
            Pincel.inicio(m);
            fondo(w, h, yH, sky);
            vortice(w, h, yH, vcx, vcy, t, sky);
            Pincel.fin();
        }

        // 2) lente de la grieta + figura
        float cx = w * 0.5f + sin(t * 0.8f) * w * 0.004f;
        float cy = h * 0.5f;
        if (crack > 0.01f) {
            geometria(w, h, cx, cy, crack, open);
            Pincel.inicio(m);
            relleno(t, open);
            Pincel.fin();
            if (open > 0.08f) {
                figura(m, w, h, t, open, cx, cy, crack * w * 0.56f);
            }
        }

        // 3) brillos aditivos: contorno de la grieta + rayos
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        Pincel.inicio(m);
        if (crack > 0.01f) contorno(t, w, h, crack);
        rayos(e, t, w, h, yH);
        Pincel.fin();
        RenderSystem.defaultBlendFunc();

        // 4) destellos de rayo + vineta
        Pincel.inicio(m);
        destellos(e, t, w, h);
        vineta(w, h, sky);
        Pincel.fin();

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();

        // 5) subtitulos
        subtitulos(ctx, mc, d, t, w, h);
    }

    // ------------------------------------------------------------------ cielo
    private static void fondo(int w, int h, float yH, float sky) {
        // tinte verde sobre todo el mundo
        Pincel.rect(0, 0, w, h, 0f, 0.20f, 0.02f, 0.14f * sky);
        if (yH <= 0f) return;
        float lim = Math.min(yH, h);
        int bandas = 24;
        for (int j = 0; j < bandas; j++) {
            float ya = lim * j / bandas;
            float yb = lim * (j + 1) / bandas;
            float aa = 0.85f * sky * horiz(ya, yH, h);
            float ab = 0.85f * sky * horiz(yb, yH, h);
            Pincel.vtx(0, ya, 0.01f, 0.08f, 0.02f, aa);
            Pincel.vtx(w, ya, 0.01f, 0.08f, 0.02f, aa);
            Pincel.vtx(w, yb, 0.01f, 0.08f, 0.02f, ab);
            Pincel.vtx(0, yb, 0.01f, 0.08f, 0.02f, ab);
        }
    }

    private static void vortice(int w, int h, float yH, float vcx, float vcy, float t, float sky) {
        float R = 0.95f * (float) Math.hypot(w, h);
        float fase = t * 0.28f;

        // puntos y normales de cada brazo
        for (int k = 0; k < BRAZOS; k++) {
            for (int i = 0; i <= N; i++) {
                float s = 0.015f + 0.985f * i / N;
                float r = R * s;
                float th = fase + k * (float) (Math.PI / 2) + 1.9f * (float) Math.log(1 + 9 * s);
                AX[k][i] = vcx + r * cos(th);
                AY[k][i] = vcy + r * sin(th);
            }
            for (int i = 0; i <= N; i++) {
                int j0 = Math.max(i - 1, 0);
                int j1 = Math.min(i + 1, N);
                float dx = AX[k][j1] - AX[k][j0];
                float dy = AY[k][j1] - AY[k][j0];
                float len = (float) Math.sqrt(dx * dx + dy * dy);
                if (len < 0.0001f) len = 1f;
                ANX[k][i] = -dy / len;
                ANY[k][i] = dx / len;
            }
        }

        // 3 pasadas: oscuro ancho, verde medio, nucleo brillante
        float[] kw = {0.62f, 0.32f, 0.09f};
        float[] w0 = {14f, 7f, 2.5f};
        float[][] col = {
            {0.01f, 0.20f, 0.04f, 0.60f},
            {0.06f, 0.50f, 0.10f, 0.80f},
            {0.55f, 1.00f, 0.55f, 0.70f}
        };
        for (int p = 0; p < 3; p++) {
            float[] c = col[p];
            for (int k = 0; k < BRAZOS; k++) {
                for (int i = 0; i < N; i++) {
                    float s0 = 0.015f + 0.985f * i / N;
                    float s1 = 0.015f + 0.985f * (i + 1) / N;
                    float hw0 = R * s0 * kw[p] + w0[p];
                    float hw1 = R * s1 * kw[p] + w0[p];
                    float a0 = c[3] * sky * ease(ramp(s0, 0f, 0.10f)) * (1f - 0.3f * s0)
                        * horiz(AY[k][i], yH, h);
                    float a1 = c[3] * sky * ease(ramp(s1, 0f, 0.10f)) * (1f - 0.3f * s1)
                        * horiz(AY[k][i + 1], yH, h);
                    if (a0 < 0.003f && a1 < 0.003f) continue;

                    float lx0 = AX[k][i] + ANX[k][i] * hw0, ly0 = AY[k][i] + ANY[k][i] * hw0;
                    float rx0 = AX[k][i] - ANX[k][i] * hw0, ry0 = AY[k][i] - ANY[k][i] * hw0;
                    float lx1 = AX[k][i + 1] + ANX[k][i + 1] * hw1, ly1 = AY[k][i + 1] + ANY[k][i + 1] * hw1;
                    float rx1 = AX[k][i + 1] - ANX[k][i + 1] * hw1, ry1 = AY[k][i + 1] - ANY[k][i + 1] * hw1;

                    // mitad izquierda: borde (alfa 0) -> centro
                    Pincel.vtx(lx0, ly0, c[0], c[1], c[2], 0f);
                    Pincel.vtx(AX[k][i], AY[k][i], c[0], c[1], c[2], a0);
                    Pincel.vtx(AX[k][i + 1], AY[k][i + 1], c[0], c[1], c[2], a1);
                    Pincel.vtx(lx1, ly1, c[0], c[1], c[2], 0f);
                    // mitad derecha: centro -> borde
                    Pincel.vtx(AX[k][i], AY[k][i], c[0], c[1], c[2], a0);
                    Pincel.vtx(rx0, ry0, c[0], c[1], c[2], 0f);
                    Pincel.vtx(rx1, ry1, c[0], c[1], c[2], 0f);
                    Pincel.vtx(AX[k][i + 1], AY[k][i + 1], c[0], c[1], c[2], a1);
                }
            }
        }
    }

    // ------------------------------------------------------------------ grieta
    private static void geometria(int w, int h, float cx, float cy, float crack, float open) {
        float Lw = w * 0.56f * crack;
        float H = h * 0.43f * open;
        for (int i = 0; i <= COL; i++) {
            float u = i / (float) COL;
            CX[i] = cx - Lw + 2f * Lw * u;
            float base = cy + (R1[i] * 0.035f + sin(u * 6.2832f) * 0.02f) * h * crack;
            float shape = (float) Math.pow(Math.sin(Math.PI * u), 0.75);
            float hh = H * shape;
            TOP[i] = base - hh * (1f + 0.26f * R2[i]);
            BOT[i] = base + hh * (1f + 0.26f * R3[i]);
        }
    }

    private static void relleno(float t, float open) {
        float p = 0.8f + 0.2f * sin(t * 6f);
        for (int i = 0; i < COL; i++) {
            float m0 = (TOP[i] + BOT[i]) * 0.5f;
            float m1 = (TOP[i + 1] + BOT[i + 1]) * 0.5f;
            // arriba -> centro
            Pincel.vtx(CX[i], TOP[i], 0.02f, 0.16f, 0.04f, 0.97f);
            Pincel.vtx(CX[i + 1], TOP[i + 1], 0.02f, 0.16f, 0.04f, 0.97f);
            Pincel.vtx(CX[i + 1], m1, 0.25f * p, 0.9f * p, 0.35f * p, 0.97f);
            Pincel.vtx(CX[i], m0, 0.25f * p, 0.9f * p, 0.35f * p, 0.97f);
            // centro -> abajo
            Pincel.vtx(CX[i], m0, 0.25f * p, 0.9f * p, 0.35f * p, 0.97f);
            Pincel.vtx(CX[i + 1], m1, 0.25f * p, 0.9f * p, 0.35f * p, 0.97f);
            Pincel.vtx(CX[i + 1], BOT[i + 1], 0.02f, 0.16f, 0.04f, 0.97f);
            Pincel.vtx(CX[i], BOT[i], 0.02f, 0.16f, 0.04f, 0.97f);
        }
    }

    private static void contorno(float t, int w, int h, float crack) {
        float[] ancho = {13f, 6f, 2.4f};
        float[][] col = {
            {0.10f, 1.00f, 0.20f, 0.10f},
            {0.20f, 1.00f, 0.35f, 0.28f},
            {0.75f, 1.00f, 0.80f, 0.95f}
        };
        for (int p = 0; p < 3; p++) {
            float wd = ancho[p] * (1f + 0.18f * sin(t * 9f + p));
            float[] c = col[p];
            for (int i = 0; i < COL; i++) {
                Pincel.seg(CX[i], TOP[i], CX[i + 1], TOP[i + 1], wd, c[0], c[1], c[2], c[3]);
                Pincel.seg(CX[i], BOT[i], CX[i + 1], BOT[i + 1], wd, c[0], c[1], c[2], c[3]);
            }
        }
        // fracturas secundarias que salen de la grieta
        if (crack > 0.2f) {
            Random r = new Random(5L);
            for (int b = 0; b < 8; b++) {
                int i = 3 + r.nextInt(COL - 5);
                float y0 = (TOP[i] + BOT[i]) * 0.5f;
                float dir = (b % 2 == 0) ? -1f : 1f;
                float len = h * (0.10f + r.nextFloat() * 0.16f) * crack;
                float x1 = CX[i] + (r.nextFloat() * 2f - 1f) * len * 0.6f;
                float y1 = y0 + dir * len;
                bolt(CX[i], y0, x1, y1, len * 0.10f, 100L + b, 1, 1.0f, 0.8f * crack);
            }
        }
    }

    // ------------------------------------------------------------------ figura
    private static void figura(Matrix4f m, int w, int h, float t, float open,
                               float cx, float cy, float mitadLente) {
        float apar = ease(ramp(open, 0.10f, 0.95f));
        float escala = 0.78f + 0.22f * apar + 0.012f * sin(t * 1.7f);
        float u = h * 0.085f * escala;

        float g = sin(t * 23.0) * sin(t * 7.3);
        boolean glitch = g > 0.93f;
        float gx = glitch ? sin(t * 90.0) * 7f : 0f;
        float sway = sin(t * 0.9f) * w * 0.010f;
        float surge = (1f - apar) * h * 0.12f;

        float hx = cx - 4f * u + sway + gx;
        float ht = cy + 0.01f * h - 4f * u + surge;

        lensCx = cx;
        lensHalf = Math.max(mitadLente, 1f);
        figAlpha = clamp(ramp(open, 0.08f, 0.35f), 0f, 1f);
        figBright = glitch ? 1.5f : 1.0f + 0.08f * sin(t * 5f);

        Pincel.inicioTex(m, TEX_SKIN);
        pieza(hx, ht + 8f * u, 8f * u, 12f * u, 20, 20, 8, 12, 64, 64);            // torso
        pieza(hx - 4f * u, ht + 8f * u, 4f * u, 12f * u, 44, 20, 4, 12, 64, 64);   // brazo derecho
        pieza(hx + 8f * u, ht + 8f * u, 4f * u, 12f * u, 36, 52, 4, 12, 64, 64);   // brazo izquierdo
        pieza(hx, ht, 8f * u, 8f * u, 8, 8, 8, 8, 64, 64);                         // cabeza
        pieza(hx - 0.5f * u, ht - 0.5f * u, 9f * u, 9f * u, 40, 8, 8, 8, 64, 64);  // lentes / pelo
        Pincel.fin();

        Pincel.inicioTex(m, TEX_JERINGA);
        pieza(hx + 3.65f * u, ht - 2.25f * u, 6f * u, 6f * u, 0, 0, 32, 32, 32, 32); // jeringa
        Pincel.fin();
    }

    private static float sombra(float x) {
        float d = Math.abs(x - lensCx) / lensHalf;
        return clamp(1f - 0.5f * d * d, 0.35f, 1f);
    }

    /**
     * Dibuja un rectangulo de textura recortado por la forma de la grieta:
     * columna por columna, entre el borde superior e inferior del lente.
     */
    private static void pieza(float px, float py, float pw, float ph,
                              float u0, float v0, float uw, float vh, float tw, float th) {
        for (int i = 0; i < COL; i++) {
            float xa = Math.max(CX[i], px);
            float xb = Math.min(CX[i + 1], px + pw);
            if (xb <= xa) continue;
            float ancho = CX[i + 1] - CX[i];
            if (ancho < 0.001f) continue;
            float fa = (xa - CX[i]) / ancho;
            float fb = (xb - CX[i]) / ancho;
            float tA = lerp(TOP[i], TOP[i + 1], fa), tB = lerp(TOP[i], TOP[i + 1], fb);
            float bA = lerp(BOT[i], BOT[i + 1], fa), bB = lerp(BOT[i], BOT[i + 1], fb);
            float y0a = clamp(tA, py, py + ph), y0b = clamp(tB, py, py + ph);
            float y1a = clamp(bA, py, py + ph), y1b = clamp(bB, py, py + ph);
            if (y1a <= y0a && y1b <= y0b) continue;

            float ua = (u0 + (xa - px) / pw * uw) / tw;
            float ub = (u0 + (xb - px) / pw * uw) / tw;
            float va0 = (v0 + (y0a - py) / ph * vh) / th;
            float vb0 = (v0 + (y0b - py) / ph * vh) / th;
            float va1 = (v0 + (y1a - py) / ph * vh) / th;
            float vb1 = (v0 + (y1b - py) / ph * vh) / th;

            float sa = sombra(xa) * figBright;
            float sb = sombra(xb) * figBright;
            Pincel.vtxTex(xa, y0a, ua, va0, sa * 0.88f, sa, sa * 0.88f, figAlpha);
            Pincel.vtxTex(xb, y0b, ub, vb0, sb * 0.88f, sb, sb * 0.88f, figAlpha);
            Pincel.vtxTex(xb, y1b, ub, vb1, sb * 0.88f, sb, sb * 0.88f, figAlpha);
            Pincel.vtxTex(xa, y1a, ua, va1, sa * 0.88f, sa, sa * 0.88f, figAlpha);
        }
    }

    // ------------------------------------------------------------------ rayos
    private static void rayos(EventoCliente.Activo e, float t, int w, int h, float yH) {
        for (EventoCliente.Rayo r : e.rayos) {
            float dt = t - r.inicio;
            if (dt < 0f || dt > 0.55f) continue;
            float al = dt < 0.12f ? 1f : (0.6f + 0.4f * sin(dt * 80f)) * (1f - (dt - 0.12f) / 0.43f);
            if (al <= 0.02f) continue;
            Random rnd = new Random(r.semilla);
            float x0 = w * r.x;
            float x1 = x0 + (rnd.nextFloat() - 0.5f) * 0.25f * w;
            float yFin = clamp(yH, h * 0.35f, h * 0.85f);
            bolt(x0, -5f, x1, yFin, 0.10f * yFin, r.semilla + (long) (dt * 18f), 0, 1.6f, al);
        }
    }

    /** Rayo con desplazamiento del punto medio y ramas. Se dibuja aditivo (3 capas). */
    private static void bolt(float x0, float y0, float x1, float y1, float disp,
                             long semilla, int prof, float grosor, float alfa) {
        boltRec(x0, y0, x1, y1, disp, new Random(semilla), prof, grosor, alfa);
    }

    private static void boltRec(float x0, float y0, float x1, float y1, float disp,
                                Random r, int prof, float grosor, float alfa) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 6f) return;
        float nx = -dy / len;
        float ny = dx / len;
        int pts = 33;
        float[] xs = new float[pts];
        float[] ys = new float[pts];
        xs[0] = x0;
        ys[0] = y0;
        xs[pts - 1] = x1;
        ys[pts - 1] = y1;
        int nivel = 0;
        for (int paso = (pts - 1) / 2; paso >= 1; paso /= 2, nivel++) {
            float amp = disp / (1 << nivel);
            for (int i = paso; i < pts - 1; i += 2 * paso) {
                float off = (r.nextFloat() * 2f - 1f) * amp;
                xs[i] = (xs[i - paso] + xs[i + paso]) * 0.5f + nx * off;
                ys[i] = (ys[i - paso] + ys[i + paso]) * 0.5f + ny * off;
            }
        }
        for (int i = 0; i < pts - 1; i++) {
            Pincel.seg(xs[i], ys[i], xs[i + 1], ys[i + 1], grosor * 7f, 0.15f, 1f, 0.30f, alfa * 0.12f);
            Pincel.seg(xs[i], ys[i], xs[i + 1], ys[i + 1], grosor * 3f, 0.30f, 1f, 0.45f, alfa * 0.35f);
            Pincel.seg(xs[i], ys[i], xs[i + 1], ys[i + 1], grosor * 1.2f, 0.90f, 1f, 0.90f, alfa);
        }
        if (prof < 2) {
            for (int i = 4; i < pts - 4; i++) {
                if (r.nextFloat() < 0.07f) {
                    float bx = xs[i] + (r.nextFloat() * 2f - 1f) * 0.25f * len;
                    float by = ys[i] + (0.12f + 0.2f * r.nextFloat()) * len;
                    boltRec(xs[i], ys[i], bx, by, disp * 0.5f, r, prof + 1, grosor * 0.6f, alfa * 0.7f);
                }
            }
        }
    }

    // ------------------------------------------------------------------ destellos / vineta
    private static void destellos(EventoCliente.Activo e, float t, int w, int h) {
        for (EventoCliente.Rayo r : e.rayos) {
            float dt = t - r.inicio;
            if (dt < 0f || dt > 0.8f) continue;
            float a = 0.28f * (float) Math.exp(-dt * 9f);
            if (dt > 0.17f && dt < 0.30f) a += 0.12f;
            Pincel.rect(0, 0, w, h, 0.6f, 1f, 0.7f, a);
        }
    }

    private static void vineta(int w, int h, float sky) {
        float a = 0.65f * sky;
        float fh = 0.22f * h;
        float fw = 0.20f * w;
        // arriba
        Pincel.vtx(0, 0, 0f, 0.04f, 0f, a);
        Pincel.vtx(w, 0, 0f, 0.04f, 0f, a);
        Pincel.vtx(w, fh, 0f, 0.04f, 0f, 0f);
        Pincel.vtx(0, fh, 0f, 0.04f, 0f, 0f);
        // abajo
        Pincel.vtx(0, h - fh, 0f, 0.04f, 0f, 0f);
        Pincel.vtx(w, h - fh, 0f, 0.04f, 0f, 0f);
        Pincel.vtx(w, h, 0f, 0.04f, 0f, a);
        Pincel.vtx(0, h, 0f, 0.04f, 0f, a);
        // izquierda
        Pincel.vtx(0, 0, 0f, 0.04f, 0f, a);
        Pincel.vtx(fw, 0, 0f, 0.04f, 0f, 0f);
        Pincel.vtx(fw, h, 0f, 0.04f, 0f, 0f);
        Pincel.vtx(0, h, 0f, 0.04f, 0f, a);
        // derecha
        Pincel.vtx(w - fw, 0, 0f, 0.04f, 0f, 0f);
        Pincel.vtx(w, 0, 0f, 0.04f, 0f, a);
        Pincel.vtx(w, h, 0f, 0.04f, 0f, a);
        Pincel.vtx(w - fw, h, 0f, 0.04f, 0f, 0f);
    }

    // ------------------------------------------------------------------ subtitulos
    private static void subtitulos(DrawContext ctx, MinecraftClient mc, Dialogo d, float t, int w, int h) {
        float ts = t - d.inicioVoz();
        List<Dialogo.Subtitulo> lista = d.subtitulos();
        Dialogo.Subtitulo act = null;
        float lim = 0f;
        for (int i = 0; i < lista.size(); i++) {
            Dialogo.Subtitulo s = lista.get(i);
            float fin = s.fin() + (i == lista.size() - 1 ? 1.0f : 0.6f);
            if (i + 1 < lista.size()) fin = Math.min(fin, lista.get(i + 1).inicio());
            if (ts >= s.inicio() - 0.05f && ts < fin) {
                act = s;
                lim = fin;
                break;
            }
        }
        if (act == null) return;

        float aIn = clamp((ts - (act.inicio() - 0.05f)) / 0.15f, 0f, 1f);
        float aOut = clamp((lim - ts) / 0.20f, 0f, 1f);
        float al = Math.min(aIn, aOut);

        TextRenderer tr = mc.textRenderer;
        int maxW = Math.min(w - 40, 330);
        List<OrderedText> lineas = tr.wrapLines(Text.literal(act.texto()), maxW);
        Text etiqueta = Text.literal("Científico").formatted(Formatting.GREEN, Formatting.BOLD);

        int anchoTexto = tr.getWidth(etiqueta);
        for (OrderedText l : lineas) anchoTexto = Math.max(anchoTexto, tr.getWidth(l));
        int boxW = anchoTexto + 16;
        int boxH = (lineas.size() + 1) * 10 + 10;
        int x0 = (w - boxW) / 2;
        int x1 = x0 + boxW;
        int y1 = h - 72;
        int y0 = y1 - boxH;

        int fondo = ((int) (al * 170f)) << 24;
        int borde = (((int) (al * 150f)) << 24) | 0x30FF50;
        ctx.fill(x0, y0, x1, y1, fondo);
        ctx.fill(x0, y0, x1, y0 + 1, borde);
        ctx.fill(x0, y1 - 1, x1, y1, borde);
        ctx.fill(x0, y0, x0 + 1, y1, borde);
        ctx.fill(x1 - 1, y0, x1, y1, borde);

        int ca = Math.max(5, (int) (al * 255f)) << 24;
        ctx.drawTextWithShadow(tr, etiqueta, x0 + 8, y0 + 5, 0x55FF55 | ca);
        for (int i = 0; i < lineas.size(); i++) {
            OrderedText l = lineas.get(i);
            ctx.drawTextWithShadow(tr, l, (w - tr.getWidth(l)) / 2, y0 + 15 + i * 10, 0xFFFFFF | ca);
        }
    }
}

#!/usr/bin/env python3
"""
Genera las texturas del Cientifico mutado:
  - cientifico.png : skin 64x64 (formato clasico de Minecraft, brazos de 4 px)
  - jeringa.png    : sprite 32x32 de la jeringa clavada en la cabeza

Puedes reemplazar cientifico.png por CUALQUIER skin 64x64 tuya y el mod la usa igual
(se dibuja cara, capa de sombrero/lentes, torso y brazos).
Uso:  python3 tools/generar_texturas.py
Requiere: pip install pillow
"""
import os
import random
from PIL import Image

random.seed(7)
OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources",
                   "assets", "cientifico", "textures", "gui")
os.makedirs(OUT, exist_ok=True)

# ---------- paleta ----------
SK   = (92, 148, 72)      # piel verde
SK_D = (64, 112, 54)
SK_L = (128, 176, 84)
SK_X = (186, 210, 98)     # tumores / pus
VEIN = (52, 70, 96)
COAT   = (206, 214, 200)  # bata
COAT_S = (172, 184, 168)
COAT_D = (128, 138, 126)
STAIN  = (118, 168, 88)
BLOOD  = (58, 96, 40)
PANTS  = (52, 58, 70)
BOOT   = (30, 30, 34)
FRAME  = (24, 24, 28)
EYE    = (214, 255, 72)
HAIR   = (150, 150, 138)
TEETH  = (212, 216, 150)
MOUTH  = (38, 14, 14)


def mk(size=(64, 64)):
    return Image.new("RGBA", size, (0, 0, 0, 0))


def put(px, x, y, c, a=255):
    if 0 <= x < px.size[0] and 0 <= y < px.size[1]:
        px.putpixel((x, y), (c[0], c[1], c[2], a))


def jitter(c, v):
    d = random.randint(-v, v)
    return tuple(max(0, min(255, k + d)) for k in c)


def rect(img, x, y, w, h, c, v=0, a=255):
    for j in range(y, y + h):
        for i in range(x, x + w):
            put(img, i, j, jitter(c, v) if v else c, a)


# ------------------------------------------------------------------ skin
skin = mk()

# --- cabeza: todas las caras (top, bottom, right, front, left, back)
for (x, y) in [(8, 0), (16, 0), (0, 8), (8, 8), (16, 8), (24, 8)]:
    rect(skin, x, y, 8, 8, SK, v=9)

# manchas oscuras y tumores en los costados
for (x, y) in [(0, 8), (16, 8), (24, 8)]:
    for _ in range(9):
        put(skin, x + random.randint(0, 7), y + random.randint(0, 7), SK_D)
    for _ in range(3):
        put(skin, x + random.randint(0, 7), y + random.randint(2, 7), VEIN)

# pelo ralo arriba (top) y borde superior
for i in range(8):
    for j in range(8):
        if random.random() < 0.35:
            put(skin, 8 + i, 0 + j, HAIR)
for (x, y) in [(0, 8), (8, 8), (16, 8), (24, 8)]:
    for i in range(8):
        if random.random() < 0.5:
            put(skin, x + i, y, HAIR)

# --- cara (front) origen (8,8)
fx, fy = 8, 8
# frente: tumor + cicatrices
for (i, j, c) in [(6, 1, SK_L), (7, 1, SK_X), (6, 2, SK_X), (7, 2, SK_L), (5, 1, SK_D)]:
    put(skin, fx + i, fy + j, c)
for i in range(2, 5):
    put(skin, fx + i, fy + 1, SK_D)
# venas en las mejillas
for (i, j) in [(0, 5), (0, 6), (1, 6), (7, 5), (7, 6), (6, 7)]:
    put(skin, fx + i, fy + j, VEIN)
# ojos brillantes (dentro de los lentes)
for (i, j) in [(1, 3), (2, 3), (1, 4), (2, 4)]:
    put(skin, fx + i, fy + j, EYE)
put(skin, fx + 2, fy + 4, (30, 60, 10))              # pupila izq
for (i, j) in [(5, 3), (6, 3), (5, 4), (6, 4)]:
    put(skin, fx + i, fy + j, (240, 255, 120))
put(skin, fx + 5, fy + 3, (30, 60, 10))              # pupila der (hinchada)
put(skin, fx + 6, fy + 5, SK_L)                      # parpado hinchado
# nariz
put(skin, fx + 3, fy + 5, SK_D)
put(skin, fx + 4, fy + 5, SK_D)
put(skin, fx + 3, fy + 6, (40, 70, 35))
put(skin, fx + 4, fy + 6, (40, 70, 35))
# boca con dientes irregulares + baba
for i in range(2, 6):
    put(skin, fx + i, fy + 7, MOUTH)
for i in (2, 4, 5):
    put(skin, fx + i, fy + 6 if i != 4 else fy + 7, TEETH)
put(skin, fx + 2, fy + 7, TEETH)
put(skin, fx + 6, fy + 7, (176, 224, 96))
put(skin, fx + 6, fy + 6, (176, 224, 96))

# --- capa sombrero (hat layer): origen (32,0). Cara frontal = (40,8)
hx, hy = 40, 8
# marco de los lentes
for i in range(0, 8):
    put(skin, hx + i, hy + 2, FRAME)                  # barra superior
for j in range(2, 6):
    put(skin, hx + 0, hy + j, FRAME)                  # borde izq
    put(skin, hx + 7, hy + j, FRAME)                  # borde der
for i in (0, 1, 2, 5, 6, 7):
    put(skin, hx + i, hy + 5, FRAME)                  # barra inferior (hueco en la nariz)
put(skin, hx + 3, hy + 3, FRAME)                      # puente
put(skin, hx + 4, hy + 3, FRAME)
# cristal translucido verde
for (i, j) in [(1, 3), (2, 3), (1, 4), (2, 4), (5, 3), (6, 3), (5, 4), (6, 4)]:
    put(skin, hx + i, hy + j, (130, 255, 120), 60)
# lente derecho roto
for (i, j) in [(6, 3), (5, 4), (6, 5)]:
    put(skin, hx + i, hy + j, (235, 250, 235), 200)
# correa de los lentes por los lados y atras
for (ox, oy) in [(32, 8), (48, 8), (56, 8)]:
    for i in range(8):
        put(skin, ox + i, oy + 3, FRAME)
# mechones de pelo sobre la frente y arriba
for i in range(8):
    if random.random() < 0.55:
        put(skin, hx + i, hy + 0, HAIR)
    if random.random() < 0.25:
        put(skin, hx + i, hy + 1, HAIR)
for i in range(8):
    for j in range(8):
        if random.random() < 0.18:
            put(skin, 40 + i, 0 + j, HAIR)

# --- torso: front (20,20) 8x12, back (32,20), right (16,20) 4x12, left (28,20) 4x12, top (20,16), bottom (28,16)
for (x, y, w, h) in [(20, 16, 8, 4), (28, 16, 8, 4), (16, 20, 4, 12), (20, 20, 8, 12),
                     (28, 20, 4, 12), (32, 20, 8, 12)]:
    rect(skin, x, y, w, h, COAT, v=6)
tx, ty = 20, 20
# bata abierta: pecho verde al centro
for j in range(0, 6):
    for i in (3, 4):
        put(skin, tx + i, ty + j, jitter(SK_D, 8))
put(skin, tx + 3, ty + 0, SK)
put(skin, tx + 4, ty + 0, SK)
# solapas
for j in range(0, 5):
    put(skin, tx + 2, ty + j, COAT_S)
    put(skin, tx + 5, ty + j, COAT_S)
# botones
for j in (7, 10):
    put(skin, tx + 3, ty + j, COAT_D)
    put(skin, tx + 4, ty + j, COAT_D)
# bolsillo
for i in range(0, 3):
    put(skin, tx + i, ty + 7, COAT_D)
for j in range(7, 10):
    put(skin, tx + 0, ty + j, COAT_D)
# manchas verdes y sangre oscura
for _ in range(14):
    put(skin, tx + random.randint(0, 7), ty + random.randint(2, 11), STAIN)
for (i, j) in [(0, 9), (1, 9), (0, 10), (1, 10), (2, 10), (0, 11), (1, 11), (6, 8), (6, 9), (7, 9)]:
    put(skin, tx + i, ty + j, BLOOD)
# borde inferior rasgado (se ve la piel)
for i in range(8):
    if random.random() < 0.5:
        put(skin, tx + i, ty + 11, SK_D)
    if random.random() < 0.25:
        put(skin, tx + i, ty + 10, SK_D)
# mutacion: bulto/costilla hinchada en el lado derecho
for (i, j) in [(6, 4), (7, 4), (6, 5), (7, 5)]:
    put(skin, tx + i, ty + j, SK_X)
put(skin, tx + 6, ty + 4, SK_L)


# --- brazos: derecho origen (40,16) y izquierdo origen (32,48)
def brazo(ox, oy):
    # top, bottom, right, front, left, back  (cada una 4 de ancho)
    for (x, y, w, h) in [(ox + 4, oy, 4, 4), (ox + 8, oy, 4, 4), (ox, oy + 4, 4, 12),
                         (ox + 4, oy + 4, 4, 12), (ox + 8, oy + 4, 4, 12), (ox + 12, oy + 4, 4, 12)]:
        if h == 4:
            rect(skin, x, y, w, h, COAT, v=6)
        else:
            rect(skin, x, y, w, h, COAT, v=6)
            # antebrazo/mano verde (ultimas 4 filas), con manga rasgada irregular
            for j in range(8, 12):
                for i in range(w):
                    rasgado = (j == 8 and random.random() < 0.5)
                    put(skin, x + i, y + j, jitter(COAT_S if rasgado else SK, 8))
            for i in range(w):
                put(skin, x + i, y + 11, SK_D)           # garras oscuras
            for _ in range(3):
                put(skin, x + random.randint(0, w - 1), y + random.randint(3, 7), STAIN)
            put(skin, x + random.randint(0, w - 1), y + 9, VEIN)


brazo(40, 16)
brazo(32, 48)

# --- piernas (solo para que la skin sea valida): derecha (0,16) izquierda (16,48)
for (ox, oy) in [(0, 16), (16, 48)]:
    for (x, y, w, h) in [(ox + 4, oy, 4, 4), (ox + 8, oy, 4, 4), (ox, oy + 4, 4, 12),
                         (ox + 4, oy + 4, 4, 12), (ox + 8, oy + 4, 4, 12), (ox + 12, oy + 4, 4, 12)]:
        rect(skin, x, y, w, h, PANTS, v=5)
        if h == 12:
            rect(skin, x, y + 9, w, 3, BOOT, v=3)

skin.save(os.path.join(OUT, "cientifico.png"))

# ------------------------------------------------------------------ jeringa 32x32
sy = mk((32, 32))
x0, y0 = 4.0, 28.0          # punta de la aguja (abajo-izquierda)
x1, y1 = 29.0, 3.0          # pulgar del embolo (arriba-derecha)
L = ((x1 - x0) ** 2 + (y1 - y0) ** 2) ** 0.5
dx, dy = (x1 - x0) / L, (y1 - y0) / L
nx, ny = -dy, dx
for y in range(32):
    for x in range(32):
        rx, ry = x + 0.5 - x0, y + 0.5 - y0
        a = (rx * dx + ry * dy) / L       # 0..1 a lo largo
        p = rx * nx + ry * ny              # distancia perpendicular
        ap = abs(p)
        if a < 0 or a > 1:
            continue
        if a < 0.20 and ap < 0.7:                          # aguja
            put(sy, x, y, (205, 210, 218))
        elif 0.20 <= a < 0.26 and ap < 1.7:                # base de la aguja
            put(sy, x, y, (70, 150, 220))
        elif 0.26 <= a < 0.72 and ap < 3.2:                # cuerpo de vidrio
            if ap > 2.4 or a < 0.28 or a > 0.70:
                put(sy, x, y, (150, 175, 170))             # borde
            elif a < 0.56:
                put(sy, x, y, (120, 255, 70))              # liquido toxico
            else:
                put(sy, x, y, (210, 235, 225), 215)        # vidrio vacio
        elif 0.72 <= a < 0.77 and ap < 5.0:                # aleta
            put(sy, x, y, (190, 195, 200))
        elif 0.77 <= a < 0.93 and ap < 0.9:                # varilla del embolo
            put(sy, x, y, (170, 175, 180))
        elif 0.93 <= a <= 1.0 and ap < 3.6:                # pulgar
            put(sy, x, y, (190, 195, 200))
# marcas de graduacion
for k in range(5):
    a = 0.30 + k * 0.08
    cx, cy = x0 + dx * L * a, y0 + dy * L * a
    for s in (-3, -2):
        put(sy, int(cx + nx * s), int(cy + ny * s), (60, 80, 70))
sy.save(os.path.join(OUT, "jeringa.png"))
print("Texturas generadas en", os.path.abspath(OUT))

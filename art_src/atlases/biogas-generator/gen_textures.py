# -*- coding: utf-8 -*-
"""Gera texturas pixel-art (32x32 px, UV 16) do Biogas Generator multibloco IC2.
Sem anti-aliasing: tudo desenhado pixel a pixel. Saida: PNGs nesta pasta."""
import math, os, random
from PIL import Image

W = 32
OUT = os.path.dirname(os.path.abspath(__file__))

# ---------------------------------------------------------------- paletas
def P(base, d, dd, l, h):
    return dict(b=base, d=d, dd=dd, l=l, h=h)

DSTEEL = P((58, 64, 70), (44, 49, 54), (30, 34, 38), (76, 84, 90), (98, 106, 112))
GUN    = P((74, 80, 88), (58, 63, 70), (40, 44, 50), (94, 101, 108), (120, 127, 134))
PIPE   = P((112, 119, 127), (90, 96, 104), (64, 69, 76), (138, 145, 152), (170, 176, 182))
LSTEEL = P((148, 154, 162), (124, 130, 138), (96, 102, 110), (170, 176, 184), (196, 200, 206))
IC2G   = P((79, 79, 79), (66, 66, 66), (52, 52, 52), (95, 95, 95), (108, 108, 108))
OLIVE  = P((118, 130, 78), (96, 106, 62), (66, 74, 42), (141, 153, 94), (164, 174, 114))
COPPER = P((186, 106, 60), (150, 80, 44), (108, 56, 30), (214, 138, 86), (238, 172, 118))
BRASS  = P((194, 158, 70), (158, 124, 50), (116, 88, 34), (220, 188, 98), (242, 216, 142))
RED    = P((176, 40, 36), (138, 28, 28), (96, 20, 20), (206, 62, 52), (232, 104, 90))
HEAT   = P((118, 104, 92), (94, 82, 74), (66, 58, 52), (144, 128, 112), (168, 150, 128))
ALU    = P((176, 180, 184), (150, 154, 160), (118, 122, 128), (198, 202, 206), (222, 224, 228))
BLACK = (22, 22, 24); YEL = (212, 184, 56); YEL_L = (236, 208, 80); HZ_BLK = (34, 32, 28)
GREEN = (57, 168, 21); GREEN_L = (98, 210, 52); GREEN_D = (36, 110, 14); SCREEN = (32, 40, 24)
LED_R = (210, 44, 30); LED_Y = (236, 200, 50); DIAL = (222, 222, 212)


def new(c):
    return Image.new('RGBA', (W, W), tuple(c) + (255,))


def px(im, x, y, c):
    if 0 <= x < W and 0 <= y < W:
        im.putpixel((int(x), int(y)), tuple(c) + (255,))


def rect(im, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px(im, x, y, c)


def bevel(im, x0, y0, x1, y1, lt, dk):
    for x in range(x0, x1 + 1):
        px(im, x, y0, lt); px(im, x, y1, dk)
    for y in range(y0, y1 + 1):
        px(im, x0, y, lt); px(im, x1, y, dk)


def noise(im, pal, seed, p=0.10, x0=0, y0=0, x1=W - 1, y1=W - 1):
    r = random.Random(seed)
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if im.getpixel((x, y))[:3] == pal['b'] and r.random() < p:
                px(im, x, y, pal['d'] if r.random() < 0.5 else pal['l'])


def rivet(im, x, y, pal):
    px(im, x, y, pal['h']); px(im, x + 1, y, pal['l'])
    px(im, x, y + 1, pal['l']); px(im, x + 1, y + 1, pal['d'])
    px(im, x + 2, y + 1, pal['dd']); px(im, x + 1, y + 2, pal['dd']); px(im, x + 2, y + 2, pal['dd'])


def disc(im, cx, cy, r, c, r0=-1.0):
    for y in range(W):
        for x in range(W):
            dd = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if r0 < dd <= r:
                px(im, x, y, c)


def shade_disc(im, cx, cy, r, pal, r0=-1.0):
    """disco com luz vinda do canto superior esquerdo (4 tons, sem blur)."""
    for y in range(W):
        for x in range(W):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            dd = math.hypot(dx, dy)
            if r0 < dd <= r:
                k = (-dx - dy) / (r * 1.42)
                c = pal['h'] if k > 0.45 else pal['l'] if k > 0.1 else pal['b'] if k > -0.3 else pal['d']
                px(im, x, y, c)


def hbands(im, rows, x0=0, x1=W - 1):
    for y, c in enumerate(rows):
        for x in range(x0, x1 + 1):
            px(im, x, y, c)


def cyl_rows(pal):
    """perfil vertical de um cilindro deitado (32 linhas)."""
    seq = [('dd', 2), ('d', 4), ('b', 5), ('l', 4), ('h', 3), ('l', 3), ('b', 5), ('d', 4), ('dd', 2)]
    rows = []
    for k, n in seq:
        rows += [pal[k]] * n
    return rows


T = {}

# ---------------------------------------------------------------- skid_base
im = new(DSTEEL['b']); noise(im, DSTEEL, 1)
for gx in (0, 16):
    for gy in (0, 16):
        bevel(im, gx, gy, gx + 15, gy + 15, DSTEEL['l'], DSTEEL['dd'])
        for (a, b) in ((3, 6), (9, 3), (6, 10), (11, 9)):  # chapa xadrez
            px(im, gx + a, gy + b, DSTEEL['h']); px(im, gx + a + 1, gy + b + 1, DSTEEL['d'])
        for (a, b) in ((2, 2), (12, 2), (2, 12), (12, 12)):
            rivet(im, gx + a, gy + b, DSTEEL)
T['skid_steel'] = im

im = new(DSTEEL['b'])
prof = [DSTEEL['h'], DSTEEL['l'], DSTEEL['b'], DSTEEL['d'], DSTEEL['d'], DSTEEL['d'], DSTEEL['dd'], DSTEEL['l'], DSTEEL['dd']]
for y in range(W):
    for x in range(W):
        px(im, x, y, prof[y % 9])
for y0 in (0, 9, 18, 27):
    for x in (3, 11, 19, 27):
        px(im, x, y0 + 3, DSTEEL['h']); px(im, x + 1, y0 + 3, DSTEEL['l']); px(im, x + 1, y0 + 4, DSTEEL['dd'])
    for x in (15,):
        for y in range(y0 + 2, min(y0 + 6, W - 1) + 1):
            px(im, x, y, DSTEEL['dd']); px(im, x + 1, y, DSTEEL['l'])
T['skid_flange'] = im

im = new(BRASS['d'])
shade_disc(im, 16, 16, 15.5, BRASS)
disc(im, 16, 16, 11.5, PIPE['b'])
shade_disc(im, 16, 16, 11.5, PIPE, 9.5)
disc(im, 16, 16, 9.5, BLACK)
disc(im, 14, 14, 3, (34, 36, 40))
for a in range(0, 360, 90):
    bx = 16 + 13 * math.cos(math.radians(a + 45)); by = 16 + 13 * math.sin(math.radians(a + 45))
    rect(im, int(bx) - 1, int(by) - 1, int(bx), int(by), BRASS['dd'])
T['port_flange'] = im

im = new(BRASS['b']); noise(im, BRASS, 3, 0.18)
for y in range(0, W, 4):
    for x in range(W):
        px(im, x, y, BRASS['l'] if y % 8 == 0 else BRASS['d'])
T['brass'] = im

# ---------------------------------------------------------------- engine_core
im = new(GUN['b']); noise(im, GUN, 4)
for y in range(W):
    m = y % 8
    if m in (5, 6, 7):
        for x in range(W):
            px(im, x, y, (GUN['l'], GUN['h'], GUN['dd'])[m - 5])
for y in (1, 17):
    for x in (3, 11, 19, 27):
        rivet(im, x, y, GUN)
for y in range(W):
    px(im, 0, y, GUN['dd'])
T['engine_gunmetal'] = im

im = new(GUN['d']); noise(im, GUN, 5, 0.15)
for (bx, by) in ((2, 6), (27, 6), (2, 23), (27, 23)):
    rivet(im, bx, by, GUN)
for i in range(40):  # coroa dentada
    a = math.radians(i * 9)
    c = LSTEEL['l'] if i % 2 == 0 else GUN['dd']
    for rr in (9.0, 9.8):
        px(im, int(16 + rr * math.cos(a)), int(16 + rr * math.sin(a)), c)
shade_disc(im, 16, 16, 8.5, GUN)
disc(im, 16, 16, 8.5, GUN['dd'], 7.6)
for k in range(6):
    a = math.radians(k * 60 + 30)
    px(im, int(16 + 5.5 * math.cos(a)), int(16 + 5.5 * math.sin(a)), BLACK)
shade_disc(im, 16, 16, 3.2, LSTEEL)
rect(im, 15, 15, 16, 16, GUN['dd'])
T['flywheel'] = im

im = new(PIPE['b'])
hbands(im, cyl_rows(PIPE))
for cx in (12, 28):
    for y in range(W):
        px(im, cx, y, PIPE['dd']); px(im, cx + 1, y, LSTEEL['h'] if 13 <= y <= 19 else LSTEEL['l']); px(im, cx + 2, y, PIPE['d'])
T['pipe_steel'] = im

im = new(PIPE['d'])
shade_disc(im, 16, 16, 15.9, PIPE)
disc(im, 16, 16, 11, PIPE['dd'])
disc(im, 16, 16, 10, BLACK)
disc(im, 18, 18, 5, (12, 12, 13))
T['pipe_end'] = im

im = new(COPPER['b'])
hbands(im, cyl_rows(COPPER))
for cx in (5, 21):
    rect(im, cx, 9, cx + 4, 22, BRASS['b']); bevel(im, cx, 9, cx + 4, 22, BRASS['h'], BRASS['dd'])
    rect(im, cx + 1, 14, cx + 3, 16, BLACK)
T['copper_rail'] = im

im = new(DSTEEL['b']); noise(im, DSTEEL, 6, 0.15)
bevel(im, 0, 3, 31, 28, DSTEEL['l'], DSTEEL['dd'])
for (bx, by) in ((2, 5), (27, 5), (2, 24), (27, 24)):
    rivet(im, bx, by, DSTEEL)
rect(im, 6, 8, 25, 15, LSTEEL['b']); bevel(im, 6, 8, 25, 15, LSTEEL['h'], LSTEEL['dd'])
for y in (10, 13):
    rect(im, 8, y, 21 if y == 10 else 17, y, BLACK)
rect(im, 21, 18, 25, 22, BLACK); rect(im, 22, 19, 24, 21, GREEN); px(im, 22, 19, GREEN_L)
shade_disc(im, 10.5, 21.5, 3.5, BRASS); disc(im, 10.5, 21.5, 1.5, BLACK)
T['sensor_box'] = im

# ---------------------------------------------------------------- cylinder_heads
im = new(OLIVE['b'])
for y in range(W):
    c = (OLIVE['h'], OLIVE['b'], OLIVE['dd'])[y % 3]
    for x in range(W):
        px(im, x, y, c)
noise(im, OLIVE, 7, 0.12)
for y in range(W):
    px(im, 0, y, OLIVE['dd']); px(im, 31, y, OLIVE['dd'])
    px(im, 15, y, OLIVE['d']); px(im, 16, y, OLIVE['d'])
T['cyl_fins'] = im

im = new(LSTEEL['b']); noise(im, LSTEEL, 8, 0.15)
bevel(im, 0, 8, 31, 23, LSTEEL['h'], LSTEEL['dd'])
for y in (12, 18):
    for x in range(3, 29):
        px(im, x, y, LSTEEL['h']); px(im, x, y + 1, LSTEEL['dd'])
rect(im, 9, 14, 22, 16, OLIVE['l']); bevel(im, 9, 14, 22, 16, OLIVE['h'], OLIVE['dd'])
for bx in (3, 27):
    rivet(im, bx, 14, BRASS)
T['valve_cover'] = im

im = new(LSTEEL['b'])
for y in range(W):
    for x in range(W):
        if (x + y) % 5 == 0:
            px(im, x, y, LSTEEL['l'])
        elif (x + y) % 7 == 3:
            px(im, x, y, LSTEEL['d'])
for g in (0, 16):
    bevel(im, g, 0, g + 15, 31, LSTEEL['h'], LSTEEL['dd'])
    for y in (2, 27):
        rivet(im, g + 2, y, LSTEEL); rivet(im, g + 11, y, LSTEEL)
T['steel_light'] = im

im = new(ALU['b']); noise(im, ALU, 9, 0.15)
for y, k in zip(range(11, 21), ['d', 'b', 'l', 'h', 'h', 'l', 'l', 'b', 'd', 'dd']):
    for x in range(6, 26):
        px(im, x, y, ALU[k])
for x in range(0, W, 2):
    px(im, x, 9, ALU['dd']); px(im, x, 22, ALU['dd'])
for bx in (1, 28):
    rivet(im, bx, 11, LSTEEL); rivet(im, bx, 18, LSTEEL)
T['plenum'] = im

# ---------------------------------------------------------------- red_filters
im = new(RED['b'])
cols = [RED['d']] * 4 + [RED['l']] * 4 + [RED['h']] * 5 + [RED['b']] * 6 + [RED['d']] * 7 + [RED['dd']] * 6
for x, c in enumerate(cols):
    for y in range(W):
        px(im, x, y, c)
lcols = [LSTEEL['d']] * 4 + [LSTEEL['l']] * 4 + [LSTEEL['h']] * 5 + [LSTEEL['b']] * 6 + [LSTEEL['d']] * 7 + [LSTEEL['dd']] * 6
for y in list(range(0, 6)) + [11, 12, 21, 22] + list(range(28, 32)):
    for x, c in enumerate(lcols):
        px(im, x, y, c if y not in (5, 28) else LSTEEL['dd'])
rect(im, 9, 14, 22, 19, (230, 226, 210)); rect(im, 11, 16, 20, 16, BLACK); rect(im, 11, 18, 17, 18, RED['dd'])
T['red_filter'] = im

im = new(DSTEEL['d'])
shade_disc(im, 16, 16, 15, LSTEEL)
disc(im, 16, 16, 15, LSTEEL['dd'], 14)
shade_disc(im, 16, 16, 6, PIPE)
disc(im, 16, 16, 2.5, BLACK)
T['filter_cap'] = im

im = new(PIPE['b'])
hbands(im, [PIPE['h'], PIPE['l'], PIPE['l']] + [PIPE['b']] * 26 + [PIPE['d'], PIPE['dd'], PIPE['dd']])
noise(im, PIPE, 10, 0.12, 0, 3, 31, 28)
for x in range(3, W, 8):
    rect(im, x, 13, x + 2, 17, LSTEEL['b']); bevel(im, x, 13, x + 2, 17, LSTEEL['h'], PIPE['dd'])
    rect(im, x, 26, x + 2, 28, BLACK)
T['manifold'] = im

# ---------------------------------------------------------------- control_panel
im = new(IC2G['b'])
bevel(im, 0, 0, 31, 31, IC2G['h'], IC2G['dd']); bevel(im, 1, 1, 30, 30, IC2G['l'], IC2G['d'])
rect(im, 3, 3, 28, 28, SCREEN); bevel(im, 2, 2, 29, 29, IC2G['dd'], IC2G['h'])
for cx in (9.5, 22.5):
    disc(im, cx, 10, 5.5, IC2G['dd']); disc(im, cx, 10, 4.6, DIAL)
    for a in (200, 270, 340):
        r = math.radians(a)
        px(im, int(cx + 3.6 * math.cos(r)), int(10 + 3.6 * math.sin(r)), IC2G['dd'])
    ang = math.radians(300 if cx < 15 else 240)
    for t in (0.5, 1.5, 2.5, 3.3):
        px(im, int(cx + t * math.cos(ang)), int(10 + t * math.sin(ang)), LED_R)
    px(im, int(cx), 10, BLACK)
rect(im, 5, 18, 26, 22, BLACK)
rect(im, 6, 19, 20, 21, GREEN); rect(im, 6, 19, 20, 19, GREEN_L); rect(im, 6, 21, 20, 21, GREEN_D)
for x in (10, 15, 20):
    px(im, x, 17, IC2G['h'])
for i, c in enumerate((GREEN_L, LED_Y, LED_R)):
    x = 6 + i * 5
    rect(im, x, 25, x + 2, 26, c); px(im, x, 25, (240, 240, 230))
rect(im, 21, 24, 26, 27, IC2G['l']); bevel(im, 21, 24, 26, 27, IC2G['h'], IC2G['dd']); rect(im, 23, 25, 24, 26, LED_R)
T['ctrl_panel'] = im

im = new(IC2G['b']); noise(im, IC2G, 11, 0.10)
for g in (0, 16):
    for h in (0, 16):
        bevel(im, g, h, g + 15, h + 15, IC2G['h'], IC2G['dd'])
        bevel(im, g + 1, h + 1, g + 14, h + 14, IC2G['l'], IC2G['d'])
        rivet(im, g + 2, h + 2, IC2G); rivet(im, g + 11, h + 11, IC2G)
T['ic2_casing'] = im

# ---------------------------------------------------------------- overhead_piping
im = new(HEAT['b']); noise(im, HEAT, 12, 0.14)
for y in range(1, W, 4):
    for x in range(1 + (2 if (y // 4) % 2 else 0), W, 4):
        px(im, x, y, BLACK); px(im, x + 1, y, (40, 34, 30)); px(im, x, y + 1, HEAT['dd']); px(im, x + 1, y + 1, HEAT['l'])
for x in range(W):
    px(im, x, 0, HEAT['h']); px(im, x, 31, HEAT['dd'])
T['muffler_perf'] = im

im = new(HEAT['b'])
rows = cyl_rows(HEAT)
hbands(im, rows)
tint = [(96, 98, 118), (120, 108, 96), (150, 118, 78)]
for x in range(W):
    for y in range(W):
        if (x // 5) % 3 == 1 and 4 <= y <= 27:
            c = im.getpixel((x, y))[:3]
            px(im, x, y, tuple((a * 3 + b) // 4 for a, b in zip(c, tint[(x // 15) % 3])))
for cx in (0, 16):
    for y in range(W):
        px(im, cx, y, HEAT['dd']); px(im, cx + 1, y, HEAT['h'])
T['exhaust_heat'] = im

# ---------------------------------------------------------------- turbo
im = new(ALU['b']); noise(im, ALU, 13, 0.2)
for t in range(0, 900):
    a = math.radians(t * 0.8)
    r = 2.5 + t * 0.0135
    x, y = 16 + r * math.cos(a), 16 + r * 0.7 * math.sin(a)
    px(im, x, y, ALU['dd'] if t % 3 else ALU['d'])
    px(im, x - 1, y - 1, ALU['h'])
shade_disc(im, 16, 16, 3.5, LSTEEL); disc(im, 16, 16, 1.5, BLACK)
for (bx, by) in ((2, 7), (27, 7), (2, 22), (27, 22)):
    rivet(im, bx, by, ALU)
T['turbo_volute'] = im

im = new(ALU['d'])
shade_disc(im, 16, 16, 15.5, ALU)
disc(im, 16, 16, 11.5, ALU['dd'], 10.5)
disc(im, 16, 16, 10.5, (26, 28, 30))
for k in range(8):
    a = math.radians(k * 45)
    for t in range(2, 10):
        aa = a + t * 0.09
        px(im, 16 + t * math.cos(aa), 16 + t * math.sin(aa), LSTEEL['l'] if t < 7 else LSTEEL['b'])
shade_disc(im, 16, 16, 2.6, BRASS)
T['turbo_inlet'] = im

im = new(ALU['b']); noise(im, ALU, 14, 0.12)
for y in range(0, W, 6):
    for x in range(W):
        px(im, x, y, ALU['l'])
        px(im, x, y + 1, ALU['d'])
T['cast_alu'] = im

im = new(LSTEEL['l'])
for y in range(W):
    for x in range(W):
        px(im, x, y, LSTEEL['h'] if (x - y) % 6 < 2 else LSTEEL['l'] if (x - y) % 6 < 4 else LSTEEL['d'])
T['turbo_wheel'] = im

# ---------------------------------------------------------------- coupling_shaft
im = new(LSTEEL['b'])
hbands(im, cyl_rows(LSTEEL))
for x in range(W):
    if x % 16 in (6, 7):
        for y in range(W):
            px(im, x, y, PIPE['dd'] if x % 2 == 0 else LSTEEL['h'])
for x in range(9, 14):
    for y in range(14, 18):
        px(im, x, y, PIPE['dd'])
T['shaft'] = im

im = new(PIPE['d'])
shade_disc(im, 16, 16, 15.5, LSTEEL)
rect(im, 13, 3, 18, 28, PIPE['b']); rect(im, 3, 13, 28, 18, PIPE['b'])
bevel(im, 13, 3, 18, 28, PIPE['h'], PIPE['dd']); bevel(im, 3, 13, 28, 18, PIPE['h'], PIPE['dd'])
shade_disc(im, 16, 16, 3.5, BRASS); disc(im, 16, 16, 1.2, BLACK)
T['shaft_end'] = im

im = new(LSTEEL['b'])
for y in range(W):
    for x in range(W):
        if (x * 3 + y) % 9 == 0:
            px(im, x, y, LSTEEL['l'])
for i in range(0, W, 4):
    for j in range(2):
        for k in range(2):
            px(im, i + j, k, PIPE['dd']); px(im, i + j, 31 - k, PIPE['dd'])
            px(im, k, i + j, PIPE['dd']); px(im, 31 - k, i + j, PIPE['dd'])
    px(im, i + 2, 2, LSTEEL['h']); px(im, 2, i + 2, LSTEEL['h'])
T['gear_steel'] = im

# ---------------------------------------------------------------- alternator
im = new(OLIVE['b'])
for y in range(W):
    c = {0: OLIVE['h'], 1: OLIVE['l'], 6: OLIVE['d'], 7: OLIVE['dd']}.get(y % 8, OLIVE['b'])
    for x in range(W):
        px(im, x, y, c)
noise(im, OLIVE, 15, 0.08)
for x in (0, 16):
    for y in range(W):
        px(im, x, y, OLIVE['dd'])
    for y in (3, 11, 19, 27):
        rivet(im, x + 2, y, OLIVE)
T['alt_casing'] = im

im = new(IC2G['d'])
bevel(im, 0, 0, 31, 31, IC2G['h'], IC2G['dd']); bevel(im, 1, 1, 30, 30, IC2G['l'], IC2G['dd'])
for y in range(4, 28, 4):
    rect(im, 3, y, 28, y, OLIVE['h']); rect(im, 3, y + 1, 28, y + 1, OLIVE['b']); rect(im, 3, y + 2, 28, y + 3, BLACK)
for (bx, by) in ((2, 2), (27, 2), (2, 27), (27, 27)):
    rivet(im, bx, by, IC2G)
T['alt_vent'] = im

im = new(LSTEEL['d']); noise(im, LSTEEL, 16, 0.2)
shade_disc(im, 16, 16, 9.8, LSTEEL)
disc(im, 16, 16, 9.8, PIPE['dd'], 9.0)
for k in range(8):
    a = math.radians(k * 45 + 22.5)
    rivet(im, int(16 + 7 * math.cos(a)) - 1, int(16 + 7 * math.sin(a)) - 1, PIPE)
shade_disc(im, 16, 16, 3.5, OLIVE)
T['alt_endbell'] = im

im = new(IC2G['b'])
bevel(im, 0, 0, 31, 31, IC2G['h'], IC2G['dd'])
rect(im, 4, 4, 27, 27, OLIVE['l']); bevel(im, 4, 4, 27, 27, OLIVE['h'], OLIVE['dd'])
rect(im, 8, 8, 23, 23, IC2G['dd']); rect(im, 9, 9, 22, 22, SCREEN)
rect(im, 11, 15, 20, 18, YEL); rect(im, 11, 15, 20, 15, YEL_L); rect(im, 11, 18, 20, 18, BRASS['dd'])
for x in (12, 15, 18):
    rect(im, x, 11, x + 1, 12, COPPER['l'])
for (bx, by) in ((1, 1), (28, 1), (1, 28), (28, 28)):
    rect(im, bx, by, bx + 1, by + 1, IC2G['h'])
T['eu_port'] = im

im = new(COPPER['b'])
for y in range(W):
    c = (COPPER['h'], COPPER['l'], COPPER['b'], COPPER['d'])[y % 4]
    for x in range(W):
        px(im, x, y, c if (x // 8) % 2 == 0 or y % 4 != 0 else COPPER['b'])
for x in (0, 15, 16, 31):
    for y in range(W):
        px(im, x, y, (40, 30, 24))
T['rotor_copper'] = im

im = new(IC2G['b']); noise(im, IC2G, 17, 0.10)
bevel(im, 0, 0, 31, 31, IC2G['h'], IC2G['dd'])
rect(im, 4, 4, 27, 27, OLIVE['l']); bevel(im, 4, 4, 27, 27, OLIVE['h'], OLIVE['dd'])
rect(im, 8, 8, 23, 23, IC2G['b']); bevel(im, 8, 8, 23, 23, IC2G['dd'], IC2G['h'])
for y in (11, 14, 17, 20):
    rect(im, 10, y, 21, y, IC2G['dd'])
for (bx, by) in ((1, 1), (28, 1), (1, 28), (28, 28)):
    rivet(im, bx, by, IC2G)
T['junction_casing'] = im

im = new(YEL)
for y in range(W):
    for x in range(W):
        if x < 3 or x > 28 or y < 3 or y > 28:
            px(im, x, y, HZ_BLK if ((x + y) // 3) % 2 == 0 else YEL)
bevel(im, 3, 3, 28, 28, YEL_L, BRASS['dd'])
bolt = [(17, 6), (16, 7), (15, 8), (14, 9), (13, 10), (12, 11), (11, 12), (12, 13), (13, 13), (14, 13), (15, 13), (16, 13),
        (17, 13), (18, 13), (17, 14), (16, 15), (15, 16), (14, 17), (13, 18), (12, 19), (11, 20)]
for (x, y) in bolt:
    rect(im, x, y, x + 2, y, HZ_BLK)
for (x, y) in ((7, 23), (7, 24), (7, 25), (8, 24), (9, 23), (9, 24), (9, 25),
               (12, 23), (12, 24), (13, 25), (14, 24), (14, 23)):  # "HV"
    px(im, x, y, HZ_BLK)
for (x, y) in ((17, 24), (18, 24), (19, 24), (20, 24), (21, 24), (22, 24), (23, 24)):
    px(im, x, y, HZ_BLK)
px(im, 22, 23, HZ_BLK); px(im, 22, 25, HZ_BLK)
T['hv_warning'] = im

ORDER = list(T.keys())

if __name__ == '__main__':
    for n in ORDER:
        T[n].save(os.path.join(OUT, n + '.png'))
    print(len(ORDER), 'texturas salvas')

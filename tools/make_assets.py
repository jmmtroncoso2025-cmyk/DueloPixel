#!/usr/bin/env python3
"""Genera los assets propios (UI, escenario, fuente) en pixel art.
Uso:  python3 tools/make_assets.py   (desde la raiz del proyecto)
Requiere: pip install pillow
Estilo basado en el zip de referencia: madera marron + marco de metal gris.
"""
import math, os, random
from PIL import Image, ImageDraw, ImageFilter, ImageFont

OUT = "assets"
S = 4  # cada pixel "logico" se amplia x4 (look pixel art)

K = (17, 12, 10, 255)
W1 = (111, 70, 42, 255); W2 = (140, 92, 56, 255); W3 = (84, 52, 31, 255); W4 = (54, 33, 20, 255)
M1 = (176, 176, 170, 255); M2 = (124, 124, 122, 255); M3 = (82, 82, 84, 255); M4 = (50, 50, 54, 255)
CREAM = (240, 228, 192, 255)
WOOD_LIGHT = (W1, W2, W3, W4)
WOOD_DARK = ((68, 42, 26, 255), (84, 54, 34, 255), (50, 31, 20, 255), (34, 20, 13, 255))
WOOD_RED = ((122, 46, 34, 255), (152, 66, 50, 255), (92, 34, 26, 255), (62, 22, 18, 255))
WOOD_BAR = ((30, 22, 18, 255), (40, 30, 24, 255), (24, 18, 14, 255), (18, 13, 11, 255))


def save(img, rel, scale=S):
    img = img.resize((img.width * scale, img.height * scale), Image.NEAREST)
    path = os.path.join(OUT, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


# ---------------------------------------------------------------- UI
def plate(w, h, r, wood=WOOD_LIGHT, noise=True, seed=1):
    rnd = random.Random(seed)
    mask = [[True] * w for _ in range(h)]
    for y in range(h):
        for x in range(w):
            cx = min(x, w - 1 - x); cy = min(y, h - 1 - y)
            if cx < r and cy < r and (r - cx) + (r - cy) > r + 1:
                mask[y][x] = False
    layer = [[0] * w for _ in range(h)]
    remaining = {(x, y) for y in range(h) for x in range(w) if mask[y][x]}
    k = 1
    while remaining:
        ring = [(x, y) for (x, y) in remaining
                if any((x + dx, y + dy) not in remaining for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
        for (x, y) in ring:
            layer[y][x] = k
        remaining -= set(ring)
        k += 1
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0)); px = img.load()
    for y in range(h):
        for x in range(w):
            if not mask[y][x]:
                continue
            L = layer[y][x]; light = (x + y) < (w + h) / 2
            if L == 1: c = K
            elif L == 2: c = M1 if light else M3
            elif L == 3: c = M2 if light else M4
            elif L == 4: c = wood[1] if light else wood[3]
            else:
                c = wood[0]
                if noise and rnd.random() < 0.14:
                    c = rnd.choice([wood[1], wood[2]])
            px[x, y] = c
    return img


def icon(size, shapes):
    """shapes: [(poligono, color)] -> imagen con contorno oscuro."""
    base = Image.new("RGBA", size, (0, 0, 0, 0))
    mask = Image.new("L", size, 0); md = ImageDraw.Draw(mask)
    for pts, _ in shapes:
        md.polygon(pts, fill=255)
    outline = mask.filter(ImageFilter.MaxFilter(3))
    base.paste(Image.new("RGBA", size, K), (0, 0), outline)
    d = ImageDraw.Draw(base)
    for pts, col in shapes:
        d.polygon(pts, fill=col)
    return base


def taper(p0, p1, t0, t1, hw0, hw1):
    dx, dy = p1[0] - p0[0], p1[1] - p0[1]
    L = math.hypot(dx, dy); ux, uy = dx / L, dy / L; nx, ny = -uy, ux
    a = (p0[0] + dx * t0, p0[1] + dy * t0); b = (p0[0] + dx * t1, p0[1] + dy * t1)
    return [(a[0] + nx * hw0, a[1] + ny * hw0), (b[0] + nx * hw1, b[1] + ny * hw1),
            (b[0] - nx * hw1, b[1] - ny * hw1), (a[0] - nx * hw0, a[1] - ny * hw0)]


def arrow_left(n):
    c = n / 2
    pts = [(c - 9, c), (c - 1, c - 8), (c - 1, c - 3), (c + 9, c - 3), (c + 9, c + 3), (c - 1, c + 3), (c - 1, c + 8)]
    return icon((n, n), [(pts, CREAM)])


def make_ui():
    # --- flechas
    left = arrow_left(28)
    for name, im in (("btn_left", left), ("btn_right", left.transpose(Image.FLIP_LEFT_RIGHT)),
                     ("btn_down", left.transpose(Image.ROTATE_90))):
        b = plate(28, 28, 3, WOOD_LIGHT, True, 3)
        b.alpha_composite(im)
        save(b, f"ui/{name}.png")
    # --- salto
    b = plate(32, 32, 5, WOOD_LIGHT, True, 5)
    b.alpha_composite(arrow_left(32).transpose(Image.ROTATE_270))
    save(b, "ui/btn_jump.png")
    # --- ataque (machete)
    b = plate(32, 32, 5, WOOD_RED, True, 6)
    p0, p1 = (6, 27), (27, 5)
    shapes = [(taper(p0, p1, 0.0, 0.34, 1.8, 1.8), W2),
              (taper(p0, p1, 0.32, 0.38, 4.2, 4.2), M2),
              (taper(p0, p1, 0.38, 0.97, 3.2, 1.4), M1)]
    b.alpha_composite(icon((32, 32), shapes))
    save(b, "ui/btn_attack.png")
    # --- engranaje de configuracion
    b = plate(24, 24, 3, WOOD_DARK, True, 7)
    pts = []
    for k in range(8):
        a0 = k * math.pi / 4
        for da, r in ((-0.30, 5.6), (-0.20, 8.2), (0.20, 8.2), (0.30, 5.6)):
            pts.append((12 + math.cos(a0 + da) * r, 12 + math.sin(a0 + da) * r))
    g = icon((24, 24), [(pts, M1)])
    ImageDraw.Draw(g).ellipse((9, 9, 14, 14), fill=W4)
    b.alpha_composite(g)
    save(b, "ui/btn_gear.png")
    # --- panel / boton / barra (nine-patch, borde = 4 px -> 16 px)
    save(plate(24, 24, 3, WOOD_DARK, False), "ui/panel.png")
    save(plate(24, 16, 3, WOOD_LIGHT, False), "ui/button.png")
    save(plate(16, 12, 2, WOOD_BAR, False), "ui/bar.png")
    # --- joystick
    n = 56
    j = Image.new("RGBA", (n, n), (0, 0, 0, 0)); d = ImageDraw.Draw(j)
    for (a, col) in ((0, K), (1, M3), (2, M2), (4, M3), (5, K), (6, W4), (9, W3)):
        d.ellipse((a, a, n - 1 - a, n - 1 - a), fill=col)
    c = n // 2
    for (dx, dy) in ((0, -1), (1, 0), (0, 1), (-1, 0)):  # triangulos N E S O
        px_, py_ = c + dx * 20, c + dy * 20
        if dx == 0:
            tri = [(px_ - 3, py_ + dy * -2 if dy < 0 else py_ - 2), (px_ + 3, py_ + dy * -2 if dy < 0 else py_ - 2), (px_, py_ + dy * 2)]
            tri = [(px_ - 3, py_ - dy * 2), (px_ + 3, py_ - dy * 2), (px_, py_ + dy * 2)]
        else:
            tri = [(px_ - dx * 2, py_ - 3), (px_ - dx * 2, py_ + 3), (px_ + dx * 2, py_)]
        d.polygon(tri, fill=M2)
    save(j, "ui/joy_base.png")
    n = 24
    j = Image.new("RGBA", (n, n), (0, 0, 0, 0)); d = ImageDraw.Draw(j)
    d.ellipse((0, 0, n - 1, n - 1), fill=K)
    d.ellipse((1, 1, n - 2, n - 2), fill=M3)
    d.ellipse((1, 1, n - 5, n - 5), fill=M2)
    d.ellipse((3, 3, 10, 10), fill=M1)
    save(j, "ui/joy_knob.png")
    # --- sombra y pixel blanco
    sh = Image.new("RGBA", (16, 4), (0, 0, 0, 0)); d = ImageDraw.Draw(sh)
    d.ellipse((0, 0, 15, 3), fill=(0, 0, 0, 110))
    save(sh, "ui/shadow.png")
    Image.new("RGBA", (4, 4), (255, 255, 255, 255)).save(os.path.join(OUT, "ui/white.png"))


# ---------------------------------------------------------------- Escenario
BW, BH = 416, 180   # x4 = 1664 x 720
GROUND_ROW = 148     # fila donde empieza el pasto (y mundo = 720 - 148*4 = 128)


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def pine(d, cx, base, h, w, col, hi, tiers=4):
    d.rectangle((cx - 1, base - 4, cx, base), fill=col)
    th = h / tiers
    for i in range(tiers):
        top = base - h + i * th * 0.85
        bot = top + th * 1.35
        half = w * (0.35 + 0.65 * (i + 1) / tiers) / 2
        d.polygon([(cx, top), (cx - half, bot), (cx + half, bot)], fill=col)
        d.line([(cx, top), (cx - half, bot)], fill=hi)


def make_bg():
    rnd = random.Random(11)
    img = Image.new("RGBA", (BW, BH), (0, 0, 0, 255)); px = img.load(); d = ImageDraw.Draw(img)
    top, bot = (7, 9, 22), (38, 44, 78)
    bayer = [[0, 2], [3, 1]]
    steps = 14
    for y in range(BH):
        v = (y / GROUND_ROW) * (steps - 1); v = min(v, steps - 1)
        base = int(v); frac = v - base
        for x in range(BW):
            idx = base + (1 if frac > (bayer[y % 2][x % 2] + 0.5) / 4 else 0)
            px[x, y] = lerp(top, bot, min(idx, steps - 1) / (steps - 1)) + (255,)
    # estrellas
    for _ in range(90):
        x, y = rnd.randrange(BW), rnd.randrange(0, 95)
        c = rnd.choice([(210, 210, 235), (150, 150, 190), (240, 230, 200)])
        px[x, y] = c + (255,)
        if rnd.random() < 0.12:
            px[min(x + 1, BW - 1), y] = c + (255,)
    # luna con halo
    mx, my = 318, 36
    for r, a in ((26, 14), (22, 22), (19, 34)):
        layer = Image.new("RGBA", (BW, BH), (0, 0, 0, 0))
        ImageDraw.Draw(layer).ellipse((mx - r, my - r, mx + r, my + r), fill=(200, 205, 240, a))
        img.alpha_composite(layer)
    d = ImageDraw.Draw(img)
    d.ellipse((mx - 15, my - 15, mx + 15, my + 15), fill=(236, 232, 200))
    for cx_, cy_, r in ((mx - 6, my - 5, 3), (mx + 6, my + 3, 4), (mx - 3, my + 8, 2), (mx + 7, my - 8, 2)):
        d.ellipse((cx_ - r, cy_ - r, cx_ + r, cy_ + r), fill=(208, 204, 172))
    # cerros lejanos
    pts = [(0, GROUND_ROW)]
    for x in range(0, BW + 8, 8):
        pts.append((x, 112 + 12 * math.sin(x / 37.0) + 7 * math.sin(x / 13.0 + 1)))
    pts.append((BW, GROUND_ROW))
    d.polygon(pts, fill=(18, 26, 42))
    # pinos lejanos / medios
    x = -4
    while x < BW + 8:
        pine(d, x, 142, rnd.randint(44, 68), rnd.randint(16, 22), (14, 30, 36), (22, 44, 52)); x += rnd.randint(9, 15)
    x = 3
    while x < BW + 10:
        pine(d, x, 150, rnd.randint(70, 104), rnd.randint(26, 34), (18, 44, 34), (30, 66, 50), 5); x += rnd.randint(26, 40)
    # cabana (atras, derecha)
    cx0, cy0 = 262, 150
    d.rectangle((cx0 + 22, cy0 - 62, cx0 + 28, cy0 - 36), fill=(40, 34, 36), outline=K)       # chimenea
    d.rectangle((cx0, cy0 - 34, cx0 + 62, cy0), fill=(78, 50, 31), outline=K)
    for yy in range(cy0 - 32, cy0, 4):
        d.line([(cx0 + 1, yy), (cx0 + 61, yy)], fill=(58, 36, 22))
    d.polygon([(cx0 - 6, cy0 - 33), (cx0 + 31, cy0 - 62), (cx0 + 68, cy0 - 33)], fill=(44, 30, 28), outline=K)
    d.rectangle((cx0 + 8, cy0 - 24, cx0 + 21, cy0 - 12), fill=(255, 208, 96), outline=K)       # ventana encendida
    d.line([(cx0 + 14, cy0 - 24), (cx0 + 14, cy0 - 12)], fill=K); d.line([(cx0 + 8, cy0 - 18), (cx0 + 21, cy0 - 18)], fill=K)
    d.rectangle((cx0 + 38, cy0 - 22, cx0 + 52, cy0), fill=(36, 22, 14), outline=K)            # puerta
    glow = Image.new("RGBA", (BW, BH), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((cx0 - 6, cy0 - 40, cx0 + 36, cy0 - 2), fill=(255, 200, 90, 26))
    img.alpha_composite(glow); d = ImageDraw.Draw(img)
    # pinos grandes de borde
    for cx_, h in ((8, 150), (40, 118), (BW - 10, 150), (BW - 44, 120)):
        pine(d, cx_, 160, h, 44, (10, 28, 22), (22, 54, 40), 6)
    # niebla
    for (y0, y1, a) in ((120, 134, 20), (134, 148, 34)):
        layer = Image.new("RGBA", (BW, BH), (0, 0, 0, 0)); ld = ImageDraw.Draw(layer)
        for yy in range(y0, y1):
            for xx in range(0, BW):
                if (xx // 6 + yy // 2) % 3 != 0 or rnd.random() < 0.3:
                    ld.point((xx, yy), fill=(190, 205, 230, a))
        img.alpha_composite(layer)
    d = ImageDraw.Draw(img)
    # suelo
    for y in range(GROUND_ROW, BH):
        depth = (y - GROUND_ROW) / (BH - GROUND_ROW)
        for x in range(BW):
            if y < GROUND_ROW + 4:
                c = (62, 102, 38) if y > GROUND_ROW else (96, 142, 56)
                if rnd.random() < 0.18: c = (44, 80, 30)
            else:
                base = lerp((72, 46, 30), (36, 24, 18), depth)
                c = base
                r = rnd.random()
                if r < 0.10: c = lerp(base, (110, 74, 46), 0.5)
                elif r < 0.20: c = lerp(base, (20, 12, 9), 0.5)
            px[x, y] = c + (255,)
    for x in range(BW):  # briznas de pasto
        if rnd.random() < 0.55:
            hgt = rnd.choice([1, 1, 2, 3])
            for k in range(hgt):
                px[x, GROUND_ROW - 1 - k] = (96, 150, 56, 255) if k == 0 else (70, 116, 42, 255)
    for _ in range(26):  # piedras
        x, y = rnd.randrange(BW - 8), rnd.randrange(GROUND_ROW + 10, BH - 4)
        w, h = rnd.randint(4, 9), rnd.randint(3, 5)
        d.rectangle((x, y, x + w, y + h), fill=(84, 84, 88), outline=(40, 40, 44))
        d.line([(x + 1, y + 1), (x + w - 2, y + 1)], fill=(122, 122, 126))
    for _ in range(14):  # raices
        x, y = rnd.randrange(BW), rnd.randrange(GROUND_ROW + 4, GROUND_ROW + 12)
        d.line([(x, y), (x + rnd.randint(-5, 5), y + rnd.randint(4, 9))], fill=(40, 26, 18))
    # props en primer plano: lapidas, farol, barril
    for gx, gh in ((24, 20), (52, 15)):
        d.rectangle((gx, GROUND_ROW - gh, gx + 11, GROUND_ROW), fill=(106, 108, 112), outline=K)
        d.rectangle((gx + 1, GROUND_ROW - gh - 2, gx + 10, GROUND_ROW - gh), fill=(106, 108, 112), outline=K)
        d.line([(gx + 5, GROUND_ROW - gh + 4), (gx + 5, GROUND_ROW - gh + 9)], fill=(60, 60, 64))
        d.line([(gx + 3, GROUND_ROW - gh + 6), (gx + 7, GROUND_ROW - gh + 6)], fill=(60, 60, 64))
    lx = 372
    d.rectangle((lx, GROUND_ROW - 58, lx + 1, GROUND_ROW), fill=K)
    d.rectangle((lx - 3, GROUND_ROW - 66, lx + 4, GROUND_ROW - 58), fill=(255, 214, 110), outline=K)
    glow = Image.new("RGBA", (BW, BH), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((lx - 22, GROUND_ROW - 86, lx + 24, GROUND_ROW - 40), fill=(255, 200, 90, 28))
    img.alpha_composite(glow); d = ImageDraw.Draw(img)
    d.rectangle((392, GROUND_ROW - 17, 405, GROUND_ROW), fill=W3, outline=K)
    for yy in (GROUND_ROW - 13, GROUND_ROW - 6):
        d.line([(393, yy), (404, yy)], fill=M3)
    save(img, "bg/forest.png")


# ---------------------------------------------------------------- Fuente
def make_font():
    path = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
    size, m = 16, 2
    font = ImageFont.truetype(path, size)
    asc, desc = font.getmetrics()
    cell_h = asc + desc + 2 * m
    chars = [chr(c) for c in range(32, 127)] + list("ÁÉÍÓÚÑÜáéíóúñü¡¿°")
    atlas_w = 512
    x = y = 0; entries = []
    cells = []
    for ch in chars:
        adv = int(round(font.getlength(ch)))
        cell_w = adv + 2 * m
        if x + cell_w > atlas_w:
            x = 0; y += cell_h
        cells.append((ch, x, y, adv, cell_w)); x += cell_w
    atlas_h = y + cell_h
    img = Image.new("RGBA", (atlas_w, atlas_h), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
    d.fontmode = "1"
    for ch, cx, cy, adv, cw in cells:
        if ch == " ":
            continue
        for ox in (-1, 0, 1):
            for oy in (-1, 0, 1):
                if ox or oy:
                    d.text((cx + m + ox, cy + m + asc + oy), ch, font=font, fill=K, anchor="ls")
        d.text((cx + m, cy + m + asc), ch, font=font, fill=(255, 255, 255, 255), anchor="ls")
    os.makedirs(os.path.join(OUT, "font"), exist_ok=True)
    img.save(os.path.join(OUT, "font/pixel.png"))
    lines = [f'info face="pixel" size={size} bold=1 italic=0 charset="" unicode=1 stretchH=100 smooth=0 aa=0 padding=0,0,0,0 spacing=0,0',
             f'common lineHeight={cell_h} base={m + asc} scaleW={atlas_w} scaleH={atlas_h} pages=1 packed=0',
             'page id=0 file="pixel.png"', f'chars count={len(cells)}']
    for ch, cx, cy, adv, cw in cells:
        if ch == " ":
            lines.append(f'char id=32 x=0 y=0 width=0 height=0 xoffset=0 yoffset=0 xadvance={adv + 2} page=0 chnl=15')
        else:
            lines.append(f'char id={ord(ch)} x={cx} y={cy} width={cw} height={cell_h} xoffset={-m} yoffset=0 xadvance={adv + 1} page=0 chnl=15')
    open(os.path.join(OUT, "font/pixel.fnt"), "w", encoding="utf-8").write("\n".join(lines) + "\n")


def make_icon():
    src = "assets/characters/jason/1_IDLE/frame_01.png"
    if not os.path.exists(src):
        return
    bg = plate(48, 48, 6, WOOD_DARK, True, 9)
    j = Image.open(src).convert("RGBA")
    j = j.resize((j.width // 4, j.height // 4), Image.NEAREST)
    j.thumbnail((40, 40), Image.NEAREST)
    bg.alpha_composite(j, ((48 - j.width) // 2, 48 - j.height - 4))
    os.makedirs("android/src/main/res/mipmap-xxxhdpi", exist_ok=True)
    bg.resize((192, 192), Image.NEAREST).save("android/src/main/res/mipmap-xxxhdpi/ic_launcher.png")


if __name__ == "__main__":
    make_ui(); make_bg(); make_font(); make_icon()
    print("Assets generados en", OUT)

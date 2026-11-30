#!/usr/bin/env python3
"""Genera los escenarios nuevos (assets/bg/<id>.png, 1664x720) en pixel art.
Uso:  python3 tools/make_stages.py   (requiere pillow)
El suelo empieza en la fila 148 (igual que forest.png), asi los luchadores pisan donde corresponde."""
import os, random, math
from PIL import Image, ImageDraw

BW, BH, GR, S = 416, 180, 148, 4
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "assets", "bg")
K = (20, 16, 24)

def lerp(a, b, t): return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))

def sky(d, stops, rows=GR, bands=14):
    for y in range(rows):
        t = y / max(1, rows - 1) * (len(stops) - 1)
        i = min(int(t), len(stops) - 2)
        t = int((t - i) * bands) / bands          # bandas = look pixel art
        d.line([(0, y), (BW, y)], fill=lerp(stops[i], stops[i + 1], t))

def new():
    img = Image.new("RGBA", (BW, BH), (0, 0, 0, 255)); return img, ImageDraw.Draw(img)

def ground(d, top, bot, edge, speck, rnd, step=4):
    for y in range(GR, BH):
        t = (y - GR) / (BH - GR)
        d.line([(0, y), (BW, y)], fill=lerp(top, bot, t))
    d.line([(0, GR), (BW, GR)], fill=edge)
    d.line([(0, GR - 1), (BW, GR - 1)], fill=K)
    for _ in range(260):
        x, y = rnd.randrange(BW), rnd.randrange(GR + 3, BH)
        d.point((x, y), fill=rnd.choice(speck))

def hills(d, base, amp, col, rnd, freq=0.03, seed=0, hi=None):
    ph = rnd.random() * 6
    pts = [(0, GR)]
    for x in range(BW + 1):
        y = base - amp * (0.5 + 0.5 * math.sin(x * freq + ph)) - amp * 0.4 * math.sin(x * freq * 2.3 + ph * 1.7)
        pts.append((x, int(y)))
    pts.append((BW, GR)); d.polygon(pts, fill=col)
    if hi:
        for x in range(BW):
            d.point((x, pts[x + 1][1]), fill=hi)

def stars(d, rnd, n, ymax, cols=((255, 255, 255), (200, 210, 255), (255, 240, 200))):
    for _ in range(n):
        d.point((rnd.randrange(BW), rnd.randrange(ymax)), fill=rnd.choice(cols))

def disc(img, cx, cy, r, col, glow=None):
    if glow:
        g = Image.new("RGBA", (BW, BH), (0, 0, 0, 0)); gd = ImageDraw.Draw(g)
        for k in range(5, 0, -1):
            gd.ellipse((cx - r - k * 6, cy - r - k * 6, cx + r + k * 6, cy + r + k * 6), fill=glow + (14,))
        img.alpha_composite(g)
    ImageDraw.Draw(img).ellipse((cx - r, cy - r, cx + r, cy + r), fill=col)

def save(img, name):
    os.makedirs(OUT, exist_ok=True)
    img.resize((BW * S, BH * S), Image.NEAREST).save(os.path.join(OUT, name + ".png"))
    print("ok", name)

def desert():
    rnd = random.Random(11); img, d = new()
    sky(d, [(54, 36, 92), (176, 70, 110), (244, 130, 84), (255, 196, 108)])
    stars(d, rnd, 50, 50)
    disc(img, 300, 112, 26, (255, 232, 150), (255, 190, 90)); d = ImageDraw.Draw(img)
    hills(d, 134, 14, (122, 52, 84), rnd, 0.015)
    # mesas
    for x0, w, h in ((40, 46, 34), (120, 30, 24), (330, 52, 40)):
        d.polygon([(x0, GR - 12), (x0 + 5, GR - 12 - h), (x0 + w - 5, GR - 12 - h), (x0 + w, GR - 12)], fill=(150, 62, 70))
        d.line([(x0 + 5, GR - 12 - h), (x0 + w - 5, GR - 12 - h)], fill=(200, 98, 82))
    hills(d, 144, 8, (214, 128, 70), rnd, 0.04, hi=(244, 170, 96))
    ground(d, (226, 164, 88), (176, 112, 62), (250, 200, 120), [(240, 186, 106), (196, 132, 72), (255, 214, 140)], rnd)
    for x0 in (70, 215, 372):                      # cactus
        h = rnd.randrange(26, 38)
        d.rectangle((x0, GR - h, x0 + 5, GR), fill=(58, 120, 62), outline=K)
        d.rectangle((x0 - 7, GR - h + 10, x0 - 3, GR - h + 20), fill=(58, 120, 62), outline=K)
        d.rectangle((x0 - 7, GR - h + 18, x0, GR - h + 21), fill=(58, 120, 62), outline=K)
        d.rectangle((x0 + 8, GR - h + 5, x0 + 12, GR - h + 14), fill=(58, 120, 62), outline=K)
        d.rectangle((x0 + 5, GR - h + 12, x0 + 12, GR - h + 15), fill=(58, 120, 62), outline=K)
    for yy in (GR + 12, GR + 22):                  # rizos de arena
        for x in range(8, BW, 52):
            d.line([(x, yy), (x + 14, yy)], fill=(190, 128, 70))
    save(img, "desierto")

def city():
    rnd = random.Random(5); img, d = new()
    sky(d, [(10, 12, 38), (34, 28, 82), (92, 54, 120)])
    stars(d, rnd, 70, 70)
    disc(img, 80, 44, 14, (246, 244, 226), (180, 190, 255)); d = ImageDraw.Draw(img)
    for layer, (col, win, hmin, hmax) in enumerate((((28, 26, 62), (70, 70, 130), 40, 90), ((16, 14, 40), (255, 212, 110), 30, 80))):
        x = -rnd.randrange(10)
        while x < BW:
            w = rnd.randrange(22, 44); h = rnd.randrange(hmin, hmax)
            d.rectangle((x, GR - h, x + w, GR), fill=col, outline=None if layer == 0 else K)
            if rnd.random() < 0.3: d.rectangle((x + w // 2 - 1, GR - h - 8, x + w // 2 + 1, GR - h), fill=col)   # antena
            for wy in range(GR - h + 5, GR - 6, 7):
                for wx in range(x + 4, x + w - 5, 6):
                    if rnd.random() < (0.35 if layer else 0.2): d.rectangle((wx, wy, wx + 2, wy + 3), fill=win)
            x += w + rnd.randrange(0, 5)
    ground(d, (52, 54, 66), (34, 34, 46), (110, 112, 126), [(70, 72, 86), (44, 44, 56), (90, 92, 104)], rnd)
    d.rectangle((0, GR, BW, GR + 6), fill=(96, 98, 112)); d.line([(0, GR + 6), (BW, GR + 6)], fill=K)   # acera
    for x in range(10, BW, 44): d.rectangle((x, GR + 20, x + 22, GR + 22), fill=(226, 200, 90))             # lineas
    for lx in (60, 300):                                                                                      # farolas
        d.rectangle((lx, GR - 62, lx + 1, GR), fill=K); d.rectangle((lx, GR - 62, lx + 12, GR - 60), fill=K)
        d.rectangle((lx + 9, GR - 60, lx + 13, GR - 56), fill=(255, 226, 140), outline=K)
        g = Image.new("RGBA", (BW, BH), (0, 0, 0, 0)); ImageDraw.Draw(g).ellipse((lx - 10, GR - 80, lx + 34, GR - 30), fill=(255, 210, 110, 34)); img.alpha_composite(g); d = ImageDraw.Draw(img)
    save(img, "ciudad")

def snow():
    rnd = random.Random(23); img, d = new()
    sky(d, [(70, 100, 150), (140, 176, 210), (214, 230, 240)])
    for x0, w, h in ((-10, 150, 90), (110, 170, 120), (250, 170, 100), (340, 120, 80)):    # montañas
        pts = [(x0, GR), (x0 + w // 2, GR - h), (x0 + w, GR)]; d.polygon(pts, fill=(96, 120, 160))
        d.polygon([(x0 + w // 2, GR - h), (x0 + w // 2 - w // 6, GR - h + h // 3), (x0 + w // 2 - w // 12, GR - h + h // 4),
                   (x0 + w // 2, GR - h + h // 3), (x0 + w // 2 + w // 10, GR - h + h // 4), (x0 + w // 2 + w // 6, GR - h + h // 3)], fill=(240, 246, 252))
    hills(d, 140, 8, (190, 210, 228), rnd, 0.03, hi=(240, 248, 255))
    def pine(cx, base, h, w):
        d.rectangle((cx - 1, base - 4, cx + 1, base), fill=(70, 46, 36))
        for i in range(4):
            top = base - h + i * (h // 4); ww = w * (i + 1) // 4 + 3
            d.polygon([(cx, top), (cx - ww, top + h // 3), (cx + ww, top + h // 3)], fill=(34, 86, 70), outline=K)
            d.polygon([(cx, top), (cx - ww // 2, top + h // 6), (cx + ww // 2, top + h // 6)], fill=(236, 244, 250))
    for cx, h in ((30, 56), (95, 44), (170, 62), (255, 48), (330, 60), (395, 50)): pine(cx, GR, h, 15)
    ground(d, (238, 244, 250), (196, 214, 232), (255, 255, 255), [(255, 255, 255), (210, 224, 238), (176, 198, 222)], rnd)
    for _ in range(90):
        x, y = rnd.randrange(BW), rnd.randrange(GR)
        d.rectangle((x, y, x + 1, y + 1), fill=(255, 255, 255))
    save(img, "nieve")

def volcano():
    rnd = random.Random(31); img, d = new()
    sky(d, [(24, 10, 18), (96, 22, 24), (214, 74, 30), (255, 150, 50)])
    for _ in range(60): d.point((rnd.randrange(BW), rnd.randrange(GR - 20)), fill=rnd.choice([(255, 180, 90), (255, 120, 50), (90, 40, 40)]))
    cx = 208
    d.polygon([(cx - 130, GR), (cx - 28, GR - 100), (cx + 28, GR - 100), (cx + 130, GR)], fill=(52, 28, 30), outline=K)
    d.polygon([(cx - 28, GR - 100), (cx - 12, GR - 94), (cx, GR - 100), (cx + 14, GR - 93), (cx + 28, GR - 100), (cx + 18, GR - 108), (cx - 18, GR - 108)], fill=(255, 140, 40))
    for sx, sy in ((cx - 4, GR - 92), (cx + 2, GR - 70), (cx - 16, GR - 54), (cx + 20, GR - 40)):      # coladas de lava
        d.line([(sx, sy), (sx + rnd.randrange(-8, 9), sy + 30)], fill=(255, 110, 30), width=2)
    g = Image.new("RGBA", (BW, BH), (0, 0, 0, 0)); ImageDraw.Draw(g).ellipse((cx - 70, GR - 160, cx + 70, GR - 60), fill=(255, 120, 30, 40)); img.alpha_composite(g); d = ImageDraw.Draw(img)
    for _ in range(18):                                                                                    # humo
        x, y = rnd.randrange(cx - 70, cx + 70), rnd.randrange(8, 70)
        d.ellipse((x, y, x + rnd.randrange(14, 30), y + rnd.randrange(8, 14)), fill=(60, 30, 32))
    hills(d, 142, 8, (38, 18, 22), rnd, 0.05)
    ground(d, (66, 38, 40), (34, 18, 22), (150, 70, 40), [(90, 52, 52), (44, 24, 28), (255, 120, 40)], rnd)
    for x0 in range(0, BW, 90):                                                                            # grietas de lava
        pts = [(x0 + 10, GR + 8)]
        for _ in range(5): pts.append((pts[-1][0] + rnd.randrange(6, 16), pts[-1][1] + rnd.randrange(-3, 8)))
        d.line(pts, fill=(255, 110, 30), width=1)
    d.rectangle((0, GR + 1, BW, GR + 2), fill=(255, 150, 50))
    save(img, "volcan")

def graveyard():
    rnd = random.Random(47); img, d = new()
    sky(d, [(14, 10, 32), (52, 30, 82), (110, 70, 120)])
    stars(d, rnd, 60, 70)
    disc(img, 316, 46, 24, (236, 232, 214), (190, 170, 230)); d = ImageDraw.Draw(img)
    for x0, h in ((20, 76), (360, 84)):                                                                      # arboles secos
        d.rectangle((x0, GR - h, x0 + 5, GR), fill=(24, 18, 30), outline=K)
        for dx, dy, ln in ((-18, 20, 18), (14, 30, 20), (-12, 44, 14), (-24, 8, 10)):
            d.line([(x0 + 3, GR - h + 20 + dy // 2), (x0 + 3 + dx, GR - h + dy)], fill=(24, 18, 30), width=2)
    hills(d, 138, 10, (40, 28, 56), rnd, 0.025, hi=(72, 54, 92))
    for x in range(30, BW, 18):                                                                              # verja
        d.rectangle((x, GR - 18, x + 1, GR - 2), fill=K); d.polygon([(x - 1, GR - 18), (x + 1, GR - 18), (x, GR - 22)], fill=K)
    d.rectangle((0, GR - 12, BW, GR - 11), fill=K)
    ground(d, (46, 58, 50), (24, 30, 30), (90, 110, 90), [(66, 84, 66), (30, 40, 36), (96, 120, 96)], rnd)
    for gx in (90, 140, 250, 300):                                                                          # lapidas
        h = rnd.randrange(20, 30); w = rnd.randrange(12, 16)
        d.rectangle((gx, GR - h + 6, gx + w, GR), fill=(112, 116, 126), outline=K)
        d.pieslice((gx, GR - h, gx + w, GR - h + 12), 180, 360, fill=(112, 116, 126), outline=K)
        d.line([(gx + w // 2, GR - h + 8), (gx + w // 2, GR - h + 15)], fill=(70, 72, 82))
        d.line([(gx + w // 2 - 2, GR - h + 11), (gx + w // 2 + 2, GR - h + 11)], fill=(70, 72, 82))
    fog = Image.new("RGBA", (BW, BH), (0, 0, 0, 0)); fd = ImageDraw.Draw(fog)
    for _ in range(14):
        x, y = rnd.randrange(-20, BW), rnd.randrange(GR - 18, GR + 14)
        fd.ellipse((x, y, x + rnd.randrange(50, 110), y + rnd.randrange(8, 16)), fill=(190, 190, 220, 30))
    img.alpha_composite(fog)
    save(img, "cementerio")

if __name__ == "__main__":
    for f in (desert, city, snow, volcano, graveyard): f()

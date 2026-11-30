"""Recorta las hojas de personajes.zip (1376x768, fondo de cuadros) en fotogramas sueltos con fondo transparente.

Cada hoja es UNA fila de cuadros de una animacion. Se separan buscando los huecos mas vacios entre cuadros.
"""
from PIL import Image
import numpy as np
import os
from scipy import ndimage as ndi

# Carpeta con las hojas (la de personajes.zip descomprimido). Se puede cambiar con la variable PERSONAJES.
ROOT = os.environ.get('PERSONAJES', 'personajes') .rstrip('/') + '/'


def load(ch, idx):
    fs = sorted(os.listdir(ROOT + ch))
    return Image.open(ROOT + ch + '/' + fs[idx - 1]).convert('RGB')


def fgmask(a):
    """Primer plano = todo lo que no sea el gris/blanco del tablero de fondo."""
    mx = a.max(2)
    mn = a.min(2)
    neutral = ((mx - mn) < 24) & (mn > 135)
    lab, k = ndi.label(neutral)
    sz = ndi.sum(neutral, lab, range(1, k + 1))
    bg = np.isin(lab, [i + 1 for i, s in enumerate(sz) if s > 2500])
    # trozos pequenos con gris de tablero (huecos entre brazo y cuerpo)
    for i, s in enumerate(sz):
        if 2500 >= s >= 80:
            m = lab == i + 1
            v = mn[m]
            if ((v >= 150) & (v <= 205)).mean() > 0.25 and (mx[m] - mn[m]).mean() < 10:
                bg |= m
    fg = ~bg
    fg = ndi.binary_opening(fg, iterations=1)
    return fg


def split_frames(img, n, drop_small=0, keep_frac=0.03, min_comp=250):
    """Parte una hoja de una sola fila en n fotogramas buscando los n-1 huecos mas vacios."""
    a = np.array(img).astype(int)
    fg = fgmask(a)
    if drop_small:   # numeritos de guia
        lab, k = ndi.label(ndi.binary_dilation(fg, iterations=2))
        for i, sl in enumerate(ndi.find_objects(lab)):
            if sl[0].stop - sl[0].start <= drop_small:
                fg[sl] &= ~(lab[sl] == i + 1)
    # motas sueltas (chispas, polvo) que no son un cuadro de animacion
    lab0, k0 = ndi.label(ndi.binary_dilation(fg, iterations=2))
    for i, sl in enumerate(ndi.find_objects(lab0)):
        mm = fg[sl] & (lab0[sl] == i + 1)
        if mm.sum() < min_comp:
            fg[sl] &= ~(lab0[sl] == i + 1)
    # ignorar el borde izquierdo/derecho de la imagen (ruido)
    fg[:, :4] = False
    fg[:, -4:] = False
    prof = fg.sum(0).astype(float)
    xs = np.nonzero(prof > 3)[0]
    xmin, xmax = xs.min(), xs.max()
    sm = np.convolve(prof, np.ones(7) / 7, mode='same')
    thr = 0.04 * sm.max()
    runs = []
    x = xmin
    while x <= xmax:
        if sm[x] <= thr:
            y = x
            while y <= xmax and sm[y] <= thr:
                y += 1
            if x > xmin and y <= xmax:
                runs.append((y - x, (x + y - 1) // 2))
            x = y
        else:
            x += 1
    runs.sort(reverse=True)
    picked = sorted(c for _, c in runs[:n - 1])
    while len(picked) < n - 1:       # cuadros pegados: se parte el segmento mas ancho por su punto mas vacio
        bounds = [xmin] + picked + [xmax]
        segs = sorted(((bounds[i + 1] - bounds[i], bounds[i], bounds[i + 1]) for i in range(len(bounds) - 1)), reverse=True)
        _, lo, hi = segs[0]
        a0 = lo + int((hi - lo) * 0.3)
        b0 = lo + int((hi - lo) * 0.7)
        picked.append(a0 + int(np.argmin(sm[a0:b0 + 1])))
        picked.sort()
    cuts = [xmin - 1] + picked + [xmax + 1]
    out = []
    for i in range(n):
        m = fg.copy()
        m[:, :cuts[i] + 1] = False
        m[:, cuts[i + 1]:] = False
        l, k = ndi.label(ndi.binary_dilation(m, iterations=2) & fg | m, structure=np.ones((3, 3)))
        sz = ndi.sum(m, l, range(1, k + 1)) if k else []
        if len(sz) == 0:
            raise SystemExit('segmento vacio %d' % i)
        keep = [j + 1 for j, z in enumerate(sz) if z >= keep_frac * max(sz)]
        m = np.isin(l, keep) & m
        ys, xx = np.nonzero(m)
        y0, y1, x0, x1 = ys.min(), ys.max() + 1, xx.min(), xx.max() + 1
        rgb = a[y0:y1, x0:x1].astype('uint8')
        mk = m[y0:y1, x0:x1]
        er = ndi.binary_erosion(mk, iterations=1)
        edge = mk & ~er
        light = (rgb.min(2) > 170) & ((rgb.max(2) - rgb.min(2)) < 26)
        mk = mk & ~(edge & light)
        out.append(Image.fromarray(np.dstack([rgb, (mk * 255).astype('uint8')]), 'RGBA'))
    return out, cuts


# hoja -> (numero de hoja dentro de la carpeta, cuadros). Lo que dice cada hoja se verifico a ojo.
PLAN = {
    'Jason_Voorhees': {'idle': (1, 4), 'walk': (2, 6), 'run': (3, 6), 'jump': (4, 5), 'prep': (5, 3), 'crouch': (6, 3),
                       'attack': (7, 6), 'special': (8, 6), 'attack2': (9, 4), 'defend': (10, 4), 'die': (11, 6)},
    'Springtrap': {'idle': (1, 4), 'walk': (2, 6), 'run': (3, 6), 'jump': (4, 5), 'crouch': (5, 3), 'defend': (6, 3),
                   'attack': (7, 6), 'special': (8, 7), 'die': (9, 6), 'attack2': (10, 4), 'win': (11, 4)},
    'Duck_dodger': {'idle': (1, 4), 'walk': (2, 6), 'run': (3, 6), 'jump': (4, 5), 'crouch': (5, 3), 'defend': (6, 3),
                    'attack': (7, 5), 'special': (8, 7), 'attack2': (9, 4), 'die': (10, 6), 'win': (11, 4)},
    'Anya_Forger': {'idle': (1, 4), 'walk': (2, 6), 'run': (3, 6), 'jump': (4, 5), 'crouch': (5, 3), 'defend': (6, 3),
                    'special': (7, 9), 'attack2': (8, 4), 'attack': (9, 6), 'die': (10, 6), 'win': (11, 4)},
}
DROP = {('Anya_Forger', 2): 34, ('Anya_Forger', 3): 34}   # numeritos de guia impresos en esas hojas

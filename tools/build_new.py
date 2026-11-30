"""Recorta las hojas de personajes.zip y las instala en assets/characters/<id>/<N_ANIMACION>/frame_XX.png.

Uso (desde la raiz del proyecto, con la carpeta personajes/ al lado):   python3 tools/build_new.py

Escala: cada hoja se normaliza al tamano de CABEZA del IDLE de su personaje (las hojas se generaron por separado y
no comparten escala), y el IDLE se lleva a la altura que ya tenia el personaje en el juego (TARGET).
"""
import sys, os, shutil, pickle
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from split_sheets import *

OUT = sys.argv[1] if len(sys.argv) > 1 else '.'
store = {ch: {name: split_frames(load(ch, idx), n, drop_small=DROP.get((ch, idx), 0))[0]
             for name, (idx, n) in plan.items()} for ch, plan in PLAN.items()}
ids = {'Jason_Voorhees': 'jason', 'Springtrap': 'springtrap', 'Duck_dodger': 'duckdodger', 'Anya_Forger': 'anya'}
TARGET = {'jason': 344, 'springtrap': 326, 'anya': 318, 'duckdodger': 291}   # altura del IDLE en la version anterior


def headw(f):
    a = np.array(f)[..., 3] > 0
    h = a.shape[0]
    ws = []
    for y in range(int(h * 0.20), int(h * 0.45)):
        best = cur = 0
        for v in a[y]:
            cur = cur + 1 if v else 0
            best = max(best, cur)
        ws.append(best)
    return float(np.median(ws))


# cuadros de referencia (los que no estan inclinados ni con brazos arriba) para medir la cabeza
REF = {('Jason_Voorhees', 'special'): [1, 2, 3, 5], ('Springtrap', 'special'): [1, 2, 3, 5, 6],
       ('Duck_dodger', 'special'): [0, 1, 2, 3, 5, 6], ('Anya_Forger', 'special'): [0, 1, 3, 6, 8]}
FOLDER = {'idle': '1_IDLE', 'walk': '2_WALK', 'run': '3_RUN', 'jump': '4_JUMP_FALL', 'crouch': '5_CROUCH',
          'attack': '6_ATTACK', 'die': '7_DAMAGE_DIE', 'defend': '8_DEFEND', 'special': '9_SPECIAL',
          'attack2': '10_ATTACK2', 'win': '11_WIN', 'prep': '12_PREP'}
# cuadros del especial que se usan (el resto son destellos / el proyectil suelto) y cual es el proyectil
SPECIAL_SEL = {'Jason_Voorhees': ([0, 1, 2, 3, 5], 4), 'Springtrap': ([1, 2, 3, 5, 6], 4),
               'Duck_dodger': ([0, 1, 2, 3, 5, 6], 4), 'Anya_Forger': ([0, 2, 4, 5, 8], None)}


def rs(im, s, hard=True):
    w, h = max(1, round(im.width * s)), max(1, round(im.height * s))
    o = im.resize((w, h), Image.LANCZOS)
    if hard:
        arr = np.array(o)
        arr[..., 3] = np.where(arr[..., 3] >= 128, 255, 0)
        o = Image.fromarray(arr, 'RGBA')
    return o


def trim(p, scale=1.0):
    im = Image.open(p).convert('RGBA')
    a = np.array(im)[..., 3]
    ys, xs = np.nonzero(a > 20)
    im = im.crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))
    if scale != 1.0:
        im = im.resize((round(im.width * scale), round(im.height * scale)), Image.LANCZOS)
    im.save(p)


report = {}
for ch, d in store.items():
    cid = ids[ch]
    base = f'{OUT}/assets/characters/{cid}/'
    R = np.median([headw(f) for f in d['idle']])
    F = TARGET[cid] / np.median([f.height for f in d['idle']])
    sc = {}
    for name, fr in d.items():
        refi = REF.get((ch, name), list(range(len(fr))))
        sc[name] = R / np.median([headw(fr[i]) for i in refi]) * F
    sc['die'] = sc['attack']          # los cuadros de dano no sirven para medir la cabeza (inclinados)
    sc['win'] = F                     # brazos arriba ensanchan la cabeza: se usa la escala del idle
    if ch == 'Springtrap':
        sc['defend'] = F
    for f in os.listdir(base):
        if os.path.isdir(base + f) and f[0].isdigit():
            shutil.rmtree(base + f)
    report[cid] = {}
    for name, fr in d.items():
        s = sc[name]
        if name == 'special':
            sel, pi = SPECIAL_SEL[ch]
            out = [rs(fr[i], s) for i in sel]
            if pi is not None:
                rs(fr[pi], s, hard=False).save(base + 'proj.png')
            if ch == 'Duck_dodger':   # solo la bola de energia del cuadro de la explosion
                b = fr[4]
                b = b.crop((int(b.width * 0.43), 0, b.width, b.height))
                rs(b, s, hard=False).save(base + 'proj.png')
        else:
            out = [rs(f, s) for f in fr]
        os.makedirs(base + FOLDER[name], exist_ok=True)
        for i, f in enumerate(out, 1):
            f.save(f'{base}{FOLDER[name]}/frame_{i:02d}.png')
        report[cid][FOLDER[name]] = (len(out), round(float(s), 3), out[0].size)
    # proyectiles del estilo anterior que ya no encajan
    for fn in (['proj2.png', 'impact.png'] if cid == 'jason' else ['proj2.png'] if cid == 'springtrap' else []):
        if os.path.exists(base + fn):
            os.remove(base + fn)

trim(OUT + '/assets/characters/jason/proj.png')
trim(OUT + '/assets/characters/springtrap/proj.png', 2.4)
trim(OUT + '/assets/characters/duckdodger/proj.png', 0.8)

for cid, r in report.items():
    print(cid)
    for k, v in sorted(r.items(), key=lambda kv: int(kv[0].split('_')[0])):
        print('  ', k, v)

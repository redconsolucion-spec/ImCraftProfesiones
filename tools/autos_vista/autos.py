"""Render de un modelo de Vehicle Restored (JSON de Blockbench) con las piezas de refuerzo propuestas.
Proyección ortográfica, caras con color plano por textura y sombreado por orientación (ilustrativo)."""
import json, math, sys, random
from PIL import Image, ImageDraw, ImageFont

BASE = 'assets/vehicle_restored/models/vehicle/'
COL = {'base': (178, 58, 44), 'body': (178, 58, 44), 'trim': (178, 58, 44), 'frame': (62, 62, 66), 'seat': (28, 28, 30),
       'windshield': (150, 200, 225), 'axel': (110, 110, 110), 'grill': (60, 60, 60), 'headlights': (240, 240, 225),
       'headlight_glass': (240, 240, 225), 'headlight': (230, 210, 120), 'logo': (200, 200, 200), 'brake_light': (200, 30, 30),
       'indicator_light': (240, 150, 30), 'steering_wheel_shaft': (160, 160, 160), 'bumper': (190, 190, 190),
       'window_frame': (30, 30, 30), 'spring': (90, 90, 90)}

FACES = {'north': ((0, 0, -1), [(0, 1, 0), (1, 1, 0), (1, 0, 0), (0, 0, 0)]),
         'south': ((0, 0, 1), [(1, 1, 1), (0, 1, 1), (0, 0, 1), (1, 0, 1)]),
         'west': ((-1, 0, 0), [(0, 1, 1), (0, 1, 0), (0, 0, 0), (0, 0, 1)]),
         'east': ((1, 0, 0), [(1, 1, 0), (1, 1, 1), (1, 0, 1), (1, 0, 0)]),
         'up': ((0, 1, 0), [(0, 1, 1), (1, 1, 1), (1, 1, 0), (0, 1, 0)]),
         'down': ((0, -1, 0), [(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)])}


def rotar(p, rot):
    if not rot or not rot.get('angle'): return p
    a = math.radians(rot['angle']); o = rot.get('origin', [8, 8, 8]); ax = rot['axis']
    x, y, z = p[0] - o[0], p[1] - o[1], p[2] - o[2]
    c, s = math.cos(a), math.sin(a)
    if ax == 'x': y, z = y * c - z * s, y * s + z * c
    elif ax == 'y': x, z = x * c + z * s, -x * s + z * c
    else: x, y = x * c - y * s, x * s + y * c
    return (x + o[0], y + o[1], z + o[2])


def caja(fr, to, color, rot=None, caras=None, alpha=255, etiqueta=None, tex=None):
    """Lista de caras (puntos 3D, normal, color[, textura]) de una caja. tex = (imagen, {cara: (uv, giro)})."""
    out = []
    for nombre, (n, pts) in FACES.items():
        if caras and nombre not in caras: continue
        q = [rotar((fr[0] + (to[0] - fr[0]) * a, fr[1] + (to[1] - fr[1]) * b, fr[2] + (to[2] - fr[2]) * c), rot) for a, b, c in pts]
        nn = rotar((n[0], n[1], n[2]), {'angle': rot['angle'], 'axis': rot['axis'], 'origin': [0, 0, 0]} if rot and rot.get('angle') else None)
        t = None
        if tex and nombre in tex[1]:
            uv, giro = tex[1][nombre]
            esq = [(uv[2], uv[1]), (uv[0], uv[1]), (uv[0], uv[3]), (uv[2], uv[3])] if nombre in ('north', 'south', 'east', 'west') else [(uv[0], uv[1]), (uv[2], uv[1]), (uv[2], uv[3]), (uv[0], uv[3])]
            k = (giro // 90) % 4
            esq = esq[-k:] + esq[:-k] if k else esq
            t = (tex[0], esq)
        out.append((q, nn, color, alpha, t) if t else (q, nn, color, alpha))
    return out


def prisma(o, U, V, N, color):
    """Caja con aristas cualesquiera: origen o y vectores U, V, N."""
    P = lambda a, b, c: tuple(o[i] + U[i] * a + V[i] * b + N[i] * c for i in range(3))
    def nrm(v):
        l = math.sqrt(sum(x * x for x in v)) or 1
        return tuple(x / l for x in v)
    def cruz(a, b):
        return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
    nU, nV, nN = nrm(U), nrm(V), nrm(N)
    caras = [([P(0, 0, 1), P(1, 0, 1), P(1, 1, 1), P(0, 1, 1)], nN), ([P(0, 0, 0), P(0, 1, 0), P(1, 1, 0), P(1, 0, 0)], tuple(-x for x in nN)),
             ([P(0, 0, 0), P(1, 0, 0), P(1, 0, 1), P(0, 0, 1)], tuple(-x for x in nV)), ([P(0, 1, 0), P(0, 1, 1), P(1, 1, 1), P(1, 1, 0)], nV),
             ([P(0, 0, 0), P(0, 0, 1), P(0, 1, 1), P(0, 1, 0)], tuple(-x for x in nU)), ([P(1, 0, 0), P(1, 1, 0), P(1, 1, 1), P(1, 0, 1)], nU)]
    return [(q, n, color, 255) for q, n in caras]


def marco_cara(q, n):
    """Origen (esquina de abajo), vector a lo ancho, vector hacia arriba y normal hacia afuera de una cara."""
    k = min(range(4), key=lambda t: (q[t][1], q[t][0] + q[t][2]))
    o = q[k]
    a, b = q[(k - 1) % 4], q[(k + 1) % 4]
    va = tuple(a[j] - o[j] for j in range(3)); vb = tuple(b[j] - o[j] for j in range(3))
    V, U = (va, vb) if abs(va[1]) >= abs(vb[1]) else (vb, va)
    return o, U, V, n


def tablones_cara(q, n, nfil=3, sep=0.3):
    o, U, V, N = marco_cara(q, n)
    out = []
    rng = random.Random(int(sum(o) * 10))
    lu = math.sqrt(sum(x * x for x in U)) or 1
    ext = tuple(x / lu * 0.5 for x in U)
    for k in range(nfil):
        a0, a1 = (k + 0.15) / nfil, (k + 0.85) / nfil
        oo = tuple(o[j] - ext[j] + V[j] * a0 + N[j] * sep for j in range(3))
        UU = tuple(U[j] + 2 * ext[j] for j in range(3))
        VV = tuple(V[j] * (a1 - a0) for j in range(3))
        tono = rng.randint(-12, 12)
        out += prisma(oo, UU, VV, tuple(x * 0.35 for x in N), (150 + tono, 112 + tono, 64 + tono))
        for t in (0.08, 0.9):
            oc = tuple(oo[j] + UU[j] * t + VV[j] * 0.35 + N[j] * 0.35 for j in range(3))
            out += prisma(oc, tuple(x / lu * 0.3 for x in U), tuple(VV[j] * 0.3 for j in range(3)), tuple(x * 0.08 for x in N), (55, 55, 55))
    return out


def rejas_cara(q, n, sep=0.3):
    o, U, V, N = marco_cara(q, n)
    out = []
    lu = math.sqrt(sum(x * x for x in U)) or 1
    lv = math.sqrt(sum(x * x for x in V)) or 1
    acero, barra = (82, 86, 92), (112, 116, 122)
    gu, gv = tuple(x / lu * 0.6 for x in U), tuple(x / lv * 0.6 for x in V)
    base = tuple(o[j] + N[j] * sep for j in range(3))
    grosor = tuple(x * 0.4 for x in N)
    out += prisma(base, U, gv, grosor, acero)
    out += prisma(tuple(base[j] + V[j] - gv[j] for j in range(3)), U, gv, grosor, acero)
    out += prisma(base, gu, V, grosor, acero)
    out += prisma(tuple(base[j] + U[j] - gu[j] for j in range(3)), gu, V, grosor, acero)
    nb = max(2, int(lu / 1.5))
    for k in range(1, nb):
        ob = tuple(base[j] + U[j] * k / nb for j in range(3))
        out += prisma(ob, tuple(x / lu * 0.35 for x in U), V, tuple(x * 0.35 for x in N), barra)
    return out


BLOQUES = {'glass': (150, 200, 225), 'white_concrete': None, 'anvil': (62, 62, 66), 'black_wool': (28, 28, 30),
           'black_concrete': (30, 30, 30), 'light_gray_concrete': (150, 150, 150), 'stone': (125, 125, 125), 'iron_block': (200, 200, 200),
           'redstone_lamp': (230, 210, 120), 'white_stained_glass': (240, 240, 230), 'red_stained_glass': (200, 30, 30),
           'orange_stained_glass': (240, 150, 30)}
_TEX = {}


def textura(ref):
    if ref.startswith('vehicle_restored:') and 'block/' not in ref:
        f = 'assets/vehicle_restored/textures/' + ref.split(':')[1] + '.png'
        if f not in _TEX:
            try: _TEX[f] = Image.open(f).convert('RGBA')
            except OSError: _TEX[f] = None
        return _TEX[f]
    return None


def vidrio(img, uv):
    W, H = img.size
    u0, v0, u1, v1 = [x * W / 16 for x in uv]
    box = (int(min(u0, u1)), int(min(v0, v1)), max(int(max(u0, u1)), int(min(u0, u1)) + 1), max(int(max(v0, v1)), int(min(v0, v1)) + 1))
    todo = list(img.crop(box).get_flattened_data()) if hasattr(img, 'get_flattened_data') else list(img.crop(box).getdata())
    if not todo: return 0
    # vidrio: transparente en la textura (solo marco y brillos) o azulado
    return sum(1 for p in todo if p[3] < 40 or (p[2] > p[0] + 20 and p[2] > 140)) / len(todo)


def modelo(nombre, pintura, centro=(8, 12, 8)):
    d = json.load(open(BASE + nombre + '.json'))
    texs = d.get('textures', {})
    caras, ventanas = [], []
    for e in d['elements']:
        f0 = next(iter(e['faces'].values()))
        key = f0.get('texture', '#').lstrip('#')
        ref = texs.get(key, '')
        img = textura(ref)
        if img is not None:
            info = {k: (v.get('uv', [0, 0, 16, 16]), v.get('rotation', 0)) for k, v in e['faces'].items()}
            cs = caja(e['from'], e['to'], (128, 128, 128), e.get('rotation'), set(e['faces'].keys()), 255, tex=(img, info))
            caras += cs
            for (q, n, *_), nombre_c in zip(cs, [k for k in FACES if k in e['faces']]):
                if area(q) > 6 and vidrio(img, info[nombre_c][0]) > 0.6 and es_afuera(q, n, centro): ventanas.append((q, n))
            continue
        bloque = ref.split('/')[-1]
        col = BLOQUES.get(bloque, COL.get(key, (150, 150, 150)))
        if col is None or key in ('base', 'body', 'trim'): col = pintura
        alpha = 150 if bloque == 'glass' else 255
        cs = caja(e['from'], e['to'], col, e.get('rotation'), set(e['faces'].keys()), alpha)
        caras += cs
        if bloque == 'glass':
            cand = [(area(q), q, n) for q, n, *_ in cs if es_afuera(q, n, centro)]
            if cand:
                a, q, n = max(cand, key=lambda t: t[0])
                if a > 4: ventanas.append((q, n))
    return caras, ventanas


def es_afuera(q, n, centro):
    c = [sum(p[i] for p in q) / 4 - centro[i] for i in range(3)]
    return c[0] * n[0] + c[1] * n[1] * 0.3 + c[2] * n[2] > 0.5


def area(q):
    a = [q[1][i] - q[0][i] for i in range(3)]; b = [q[3][i] - q[0][i] for i in range(3)]
    cx = (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
    return math.sqrt(sum(x * x for x in cx))


# ------------------------------------------------------------------ piezas

def tablones(e, salida, n=3):
    """Tablones clavados sobre la ventana (improvisada)."""
    out = []
    fr, to = e['from'], e['to']
    dims = [to[i] - fr[i] for i in range(3)]
    k = dims.index(min(dims))                    # eje del grosor del vidrio
    lo = fr[k] - 0.35 if salida < 0 else to[k]
    hi = lo + 0.35
    ejes = [i for i in range(3) if i != k]
    largo = 0 if dims[ejes[0]] > dims[ejes[1]] else 1
    a, b = ejes[largo], ejes[1 - largo]          # a: a lo largo del tablón, b: entre tablones
    rng = random.Random(int(fr[0] * 7 + fr[2] * 13))
    paso = dims[b] / n
    for i in range(n):
        f, t = [0, 0, 0], [0, 0, 0]
        f[k], t[k] = lo, hi
        f[a], t[a] = fr[a] - 0.5, to[a] + 0.5
        c = fr[b] + i * paso + paso * 0.15
        f[b], t[b] = c, c + paso * 0.7
        tono = rng.randint(-12, 12)
        out += caja(f, t, (150 + tono, 112 + tono, 64 + tono), e.get('rotation'))
        for clavo in (f[a] + 0.8, t[a] - 1.0):   # clavos
            g, h = list(f), list(t)
            g[a], h[a] = clavo, clavo + 0.3
            g[b], h[b] = c + paso * 0.3, c + paso * 0.4
            g[k] = h[k] - 0.05 if salida > 0 else g[k]; h[k] = h[k] + 0.05 if salida > 0 else h[k]
            out += caja(g, h, (60, 60, 60), e.get('rotation'))
    return out


def rejas(e, salida):
    """Reja de barrotes soldada con marco (reforzada): deja ver."""
    out = []
    fr, to = e['from'], e['to']
    dims = [to[i] - fr[i] for i in range(3)]
    k = dims.index(min(dims))
    lo = fr[k] - 0.4 if salida < 0 else to[k]
    hi = lo + 0.4
    ejes = [i for i in range(3) if i != k]
    vertical = 1 if 1 in ejes else ejes[0]
    otro = [i for i in ejes if i != vertical][0]
    acero = (82, 86, 92)
    # marco
    for lado in (0, 1):
        f, t = [0, 0, 0], [0, 0, 0]; f[k], t[k] = lo, hi
        f[vertical], t[vertical] = fr[vertical] - 0.3, to[vertical] + 0.3
        v = fr[otro] - 0.3 if lado == 0 else to[otro]
        f[otro], t[otro] = v, v + 0.6
        out += caja(f, t, acero, e.get('rotation'))
        f2, t2 = [0, 0, 0], [0, 0, 0]; f2[k], t2[k] = lo, hi
        f2[otro], t2[otro] = fr[otro] - 0.3, to[otro] + 0.3
        v = fr[vertical] - 0.3 if lado == 0 else to[vertical]
        f2[vertical], t2[vertical] = v, v + 0.6
        out += caja(f2, t2, acero, e.get('rotation'))
    # barrotes
    x = fr[otro] + 1.2
    while x < to[otro] - 0.6:
        f, t = [0, 0, 0], [0, 0, 0]; f[k], t[k] = lo + 0.05, hi - 0.05
        f[vertical], t[vertical] = fr[vertical], to[vertical]
        f[otro], t[otro] = x, x + 0.35
        out += caja(f, t, (110, 114, 120), e.get('rotation'))
        x += 1.5
    return out


def puertas(tipo, x0, x1, y0, y1, z0, z1):
    """Placas en los costados (lado izquierdo x0 y derecho x1)."""
    out = []
    for lado, xa in ((-1, x0 - 0.45), (1, x1)):
        if tipo == 'improvisada':
            # lámina corrugada oxidada: franjas verticales de dos tonos, y un tablón cruzado
            z = z0
            i = 0
            while z < z1:
                tono = (128, 72, 40) if i % 2 == 0 else (150, 90, 52)
                out += caja([xa, y0, z], [xa + 0.45, y1, min(z + 1.0, z1)], tono)
                z += 1.0; i += 1
            out += caja([xa + (0.45 if lado > 0 else -0.35), y0 + 1, z0 + 1], [xa + (0.8 if lado > 0 else 0), y0 + 2.2, z1 - 1], (150, 112, 64))
        else:
            out += caja([xa, y0, z0], [xa + 0.55, y1, z1], (74, 78, 84))
            for zz in [z0 + 0.8, (z0 + z1) / 2, z1 - 1.3]:          # remaches
                for yy in (y0 + 0.8, y1 - 1.3):
                    xb = xa + 0.55 if lado > 0 else xa - 0.15
                    out += caja([xb, yy, zz], [xb + 0.15, yy + 0.5, zz + 0.5], (140, 142, 146))
    return out


def defensa(tipo, x0, x1, y0, y1, zf):
    out = []
    if tipo == 'improvisada':
        for yy in (y0 + 1, y0 + 4.5):          # dos vigas de madera con soportes de fierro
            out += caja([x0 - 0.5, yy, zf], [x1 + 0.5, yy + 2, zf + 2], (140, 104, 58))
        for xx in (x0 + 2, x1 - 3):
            out += caja([xx, y0, zf - 0.5], [xx + 1, y0 + 7.5, zf + 1.5], (96, 70, 50))
    else:
        tubo = (120, 124, 130)
        out += caja([x0 - 0.5, y0 + 6.5, zf + 0.5], [x1 + 0.5, y0 + 7.5, zf + 1.5], tubo)
        out += caja([x0 - 0.5, y0 + 1, zf + 1], [x1 + 0.5, y0 + 2, zf + 2], tubo)
        for xx in (x0 + 1, x0 + 5, x1 - 6, x1 - 2):
            out += caja([xx, y0 + 1, zf + 0.8], [xx + 1, y0 + 7.5, zf + 1.8], tubo)
        for xx in (x0 + 3, x1 - 4):            # soportes al chasis
            out += caja([xx, y0 + 3, zf - 1.5], [xx + 1, y0 + 4, zf + 1], (70, 72, 76))
    return out


def puas(tipo, x0, x1, y0, zf):
    out = []
    xs = [x0 + 1 + i * (x1 - x0 - 2) / 5 for i in range(6)]
    for i, xx in enumerate(xs):
        yy = y0 + (1.3 if i % 2 else 4.8)
        if tipo == 'improvisada':      # varillas oxidadas
            out += caja([xx, yy, zf + 2], [xx + 0.4, yy + 0.4, zf + 5], (120, 66, 38))
        else:                          # púas de acero cónicas (escalonadas)
            for j, s in enumerate((1.0, 0.7, 0.4)):
                c = (s / 2)
                out += caja([xx + 0.5 - c, yy + 0.5 - c, zf + 2 + j * 1.2], [xx + 0.5 + c, yy + 0.5 + c, zf + 3.2 + j * 1.2], (170, 174, 180))
    return out


def ruedas():
    out = []
    for x in (-1.5, 14.5):
        for z in (-4.5, 17.5):
            out += caja([x, 0, z], [x + 3, 6, z + 6], (26, 26, 28))
            out += caja([x + (3 if x > 0 else -0.05), 1.5, z + 1.5], [x + (3.05 if x > 0 else 0), 4.5, z + 4.5], (150, 150, 150))
    return out


# ------------------------------------------------------------------ dibujo

def dibujar(caras, yaw, encima=(), pitch=28, esc=12, W=560, H=470, titulo=""):
    import numpy as np
    ca, sa = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
    def tr(p):
        x, y, z = p[0] - 8, p[1] - 8, p[2] - 8
        x, z = x * ca + z * sa, -x * sa + z * ca
        y, z = y * cp - z * sp, y * sp + z * cp
        return x, y, z
    luz = (0.4, 0.8, 0.45)
    img = np.zeros((H, W, 3), dtype=np.float32); img[:] = (232, 236, 240)
    zb = np.full((H, W), -1e9, dtype=np.float32)
    transp = []
    for cara in list(caras) + list(encima):
        q, n, col, alpha = cara[:4]
        tx = cara[4] if len(cara) > 4 else None
        pts = [tr(p) for p in q]
        sx = [W / 2 + p[0] * esc for p in pts]; sy = [H / 2 + 10 - p[1] * esc for p in pts]; sz = [p[2] for p in pts]
        lum = 0.62 + 0.38 * max(0, n[0] * luz[0] + n[1] * luz[1] + n[2] * luz[2])
        c = np.array([min(255, v * lum) for v in col], dtype=np.float32)
        x0, x1 = max(0, int(min(sx))), min(W - 1, int(max(sx)) + 1)
        y0, y1 = max(0, int(min(sy))), min(H - 1, int(max(sy)) + 1)
        if x1 < x0 or y1 < y0: continue
        m = Image.new('L', (x1 - x0 + 1, y1 - y0 + 1), 0)
        ImageDraw.Draw(m).polygon([(a - x0, b - y0) for a, b in zip(sx, sy)], fill=255, outline=255)
        mask = np.array(m) > 0
        if not mask.any(): continue
        # plano de profundidad z = A x + B y + C con 3 puntos
        M = np.array([[sx[0], sy[0], 1], [sx[1], sy[1], 1], [sx[2], sy[2], 1]])
        try:
            A, B, C = np.linalg.solve(M, np.array(sz[:3]))
        except np.linalg.LinAlgError:
            A, B, C = 0, 0, sum(sz) / 4
        yy, xx = np.mgrid[y0:y1 + 1, x0:x1 + 1]
        zz = A * xx + B * yy + C + 0.002
        if alpha < 255:
            transp.append((mask, zz, c, alpha, x0, y0, x1, y1)); continue
        sub = zb[y0:y1 + 1, x0:x1 + 1]
        ok = mask & (zz > sub)
        if tx is not None:
            timg, esq = tx
            TW, TH = timg.size
            Mu = np.array([[sx[0], sy[0], 1], [sx[1], sy[1], 1], [sx[3], sy[3], 1]])
            try:
                cu = np.linalg.solve(Mu, np.array([esq[0][0], esq[1][0], esq[3][0]]))
                cv = np.linalg.solve(Mu, np.array([esq[0][1], esq[1][1], esq[3][1]]))
            except np.linalg.LinAlgError:
                continue
            uu = np.clip(((cu[0] * xx + cu[1] * yy + cu[2]) * TW / 16).astype(int), 0, TW - 1)
            vv = np.clip(((cv[0] * xx + cv[1] * yy + cv[2]) * TH / 16).astype(int), 0, TH - 1)
            arr = np.asarray(timg, dtype=np.float32)
            px = arr[vv, uu]
            ok = ok & (px[..., 3] > 100)
            sub[ok] = zz[ok]
            img[y0:y1 + 1, x0:x1 + 1][ok] = px[..., :3][ok] * lum
            continue
        sub[ok] = zz[ok]
        img[y0:y1 + 1, x0:x1 + 1][ok] = c
    for mask, zz, c, alpha, x0, y0, x1, y1 in transp:
        sub = zb[y0:y1 + 1, x0:x1 + 1]
        ok = mask & (zz > sub)
        a = alpha / 255
        reg = img[y0:y1 + 1, x0:x1 + 1]
        reg[ok] = reg[ok] * (1 - a) + c * a
    im = Image.fromarray(img.clip(0, 255).astype('uint8'))
    d = ImageDraw.Draw(im)
    f = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 17)
    d.text((12, 10), titulo, fill=(25, 25, 25), font=f)
    return im


def pala(x0, x1, y0, y1, zf, adelante=8, con_puas=True):
    """Pala en V (">" vista desde arriba): dos hojas de acero que se juntan en una punta al frente."""
    out = []
    acero, borde, refuerzo = (88, 92, 98), (60, 62, 66), (120, 124, 130)
    xm = (x0 + x1) / 2
    punta = (xm, y0, zf + adelante)
    alto = (0, y1 - y0, 0)
    for xe in (x0 - 1, x1 + 1):
        ext = (xe, y0, zf + 0.5)
        U = tuple(punta[i] - ext[i] for i in range(3))
        lu = math.sqrt(U[0] ** 2 + U[2] ** 2)
        # grosor hacia adentro (hacia el auto)
        Nn = (-U[2] / lu, 0, U[0] / lu) if xe < xm else (U[2] / lu, 0, -U[0] / lu)
        if Nn[2] > 0: Nn = tuple(-v for v in Nn)
        out += prisma(ext, U, alto, tuple(v * 0.6 for v in Nn), acero)
        # canto de abajo y de arriba, y costillas
        out += prisma((ext[0], y0 - 0.3, ext[2]), U, (0, 0.8, 0), tuple(v * 1.0 for v in Nn), borde)
        out += prisma((ext[0], y1 - 0.5, ext[2]), U, (0, 0.8, 0), tuple(v * 1.0 for v in Nn), borde)
        for t in (0.25, 0.55, 0.85):
            o = tuple(ext[i] + U[i] * t for i in range(3))
            out += prisma(o, tuple(U[i] / lu * 0.6 for i in range(3)), alto, tuple(v * 1.4 for v in Nn), refuerzo)
            # brazo al chasis
            out += prisma((o[0], y0 + 3, o[2]), (0, 0, 0.8), (0, 1, 0), (0, 0, zf - 1.5 - o[2]) if False else (0, 0, -(o[2] - (zf - 1))), refuerzo) if False else []
        if con_puas:
            for t in (0.15, 0.4, 0.65, 0.9):
                for yy in (y0 + 2, y0 + (y1 - y0) * 0.65):
                    o = tuple(ext[i] + U[i] * t for i in range(3))
                    sal = tuple(-v for v in Nn)          # hacia afuera de la hoja
                    for j, s in enumerate((0.9, 0.6, 0.3)):
                        c = s / 2
                        b = (o[0] + sal[0] * (j * 1.1) - c, yy - c, o[2] + sal[2] * (j * 1.1) - c)
                        out += caja([b[0], b[1], b[2]], [b[0] + s, b[1] + s, b[2] + s], (170, 174, 180))
    # brazos al chasis
    for xx in (x0 + 3, xm - 0.5, x1 - 4):
        out += caja([xx, y0 + 2.5, zf - 1], [xx + 1, y0 + 3.5, zf + (adelante * (1 - abs(xx - xm) / (xm - x0 + 1)))], refuerzo)
    return out


# ------------------------------------------------------------------ 3 niveles: madera, láminas, reforzada

def lamina_cara(q, n, sep=0.3):
    """Lámina corrugada oxidada sobre la ventana, con mirilla horizontal para ver."""
    o, U, V, N = marco_cara(q, n)
    out = []
    lu = math.sqrt(sum(x * x for x in U)) or 1
    base = tuple(o[j] + N[j] * sep for j in range(3))
    grosor = tuple(x * 0.35 for x in N)
    nr = max(3, int(lu / 1.0))
    for parte, (a0, a1) in enumerate(((0.0, 0.5), (0.68, 1.0))):     # abajo y arriba de la mirilla
        for k in range(nr):
            ob = tuple(base[j] + U[j] * k / nr + V[j] * a0 for j in range(3))
            tono = (128, 72, 40) if k % 2 == 0 else (152, 92, 54)
            out += prisma(ob, tuple(U[j] / nr for j in range(3)), tuple(V[j] * (a1 - a0) for j in range(3)), grosor, tono)
    # tornillos en las esquinas
    for tu in (0.06, 0.9):
        for tv in (0.08, 0.86):
            oc = tuple(base[j] + U[j] * tu + V[j] * tv + N[j] * 0.35 for j in range(3))
            out += prisma(oc, tuple(x / lu * 0.3 for x in U), tuple(V[j] * 0.05 for j in range(3)), tuple(x * 0.08 for x in N), (55, 55, 55))
    return out


def ventana(nivel, q, n):
    return {'madera': tablones_cara, 'laminas': lamina_cara, 'reforzada': rejas_cara}[nivel](q, n)


def costados(nivel, x0, x1, y0, y1, z0, z1):
    out = []
    for lado, xa in ((-1, x0 - 0.45), (1, x1)):
        if nivel == 'madera':
            y = y0
            rng = random.Random(int(z0 * 3 + lado))
            while y < y1 - 0.5:
                tono = rng.randint(-14, 14)
                out += caja([xa, y, z0 - 0.5], [xa + 0.45, min(y + 2.0, y1), z1 + 0.5], (148 + tono, 110 + tono, 62 + tono))
                for zz in (z0 + 0.4, z1 - 0.9):
                    xb = xa + 0.45 if lado > 0 else xa - 0.08
                    out += caja([xb, y + 0.8, zz], [xb + 0.08, y + 1.1, zz + 0.3], (55, 55, 55))
                y += 2.3
        elif nivel == 'laminas':
            out += puertas('improvisada', x0, x1, y0, y1, z0, z1)[: 0] or []
            z = z0; i = 0
            while z < z1:
                tono = (128, 72, 40) if i % 2 == 0 else (150, 90, 52)
                out += caja([xa, y0, z], [xa + 0.45, y1, min(z + 1.0, z1)], tono)
                z += 1.0; i += 1
        else:
            out += [c for c in puertas('reforzada', x0, x1, y0, y1, z0, z1) if (c[0][0][0] < (x0 + x1) / 2) == (lado < 0)]
    return out


def defensa3(nivel, x0, x1, y0, zf, con_pala=False):
    if nivel == 'madera':
        return defensa('improvisada', x0, x1, y0, y0 + 10, zf)
    if nivel == 'laminas':
        # lámina oxidada doblada en V chica, sujeta con tablas
        out = []
        xm = (x0 + x1) / 2
        punta = (xm, y0 + 1, zf + 5)
        for xe in (x0 - 0.5, x1 + 0.5):
            ext = (xe, y0 + 1, zf + 0.8)
            U = tuple(punta[i] - ext[i] for i in range(3))
            lu = math.sqrt(U[0] ** 2 + U[2] ** 2)
            Nn = (-U[2] / lu, 0, U[0] / lu)
            if Nn[2] > 0: Nn = tuple(-v for v in Nn)
            nr = 8
            for k in range(nr):
                o = tuple(ext[i] + U[i] * k / nr for i in range(3))
                tono = (128, 72, 40) if k % 2 == 0 else (152, 92, 54)
                out += prisma(o, tuple(U[i] / nr for i in range(3)), (0, 7, 0), tuple(v * 0.4 for v in Nn), tono)
        for xx in (x0 + 3, x1 - 4):
            out += caja([xx, y0 + 3, zf - 0.5], [xx + 1, y0 + 4, zf + 3], (140, 104, 58))
        return out
    if con_pala:
        return pala(x0, x1, y0 + 0.5, y0 + 11, zf, adelante=13, con_puas=True)
    return defensa('reforzada', x0, x1, y0, y0 + 10, zf)


def puas3(nivel, x0, x1, y0, zf, con_pala=False):
    if nivel == 'madera':        # estacas afiladas
        out = []
        for i in range(6):
            xx = x0 + 1 + i * (x1 - x0 - 2) / 5
            yy = y0 + (1.6 if i % 2 else 5.0)
            for j, s in enumerate((0.8, 0.55, 0.3)):
                c = s / 2
                out += caja([xx + 0.4 - c, yy + 0.4 - c, zf + 2 + j * 1.4], [xx + 0.4 + c, yy + 0.4 + c, zf + 3.4 + j * 1.4], (176, 140, 90) if j < 2 else (200, 170, 120))
        return out
    if nivel == 'laminas':
        return puas('improvisada', x0, x1, y0 + 0.5, zf + 3)
    if con_pala:
        return [c for c in pala(x0, x1, y0 + 0.5, y0 + 11, zf, adelante=13, con_puas=True)]
    return puas('reforzada', x0, x1, y0, zf)

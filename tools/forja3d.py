"""Moldes de la fragua y piezas chicas en 3D (cajas en píxeles, cubo 0..16).
Uso:
  python3 tools/forja3d.py vista salida.html   -> vista 3D (plantilla de tools/mesas_vista)
  python3 tools/forja3d.py modelos             -> models/item/molde_<forma>_<barro|metal>.json, piezas chicas 3D
                                                  y montoncitos models/item/monton/<pieza>_<1|2|3>.json (4.20)
"""
import json, os, sys

A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'imcraftprof')


def B(a, b, c, k='base', giro=0, origen=None):
    d = {'a': [round(v, 3) for v in a], 'b': [round(v, 3) for v in b], 'c': '#%02x%02x%02x' % c, 'k': k}
    if giro:   # giro en Y (solo -45, -22.5, 22.5, 45) alrededor de origen
        d['r'] = giro
        d['o'] = [round(v, 3) for v in (origen or [(a[i] + b[i]) / 2 for i in range(3)])]
    return d


BARRO, BARRO_O, BARRO_H = (166, 104, 70), (120, 72, 46), (70, 40, 28)
METAL, METAL_O, METAL_H = (130, 134, 140), (90, 94, 100), (46, 48, 52)
FE, FE_O, FE_C = (176, 180, 186), (110, 114, 120), (214, 218, 222)


# Huecos de cada forma vistos desde arriba: lista de rectángulos (x0, z0, x1, z1) en el molde de 2..14
HUECOS = {
    'espada': [(7, 2, 9, 11), (5, 11, 11, 12), (7.5, 12, 8.5, 14)],
    'hacha': [(4, 3, 10, 9), (10, 5, 12, 7)],
    'pico': [(2, 5, 14, 7), (7, 7, 9, 9)],
    'pala': [(5, 3, 11, 10), (7, 10, 9, 12)],
    'azada': [(4, 4, 11, 6), (4, 6, 6, 9)],
    'placa': [(3, 3, 13, 13)],
    'lingote': [(4, 5, 12, 11)],
    'clavos': [(3 + i * 2, 3, 3.6 + i * 2, 12) for i in range(5)] + [(2.6 + i * 2, 3, 4 + i * 2, 4) for i in range(5)],
    'remaches': [(3 + (i % 4) * 3, 3 + (i // 4) * 3, 4.6 + (i % 4) * 3, 4.6 + (i // 4) * 3) for i in range(16)],
    'varilla_delgada': [(3 + i * 1.5, 2.5, 3.6 + i * 1.5, 13.5) for i in range(7)],
    'pepitas': [(3 + (i % 3) * 3.5, 3 + (i // 3) * 3.5, 5 + (i % 3) * 3.5, 5 + (i // 3) * 3.5) for i in range(9)],
    'varilla': [(3 + i * 3, 2.5, 4.4 + i * 3, 13.5) for i in range(4)],
    'tubo': [(6, 2.5, 10, 13.5)],
    'eslabones': [(4, 3 + i * 2.6, 12, 4 + i * 2.6) for i in range(4)] + [(4, 3, 5, 12.8), (11, 3, 12, 12.8)],
    'pua': [(3, 3, 6, 6), (10, 3, 13, 6), (3, 10, 6, 13), (10, 10, 13, 13), (7, 7, 9, 9)],
}


def molde(forma, metal):
    base, borde, hueco = (METAL, METAL_O, METAL_H) if metal else (BARRO, BARRO_O, BARRO_H)
    m = [B((1, 0, 1), (15, 3, 15), base), B((0.8, 2.6, 0.8), (15.2, 3, 15.2), borde)]
    if metal:
        m += [B((0.5, 0.5, 7), (1, 2.5, 9), borde), B((15, 0.5, 7), (15.5, 2.5, 9), borde)]          # asas
        m += [B((1.4, 3, 1.4), (2.2, 3.2, 2.2), FE_C), B((13.8, 3, 1.4), (14.6, 3.2, 2.2), FE_C),
              B((1.4, 3, 13.8), (2.2, 3.2, 14.6), FE_C), B((13.8, 3, 13.8), (14.6, 3.2, 14.6), FE_C)]  # tornillos
    else:
        m += [B((2, 3, 2), (3, 3.15, 3), BARRO_O), B((12.5, 3, 11), (13.5, 3.15, 12.5), BARRO_O)]        # dedazos
    for x0, z0, x1, z1 in HUECOS[forma]:
        m.append(B((x0, 3, z0), (x1, 3.08, z1), hueco))
    return m


def clavos():
    m = []
    for i, (x, z, rot) in enumerate([(3, 4, 0), (6, 7, 1), (9, 3, 0), (11, 8, 1), (5, 11, 0), (10, 12, 1)]):
        if rot == 0:
            m += [B((x, 0, z), (x + 0.6, 0.6, z + 6), FE), B((x - 0.4, 0, z - 0.6), (x + 1, 1, z), FE_C)]
        else:
            m += [B((x, 0, z), (x + 6, 0.6, z + 0.6), FE), B((x - 0.6, 0, z - 0.4), (x, 1, z + 1), FE_C)]
    return m


def remaches():
    m = []
    for x, z in [(3, 3), (7, 4), (11, 3), (4, 8), (9, 8), (6, 12), (11, 11)]:
        m += [B((x, 0, z), (x + 1.2, 1.6, z + 1.2), FE), B((x - 0.5, 1.6, z - 0.5), (x + 1.7, 2.3, z + 1.7), FE_C)]
    return m


def varilla_delgada():
    m = [B((2 + i * 1.2, 0.4 * (i % 2), 2), (2.6 + i * 1.2, 0.6 + 0.4 * (i % 2), 14), FE) for i in range(8)]
    m += [B((1.5, 0, 6), (12.5, 1.3, 6.6), (180, 140, 60)), B((1.5, 0, 10), (12.5, 1.3, 10.6), (180, 140, 60))]   # amarres
    return m


def electrodos():
    m = []
    for i in range(6):
        x = 2.5 + i * 1.8
        m += [B((x, 0, 2), (x + 0.6, 0.6, 4), FE), B((x - 0.2, -0.0, 4), (x + 0.8, 0.9, 14), (120, 140, 160))]   # punta pelada + recubrimiento
    m += [B((1.5, 0, 8), (13.5, 1.2, 8.8), (200, 60, 50))]
    return m


def fundente():
    return [B((3, 0, 3), (13, 4, 13), (220, 214, 200)), B((3.5, 4, 3.5), (12.5, 5, 12.5), (200, 194, 180)),
            B((5, 5, 5), (8, 5.6, 8), (230, 226, 214)), B((2.8, 1.5, 2.8), (13.2, 2.5, 13.2), (60, 110, 170))]


def tubo():
    m = []
    for (x0, y0, x1, y1) in [(5, 0, 11, 1.2), (5, 4.8, 11, 6), (3.8, 1.2, 5, 4.8), (11, 1.2, 12.2, 4.8)]:
        m.append(B((x0, y0, 0), (x1, y1, 16), FE))
    m += [B((5, 1.2, 0), (11, 4.8, 0.2), (40, 40, 44)), B((5, 1.2, 15.8), (11, 4.8, 16), (40, 40, 44))]   # hueco
    return m


def pua():
    c = (8, 8)
    return [B((7, 0, 7), (9, 2, 9), FE_O), B((2, 0, 7.5), (14, 1, 8.5), FE), B((7.5, 0, 2), (8.5, 1, 14), FE),
            B((7.5, 2, 7.5), (8.5, 7, 8.5), FE), B((7.7, 7, 7.7), (8.3, 8.5, 8.3), FE_C)]


def varilla():
    return [B((2 + i * 3, 0, 1), (3.2 + i * 3, 1.2, 15), FE_O) for i in range(4)] + \
           [B((2 + i * 3, 1.2, 1 + j * 2), (3.2 + i * 3, 1.4, 1.4 + j * 2), FE) for i in range(4) for j in range(7)]


# ---------------------------------------------------------------- montoncitos (4.20): decoración puesta en el mundo
# models/item/monton/<pieza>_<1|2|3>.json, en espacio de bloque (0..16), del más chico al más grande.
import math, random
GIROS = [-45, -22.5, 0, 22.5, 45]
FE2, FE3, OXI = (158, 162, 168), (196, 200, 206), (150, 96, 60)


def _punto(rng, r, alto):
    """Punto al azar en un círculo de radio r alrededor del centro, con su altura en un montículo."""
    d, a = r * math.sqrt(rng.random()), rng.random() * 2 * math.pi
    x, z = 8 + d * math.cos(a), 8 + d * math.sin(a)
    tope = max(0.0, alto * (1 - (d / r) ** 2))
    return x, rng.uniform(0, tope) if tope > 0 else 0.0, z


def monton_clavos(n):
    rng = random.Random(10 + n)
    cuantos, r, alto = [(10, 3, 0.8), (24, 4.2, 2.2), (46, 5.2, 3.6)][n - 1]
    m = []
    for _ in range(cuantos):
        x, y, z = _punto(rng, r, alto)
        y += 0.3   # la cabeza es más ancha que el clavo: lo levanta
        g, c = rng.choice(GIROS), rng.choice([FE, FE, FE2])
        if rng.random() < 0.5:   # a lo largo de x
            m += [B((x - 2.5, y, z - 0.25), (x + 2.5, y + 0.5, z + 0.25), c, giro=g, origen=(x, y, z)),
                  B((x + 2.5, y - 0.3, z - 0.65), (x + 2.85, y + 0.8, z + 0.65), FE_C, giro=g, origen=(x, y, z))]
        else:
            m += [B((x - 0.25, y, z - 2.5), (x + 0.25, y + 0.5, z + 2.5), c, giro=g, origen=(x, y, z)),
                  B((x - 0.65, y - 0.3, z + 2.5), (x + 0.65, y + 0.8, z + 2.85), FE_C, giro=g, origen=(x, y, z))]
    return m


def monton_remaches(n):
    rng = random.Random(20 + n)
    cuantos, r, alto = [(8, 2.6, 0.6), (18, 3.6, 1.8), (34, 4.6, 3.0)][n - 1]
    m = []
    for _ in range(cuantos):
        x, y, z = _punto(rng, r, alto)
        y += 0.4
        g, c = rng.choice(GIROS), rng.choice([FE, FE2])
        if rng.random() < 0.35:   # parado
            m += [B((x - 0.5, y, z - 0.5), (x + 0.5, y + 1.3, z + 0.5), c),
                  B((x - 0.9, y + 1.3, z - 0.9), (x + 0.9, y + 1.8, z + 0.9), FE_C)]
        else:                     # acostado
            m += [B((x - 0.8, y, z - 0.5), (x + 0.6, y + 1.0, z + 0.5), c, giro=g, origen=(x, y, z)),
                  B((x + 0.6, y - 0.4, z - 0.9), (x + 1.1, y + 1.4, z + 0.9), FE_C, giro=g, origen=(x, y, z))]
    return m


def _haz(rng, capas, largo, punta, cuerpo, z0):
    """Varillas paralelas a lo largo de z en capas (la de abajo más ancha)."""
    m = []
    for k, cuantas in enumerate(capas):
        x0 = 8 - cuantas * 0.35 + (0.35 if k % 2 else 0)
        for i in range(cuantas):
            x, y, dz = x0 + i * 0.7, k * 0.55, rng.uniform(-0.7, 0.7)
            g = rng.choice([-22.5, 22.5]) if k == len(capas) - 1 and rng.random() < 0.3 else 0
            o = (x + 0.3, y, 8)
            c = rng.choice(cuerpo)
            if punta:
                m += [B((x, y, z0 + dz), (x + 0.6, y + 0.6, z0 + 1.6 + dz), punta, giro=g, origen=o),
                      B((x - 0.05, y, z0 + 1.6 + dz), (x + 0.65, y + 0.65, z0 + largo + dz), c, giro=g, origen=o)]
            else:
                m.append(B((x, y, z0 + dz), (x + 0.6, y + 0.6, z0 + largo + dz), c, giro=g, origen=o))
    return m


def monton_electrodos(n):
    capas = [[6], [10, 8], [12, 10, 8]][n - 1]
    return _haz(random.Random(30 + n), capas, 12, FE, [(120, 140, 160), (110, 130, 150), (132, 150, 168)], 2)


def monton_varilla_delgada(n):
    capas = [[5], [9, 7], [12, 10, 7]][n - 1]
    m = _haz(random.Random(40 + n), capas, 14, None, [FE, FE2, FE_O, OXI], 1)
    if n == 3:   # amarres de alambre
        ancho = capas[0] * 0.35 + 0.6
        m += [B((8 - ancho, 0, z), (8 + ancho, len(capas) * 0.55 + 0.1, z + 0.5), (180, 140, 60)) for z in (4.5, 10.5)]
    return m


def monton_fundente(n):
    """Montículo de polvo: capas cuadradas cada vez más chicas, unas giradas 45° para que se vea redondo."""
    rng = random.Random(50 + n)
    r, capas = [(2.6, 2), (4.0, 4), (5.4, 6)][n - 1]
    polvo = [(222, 216, 202), (210, 204, 190), (228, 224, 212), (198, 192, 178)]
    m = []
    for k in range(capas):
        rr = r * (1 - k / capas) + 0.6
        y = k * 0.6
        g = 45 if k % 2 else 0
        m.append(B((8 - rr, y, 8 - rr), (8 + rr, y + 0.6, 8 + rr), polvo[k % len(polvo)], giro=g, origen=(8, y, 8)))
    for _ in range(4 * n):   # granitos sueltos
        x, _, z = _punto(rng, r + 1, 0)
        m.append(B((x - 0.3, 0, z - 0.3), (x + 0.3, 0.3, z + 0.3), rng.choice(polvo)))
    return m


MONTONES = {'clavos': monton_clavos, 'remaches': monton_remaches, 'electrodos': monton_electrodos,
            'varilla_delgada': monton_varilla_delgada, 'fundente': monton_fundente}

PIEZAS3D = {'clavos': clavos, 'remaches': remaches, 'varilla_delgada': varilla_delgada, 'electrodos': electrodos,
            'fundente': fundente}
# Formas de molde: (nombre, metal que lleva)
FORMAS = ['espada', 'hacha', 'pico', 'pala', 'azada', 'placa', 'lingote', 'clavos', 'remaches', 'varilla_delgada', 'pepitas',
          'varilla', 'tubo', 'eslabones', 'pua']
NOMBRE = {'espada': 'hoja de espada', 'hacha': 'cabeza de hacha', 'pico': 'cabeza de pico', 'pala': 'cabeza de pala',
          'azada': 'cabeza de azada', 'placa': 'placa', 'lingote': 'lingote', 'clavos': 'clavos (24)', 'remaches': 'remaches (16)',
          'varilla_delgada': 'varilla delgada (8)', 'pepitas': 'pepitas (9)', 'varilla': 'varillas (4)', 'tubo': 'tubo',
          'eslabones': 'cadena', 'pua': 'púas (4)'}


def hexrgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def modelos():
    from PIL import Image
    todos = {}
    for f in FORMAS:
        todos[f'molde_{f}_barro'] = molde(f, False)
        todos[f'molde_{f}_metal'] = molde(f, True)
    for k, fn in PIEZAS3D.items(): todos[k] = fn()
    for k, fn in MONTONES.items():
        for n in (1, 2, 3): todos[f'monton/{k}_{n}'] = fn(n)
    colores = {}
    for cajas in todos.values():
        for b in cajas: colores.setdefault(hexrgb(b['c']), len(colores))
    assert len(colores) <= 256
    pal = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for c, n in colores.items(): pal.putpixel((n % 16, n // 16), (*c, 255))
    os.makedirs(os.path.join(A, 'textures', 'item', 'forja'), exist_ok=True)
    pal.save(os.path.join(A, 'textures', 'item', 'forja', 'paleta.png'))
    tex = 'imcraftprof:item/forja/paleta'
    os.makedirs(os.path.join(A, 'models', 'item', 'monton'), exist_ok=True)
    for nombre, cajas in todos.items():
        elems = []
        for b in cajas:
            n = colores[hexrgb(b['c'])]
            u, v = n % 16, n // 16
            cara = {'uv': [u + 0.25, v + 0.25, u + 0.75, v + 0.75], 'texture': '#p'}
            a = [max(-16, t) for t in b['a']]
            to = [max(b['b'][k], a[k] + 0.01) for k in range(3)]
            el = {'from': a, 'to': to, 'faces': {x: dict(cara) for x in ('north', 'south', 'east', 'west', 'up', 'down')}}
            if b.get('r'): el['rotation'] = {'origin': b['o'], 'axis': 'y', 'angle': b['r']}
            elems.append(el)
        m = {'textures': {'p': tex, 'particle': tex}, 'elements': elems, 'display': {
            'gui': {'rotation': [35, 210, 0], 'translation': [0, 1, 0], 'scale': [0.8, 0.8, 0.8]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.4, 0.4, 0.4]},
            'fixed': {'rotation': [-90, 0, 0], 'translation': [0, 0, -2], 'scale': [0.7, 0.7, 0.7]},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
            'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]}}}
        with open(os.path.join(A, 'models', 'item', nombre + '.json'), 'w', encoding='utf-8') as fh:
            json.dump(m, fh, indent=1)
    print(len(todos), 'modelos,', len(colores), 'colores')


def vista(salida):
    datos = []
    for f in FORMAS:
        datos.append({'t': f'Molde de {NOMBRE[f]} (barro)', 'd': '4 usos', 'p': molde(f, False)})
        datos.append({'t': f'Molde de {NOMBRE[f]} (metal)', 'd': '64 usos', 'p': molde(f, True)})
    for k, fn in PIEZAS3D.items():
        datos.append({'t': k.replace('_', ' ').capitalize(), 'd': 'Pieza', 'p': fn()})
    datos.append({'t': 'Tubo', 'd': 'Pieza de la fragua (se pinta del color del metal)', 'p': tubo()})
    datos.append({'t': 'Púa', 'd': 'Pieza de la fragua', 'p': pua()})
    datos.append({'t': 'Varillas', 'd': 'Pieza de la fragua', 'p': varilla()})
    p = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'mesas_vista', 'plantilla.html'), encoding='utf-8').read()
    p = p.replace('Mesas de trabajo en 3D', 'Moldes y piezas de la fragua').replace('<h1>Mesas de trabajo</h1>', '<h1>Fragua</h1>')
    p = p.replace('cam.position.set(-40,44,-74)', 'cam.position.set(-16,22,-30)').replace('ctl.target.set(0,11,0)', 'ctl.target.set(0,2,0)')
    p = p.replace('grupo.position.set(-Math.round((mn[0]+mx[0])/32)*16,0,-8);', 'grupo.position.set(-(mn[0]+mx[0])/2,0,-(mn[2]+mx[2])/2);')
    p = p.replace('new THREE.GridHelper(96,6,', 'new THREE.GridHelper(48,3,')
    p = p.replace('<label id="suc">', '<label id="suc" style="display:none">').replace('<br><span id="estado"></span>', '<span id="estado" style="display:none"></span>')
    open(salida, 'w', encoding='utf-8').write(p.replace('/*DATOS*/', json.dumps(datos, separators=(',', ':'))))
    print(salida, len(datos))


if __name__ == '__main__':
    if sys.argv[1] == 'vista': vista(sys.argv[2])
    else: modelos()

"""Materiales y química en 3D realista y sus montoncitos (4.20.4). Paleta: textures/item/mat3d/paleta.png.
Cada modelo va en espacio de bloque, centrado en (8, 8) y apoyado en y=0.
- MONTON (models/item/monton/<id>_1|2|3.json): polvos (montículo), pedacería (núcleo + pedazos), envases de pie
  (copias chicas uno junto a otro) y piezas sueltas (copias en capas).
- PILA (se apilan en Colocables): placas, varillas, ladrillo, costal de cemento, rollos, jabón, sebo y trapo.
Cada caja gira (solo en Y) alrededor de SU centro; los giros válidos son -22.5/0/22.5/45 (al copiar se normalizan).
Uso: python3 tools/materiales3d.py   (lo llaman al final quimica_recursos, forja_recursos, desguace_recursos,
energia_recursos, carbonera_recursos y autos_recursos, para no dejar los 2D)."""
import json, math, os, random
from PIL import Image

A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'imcraftprof')

FE, FE_O, FE_C = (150, 152, 158), (96, 98, 104), (190, 192, 198)
OX, OX_O, OX_C = (150, 84, 48), (110, 58, 34), (176, 110, 64)
CU, CU_O, CU_C = (196, 110, 60), (150, 80, 44), (226, 150, 96)
BLANCO, BLANCO_O, NEGRO = (236, 236, 232), (206, 206, 200), (36, 36, 38)


def B(a, b, c, giro=0):
    """Caja de a a b, color c, girada `giro` en Y alrededor de su centro."""
    return {'a': list(a), 'b': list(b), 'c': tuple(c), 'g': giro}


def cil(r, y0, y1, c, cx=8, cz=8):
    """Cilindro aproximado (octágono): un cuadrado y el mismo girado 45°."""
    a, b = (cx - r, y0, cz - r), (cx + r, y1, cz + r)
    return [B(a, b, c), B(a, b, c, 45)]


def aro(r, w, y0, y1, c, cx=8, cz=8):
    """Aro octagonal (rollo, resorte): marco cuadrado + el mismo girado 45° alrededor del centro del aro."""
    lados = [((cx - r, cz - r), (cx + r, cz - r + w)), ((cx - r, cz + r - w), (cx + r, cz + r)),
             ((cx - r, cz - r + w), (cx - r + w, cz + r - w)), ((cx + r - w, cz - r + w), (cx + r, cz + r - w))]
    m = [B((x0, y0, z0), (x1, y1, z1), c) for (x0, z0), (x1, z1) in lados]
    return m + girar(m, 45, cx, cz)


# ------------------------------------------------------------------ transformaciones
def _rot(x, z, g):
    t = math.radians(g)
    return x * math.cos(t) + z * math.sin(t), -x * math.sin(t) + z * math.cos(t)


def girar(cajas, g, cx=8, cz=8):
    """Gira cajas g grados en Y alrededor de (cx, cz): mueve su centro y suma el giro (normalizado a ±45)."""
    out = []
    for c in cajas:
        mx, mz = (c['a'][0] + c['b'][0]) / 2, (c['a'][2] + c['b'][2]) / 2
        hx, hz = (c['b'][0] - c['a'][0]) / 2, (c['b'][2] - c['a'][2]) / 2
        dx, dz = _rot(mx - cx, mz - cz, g)
        G = c['g'] + g
        while G > 45: G -= 90; hx, hz = hz, hx
        while G <= -45: G += 90; hx, hz = hz, hx
        nx, nz = cx + dx, cz + dz
        out.append(B((nx - hx, c['a'][1], nz - hz), (nx + hx, c['b'][1], nz + hz), c['c'], G))
    return out


def copia(cajas, x, y, z, s, g=0):
    """Copia escalada por s (alrededor de (8, 0, 8)), puesta en (x, y, z) y girada g en Y."""
    m = [B((x + (c['a'][0] - 8) * s, y + c['a'][1] * s, z + (c['a'][2] - 8) * s),
           (x + (c['b'][0] - 8) * s, y + c['b'][1] * s, z + (c['b'][2] - 8) * s), c['c'], c['g']) for c in cajas]
    return girar(m, g, x, z) if g else m


def caja_limite(cajas):
    return [min(c['a'][i] for c in cajas) for i in range(3)], [max(c['b'][i] for c in cajas) for i in range(3)]


# ------------------------------------------------------------------ polvos y pedacería
POLVOS = {
    'azufre': [(232, 212, 60), (214, 192, 40), (242, 228, 96), (200, 178, 34)],
    'cal_viva': [(238, 236, 228), (222, 220, 212), (246, 244, 238), (210, 208, 198)],
    'salitre': [(242, 242, 238), (226, 230, 232), (250, 250, 248), (214, 218, 222)],
    'ceniza': [(150, 150, 148), (130, 130, 128), (172, 170, 166), (112, 112, 110)],
}
GRUMOS = {'cal_viva': 1, 'salitre': 0, 'azufre': 0, 'ceniza': 0}   # terrones encima (cal en piedra)

PEDAZOS = {
    'carburo_calcio': [(104, 106, 112), (84, 86, 92), (128, 126, 122), (70, 72, 80)],
    'escoria': [(62, 58, 54), (84, 72, 60), (104, 66, 44), (48, 46, 46)],
    'chatarra': [FE, FE_O, OX, OX_O, (120, 124, 112), (70, 72, 78)],
}


def monticulo(colores, r, capas, alto=0.6, seed=0, granos=4):
    rng = random.Random(seed)
    m = []
    for k in range(capas):
        rr = r * (1 - k / capas) + 0.6
        y = k * alto
        m.append(B((8 - rr, y, 8 - rr), (8 + rr, y + alto, 8 + rr), colores[k % len(colores)], 45 if k % 2 else 0))
    for _ in range(granos):   # granitos sueltos alrededor
        a, d = rng.uniform(0, 2 * math.pi), r + rng.uniform(0.6, 1.6)
        x, z = 8 + math.cos(a) * d, 8 + math.sin(a) * d
        m.append(B((x - 0.3, 0, z - 0.3), (x + 0.3, 0.3, z + 0.3), rng.choice(colores)))
    return m


def polvo(k, n):
    r, capas = [(2.6, 3), (4.0, 5), (5.4, 7)][n - 1]
    cols = POLVOS[k]
    m = monticulo(cols, r, capas, seed=sum(map(ord, k)) + n, granos=3 + 2 * n)
    if GRUMOS[k]:   # terrones
        rng = random.Random(n * 7)
        for _ in range(2 + 2 * n):
            a, d = rng.uniform(0, 2 * math.pi), rng.uniform(0, r * 0.8)
            x, z = 8 + math.cos(a) * d, 8 + math.sin(a) * d
            y = (1 - d / (r + 0.6)) * capas * 0.6 - 0.3
            t = rng.uniform(0.6, 1.1)
            m.append(B((x - t, y, z - t), (x + t, y + t * 1.2, z + t), rng.choice(cols[1:]), rng.choice([0, 22.5, 45])))
    return m


def pedazo(rng, x, y, z, t, cols, chatarra=False):
    """Un pedazo irregular: 1-2 cajas con giro al azar. En chatarra: lámina doblada, tubito o tuerca."""
    g = rng.choice([-22.5, 0, 22.5, 45])
    c = rng.choice(cols)
    if chatarra:
        tipo = rng.randrange(3)
        if tipo == 0:   # lámina doblada
            return [B((x - t * 1.4, y, z - t), (x + t * 1.4, y + 0.3, z + t), c, g),
                    B((x + t * 1.1, y, z - t), (x + t * 1.4, y + t, z + t), c, g)]
        if tipo == 1:   # tubito
            return [B((x - t * 1.6, y, z - 0.4), (x + t * 1.6, y + 0.8, z + 0.4), c, g)]
        return [B((x - 0.6, y, z - 0.6), (x + 0.6, y + 0.6, z + 0.6), c, g)]   # tuerca
    return [B((x - t, y, z - t * 0.8), (x + t, y + t * rng.uniform(0.8, 1.3), z + t * 0.8), c, g),
            B((x - t * 0.6, y + t * 0.5, z - t * 0.5), (x + t * 0.5, y + t * 1.5, z + t * 0.6), rng.choice(cols),
              rng.choice([-22.5, 22.5, 45]))]


def pedaceria(k, n):
    cols = PEDAZOS[k]
    rng = random.Random(sum(map(ord, k)) * 3 + n)
    r, capas, cuantos = [(2.2, 2, 5), (3.4, 4, 9), (4.8, 6, 14)][n - 1]
    m = monticulo(cols[1:2] + cols[3:4], r, capas, alto=0.55, seed=n, granos=0)   # núcleo oscuro
    for _ in range(cuantos):
        a, d = rng.uniform(0, 2 * math.pi), rng.uniform(0, r + 0.8)
        x, z = 8 + math.cos(a) * d, 8 + math.sin(a) * d
        y = max(0, (1 - d / (r + 0.6)) * capas * 0.55 - 0.4)
        m += pedazo(rng, x, y, z, rng.uniform(0.7, 1.3), cols, k == 'chatarra')
    return m


# ------------------------------------------------------------------ envases y piezas
def etanol():   # botella de vidrio con corcho y etiqueta
    v = (196, 222, 226)
    return cil(1.8, 0, 5.5, v) + cil(1.86, 1.4, 3.8, (240, 232, 200)) + cil(1.2, 5.5, 6.3, v) + cil(0.7, 6.3, 7.8, v) + \
        cil(0.75, 7.8, 8.6, (170, 130, 80)) + [B((7.2, 2.2, 6.1), (8.8, 3.0, 6.2), (180, 40, 40))]


def lejia():    # galón de plástico blanco con asa y tapa azul
    return [B((5.5, 0, 6), (10.5, 6.5, 10), BLANCO), B((6, 6.5, 6.5), (10, 7.2, 9.5), BLANCO_O),
            B((5.45, 1.5, 5.95), (10.55, 4, 6.05), (60, 110, 190)),                          # etiqueta
            B((8.6, 7.2, 7.2), (9.8, 8.2, 8.8), (50, 90, 170)),                              # tapa
            B((6.2, 7.2, 7.6), (6.8, 8.4, 8.4), BLANCO_O), B((6.2, 8.4, 7.6), (8.4, 9, 8.4), BLANCO_O),   # asa
            B((7.8, 7.2, 7.6), (8.4, 8.4, 8.4), BLANCO_O)]


def solvente():  # lata de metal con pico
    roja = (180, 52, 40)
    return [B((5.5, 0, 6.2), (10.5, 7, 9.8), roja), B((5.45, 2, 6.15), (10.55, 4.6, 9.85), (226, 214, 180)),
            B((5.5, 7, 6.2), (10.5, 7.3, 9.8), FE), B((8.6, 7.3, 7.4), (9.8, 8.3, 8.6), FE_C),
            B((8.8, 8.3, 7.6), (9.6, 8.7, 8.4), roja), B((6, 7.3, 7.7), (8, 7.8, 8.3), FE_O)]


def resortes():  # resorte de espiras
    m = []
    for i in range(6):
        m += aro(2.2, 0.6, i * 1.1, i * 1.1 + 0.6, FE if i % 2 else FE_C)
    return m


def refacciones():  # engrane, tornillo y tuerca
    m = cil(3, 0, 1, FE) + cil(1, 0, 1.05, FE_O)
    for g in (0, 22.5, 45, -22.5):   # dientes
        m += girar([B((4.3, 0, 7.4), (11.7, 1, 8.6), FE_C)], g)
    m += [B((3.5, 0, 11), (10.5, 0.9, 12), FE_C), B((10.5, 0, 10.5), (12, 1.6, 12.5), FE_O),   # tornillo
          B((2.6, 0, 3), (4.6, 1.2, 5), FE_O), B((3.2, 0, 3.6), (4, 1.25, 4.4), (60, 60, 64))]  # tuerca
    return m


# ------------------------------------------------------------------ pilas
def placas_acero():
    return [B((2, 0, 2), (14, 1, 14), FE), B((2.3, 1, 2.3), (13.7, 1.05, 13.7), FE_C),
            B((3, 1, 3), (4, 1.1, 4), FE_O), B((12, 1, 12), (13, 1.1, 13), FE_O)]


def varillas_oxidadas():
    m = [B((1, 0, 5 + i * 1.6), (15, 1.2, 6.2 + i * 1.6), OX if i % 2 else OX_C) for i in range(4)]
    for x in (4, 11):   # amarres de alambre
        m.append(B((x, 1.2, 4.8), (x + 0.6, 1.5, 11.2), FE_O))
    return m


def ladrillo_refractario():
    c = (222, 202, 150)
    return [B((4, 0, 6), (12, 2.6, 10), c), B((4.2, 2.6, 6.2), (11.8, 2.65, 9.8), (232, 216, 170)),
            B((5, 0.5, 5.95), (6, 1.4, 6.05), (196, 176, 126)), B((9, 1.2, 5.95), (10.5, 1.9, 6.05), (196, 176, 126))]


def cemento():  # costal de papel
    cafe, gris = (186, 166, 128), (150, 150, 146)
    return [B((2.5, 0, 4.5), (13.5, 3.2, 11.5), cafe), B((3, 3.2, 5), (13, 3.8, 11), cafe),
            B((2.2, 0.4, 5), (2.5, 2.8, 11), (170, 150, 112)), B((13.5, 0.4, 5), (13.8, 2.8, 11), (170, 150, 112)),
            B((5, 3.8, 6), (11, 3.85, 10), gris), B((6, 3.85, 7.3), (10, 3.9, 8.7), (60, 90, 150))]


def rollo(c, c2, r=4.5, vueltas=3, punta=None):
    m = []
    for i in range(vueltas):
        m += aro(r - i * 0.35, 1.4, i * 0.6, i * 0.6 + 0.6, c if i % 2 == 0 else c2)
    if punta:   # puntas que salen del rollo
        m += [B((8 + r - 1, 0.2, 7.5), (8 + r + 2.5, 0.7, 8.1), c), B((8 + r + 2.5, 0.2, 7.5), (8 + r + 3.2, 0.7, 8.1), punta)]
    return m


def alambre_cobre():
    return rollo(CU, CU_C, 4.2, 4)


def cables():
    return rollo(NEGRO, (60, 60, 64), 4.5, 3, punta=CU)


def manguera():
    return rollo((60, 130, 70), (50, 112, 60), 5, 3, punta=FE_C)


def jabon():
    c = (238, 214, 196)
    return [B((5, 0, 6), (11, 1.8, 10), c), B((5.4, 1.8, 6.4), (10.6, 2.2, 9.6), (244, 226, 212)),
            B((6.5, 2.2, 7.5), (9.5, 2.25, 8.5), (220, 190, 172))]


def sebo():
    c = (236, 226, 180)
    return [B((4.5, 0, 5.5), (11.5, 3, 10.5), c), B((5, 3, 6), (11, 3.4, 10), (244, 236, 200)),
            B((4.4, 0, 7.5), (11.6, 3.05, 8.5), (214, 204, 160))]


def trapo():
    c, c2 = (150, 180, 210), (120, 150, 190)
    return [B((3.5, 0, 4), (12.5, 0.5, 12), c), B((3.5, 0.5, 4), (12.5, 1, 9), c2), B((3.5, 1, 4), (8.5, 1.4, 9), c),
            B((3.5, 0.5, 6), (12.5, 0.55, 6.6), (230, 230, 230))]


# ------------------------------------------------------------------ catálogo
ENVASES = {'etanol': etanol, 'lejia': lejia, 'solvente': solvente, 'resortes': resortes}   # de pie
SUELTAS = {'refacciones': refacciones}                                                       # en capas
PILAS = {'placas_acero': placas_acero, 'varillas_oxidadas': varillas_oxidadas, 'ladrillo_refractario': ladrillo_refractario,
         'cemento': cemento, 'alambre_cobre': alambre_cobre, 'cables': cables, 'manguera': manguera,
         'jabon': jabon, 'sebo': sebo, 'trapo': trapo}


def monton_copias(k, cajas, n, de_pie):
    rng = random.Random(sum(map(ord, k)) * 10 + n)
    s = 0.5
    lo, hi = caja_limite(cajas)
    ancho = max(hi[0] - lo[0], hi[2] - lo[2]) * s
    alto = (hi[1] - lo[1]) * s
    cuantas = [2, 4, 7][n - 1]
    m = []
    if de_pie:
        paso = ancho + 0.3
        lugares = [(-0.5, -0.5), (0.5, -0.5), (-0.5, 0.5), (0.5, 0.5)] if cuantas <= 4 else \
            [(0, 0), (1, 0), (0, 1), (1, 1), (-1, 0), (0, -1), (-1, 1)]
        for i in range(cuantas):
            u, v = lugares[i]
            m += copia(cajas, 8 + u * paso + rng.uniform(-0.2, 0.2), 0, 8 + v * paso + rng.uniform(-0.2, 0.2), s,
                       rng.choice([-22.5, 0, 22.5, 45]))
    else:
        cuarto = [(-1, -1), (1, -1), (-1, 1), (1, 1)]
        for i in range(cuantas):
            capa, j = divmod(i, 4)
            u, v = cuarto[j]
            off = ancho * 0.5 * (0.55 if capa else 1)
            m += copia(cajas, 8 + u * off + rng.uniform(-0.3, 0.3), capa * alto, 8 + v * off + rng.uniform(-0.3, 0.3), s,
                       rng.choice([-22.5, 0, 22.5]) + (45 if capa % 2 else 0))
    return m


def modelos():
    """{nombre: (cajas, es_item)}: modelos de ítem y de montoncito."""
    t = {}
    for k in POLVOS:
        t[k] = (polvo(k, 2), True)
        for n in (1, 2, 3): t[f'monton/{k}_{n}'] = (polvo(k, n), False)
    for k in PEDAZOS:
        t[k] = (pedaceria(k, 1), True)
        for n in (1, 2, 3): t[f'monton/{k}_{n}'] = (pedaceria(k, n), False)
    for d, de_pie in ((ENVASES, True), (SUELTAS, False)):
        for k, fn in d.items():
            t[k] = (fn(), True)
            for n in (1, 2, 3): t[f'monton/{k}_{n}'] = (monton_copias(k, fn(), n, de_pie), False)
    for k, fn in PILAS.items(): t[k] = (fn(), True)
    return t


MONTONES = list(POLVOS) + list(PEDAZOS) + list(ENVASES) + list(SUELTAS)


def display(cajas):
    """Vista como las medicinas, achicada si el objeto es grande, y centrada en el inventario."""
    lo, hi = caja_limite(cajas)
    s = min(1.0, 11 / max(hi[i] - lo[i] for i in range(3)))
    cy = (lo[1] + hi[1]) / 2
    r = lambda v: round(v, 3)
    return {
        'gui': {'rotation': [30, 225, 0], 'translation': [0, r(-(cy - 8) * s * 0.87), 0], 'scale': [r(s)] * 3},
        'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [r(0.5 * s)] * 3},
        'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [r(0.8 * s)] * 3},
        'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [r(0.5 * s)] * 3},
        'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [r(0.5 * s)] * 3},
        'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [r(0.6 * s)] * 3},
        'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [r(0.6 * s)] * 3},
    }


def escribir(todos, carpeta):
    """Escribe la paleta textures/item/<carpeta>/paleta.png y los modelos {nombre: (cajas, es_item)}."""
    tex = f'imcraftprof:item/{carpeta}/paleta'
    colores = {}
    for cajas, _ in todos.values():
        for c in cajas: colores.setdefault(c['c'], len(colores))
    assert len(colores) <= 256
    pal = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for c, n in colores.items(): pal.putpixel((n % 16, n // 16), (*c, 255))
    os.makedirs(os.path.join(A, 'textures', 'item', carpeta), exist_ok=True)
    pal.save(os.path.join(A, 'textures', 'item', carpeta, 'paleta.png'))
    os.makedirs(os.path.join(A, 'models', 'item', 'monton'), exist_ok=True)
    for nombre, (cajas, es_item) in todos.items():
        els = []
        for c in cajas:
            n = colores[c['c']]
            u, v = n % 16, n // 16
            cara = {'uv': [u + 0.25, v + 0.25, u + 0.75, v + 0.75], 'texture': '#p'}
            a = [round(t, 3) for t in c['a']]
            b = [round(max(c['b'][i], c['a'][i] + 0.01), 3) for i in range(3)]
            a[1] = max(a[1], 0)   # nada abajo del piso
            el = {'from': a, 'to': b, 'faces': {x: dict(cara) for x in ('north', 'south', 'east', 'west', 'up', 'down')}}
            if c['g']:
                assert c['g'] in (-22.5, 22.5, 45), (nombre, c['g'])
                el['rotation'] = {'origin': [round((c['a'][i] + c['b'][i]) / 2, 3) for i in range(3)], 'axis': 'y', 'angle': c['g']}
            els.append(el)
        m = {'textures': {'p': tex, 'particle': tex}, 'elements': els}
        if es_item: m['display'] = display(cajas)
        with open(os.path.join(A, 'models', 'item', nombre + '.json'), 'w', encoding='utf-8') as fh:
            json.dump(m, fh, indent=1)
    print(len(todos), 'modelos,', len(colores), 'colores')


def main():
    escribir(modelos(), 'mat3d')


if __name__ == '__main__':
    main()

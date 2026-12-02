"""Medicinas en 3D realista y sus montoncitos (4.20.3). Paleta: textures/item/med3d/paleta.png.
Cada medicina se modela en espacio de bloque, centrada en (8, 8) y apoyada en y=0 (cajas, frascos, tubos...).
Los montoncitos (models/item/monton/<id>_1|2|3.json) se arman con copias chicas del mismo modelo: lo que se acuesta
se apila en capas; los frascos van de pie uno junto a otro. El instrumental médico (charola) se apila (PILA).
Giros: solo en Y y de -22.5/0/22.5/45 (los cilindros son un cuadrado y el mismo girado 45°).
Uso: python3 tools/medicina3d.py   (medicinas.py lo llama al final para no dejar los 2D)."""
import json, math, os, random
from PIL import Image

A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'imcraftprof')
TEX = 'imcraftprof:item/med3d/paleta'

BLANCO, BLANCO_O, PLATA, PLATA_O = (236, 236, 232), (206, 206, 200), (196, 200, 206), (140, 144, 150)
ROJO, AZUL, AZUL_C, VERDE, AMAR, NARANJA = (196, 50, 44), (50, 90, 170), (90, 150, 210), (70, 150, 80), (232, 196, 60), (226, 120, 40)
AMBAR, NEGRO, GRIS = (190, 112, 34), (40, 40, 42), (120, 122, 126)


def B(a, b, c, giro=0):
    return {'a': list(a), 'b': list(b), 'c': c, 'g': giro, 'o': None}


def cil(r, y0, y1, c, cx=8, cz=8):
    """Cilindro aproximado (octágono): un cuadrado y el mismo girado 45° en Y."""
    a, b = (cx - r, y0, cz - r), (cx + r, y1, cz + r)
    x = B(a, b, c, 45); x['o'] = [cx, y0, cz]
    return [B(a, b, c), x]


# ------------------------------------------------------------------ modelos
def analgesicos():
    m = [B((4, 0, 5.5), (12, 2.5, 10.5), BLANCO),                      # cajita
         B((3.95, 0, 5.45), (6.2, 2.55, 10.55), AZUL),                   # franja
         B((6.6, 2.5, 6.6), (12.6, 2.75, 9.4), PLATA)]                   # blíster encima
    m += [B((7.2 + i * 1.3, 2.75, 7.3), (8.0 + i * 1.3, 3.15, 8.7), BLANCO_O) for i in range(4)]
    return m


def antibioticos():
    return cil(2.2, 0, 6, AMBAR) + cil(2.28, 1.5, 4.5, BLANCO) + cil(2.4, 6, 7.6, BLANCO) + [B((6.5, 2.4, 5.65), (9.5, 3.4, 5.75), ROJO)]


def complejo_b():
    return cil(2, 0, 5.5, BLANCO) + cil(2.08, 1.2, 4.2, AMAR) + cil(1.4, 5.5, 6.1, BLANCO_O) + cil(1.7, 6.1, 7.4, NARANJA)


def carbon_activado():
    return cil(2.8, 0, 4.5, NEGRO) + cil(2.88, 1, 3.4, BLANCO) + cil(3, 4.5, 5.6, GRIS) + [B((7.2, 1.8, 5.05), (8.8, 2.6, 5.15), NEGRO)]


def ferula():
    return [B((3, 0, 7), (13, 0.4, 9), PLATA),                          # aluminio
            B((3.3, 0.4, 7.1), (12.7, 0.8, 8.9), AZUL_C),                # espuma
            B((12, 0.4, 7), (13, 1.6, 9), PLATA),                        # punta doblada
            B((3, 0.4, 7), (3.3, 1.0, 9), PLATA)]


def gotero(etiqueta, tapa):
    return cil(1.4, 0, 3.4, BLANCO) + cil(1.46, 0.8, 2.6, etiqueta) + cil(1.0, 3.4, 4.1, BLANCO_O) + cil(0.45, 4.1, 5.4, tapa)


def gotas_oidos():
    return gotero(AZUL, BLANCO_O)


def gotas_ojos():
    return gotero(VERDE, AZUL_C)


def inhalador():
    return [B((6.4, 0, 6.8), (9.2, 6, 9.2), AZUL),                        # cuerpo
            B((9.2, 0, 6.9), (11.4, 2.2, 9.1), AZUL),                    # boquilla
            B((11.4, 0.1, 7.1), (11.8, 2, 8.9), GRIS),                   # tapa
            B((7, 6, 7.2), (8.6, 8.2, 8.8), PLATA),                      # cartucho
            B((7.2, 8.2, 7.4), (8.4, 8.5, 8.6), PLATA_O)]


def pomada_quemaduras():
    return [B((3, 0, 6.8), (10.5, 1.8, 9.2), BLANCO),                    # tubo
            B((2, 0.4, 6.6), (3, 1.4, 9.4), BLANCO_O),                   # doblez del fondo
            B((5, 0, 6.75), (8, 1.85, 9.25), ROJO),                      # etiqueta
            B((10.5, 0.3, 7.3), (11.3, 1.5, 8.7), BLANCO_O),             # hombro
            B((11.3, 0.2, 7.2), (13, 1.6, 8.8), NARANJA)]                # tapa


def te_tila():
    return [B((4.5, 0, 5.5), (11.5, 4.5, 10.5), (120, 160, 80)),        # caja
            B((4.45, 3, 5.45), (11.55, 4.55, 10.55), (232, 220, 150)),   # franja de la tapa
            B((6.5, 1.2, 5.4), (9.5, 2.6, 5.5), AMAR),                   # flor de tila (dibujo)
            B((7, 0, 10.8), (10.5, 0.3, 13.2), (240, 236, 220)),         # sobrecito suelto
            B((10.5, 0.1, 11.9), (12.5, 0.2, 12.1), BLANCO_O), B((12.5, 0, 11.6), (13.3, 0.3, 12.4), ROJO)]   # hilo y etiqueta


def instrumental():
    m = [B((2.5, 0, 4.5), (13.5, 0.4, 11.5), PLATA_O),                  # charola
         B((2.5, 0.4, 4.5), (13.5, 0.9, 5), PLATA), B((2.5, 0.4, 11), (13.5, 0.9, 11.5), PLATA),
         B((2.5, 0.4, 5), (3, 0.9, 11), PLATA), B((13, 0.4, 5), (13.5, 0.9, 11), PLATA)]
    m += [B((4, 0.4, 6), (10, 0.65, 6.4), PLATA), B((10, 0.4, 5.9), (11.5, 0.6, 6.5), PLATA_O),     # bisturí
          B((4, 0.4, 7.6), (11, 0.7, 7.9), PLATA), B((4, 0.4, 8.1), (11, 0.7, 8.4), PLATA),         # pinzas
          B((4.4, 0.4, 9.4), (5.6, 0.8, 10.6), PLATA), B((6.2, 0.4, 9.4), (7.4, 0.8, 10.6), PLATA),  # tijeras (aros)
          B((7.4, 0.45, 9.85), (12, 0.75, 10.15), PLATA)]
    return m


MODELOS = {'analgesicos': analgesicos, 'antibioticos': antibioticos, 'complejo_b': complejo_b,
           'carbon_activado': carbon_activado, 'ferula': ferula, 'gotas_oidos': gotas_oidos, 'gotas_ojos': gotas_ojos,
           'inhalador': inhalador, 'pomada_quemaduras': pomada_quemaduras, 'te_tila': te_tila, 'instrumental': instrumental}
DE_PIE = {'antibioticos', 'complejo_b', 'carbon_activado', 'gotas_oidos', 'gotas_ojos', 'inhalador'}
MONTONES = [k for k in MODELOS if k != 'instrumental']


# ------------------------------------------------------------------ montoncitos
def _norm(a):
    a = ((a + 45) % 90) - 45          # cuadrados: girar 90° es lo mismo
    return 45 if a == -45 else a


def copia(cajas, x, y, z, s, g):
    """Copia escalada por s (alrededor de (8, 0, 8)), puesta en (x, y, z) y girada g en Y alrededor de su centro."""
    out = []
    for c in cajas:
        a = [x + (c['a'][0] - 8) * s, y + c['a'][1] * s, z + (c['a'][2] - 8) * s]
        b = [x + (c['b'][0] - 8) * s, y + c['b'][1] * s, z + (c['b'][2] - 8) * s]
        ang = _norm(c['g'] + g) if (c['g'] or g) else 0
        d = B(a, b, c['c'], ang)
        if ang: d['o'] = [x, y, z]
        out.append(d)
    return out


def caja_limite(cajas):
    lo = [min(c['a'][i] for c in cajas) for i in range(3)]
    hi = [max(c['b'][i] for c in cajas) for i in range(3)]
    return lo, hi


def monton(k, n):
    cajas = MODELOS[k]()
    rng = random.Random(sum(map(ord, k)) * 10 + n)
    s = 0.5
    lo, hi = caja_limite(cajas)
    ancho = max(hi[0] - lo[0], hi[2] - lo[2]) * s
    alto = (hi[1] - lo[1]) * s
    cuantas = [2, 4, 7][n - 1]
    m = []
    if k in DE_PIE:   # de pie, uno junto a otro (centro, luego alrededor)
        paso = ancho + 0.3
        lugares = [(0, 0), (1, 0), (0, 1), (1, 1), (-1, 0), (0, -1), (-1, 1), (1, -1), (-1, -1)]
        if cuantas <= 4: lugares = [(-0.5, -0.5), (0.5, -0.5), (-0.5, 0.5), (0.5, 0.5)]
        for i in range(cuantas):
            u, v = lugares[i]
            m += copia(cajas, 8 + u * paso + rng.uniform(-0.2, 0.2), 0, 8 + v * paso + rng.uniform(-0.2, 0.2), s,
                       rng.choice([-22.5, 0, 22.5, 45]))
    else:             # acostados en capas de 4, cada capa un poco girada
        cuarto = [(-1, -1), (1, -1), (-1, 1), (1, 1)]
        for i in range(cuantas):
            capa, j = divmod(i, 4)
            u, v = cuarto[j] if cuantas > 1 else (0, 0)
            off = ancho * 0.5 * (0.55 if capa else 1)
            m += copia(cajas, 8 + u * off + rng.uniform(-0.3, 0.3), capa * alto, 8 + v * off + rng.uniform(-0.3, 0.3), s,
                       rng.choice([-22.5, 0, 22.5]) + (45 if capa % 2 else 0))
    return m


D_MED = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 1, 0], 'scale': [1, 1, 1]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.8, 0.8, 0.8]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.5, 0.5, 0.5]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.5, 0.5, 0.5]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.6, 0.6, 0.6]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.6, 0.6, 0.6]},
}


def main():
    todos = {k: (fn(), D_MED) for k, fn in MODELOS.items()}
    for k in MONTONES:
        for n in (1, 2, 3): todos[f'monton/{k}_{n}'] = (monton(k, n), None)
    colores = {}
    for cajas, _ in todos.values():
        for c in cajas: colores.setdefault(tuple(c['c']), len(colores))
    assert len(colores) <= 256
    pal = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for c, n in colores.items(): pal.putpixel((n % 16, n // 16), (*c, 255))
    os.makedirs(os.path.join(A, 'textures', 'item', 'med3d'), exist_ok=True)
    pal.save(os.path.join(A, 'textures', 'item', 'med3d', 'paleta.png'))
    os.makedirs(os.path.join(A, 'models', 'item', 'monton'), exist_ok=True)
    for nombre, (cajas, disp) in todos.items():
        els = []
        for c in cajas:
            n = colores[tuple(c['c'])]
            u, v = n % 16, n // 16
            cara = {'uv': [u + 0.25, v + 0.25, u + 0.75, v + 0.75], 'texture': '#p'}
            a = [round(t, 3) for t in c['a']]
            b = [round(max(c['b'][i], c['a'][i] + 0.01), 3) for i in range(3)]
            el = {'from': a, 'to': b, 'faces': {x: dict(cara) for x in ('north', 'south', 'east', 'west', 'up', 'down')}}
            if c['g']:
                assert c['g'] in (-22.5, 22.5, 45), (nombre, c['g'])
                el['rotation'] = {'origin': [round(t, 3) for t in c['o']], 'axis': 'y', 'angle': c['g']}
            els.append(el)
        m = {'textures': {'p': TEX, 'particle': TEX}, 'elements': els}
        if disp: m['display'] = disp
        with open(os.path.join(A, 'models', 'item', nombre + '.json'), 'w', encoding='utf-8') as fh:
            json.dump(m, fh, indent=1)
    print(len(todos), 'modelos,', len(colores), 'colores')


if __name__ == '__main__':
    main()

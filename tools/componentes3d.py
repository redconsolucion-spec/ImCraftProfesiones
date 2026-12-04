"""Lote 1 de gráficos (5.11): componentes en 3D realista con relieve (núcleo: tools/real3d_core.py).
Mangos, cabezas talladas/pedernal/piedra, armas nuevas, piezas de tiro, piezas de molde y todos los moldes (5.12.1: también los viejos).
Las herramientas largas se modelan de pie (mango abajo, grosor en z alrededor de 8) y se giran -45° en Z.
Uso:
  python3 tools/componentes3d.py vista salida.html   -> visor 3D (no toca el mod)
  python3 tools/componentes3d.py modelos             -> escribe modelos y texturas en el mod (solo con permiso)
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from real3d_core import caja as C, girar, escribir_modelo, vista_html

Z45 = ('z', -45, (8, 8, 8))


def diag(cs):
    return girar(cs, Z45)


def redondo(cx, cz, w, y0, y1, m):
    """Barra de sección casi redonda: dos cajas cruzadas (relieve de las aristas)."""
    k = w * 0.62
    return [C((cx - w / 2, y0, cz - k / 2), (cx + w / 2, y1, cz + k / 2), m),
            C((cx - k / 2, y0, cz - w / 2), (cx + k / 2, y1, cz + w / 2), m)]


def placa(x0, x1, y0, y1, m, z0=7.7, z1=8.3):
    return C((x0, y0, z0), (x1, y1, z1), m)


# ------------------------------------------------------------------ mangos
def mango_corto(y0=0, y1=11, m='madera'):
    c = redondo(8, 8, 1.7, y0 + 0.6, y1 - 0.4, m)
    c += redondo(8, 8, 2.0, y0, y0 + 0.6, m)                 # pomo
    c += redondo(8, 8, 1.4, y1 - 0.4, y1, m)                 # punta que entra en la cabeza
    c += [C((7.0, y0 + 3, 7.9), (7.2, y0 + 3.8, 8.1), 'madera_oscura')]   # nudo
    return c


def mango_largo():
    c = redondo(8, 8, 1.6, -7.4, 19.6, 'madera')
    c += redondo(8, 8, 1.9, -8, -7.4, 'madera')
    c += [C((7.05, 2, 7.9), (7.25, 2.9, 8.1), 'madera_oscura'), C((8.75, 11, 7.9), (8.95, 11.7, 8.1), 'madera_oscura')]
    return c


def mango_forrado():
    c = mango_corto()
    for i in range(5):                                        # vueltas de cuero, en relieve
        y = 1.2 + i * 1.65
        c += redondo(8, 8, 2.15, y, y + 1.35, 'cuero')
    c += redondo(8, 8, 2.3, 0.7, 1.1, 'cuerda') + redondo(8, 8, 2.3, 9.5, 9.9, 'cuerda')   # amarres
    return c


def mango_hueso():
    c = redondo(8, 8, 1.6, 1.4, 9.6, 'hueso')
    c += [C((6.6, -0.2, 7.0), (9.4, 1.4, 9.0), 'hueso'), C((6.2, 0.2, 7.3), (7.4, 1.2, 8.7), 'hueso'),
          C((8.6, 0.0, 7.4), (9.8, 1.3, 8.6), 'hueso')]       # cabeza del hueso (bultos)
    c += [C((6.8, 9.6, 7.1), (9.2, 11, 8.9), 'hueso'), C((7.3, 11, 7.4), (8.7, 11.5, 8.6), 'hueso')]
    return c


# ------------------------------------------------------------------ cabezas (madera, pedernal, piedra)
MATS_CAB = {'madera': ('madera_clara', 'madera_quemada'), 'pedernal': ('pedernal', 'pedernal_filo'), 'piedra': ('piedra', 'piedra_filo')}


def _dientes(cs, x0, x1, y0, y1, m, lado):
    """Muescas del tallado de pedernal (filo irregular): cajitas a lo largo de un lado."""
    import random
    r = random.Random(f'{x0}{y0}{lado}')
    y = y0
    while y < y1 - 0.5:
        h = 0.6 + r.random() * 0.8
        ex = 0.2 + r.random() * 0.35
        if lado > 0: cs.append(C((x1, y, 7.8), (x1 + ex, min(y1, y + h), 8.2), m))
        else: cs.append(C((x0 - ex, y, 7.8), (x0, min(y1, y + h), 8.2), m))
        y += h + 0.3
    return cs


def cabeza(forma, mat):
    b, f = MATS_CAB[mat]
    g = 0.6 if mat == 'piedra' else 0   # la piedra es más gruesa
    c = []
    if forma == 'pico':
        c += [C((6.8, 7.0, 6.9 - g), (9.2, 10.4, 9.1 + g), b)]                       # ojo
        for x0, x1, y0, y1, z in ((4.8, 6.8, 7.8, 9.6, 0.6), (3.0, 4.8, 7.1, 8.9, 0.5), (1.6, 3.0, 6.4, 8.1, 0.4)):
            c += [C((x0, y0, 8 - z - g / 2), (x1, y1, 8 + z + g / 2), b), C((16 - x1, y0, 8 - z - g / 2), (16 - x0, y1, 8 + z + g / 2), b)]
        c += [C((0.7, 5.7, 7.75), (1.6, 7.3, 8.25), f), C((14.4, 5.7, 7.75), (15.3, 7.3, 8.25), f)]   # puntas curvas
        c += [C((7.4, 10.4, 7.4), (8.6, 10.55, 8.6), 'madera_oscura')]              # hueco del mango
    elif forma == 'hacha':
        c += [C((7.2, 6.0, 6.9 - g), (9.8, 11.2, 9.1 + g), b), C((9.8, 7.2, 7.3), (11.0, 10.0, 8.7), b)]   # ojo y nuca
        c += [C((5.4, 6.6, 7.4 - g / 2), (7.2, 10.6, 8.6 + g / 2), b), C((3.8, 5.8, 7.6), (5.4, 11.4, 8.4), b),
              C((2.6, 5.0, 7.7), (3.8, 12.2, 8.3), b), C((2.0, 4.6, 7.8), (2.6, 12.6, 8.2), f)]
        c += [C((7.9, 11.2, 7.4), (9.1, 11.35, 8.6), 'madera_oscura')]
        if mat == 'pedernal': _dientes(c, 2.0, 2.6, 4.6, 12.6, f, -1)
    elif forma == 'pala':
        c += [C((4.4, 3.4, 7.6), (11.6, 10.2, 8.4), b), C((5.2, 2.2, 7.65), (10.8, 3.4, 8.35), b),
              C((6.2, 1.2, 7.7), (9.8, 2.2, 8.3), f), C((5.0, 1.8, 7.7), (5.2, 3.4, 8.3), f), C((10.8, 1.8, 7.7), (11.0, 3.4, 8.3), f)]
        c += [C((7.6, 4.0, 8.4), (8.4, 10.2, 8.7), b)]                                # nervio
        c += redondo(8, 8, 2.2 + g, 10.2, 13.2, b) + [C((7.4, 13.2, 7.4), (8.6, 13.35, 8.6), 'madera_oscura')]
        if mat == 'pedernal': _dientes(c, 4.4, 11.6, 3.4, 10.2, f, -1); _dientes(c, 4.4, 11.6, 3.4, 10.2, f, 1)
    elif forma == 'azada':
        c += [C((8.4, 8.4, 6.9), (10.6, 11.8, 9.1), b), C((7.9, 11.8, 7.4), (9.1, 11.95, 8.6), 'madera_oscura')]
        c += [C((6.0, 9.2, 7.3), (8.4, 10.8, 8.7), b)]                               # cuello
        c += [C((3.4, 9.0, 5.0 - g), (6.0, 10.6, 11.0 + g), b), C((2.6, 9.2, 5.2), (3.4, 10.4, 10.8), f)]   # hoja de lado
    elif forma == 'espada':
        c += [placa(7.0, 9.0, 3.0, 13.6, b, 7.6 - g / 2, 8.4 + g / 2), placa(7.3, 8.7, 13.6, 14.8, b), placa(7.7, 8.3, 14.8, 15.7, f)]
        c += [placa(6.7, 7.0, 3.6, 13.2, f, 7.75, 8.25), placa(9.0, 9.3, 3.6, 13.2, f, 7.75, 8.25)]   # filos
        c += [C((7.8, 3.4, 7.45 - g / 2), (8.2, 13.4, 8.55 + g / 2), b)]               # lomo central
        c += [placa(7.5, 8.5, 0.6, 3.0, b, 7.7, 8.3)]                                 # espiga
        if mat == 'pedernal': _dientes(c, 6.7, 9.3, 3.6, 13.2, f, -1); _dientes(c, 6.7, 9.3, 3.6, 13.2, f, 1)
    return diag(c)


# ------------------------------------------------------------------ armas
METALES = {'hierro': ('hierro', 'hierro_filo'), 'acero': ('acero', 'acero_filo'), 'oro': ('oro', 'oro_filo'),
           'netherita': ('netherita', 'netherita_filo')}


def _cachas(y0, y1, remaches=(0.3, 0.75)):
    c = [C((7.1, y0, 7.25), (8.9, y1, 8.75), 'madera_oscura'), C((7.4, y0 - 0.3, 7.5), (8.6, y0, 8.5), 'madera_oscura')]
    for t in remaches:
        y = y0 + (y1 - y0) * t
        c.append(C((7.7, y - 0.3, 7.1), (8.3, y + 0.3, 8.9), 'laton'))
    return c


def machete(met):
    b, f = METALES[met]
    c = _cachas(-3.5, 4.4) + [C((6.9, 4.4, 7.4), (9.1, 5.0, 8.6), b)]
    for y0, y1, x1 in ((5.0, 9.0, 9.6), (9.0, 13.0, 10.2), (13.0, 16.4, 10.6)):
        c += [placa(7.1, x1 - 0.5, y0, y1, b), placa(x1 - 0.5, x1, y0, y1, f, 7.8, 8.2)]
    c += [placa(7.7, 10.4, 16.4, 17.6, b), placa(10.4, 10.8, 16.4, 17.6, f, 7.8, 8.2), placa(8.8, 10.4, 17.6, 18.4, f, 7.8, 8.2)]
    c += [C((7.1, 5.0, 7.62), (7.5, 17.0, 8.38), b)]                       # lomo grueso
    return diag(c)


def cuchillo(met):
    b, f = METALES[met]
    c = _cachas(-2.4, 3.8) + [C((7.0, 3.8, 7.4), (9.0, 4.4, 8.6), b)]
    c += [placa(7.2, 8.7, 4.4, 11.6, b), placa(8.7, 9.2, 4.6, 11.6, f, 7.8, 8.2), placa(7.2, 8.6, 11.6, 13.0, b),
          placa(8.6, 9.0, 11.6, 12.6, f, 7.8, 8.2), placa(7.2, 8.2, 13.0, 14.0, f, 7.8, 8.2)]
    c += [C((7.2, 4.4, 7.62), (7.55, 12.8, 8.38), b)]
    return diag(c)


def mazo(met):
    b, f = METALES[met]
    c = redondo(8, 8, 1.5, -7, 15.2, 'madera') + redondo(8, 8, 1.8, -7.6, -7, 'madera')
    c += [C((4.4, 15.0, 6.2), (11.6, 19.2, 9.8), b), C((3.8, 15.3, 6.5), (4.4, 18.9, 9.5), f), C((11.6, 15.3, 6.5), (12.2, 18.9, 9.5), f)]
    c += [C((4.6, 14.7, 6.6), (11.4, 15.0, 9.4), b), C((4.6, 19.2, 6.6), (11.4, 19.5, 9.4), b)]   # chaflanes
    c += [C((7.3, 19.5, 7.3), (8.7, 19.65, 8.7), 'madera_oscura'), C((7.85, 19.5, 7.1), (8.15, 19.75, 8.9), b)]   # cuña
    return diag(c)


def garrote():
    c = redondo(8, 8, 1.8, -4, 6, 'madera_oscura') + redondo(8, 8, 2.1, -4.6, -4, 'madera_oscura')
    c += redondo(8, 8, 2.6, 6, 11, 'madera_oscura') + redondo(8, 8, 3.2, 11, 16.4, 'madera_oscura')
    c += redondo(8, 8, 2.6, 16.4, 17.4, 'madera_oscura')
    c += [C((6.3, 12.5, 7.3), (6.5, 14.0, 8.4), 'corteza'), C((9.5, 8, 7.6), (9.65, 9.4, 8.6), 'corteza'),
          C((7.4, 14.6, 9.5), (8.6, 15.6, 9.75), 'corteza')]
    c += redondo(8, 8, 2.05, -1, 3.2, 'cuero')                              # agarre de cuero
    return diag(c)


def lanza(tipo):
    c = redondo(8, 8, 1.25, -9, 18.2, 'madera') + redondo(8, 8, 1.5, -9.4, -9, 'madera')
    if tipo == 'madera':
        c += redondo(8, 8, 1.0, 18.2, 21.0, 'madera_quemada') + redondo(8, 8, 0.6, 21.0, 23.0, 'madera_quemada')
        c += [C((7.85, 23.0, 7.85), (8.15, 23.8, 8.15), 'madera_quemada')]
    elif tipo == 'pedernal':
        c += [placa(7.0, 9.0, 18.2, 19.8, 'pedernal'), placa(7.2, 8.8, 19.8, 21.6, 'pedernal'), placa(7.5, 8.5, 21.6, 23.0, 'pedernal_filo'),
              placa(7.8, 8.2, 23.0, 23.9, 'pedernal_filo')]
        _dientes(c, 7.0, 9.0, 18.4, 22.0, 'pedernal_filo', -1); _dientes(c, 7.0, 9.0, 18.4, 22.0, 'pedernal_filo', 1)
        for i in range(4): c += redondo(8, 8, 1.7, 16.0 + i * 0.55, 16.38 + i * 0.55, 'cuerda')
    else:
        b, f = METALES[tipo]
        c += redondo(8, 8, 1.7, 17.0, 19.0, b) + [C((6.9, 17.6, 7.85), (9.1, 17.9, 8.15), 'clavo')]
        for y0, y1, w in ((19.0, 19.8, 2.2), (19.8, 22.2, 2.8), (22.2, 23.6, 2.0), (23.6, 24.6, 1.1)):
            c += [placa(8 - w / 2 + 0.3, 8 + w / 2 - 0.3, y0, y1, b), placa(8 - w / 2, 8 - w / 2 + 0.3, y0, y1, f, 7.8, 8.2),
                  placa(8 + w / 2 - 0.3, 8 + w / 2, y0, y1, f, 7.8, 8.2)]
        c += [placa(7.85, 8.15, 24.6, 25.4, f), C((7.8, 19.0, 7.55), (8.2, 24.4, 8.45), b)]
    return diag(c)


# ------------------------------------------------------------------ tiro
def duela():
    import math
    c = []
    for i in range(14):
        y0 = -7 + i * 2.1
        x = 8 + 1.3 * math.sin(math.pi * (i + 0.5) / 14) - 0.65
        w = 1.0 + 0.9 * math.sin(math.pi * (i + 0.5) / 14)
        c += [C((x - w / 2, y0, 7.4), (x + w / 2, y0 + 2.1, 8.6), 'madera_clara')]
    c += [C((7.0, -7.2, 7.5), (7.6, -6.6, 8.5), 'madera_oscura'), C((7.0, 22.0, 7.5), (7.6, 22.6, 8.5), 'madera_oscura')]   # muescas
    return diag(c)


def culata():
    c = [C((7.0, -1.0, 7.0), (9.0, 14.5, 9.0), 'madera'), C((6.3, -4.5, 6.8), (9.6, -1.0, 9.2), 'madera'),
         C((6.6, -5.2, 7.0), (9.4, -4.5, 9.0), 'madera_oscura')]
    c += [C((7.6, 0.0, 9.0), (8.4, 14.5, 9.15), 'madera_oscura')]          # canal para el virote
    c += [C((9.0, 2.0, 7.6), (9.9, 4.2, 8.4), 'madera'), C((9.9, 2.4, 7.7), (10.3, 3.8, 8.3), 'madera_oscura')]   # empuñadura
    c += [C((6.8, 12.0, 6.8), (9.2, 13.6, 9.2), 'madera_oscura')]          # cabeza para el arco
    return diag(c)


def vara():
    c = []
    for i in range(10):
        y0 = -8 + i * 3.2
        w = 1.3 - i * 0.08
        c += redondo(8, 8, w, y0, y0 + 3.2, 'madera_clara')
    c += [C((7.25, 4.0, 7.9), (7.45, 4.6, 8.1), 'madera_oscura'), C((8.6, 14.0, 7.92), (8.8, 14.5, 8.08), 'madera_oscura')]
    return diag(c)


def tendon():
    c = []
    xs = [8, 8.3, 8.5, 8.3, 8.0, 7.7, 7.5, 7.7, 8.0]
    for i, x in enumerate(xs):
        y0 = 0.5 + i * 1.7
        c += [C((x - 0.45, y0, 7.6), (x + 0.45, y0 + 1.8, 8.4), 'tendon')]
    c += [C((7.3, -0.3, 7.7), (7.6, 0.5, 8.3), 'tendon'), C((8.3, -0.6, 7.7), (8.6, 0.5, 8.3), 'tendon'),
          C((7.5, 15.8, 7.7), (7.8, 16.8, 8.3), 'tendon'), C((8.2, 15.8, 7.7), (8.5, 16.4, 8.3), 'tendon')]   # puntas deshilachadas
    return diag(c)


def cuerda_fibra():
    c = []
    for r, y in ((5.2, 0), (4.2, 0.6), (3.2, 1.2)):
        g = 0.9
        c += [C((8 - r, y, 8 - r), (8 + r, y + g, 8 - r + g), 'fibra'), C((8 - r, y, 8 + r - g), (8 + r, y + g, 8 + r), 'fibra'),
              C((8 - r, y, 8 - r + g), (8 - r + g, y + g, 8 + r - g), 'fibra'), C((8 + r - g, y, 8 - r + g), (8 + r, y + g, 8 + r - g), 'fibra')]
    c += [C((12.4, 0, 9.0), (15.0, 0.8, 9.8), 'fibra'), C((14.4, 0, 9.8), (15.2, 0.8, 12.0), 'fibra')]   # punta suelta
    return c


# ------------------------------------------------------------------ piezas de molde (al salir de la fragua, sin mango)
def pieza(forma):
    b, f = 'pieza', 'pieza_filo'   # claras: el color del metal (o al rojo) lo pone el tinte del juego
    if forma == 'machete':
        c = [placa(7.1, 10.0, 4.0, 16.0, b), placa(10.0, 10.5, 4.6, 15.6, f, 7.8, 8.2), placa(7.7, 10.2, 16.0, 17.6, b),
             placa(7.5, 8.5, 0.0, 4.0, b, 7.75, 8.25)]
    elif forma == 'cuchillo':
        c = [placa(7.2, 8.8, 4.0, 11.8, b), placa(8.8, 9.2, 4.4, 11.4, f, 7.8, 8.2), placa(7.2, 8.4, 11.8, 13.4, b),
             placa(7.6, 8.4, 0.6, 4.0, b, 7.75, 8.25)]
    elif forma == 'mazo':
        c = [C((4.6, 6.0, 6.2), (11.4, 10.0, 9.8), b), C((4.0, 6.3, 6.5), (4.6, 9.7, 9.5), f), C((11.4, 6.3, 6.5), (12.0, 9.7, 9.5), f),
             C((7.3, 10.0, 7.3), (8.7, 10.12, 8.7), 'pieza_filo')]
        return c
    else:  # punta de lanza / flecha
        c = [placa(7.0, 9.0, 4.0, 6.0, b), placa(7.3, 8.7, 6.0, 8.6, b), placa(7.7, 8.3, 8.6, 10.0, f), redondo(8, 8, 1.4, 1.5, 4.0, b)[0]]
    return diag(c)


# ------------------------------------------------------------------ moldes nuevos (barro y metal), con hueco en relieve
HUECOS = {
    'machete': [(7, 2.5, 9.5, 11), (7.2, 11, 10, 12.5), (7.5, 12.5, 8.5, 14)],
    'cuchillo': [(7, 4, 8.8, 10), (7, 10, 8.3, 11), (7.4, 11, 8.4, 13)],
    'mazo': [(4, 5, 12, 10), (7, 10, 9, 11.5)],
    'lata': [(3, 3, 7, 7), (9, 3, 13, 7), (3, 9, 7, 13), (9, 9, 13, 13)],
    'punta': [(3, 3, 6, 7), (10, 3, 13, 7), (3, 9, 6, 13), (10, 9, 13, 13)],
    'tijera': [(4, 3, 5.5, 12), (10.5, 3, 12, 12), (3.4, 12, 6.1, 13.6), (9.9, 12, 12.6, 13.6)],
    'anzuelo': [(3, 3, 4, 9), (3, 9, 6, 10), (5, 7.5, 6, 9), (9, 3, 10, 9), (9, 9, 12, 10), (11, 7.5, 12, 9)],
    'chispero': [(3, 4, 13, 6), (3, 9, 13, 11)],
    # 5.12.1: los moldes viejos de la fragua (mismos huecos que tenían en tools/forja3d.py)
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
    b, h = ('molde_metal', 'molde_hueco') if metal else ('barro', 'barro_hueco')
    c = [C((1, 0, 1), (15, 2.2, 15), b)]
    # marco superior alrededor de los huecos (relieve real: el hueco queda 0.6 abajo)
    c += [C((1, 2.2, 1), (15, 2.8, 2), b), C((1, 2.2, 14), (15, 2.8, 15), b), C((1, 2.2, 2), (2, 2.8, 14), b), C((14, 2.2, 2), (15, 2.8, 14), b)]
    # relleno: rectángulos unidos (rejilla de 0.1 px) que no caen en un hueco
    huecos = HUECOS[forma]
    N, q = 120, 0.1
    lleno = [[not any(x0 <= 2 + (i + 0.5) * q <= x1 and z0 <= 2 + (j + 0.5) * q <= z1 for x0, z0, x1, z1 in huecos)
              for j in range(N)] for i in range(N)]
    usado = [[False] * N for _ in range(N)]
    for i in range(N):
        for j in range(N):
            if not lleno[i][j] or usado[i][j]: continue
            j2 = j
            while j2 + 1 < N and lleno[i][j2 + 1] and not usado[i][j2 + 1]: j2 += 1
            i2 = i
            while i2 + 1 < N and all(lleno[i2 + 1][k] and not usado[i2 + 1][k] for k in range(j, j2 + 1)): i2 += 1
            for a_ in range(i, i2 + 1):
                for k in range(j, j2 + 1): usado[a_][k] = True
            c.append(C((2 + i * q, 2.2, 2 + j * q), (2 + (i2 + 1) * q, 2.8, 2 + (j2 + 1) * q), b, caras=['up', 'north', 'south', 'east', 'west']))
    for x0, z0, x1, z1 in huecos:
        c.append(C((x0, 2.15, z0), (x1, 2.2, z1), h, caras=['up']))
    if metal:
        c += [C((0.4, 0.5, 7), (1, 2.2, 9), b), C((15, 0.5, 7), (15.6, 2.2, 9), b)]
        c += [C((1.3, 2.8, 1.3), (1.8, 2.95, 1.8), 'hierro_filo'), C((14.2, 2.8, 1.3), (14.7, 2.95, 1.8), 'hierro_filo'),
              C((1.3, 2.8, 14.2), (1.8, 2.95, 14.7), 'hierro_filo'), C((14.2, 2.8, 14.2), (14.7, 2.95, 14.7), 'hierro_filo')]
    return c


# ------------------------------------------------------------------ vistas en mano / inventario
D_DIAG = {
    'gui': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
    'thirdperson_righthand': {'rotation': [0, -90, 55], 'translation': [0, 4, 0.5], 'scale': [0.85, 0.85, 0.85]},
    'thirdperson_lefthand': {'rotation': [0, 90, -55], 'translation': [0, 4, 0.5], 'scale': [0.85, 0.85, 0.85]},
    'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
    'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
}


def d_diag(esc):
    d = {k: dict(v) for k, v in D_DIAG.items()}
    d['gui'] = {'rotation': [8, -20, 0], 'translation': [0, 0, 0], 'scale': [esc] * 3}
    return d


D_PISO = {
    'gui': {'rotation': [35, 210, 0], 'translation': [0, 1, 0], 'scale': [0.8, 0.8, 0.8]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.4, 0.4, 0.4]},
    'fixed': {'rotation': [-90, 0, 0], 'translation': [0, 0, -2], 'scale': [0.7, 0.7, 0.7]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
}

N_MET = {'hierro': 'hierro', 'acero': 'acero', 'oro': 'oro', 'netherita': 'netherita'}
N_FORMA = {'pico': 'pico', 'hacha': 'hacha', 'pala': 'pala', 'azada': 'azada', 'espada': 'espada'}
N_MAT = {'madera': 'tallada', 'pedernal': 'de pedernal', 'piedra': 'de piedra labrada'}
N_MOLDE = {'machete': 'machete', 'cuchillo': 'cuchillo', 'mazo': 'mazo', 'lata': 'latas', 'punta': 'puntas', 'tijera': 'hojas de tijera',
           'anzuelo': 'anzuelos', 'chispero': 'eslabón de chispa',
           'espada': 'hoja de espada', 'hacha': 'cabeza de hacha', 'pico': 'cabeza de pico', 'pala': 'cabeza de pala',
           'azada': 'cabeza de azada', 'placa': 'placa', 'lingote': 'lingote', 'clavos': 'clavos', 'remaches': 'remaches',
           'varilla_delgada': 'varilla delgada', 'pepitas': 'pepitas', 'varilla': 'varillas', 'tubo': 'tubo',
           'eslabones': 'cadena', 'pua': 'púas'}


def grupos():
    g = []
    g.append(('Mangos', [('mango_corto', 'Mango corto', diag(mango_corto()), d_diag(1.0)),
                         ('mango_largo', 'Mango largo', diag(mango_largo()), d_diag(0.62)),
                         ('mango_forrado', 'Mango forrado', diag(mango_forrado()), d_diag(1.0)),
                         ('mango_hueso', 'Mango de hueso', diag(mango_hueso()), d_diag(1.0))]))
    cab = []
    for mat in ('madera', 'pedernal', 'piedra'):
        for f in ('pico', 'hacha', 'pala', 'azada', 'espada'):
            cab.append((f'cabeza_{mat}_{f}', f'Cabeza de {N_FORMA[f]} {N_MAT[mat]}', cabeza(f, mat), d_diag(1.0)))
    g.append(('Cabezas', cab))
    ar = [('garrote', 'Garrote', garrote(), d_diag(0.72))]
    for t in ('madera', 'pedernal', 'hierro', 'acero', 'oro', 'netherita'):
        ar.append((f'lanza_{t}', f'Lanza de {t}', lanza(t), d_diag(0.5)))
    for met in METALES:
        ar.append((f'machete_{met}', f'Machete de {N_MET[met]}', machete(met), d_diag(0.78)))
    for met in METALES:
        ar.append((f'cuchillo_{met}', f'Cuchillo de {N_MET[met]}', cuchillo(met), d_diag(0.95)))
    for met in METALES:
        ar.append((f'mazo_{met}', f'Mazo de {N_MET[met]}', mazo(met), d_diag(0.6)))
    g.append(('Armas', ar))
    g.append(('Tiro', [('duela', 'Duela (arco sin cuerda)', duela(), d_diag(0.55)), ('culata', 'Culata de ballesta', culata(), d_diag(0.75)),
                       ('vara', 'Vara tallada (caña)', vara(), d_diag(0.5)), ('tendon', 'Tendón', tendon(), d_diag(0.9)),
                       ('cuerda_fibra', 'Cuerda de fibra', cuerda_fibra(), D_PISO)]))
    g.append(('Piezas de la fragua', [(f'pieza_{f}', n, pieza(f), d_diag(0.9 if f != 'mazo' else 1.0))
                                      for f, n in (('machete', 'Pieza de machete'), ('cuchillo', 'Pieza de cuchillo'),
                                                   ('mazo', 'Cabeza de mazo (pieza)'), ('punta', 'Punta (pieza)'))]))
    mo = []
    for f in HUECOS:
        mo.append((f'molde_{f}_barro', f'Molde de barro: {N_MOLDE[f]}', molde(f, False), D_PISO))
        mo.append((f'molde_{f}_metal', f'Molde de metal: {N_MOLDE[f]}', molde(f, True), D_PISO))
    g.append(('Moldes', mo))
    return g


def modelos():
    n = 0
    for _, items in grupos():
        for nombre, _, cajas, disp in items:
            escribir_modelo(nombre, cajas, disp, 'comp3d', tinte=nombre.startswith('pieza_'))
            n += 1
    print(n, 'modelos')


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] == 'modelos':
        modelos()
    else:
        sal = sys.argv[2] if len(sys.argv) > 2 else 'componentes3d.html'
        print(vista_html(grupos(), sal, 'Lote 1: componentes en 3D',
                         'Vista previa: nada está en el mod todavía. Clic en el nombre de un grupo para ver su galería.'), 'piezas ->', sal)

"""Herramientas y tanques en 3D realista (4.20.2): cajas de colores sobre una paleta (textures/item/herr3d/paleta.png).
- Herramientas largas (atizador, cepillo de alambre, cizalla, desarmador, soplete, aguja): se modelan de pie en el plano XY
  (mango abajo) y todo el modelo se gira -45° en Z, como un ícono de herramienta de vanilla; grosor en Z alrededor de z=8.
- Hoja de sierra: disco en el plano XY.
- Quemador, agujas de máquina y boquilla: acostados en el piso (plano XZ), en espacio de bloque.
- Tanques: cilindros de pie en espacio de bloque (16 px = 1 bloque de alto).
- Montoncitos de boquillas: models/item/monton/boquilla_1|2|3.json.
Uso: python3 tools/herramientas3d.py   (forja_recursos.py y desguace_recursos.py lo llaman al final para no dejar los 2D).
Si se cambia el grosor o la base de una herramienta, ajustar su Spec en block/Colocables.java.
"""
import json, math, os, random
from PIL import Image

A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'imcraftprof')
TEX = 'imcraftprof:item/herr3d/paleta'

FE, FE_O, FE_C, NEGRO = (176, 180, 186), (110, 114, 120), (214, 218, 222), (52, 54, 58)
NEGRO2 = (34, 34, 36)
MAD, MAD_O = (150, 105, 62), (112, 76, 44)
ROJO, ROJO_O, AMAR = (176, 40, 36), (130, 28, 26), (230, 190, 40)
LATON, LATON_O, COBRE, COBRE_O = (196, 160, 70), (150, 118, 46), (190, 110, 70), (140, 76, 48)
VERDE = (40, 120, 70)
OXI = (150, 96, 60)


def B(a, b, c, r=None):
    """Caja de a a b (px) del color c; r = (eje, ángulo, origen) opcional."""
    return {'a': [round(v, 3) for v in a], 'b': [round(v, 3) for v in b], 'c': c, 'r': r}


Z45 = ('z', -45, (8, 8, 8))


def diag(cajas):
    """Gira toda la herramienta -45° en Z (de pie -> diagonal, punta arriba a la derecha)."""
    return [dict(c, r=Z45) for c in cajas]


def octagono(cx, cz, r, y0, y1, c):
    """Cilindro aproximado: un cuadrado y el mismo girado 45° en Y."""
    return [B((cx - r, y0, cz - r), (cx + r, y1, cz + r), c),
            B((cx - r, y0, cz - r), (cx + r, y1, cz + r), c, ('y', 45, (cx, y0, cz)))]


# ------------------------------------------------------------------ herramientas largas (de pie, luego diagonal)
def atizador():
    m = [B((7.6, 0, 7.6), (8.4, 17, 8.4), FE_O),                      # varilla
         B((8.4, 15, 7.6), (10.2, 15.8, 8.4), FE_O),                  # gancho
         B((9.4, 15.8, 7.6), (10.2, 16.8, 8.4), FE_O),
         B((7.75, 17, 7.75), (8.25, 19, 8.25), FE_O),                 # punta
         B((6.2, -3, 7.6), (7, 0, 8.4), NEGRO), B((9, -3, 7.6), (9.8, 0, 8.4), NEGRO),   # argolla del mango
         B((6.2, -3, 7.6), (9.8, -2.2, 8.4), NEGRO), B((6.2, -0.4, 7.6), (9.8, 0.4, 8.4), NEGRO)]
    m += [B((7.45, 1 + i * 1.2, 7.7), (8.55, 1.5 + i * 1.2, 8.3), FE) for i in range(4)]   # torcido de la varilla
    return diag(m)


def cepillo_alambre():
    m = [B((7.2, -1, 7.3), (8.8, 9, 8.7), MAD),                       # mango
         B((7.7, -0.4, 7.25), (8.3, 0.4, 8.75), NEGRO2),               # agujero para colgar
         B((6.6, 9, 7.2), (9.4, 17, 8.6), MAD_O)]                      # cabeza
    for i in range(4):                                                 # cerdas de alambre hacia -z
        for j in range(9):
            m.append(B((6.85 + i * 0.65, 9.3 + j * 0.85, 5.6), (7.25 + i * 0.65, 9.75 + j * 0.85, 7.2), FE_C if (i + j) % 2 else FE))
    return diag(m)


def cizalla():
    m = [B((5.2, -3, 7.5), (6.4, 9, 8.5), FE_O), B((9.6, -3, 7.5), (10.8, 9, 8.5), FE_O),     # brazos
         B((5, -3, 7.3), (6.6, 5, 8.7), ROJO), B((9.4, -3, 7.3), (11, 5, 8.7), ROJO),         # mangos de hule
         B((5, -3, 7.3), (6.6, -2.4, 8.7), ROJO_O), B((9.4, -3, 7.3), (11, -2.4, 8.7), ROJO_O),
         B((6, 9, 7.5), (10, 11, 8.5), FE_O),                                                 # articulación
         B((6.6, 9.6, 7.3), (7.4, 10.4, 8.7), NEGRO), B((8.6, 9.6, 7.3), (9.4, 10.4, 8.7), NEGRO),
         B((6.9, 11, 7.6), (8, 17, 8.4), FE), B((8, 11, 7.6), (9.1, 17, 8.4), FE),            # quijadas
         B((7.95, 11, 7.55), (8.05, 18.3, 8.45), NEGRO2),                                     # corte
         B((7.2, 17, 7.6), (8.8, 18.5, 8.4), FE_C)]
    return diag(m)


def desarmador():
    m = [B((6.9, -1.4, 6.9), (9.1, -1, 9.1), NEGRO2),                 # tapa del mango
         B((6.7, -1, 6.7), (9.3, 4.6, 9.3), AMAR),                     # mango
         B((6.6, 4.6, 6.6), (9.4, 6, 9.4), NEGRO2)]                    # banda
    m += [B((6.6, -0.6, 7.8), (6.75, 4.4, 8.2), NEGRO2), B((9.25, -0.6, 7.8), (9.4, 4.4, 8.2), NEGRO2),   # estrías
          B((7.8, -0.6, 6.6), (8.2, 4.4, 6.75), NEGRO2), B((7.8, -0.6, 9.25), (8.2, 4.4, 9.4), NEGRO2)]
    m += [B((7.3, 6, 7.3), (8.7, 6.8, 8.7), FE),                       # casquillo
          B((7.65, 6.8, 7.65), (8.35, 16, 8.35), FE_C),                # vástago
          B((7.4, 16, 7.85), (8.6, 17, 8.15), FE)]                     # punta plana
    return diag(m)


def soplete():
    m = [B((7, -3, 7.6), (7.6, -1.5, 8.4), LATON_O), B((8.4, -3, 7.6), (9, -1.5, 8.4), LATON_O),   # conexiones de manguera
         B((6.8, -1.5, 7), (9.2, 8, 9), LATON)]                                                     # cuerpo
    m += [B((6.7, 0.6 + i * 2, 6.9), (9.3, 1.1 + i * 2, 9.1), LATON_O) for i in range(4)]          # moleteado
    m += [B((5.4, 0.2, 7.4), (6.8, 1.4, 8.6), ROJO), B((9.2, 0.2, 7.4), (10.6, 1.4, 8.6), VERDE),  # válvulas gas/oxígeno
          B((9.2, 3, 7.6), (9.9, 9, 8.4), FE),                                                      # palanca de corte
          B((7.1, 8, 7.3), (8.9, 10, 8.7), LATON_O),                                                # cámara de mezcla
          B((7.2, 10, 7.6), (7.8, 16, 8.4), COBRE), B((8.2, 10, 7.6), (8.8, 15.6, 8.4), COBRE),     # tubos
          B((6.8, 16, 7.2), (9.2, 17.5, 8.8), LATON),                                               # cabeza
          B((9.2, 16.3, 7.5), (11.4, 17.2, 8.5), COBRE_O), B((11.4, 16.5, 7.7), (12, 17, 8.3), NEGRO)]   # boquilla
    return diag(m)


def aguja():
    m = [B((7.85, 0, 7.85), (8.15, 13.5, 8.15), FE_C),
         B((7.92, -1.5, 7.92), (8.08, 0, 8.08), FE_C),                 # punta
         B((7.75, 13.5, 7.85), (8.25, 15.5, 8.15), FE_C),              # ojo
         B((7.93, 13.9, 7.8), (8.07, 15, 8.2), NEGRO2),
         B((8.25, 14.2, 7.95), (9.6, 14.5, 8.05), ROJO), B((9.3, 8.5, 7.95), (9.6, 14.2, 8.05), ROJO)]   # hilo
    return diag(m)


# ------------------------------------------------------------------ hoja de sierra (disco en XY)
def hoja_sierra():
    m = [B((1.2, 4, 7.8), (14.8, 12, 8.2), FE_C), B((4, 1.2, 7.8), (12, 14.8, 8.2), FE_C),
         B((1.2, 4, 7.8), (14.8, 12, 8.2), FE_C, ('z', 45, (8, 8, 8))), B((4, 1.2, 7.8), (12, 14.8, 8.2), FE_C, ('z', 45, (8, 8, 8))),
         B((5.4, 5.4, 7.76), (10.6, 10.6, 8.24), FE),                  # centro
         B((7, 7, 7.7), (9, 9, 8.3), NEGRO2)]                          # hueco del eje
    dientes = [((7.4, 14.6, 7.85), (8.6, 15.9, 8.15)), ((7.4, 0.1, 7.85), (8.6, 1.4, 8.15)),
               ((0.1, 7.4, 7.85), (1.4, 8.6, 8.15)), ((14.6, 7.4, 7.85), (15.9, 8.6, 8.15))]
    for a, b in dientes:
        for g in (-22.5, 0, 22.5, 45):
            m.append(B(a, b, FE_O, ('z', g, (8, 8, 8)) if g else None))
    return m


# ------------------------------------------------------------------ acostados en el piso (XZ)
def quemador():
    m = octagono(8, 8, 5, 0, 1.6, NEGRO) + octagono(8, 8, 3.6, 1.6, 2.6, NEGRO2)
    m += [B((6, 2.6, 6), (10, 3, 10), NEGRO), B((13, 0.3, 7.2), (16, 1.3, 8.8), NEGRO)]          # tapa y venturi
    for x, z in [(8, 4.2), (8, 11.8), (4.2, 8), (11.8, 8)]:                                        # salidas de flama
        m.append(B((x - 0.4, 1.6, z - 0.4), (x + 0.4, 2.2, z + 0.4), FE_O))
    return m


def agujas_maquina():
    m = [B((3.5, 0, 4), (12.5, 0.4, 12), (230, 226, 214)),             # tarjeta
         B((3.5, 0.4, 4), (12.5, 0.5, 5.6), ROJO)]                      # etiqueta
    for i in range(5):
        x = 4.6 + i * 1.6
        m += [B((x, 0.4, 6.6), (x + 0.3, 0.7, 10.6), FE_C), B((x - 0.15, 0.4, 9.8), (x + 0.45, 0.85, 11.2), LATON)]
    return m


def boquilla(e=1.0, x=8.0, z=8.0, g=0):
    """Boquilla de soldar acostada a lo largo de x (centro en x, z); e = escala."""
    def b(a, c, col):
        return B((x + a[0] * e, a[1] * e, z + a[2] * e), (x + c[0] * e, c[1] * e, z + c[2] * e), col,
                 ('y', g, (x, 0, z)) if g else None)
    return [b((-5.5, 0, -1.4), (-4, 2.8, 1.4), LATON),                 # tuerca
            b((-4, 0.4, -1), (1, 2.4, 1), COBRE),                     # cuerpo
            b((1, 0.7, -0.7), (3.5, 2.1, 0.7), COBRE),                # cono
            b((3.5, 1, -0.4), (4.5, 1.8, 0.4), COBRE_O)]              # punta


def monton_boquilla(n):
    rng = random.Random(70 + n)
    cuantas, r = [(3, 2.0), (7, 3.2), (12, 4.2)][n - 1]
    m = []
    for k in range(cuantas):
        d, a = r * math.sqrt(rng.random()), rng.random() * 2 * math.pi
        x, z = 8 + d * math.cos(a), 8 + d * math.sin(a)
        piso = 1.4 * 0.5 * (k * 3 // cuantas)                         # las últimas quedan encima
        for c in boquilla(0.5, x, z, rng.choice([-45, -22.5, 0, 22.5, 45])):
            c['a'][1] += piso; c['b'][1] += piso
            m.append(c)
    return m


# ------------------------------------------------------------------ tanques (de pie)
def tanque_base(r, alto, cuerpo, banda=None):
    m = octagono(8, 8, r + 0.2, 0, 0.6, NEGRO) + octagono(8, 8, r, 0.6, alto, cuerpo)
    m += octagono(8, 8, r * 0.8, alto, alto + 1, cuerpo)              # hombro
    m += [B((7, alto + 1, 7), (9, alto + 1.7, 9), FE_O),               # cuello
          B((7.3, alto + 1.7, 7.3), (8.7, alto + 2.5, 8.7), LATON),    # válvula
          B((8.7, alto + 1.8, 7.6), (9.7, alto + 2.3, 8.4), LATON_O),  # salida
          B((7.6, alto + 2.5, 7.6), (8.4, alto + 2.9, 8.4), NEGRO2)]   # perilla
    if banda: m += octagono(8, 8, r + 0.05, alto - 3.2, alto - 2, banda)
    return m


def tanque_oxigeno():
    return tanque_base(3, 12.5, VERDE, (220, 220, 214))


def tanque_acetileno():
    return tanque_base(3.5, 11.5, (120, 36, 36), (220, 220, 214))


def tanque_vacio():
    m = tanque_base(3, 12.5, (120, 124, 128))
    for y, s in [(3, 1), (7, -1), (10, 1)]:                            # manchas de óxido
        m.append(B((8 - 1.2, y, 8 + s * 3.05 - 0.1 * (s < 0)), (8 + 1.4, y + 1.4, 8 + s * 3.05 + 0.1 * (s > 0)), OXI))
    return m


def tanque_gas():
    gris, gris_o = (214, 216, 218), (170, 172, 176)
    m = octagono(8, 8, 4.2, 0, 1.2, gris_o) + octagono(8, 8, 4, 1.2, 11, gris) + octagono(8, 8, 4.05, 6, 6.4, gris_o)
    m += octagono(8, 8, 3.2, 11, 11.8, gris)
    m += [B((7, 11.8, 7), (9, 12.4, 9), FE_O), B((7.3, 12.4, 7.3), (8.7, 13.4, 8.7), LATON),
          B((8.7, 12.6, 7.6), (9.7, 13.1, 8.4), LATON_O)]
    m += [B((4.6, 11.8, 7.2), (5.4, 15, 8.8), gris_o), B((10.6, 11.8, 7.2), (11.4, 15, 8.8), gris_o),   # asa
          B((4.6, 14.2, 7.2), (11.4, 15, 8.8), gris_o)]
    return m


# ------------------------------------------------------------------ vistas en mano/inventario
D_DIAG = {
    'gui': {'rotation': [18, -28, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
    'head': {'rotation': [0, 180, 0], 'translation': [0, 13, 7], 'scale': [1, 1, 1]},
    'thirdperson_righthand': {'rotation': [0, -90, 55], 'translation': [0, 4, 0.5], 'scale': [0.85, 0.85, 0.85]},
    'thirdperson_lefthand': {'rotation': [0, 90, -55], 'translation': [0, 4, 0.5], 'scale': [0.85, 0.85, 0.85]},
    'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
    'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
}
D_PISO = {
    'gui': {'rotation': [35, 210, 0], 'translation': [0, 1, 0], 'scale': [0.8, 0.8, 0.8]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.4, 0.4, 0.4]},
    'fixed': {'rotation': [-90, 0, 0], 'translation': [0, 0, -2], 'scale': [0.7, 0.7, 0.7]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
}
D_TANQUE = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, -0.5, 0], 'scale': [0.62, 0.62, 0.62]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.3, 0.3, 0.3]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
}

MODELOS = {
    'atizador': (atizador, D_DIAG), 'cepillo_alambre': (cepillo_alambre, D_DIAG), 'cizalla': (cizalla, D_DIAG),
    'desarmador': (desarmador, D_DIAG), 'soplete': (soplete, D_DIAG), 'aguja': (aguja, D_DIAG),
    'hoja_sierra': (hoja_sierra, D_DIAG), 'quemador': (quemador, D_PISO), 'agujas_maquina': (agujas_maquina, D_PISO),
    'boquilla': (boquilla, D_PISO),
    'tanque_oxigeno': (tanque_oxigeno, D_TANQUE), 'tanque_acetileno': (tanque_acetileno, D_TANQUE),
    'tanque_gas': (tanque_gas, D_TANQUE), 'tanque_vacio': (tanque_vacio, D_TANQUE),
}


def main():
    todos = {k: (fn(), d) for k, (fn, d) in MODELOS.items()}
    for n in (1, 2, 3): todos[f'monton/boquilla_{n}'] = (monton_boquilla(n), None)
    colores = {}
    for cajas, _ in todos.values():
        for c in cajas: colores.setdefault(tuple(c['c']), len(colores))
    assert len(colores) <= 256
    pal = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for c, n in colores.items(): pal.putpixel((n % 16, n // 16), (*c, 255))
    os.makedirs(os.path.join(A, 'textures', 'item', 'herr3d'), exist_ok=True)
    pal.save(os.path.join(A, 'textures', 'item', 'herr3d', 'paleta.png'))
    os.makedirs(os.path.join(A, 'models', 'item', 'monton'), exist_ok=True)
    for nombre, (cajas, disp) in todos.items():
        els = []
        for c in cajas:
            n = colores[tuple(c['c'])]
            u, v = n % 16, n // 16
            cara = {'uv': [u + 0.25, v + 0.25, u + 0.75, v + 0.75], 'texture': '#p'}
            to = [max(c['b'][k], c['a'][k] + 0.01) for k in range(3)]
            el = {'from': c['a'], 'to': to, 'faces': {x: dict(cara) for x in ('north', 'south', 'east', 'west', 'up', 'down')}}
            if c['r']:
                ax, ang, org = c['r']
                el['rotation'] = {'origin': [round(v, 3) for v in org], 'axis': ax, 'angle': ang}
            els.append(el)
        m = {'textures': {'p': TEX, 'particle': TEX}, 'elements': els}
        if disp: m['display'] = disp
        with open(os.path.join(A, 'models', 'item', nombre + '.json'), 'w', encoding='utf-8') as fh:
            json.dump(m, fh, indent=1)
    print(len(todos), 'modelos,', len(colores), 'colores')


if __name__ == '__main__':
    main()

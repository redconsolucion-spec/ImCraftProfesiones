"""Mochilas propias y retales (5.13, propuesta) en 3D realista (núcleo: tools/real3d_core.py).
Cada mochila se dibuja suelta (objeto) y puesta en un personaje (vista de cómo se vería en el jugador).
Coordenadas locales de una mochila: x centrado en 0, y de 0 (abajo) hacia arriba, z de 0 (pegada a la espalda) hacia afuera.
Uso:
  python3 tools/mochilas3d.py vista salida.html   -> visor 3D (no toca el mod)
  python3 tools/mochilas3d.py modelos [retales|mochilas|mejoras|bultos]   -> escribe al mod (texturas en textures/item/moch3d/)
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from real3d_core import caja as C, vista_html, MATERIALES, escribir_modelo

MATERIALES.update({
    'trapo': ((196, 184, 160), 'cuero', 0.10), 'trapo_b': ((160, 120, 96), 'cuero', 0.10), 'trapo_c': ((130, 150, 160), 'cuero', 0.10),
    'mezclilla': ((58, 84, 130), 'cuerda', 0.08), 'mezclilla_clara': ((104, 132, 176), 'cuerda', 0.08),
    'lona': ((176, 158, 112), 'cuero', 0.07), 'lona_oscura': ((126, 112, 78), 'cuero', 0.07),
    'lona_verde': ((92, 102, 70), 'cuero', 0.07), 'lona_gris': ((112, 114, 112), 'cuero', 0.07),
    'nylon_azul': ((44, 84, 160), 'liso', 0.05), 'nylon_rojo': ((176, 40, 40), 'liso', 0.05),
    'nylon_naranja': ((222, 110, 30), 'liso', 0.05), 'nylon_negro': ((40, 42, 46), 'liso', 0.05),
    'nylon_verde': ((46, 110, 70), 'liso', 0.05), 'lona_marino': ((34, 44, 72), 'cuero', 0.07),
    'camuflaje': ((96, 104, 70), 'camuflaje', 0.06),
    'correa': ((44, 44, 46), 'cuerda', 0.06), 'correa_cafe': ((92, 60, 36), 'cuero', 0.06),
    'aluminio': ((188, 194, 202), 'metal', 0.04), 'reflejante': ((226, 230, 226), 'liso', 0.02),
    'piel': ((204, 150, 112), 'liso', 0.05), 'playera': ((70, 108, 146), 'cuero', 0.06), 'pantalon': ((52, 62, 92), 'cuerda', 0.07),
    'pelo': ((66, 46, 32), 'piedra', 0.10), 'zapato': ((58, 42, 32), 'cuero', 0.06), 'ojo': ((240, 240, 236), 'liso', 0.02),
})


def mover(cs, dx, dy, dz):
    return [dict(c, a=[c['a'][0] + dx, c['a'][1] + dy, c['a'][2] + dz], b=[c['b'][0] + dx, c['b'][1] + dy, c['b'][2] + dz],
                 r=(c['r'][0], c['r'][1], (c['r'][2][0] + dx, c['r'][2][1] + dy, c['r'][2][2] + dz)) if c['r'] else None) for c in cs]


# ------------------------------------------------------------------ piezas de mochila (locales)
def cuerpo(w, h, d, m, z0=0.0):
    """Cuerpo con orillas redondeadas (dos cajas cruzadas) y costura."""
    return [C((-w / 2, 0.35, z0), (w / 2, h - 0.35, d), m), C((-w / 2 + 0.35, 0, z0 + 0.35), (w / 2 - 0.35, h, d - 0.35), m)]


def cierre(x0, x1, y, z, m='hierro'):
    return [C((x0, y, z), (x1, y + 0.22, z + 0.08), m), C((x1 - 0.5, y - 0.35, z + 0.05), (x1 - 0.2, y + 0.1, z + 0.18), m)]   # jalador


def tapa(w, h, d, m, largo=0.38):
    """Solapa que cubre arriba y baja por el frente."""
    return [C((-w / 2 - 0.12, h - 0.3, 0.25), (w / 2 + 0.12, h + 0.35, d + 0.2), m),
            C((-w / 2 - 0.12, h - h * largo, d), (w / 2 + 0.12, h + 0.35, d + 0.35), m)]


def hebillas(w, h, d, largo, m='correa_cafe', met='laton', xs=(-0.28, 0.28)):
    cs = []
    for f in xs:
        x = w * f
        y1 = h - h * largo + 0.2
        cs += [C((x - 0.35, y1 - 2.2, d + 0.05), (x + 0.35, y1 + 0.6, d + 0.45), m),
               C((x - 0.5, y1 - 0.4, d + 0.35), (x + 0.5, y1 + 0.3, d + 0.55), met)]
    return cs


def bolsillo(w, y0, y1, d, prof, m, con_cierre=True):
    cs = [C((-w / 2, y0, d), (w / 2, y1, d + prof), m), C((-w / 2 + 0.25, y0 - 0.2, d), (w / 2 - 0.25, y1 + 0.1, d + prof - 0.2), m)]
    if con_cierre: cs += cierre(-w / 2 + 0.4, w / 2 - 0.4, y1 - 0.5, d + prof)
    return cs


def laterales(w, y0, y1, d, prof, m):
    cs = []
    for s in (-1, 1):
        x0, x1 = (-w / 2 - prof, -w / 2) if s < 0 else (w / 2, w / 2 + prof)
        cs += [C((x0, y0, d * 0.18), (x1, y1, d * 0.82), m), C((min(x0, x1) - (0.05 if s < 0 else -0.05), y1 - 0.5, d * 0.18), (max(x0, x1) + (0.05 if s > 0 else -0.05), y1, d * 0.82), 'correa')]
    return cs


def tirantes_atras(w, h, m):
    """Tirantes vistos en el objeto suelto (del lado de la espalda)."""
    cs = []
    for x in (-w * 0.28, w * 0.28):
        cs += [C((x - 0.55, h * 0.12, -0.35), (x + 0.55, h - 0.4, 0), m), C((x - 0.6, h * 0.3, -0.55), (x + 0.6, h - 1.2, -0.35), m)]   # acolchado
    cs += [C((-0.8, h - 0.2, 1.0), (0.8, h + 0.6, 1.5), m)]   # asa
    return cs


def rollo_x(x0, x1, cy, cz, r, m):
    k = r * 0.62
    return [C((x0, cy - r, cz - k), (x1, cy + r, cz + k), m), C((x0, cy - k, cz - r), (x1, cy + k, cz + r), m),
            C((x0 + 1.2, cy - r - 0.05, cz - r - 0.05), (x0 + 1.6, cy + r + 0.05, cz + r + 0.05), 'correa'),
            C((x1 - 1.6, cy - r - 0.05, cz - r - 0.05), (x1 - 1.2, cy + r + 0.05, cz + r + 0.05), 'correa')]


def _tubo_y(x, z, y0, y1, r, m):
    k = r * 0.62
    return [C((x - r, y0, z - k), (x + r, y1, z + k), m), C((x - k, y0, z - r), (x + k, y1, z + r), m)]


def armazon(w, h, d, m='aluminio'):
    """Armazón tipo ALICE: tubos a los lados que se curvan en arco arriba, varilla al centro, dos travesaños,
    charola perforada abajo donde descansa la mochila (con su pestaña) y riñonera acolchada."""
    xa, z = w / 2 + 0.35, -0.6
    y0, y1 = -2.7, h + 0.9
    cs = _tubo_y(-xa, z, y0, y1 - 0.6, 0.32, m) + _tubo_y(xa, z, y0, y1 - 0.6, 0.32, m)
    cs += [C((-xa + 0.5, y1 - 0.32, z - 0.2), (xa - 0.5, y1 + 0.32, z + 0.2), m), C((-xa + 0.5, y1 - 0.2, z - 0.32), (xa - 0.5, y1 + 0.2, z + 0.32), m),
           C((-xa - 0.15, y1 - 0.75, z - 0.25), (-xa + 0.6, y1 + 0.05, z + 0.25), m), C((xa - 0.6, y1 - 0.75, z - 0.25), (xa + 0.15, y1 + 0.05, z + 0.25), m)]   # arco
    cs += [C((-0.3, y0 + 0.4, z - 0.12), (0.3, y1, z + 0.12), m)]                                  # varilla central
    for y in (h * 0.25, h * 0.62):
        cs.append(C((-xa, y, z - 0.18), (xa, y + 0.7, z + 0.18), m))                               # travesaños (fleje)
    cs += [C((-xa - 0.1, -0.35, z - 0.3), (xa + 0.1, 0, d + 0.4), m),                               # charola
           C((-xa - 0.1, -0.35, d + 0.3), (xa + 0.1, 0.5, d + 0.45), m)]                            # pestaña del frente
    for i in range(5):                                                                              # perforaciones
        for j in range(2):
            x = -xa + 0.9 + i * (2 * xa - 1.8) / 4
            zz = 0.6 + j * (d - 1.0)
            cs.append(C((x - 0.3, -0.37, zz - 0.3), (x + 0.3, 0.01, zz + 0.3), 'negro', caras=['up', 'down']))
    for sx in (-1, 1):                                                                              # escuadras de la charola
        cs.append(C((sx * xa - 0.08, -1.6, z - 0.2), (sx * xa + 0.08, -0.35, d * 0.6), m))
    cs += [C((-xa + 0.4, -2.6, z - 0.75), (xa - 0.4, -1.3, z - 0.3), 'lona_verde'),                # riñonera acolchada
           C((-xa + 0.6, -2.45, z - 0.85), (xa - 0.6, -1.45, z - 0.75), 'lona_verde')]
    return cs


# ------------------------------------------------------------------ las mochilas
# cada una: (id, nombre, espacios, cómo se consigue, función -> (cajas, alto, color de tirantes, y de abajo puesta))
def bolsa_trapos():
    cs = [C((-3, 0.6, 0.2), (3, 5.2, 2.8), 'trapo'), C((-2.6, 0, 0.5), (2.4, 5.6, 2.6), 'trapo'),
          C((-3.3, 1.2, 0.8), (-1.4, 3.4, 2.4), 'trapo_b'), C((1.0, 2.6, 2.6), (2.6, 4.4, 3.0), 'trapo_c'),   # parches
          C((0.6, 0.5, 2.5), (2.8, 1.9, 3.0), 'trapo_b')]
    cs += [C((-1.0, 5.4, 0.9), (1.0, 6.6, 2.1), 'trapo'), C((-1.2, 5.4, 0.8), (1.2, 5.9, 2.2), 'cuerda'),
           C((0.8, 6.3, 1.2), (1.9, 6.9, 1.7), 'trapo'), C((-1.9, 6.2, 1.1), (-0.8, 6.8, 1.6), 'trapo')]   # nudo y puntas
    return cs, 6.6, 'trapo', 16.6


def huacal():
    cs = []
    w, h, d = 7, 9, 4
    for x in (-w / 2, w / 2 - 0.7):
        for z in (0, d - 0.7):
            cs.append(C((x, 0, z), (x + 0.7, h, z + 0.7), 'madera'))   # postes
    for y in (0.6, 3.6, 6.6):
        cs += [C((-w / 2, y, d - 0.55), (w / 2, y + 1.1, d - 0.15), 'madera_clara'), C((-w / 2, y, 0.15), (w / 2, y + 1.1, 0.55), 'madera_clara'),
               C((-w / 2 + 0.15, y, 0), (-w / 2 + 0.55, y + 1.1, d), 'madera_clara'), C((w / 2 - 0.55, y, 0), (w / 2 - 0.15, y + 1.1, d), 'madera_clara')]
    cs += [C((-w / 2, 0, 0), (w / 2, 0.4, d), 'madera_oscura')]
    for x in (-w / 2, w / 2 - 0.7):
        for y in (1.8, 7.8):
            cs.append(C((x - 0.1, y, -0.1), (x + 0.8, y + 0.5, d + 0.1), 'cuerda'))   # amarres
    cs += [C((-2.5, 0.4, 0.8), (2.5, 3.0, 3.2), 'tierra'), C((-2.0, 2.6, 1.0), (-0.6, 3.6, 2.2), 'c_verdura'), C((0.4, 2.6, 1.6), (1.8, 3.8, 3.0), 'c_fruta')]   # carga
    return cs, h, 'cuerda', 15.0


def morral():
    w, h, d = 6.5, 5.5, 2.0
    cs = cuerpo(w, h, d, 'mezclilla') + tapa(w, h, d, 'mezclilla_clara', 0.55)
    cs += [C((-0.5, h - h * 0.55 - 0.2, d + 0.3), (0.5, h - h * 0.55 + 0.6, d + 0.45), 'laton')]   # botón
    cs += [C((-w / 2 - 0.4, h - 1.2, 0.6), (-w / 2, h + 0.2, 1.4), 'correa_cafe'), C((w / 2, h - 1.2, 0.6), (w / 2 + 0.4, h + 0.2, 1.4), 'correa_cafe')]
    return cs, h, 'correa_cafe', 10.5


def escolar():
    w, h, d = 7, 8.5, 3.0
    cs = cuerpo(w, h, d, 'nylon_azul') + bolsillo(5.4, 1.0, 4.6, d, 1.0, 'nylon_azul')
    cs += cierre(-w / 2 + 0.5, w / 2 - 0.5, h - 0.3, d * 0.5) + [C((-w / 2 + 0.4, h - 0.12, 0.6), (w / 2 - 0.4, h + 0.02, d - 0.6), 'nylon_negro')]
    cs += [C((-w / 2 - 0.05, 0, 0.3), (w / 2 + 0.05, 1.0, d - 0.3), 'nylon_negro')]   # fondo reforzado
    cs += [C((-2.2, 5.8, d + 0.02), (2.2, 6.2, d + 0.08), 'reflejante')]
    return cs, h, 'nylon_negro', 15.5


def lona():
    w, h, d = 7.5, 9, 3.2
    cs = cuerpo(w, h, d, 'lona') + tapa(w, h, d, 'lona_oscura') + hebillas(w, h, d, 0.38)
    cs += laterales(w, 1.0, 4.8, d, 1.0, 'lona_oscura') + bolsillo(5.0, 0.9, 4.2, d, 0.9, 'lona_oscura', False)
    cs += [C((-0.4, 3.6, d + 0.9), (0.4, 4.4, d + 1.05), 'laton')]
    return cs, h, 'correa_cafe', 15.0


def cuero():
    w, h, d = 7, 8, 3.0
    cs = cuerpo(w, h, d, 'cuero') + tapa(w, h, d, 'cuero_oscuro', 0.45) + hebillas(w, h, d, 0.45, 'cuero_oscuro', 'laton')
    for y in (0.5, h - 0.6):
        cs.append(C((-w / 2 + 0.3, y, d), (w / 2 - 0.3, y + 0.1, d + 0.05), 'cuerda'))   # costuras
    cs += bolsillo(4.8, 0.8, 3.4, d, 0.8, 'cuero_oscuro', False)
    return cs, h, 'cuero_oscuro', 16.0


def herramientas():
    w, h, d = 7.5, 8, 3.2
    cs = cuerpo(w, h, d, 'lona_gris') + tapa(w, h, d, 'lona_gris', 0.3)
    for y in (1.2, 3.4):   # presillas para herramientas
        cs.append(C((-w / 2, y, d), (w / 2, y + 0.7, d + 0.35), 'correa'))
    cs += [C((-2.6, 0.6, d + 0.3), (-2.0, 5.2, d + 0.8), 'madera'), C((-3.2, 4.8, d + 0.2), (-1.4, 5.8, d + 0.9), 'hierro')]   # martillo
    cs += [C((-0.2, 0.4, d + 0.35), (0.3, 4.8, d + 0.6), 'hierro'), C((-0.5, 4.6, d + 0.3), (0.6, 5.6, d + 0.65), 'hierro')]   # llave
    cs += [C((1.8, 0.8, d + 0.35), (2.3, 4.0, d + 0.65), 'fierro_negro'), C((1.85, 4.0, d + 0.4), (2.25, 5.2, d + 0.6), 'hierro_filo')]   # desarmador
    cs += [C((w / 2, 1.0, 0.8), (w / 2 + 0.9, 4.0, 2.4), 'lona_gris'), C((w / 2 + 0.2, 3.2, 1.2), (w / 2 + 0.6, 6.0, 1.9), 'madera')]   # bolsa con mango de serrucho
    return cs, h, 'correa', 16.0


def medico():
    w, h, d = 7, 8, 3.0
    cs = cuerpo(w, h, d, 'nylon_verde') + cierre(-w / 2 + 0.4, w / 2 - 0.4, h - 0.3, d * 0.5)
    cs += [C((-0.6, 2.6, d), (0.6, 6.0, d + 0.1), 'blanco'), C((-1.7, 3.7, d), (1.7, 4.9, d + 0.1), 'blanco')]   # cruz de primeros auxilios
    cs += laterales(w, 0.8, 4.2, d, 0.9, 'nylon_verde')
    cs += [C((-w / 2 + 0.3, 0, 0.3), (w / 2 - 0.3, 0.6, d - 0.3), 'reflejante')]
    return cs, h, 'nylon_negro', 16.0


def excursionista():
    w, h, d = 8, 11, 4.0
    cs = cuerpo(w, h, d, 'nylon_naranja') + tapa(w, h, d, 'nylon_negro', 0.25) + hebillas(w, h, d, 0.25, 'correa', 'nylon_negro')
    cs += laterales(w, 1.0, 5.6, d, 1.1, 'nylon_negro') + armazon(w, h, d)
    cs += rollo_x(-w / 2 - 0.4, w / 2 + 0.4, -1.9, d * 0.55, 1.4, 'nylon_verde')   # saco de dormir bajo la charola
    for y in (3.0, 6.5):   # correas de compresión
        cs += [C((-w / 2 - 0.05, y, 0.6), (-w / 2 + 0.05, y + 0.5, d - 0.6), 'correa'), C((w / 2 - 0.05, y, 0.6), (w / 2 + 0.05, y + 0.5, d - 0.6), 'correa')]
    cs += bolsillo(5.6, 1.4, 5.4, d, 1.0, 'nylon_naranja')
    return cs, h, 'nylon_negro', 12.2


def tactica():
    w, h, d = 8, 10, 4.0
    cs = cuerpo(w, h, d, 'camuflaje') + tapa(w, h, d, 'camuflaje', 0.22)
    for y in (1.0, 2.4, 3.8, 5.2):   # cintas MOLLE
        cs.append(C((-w / 2 + 0.3, y, d), (w / 2 - 0.3, y + 0.45, d + 0.12), 'lona_verde'))
    for x in (-2.2, 2.2):   # bolsas de cargadores
        cs += [C((x - 1.2, 0.8, d + 0.12), (x + 1.2, 4.2, d + 1.1), 'lona_verde'), C((x - 1.3, 3.6, d + 0.12), (x + 1.3, 4.4, d + 1.25), 'lona_verde'),
               C((x - 0.3, 3.0, d + 1.1), (x + 0.3, 4.0, d + 1.35), 'nylon_negro')]
    cs += laterales(w, 1.0, 6.0, d, 1.2, 'lona_verde')
    cs += [C((-w / 2 + 0.5, h - 1.6, d + 0.3), (w / 2 - 0.5, h - 1.1, d + 0.4), 'correa')]
    return cs, h, 'lona_verde', 14.5


def montanismo():
    w, h, d = 8, 12.5, 4.5
    cs = cuerpo(w, h, d, 'nylon_rojo') + armazon(w, h, d)
    cs += [C((-w / 2 + 0.4, h - 0.4, 2.2), (w / 2 - 0.4, h + 2.4, d - 0.2), 'nylon_rojo'),   # extensión arriba (detrás de la cabeza)
           C((-w / 2 + 0.2, h + 2.0, 2.0), (w / 2 - 0.2, h + 2.9, d + 0.2), 'nylon_negro')]
    for y in (2.5, 5.5, 8.5):
        cs += [C((-w / 2 - 0.05, y, 0.6), (-w / 2 + 0.05, y + 0.5, d - 0.6), 'correa'), C((w / 2 - 0.05, y, 0.6), (w / 2 + 0.05, y + 0.5, d - 0.6), 'correa')]
    for i, r in enumerate((2.6, 1.9)):   # cuerda enrollada al frente
        g = 0.5
        cs += [C((-r, 5.2 - r, d + 0.1), (r, 5.2 - r + g, d + 0.7), 'cuerda'), C((-r, 5.2 + r - g, d + 0.1), (r, 5.2 + r, d + 0.7), 'cuerda'),
               C((-r, 5.2 - r, d + 0.1), (-r + g, 5.2 + r, d + 0.7), 'cuerda'), C((r - g, 5.2 - r, d + 0.1), (r, 5.2 + r, d + 0.7), 'cuerda')]
    cs += [C((-w / 2 + 0.6, 0, 0.6), (w / 2 - 0.6, 1.0, d - 0.6), 'nylon_negro')]
    return cs, h, 'nylon_negro', 10.6


def termica():
    w, h, d = 8, 8, 6.0
    cs = cuerpo(w, h, d, 'nylon_naranja') + [C((-w / 2 - 0.1, h - 1.2, -0.1), (w / 2 + 0.1, h + 0.25, d + 0.1), 'nylon_naranja')]   # tapa
    cs += cierre(-w / 2 + 0.3, w / 2 - 0.3, h - 1.3, d + 0.1)
    for y in (1.6, 5.0):
        cs.append(C((-w / 2 - 0.02, y, d), (w / 2 + 0.02, y + 0.45, d + 0.08), 'reflejante'))
    cs += [C((-w / 2 + 0.2, h + 0.25, 1.0), (w / 2 - 0.2, h + 0.35, d - 1.0), 'plastico')]
    return cs, h, 'nylon_negro', 16.2


def policiaca():
    """Bolsa de lona tipo maleta (cilindro acostado), azul marino, con asas, cierre y parche reflejante."""
    r, L = 2.6, 5.2
    cs = rollo_x(-L, L, r, r, r, 'lona_marino')[:2]
    cs += [C((-L - 0.3, 0.5, 0.5), (-L, 2 * r - 0.5, 2 * r - 0.5), 'nylon_negro'), C((L, 0.5, 0.5), (L + 0.3, 2 * r - 0.5, 2 * r - 0.5), 'nylon_negro')]   # tapas
    cs += cierre(-L + 0.6, L - 0.6, 2 * r - 0.05, r - 0.1)
    for x in (-2.2, 1.4):   # asas
        cs += [C((x, 2 * r, r - 0.4), (x + 0.8, 2 * r + 1.2, r + 0.4), 'correa'), C((x, 2 * r + 0.9, r - 0.4), (x + 0.8 + 0.8 - 0.8, 2 * r + 1.2, r + 0.4), 'correa')]
    cs += [C((-1.8, 2 * r + 0.9, r - 0.35), (2.2, 2 * r + 1.3, r + 0.35), 'correa')]
    cs += [C((-2.4, 1.4, 2 * r - 0.05), (2.4, 3.2, 2 * r + 0.05), 'reflejante'), C((-2.1, 1.8, 2 * r + 0.05), (2.1, 2.8, 2 * r + 0.1), 'nylon_negro')]   # parche
    cs += [C((-L + 0.2, r - 0.6, 2 * r - 0.1), (-L + 0.9, r + 0.6, 2 * r + 0.15), 'hierro'), C((L - 0.9, r - 0.6, 2 * r - 0.1), (L - 0.2, r + 0.6, 2 * r + 0.15), 'hierro')]   # argollas
    return cs, 2 * r, 'correa', 15.5


def militar_grande():
    """Mochila militar grande (de las «chonchas»): verde olivo, bolsas por fuera, armazón, colchoneta abajo y cantimplora."""
    w, h, d = 9, 12.5, 5.5
    cs = cuerpo(w, h, d, 'lona_verde') + armazon(w, h, d, 'fierro_negro') + tapa(w, h, d, 'lona_verde', 0.3) + hebillas(w, h, d, 0.3, 'correa', 'fierro_negro')
    cs += [C((-w / 2 + 0.5, h - 0.4, 2.4), (w / 2 - 0.5, h + 2.0, d - 0.3), 'lona_verde')]   # se desborda arriba (detrás de la cabeza)
    for x in (-3.0, 0.0, 3.0):   # tres bolsas al frente con su solapa y hebilla
        cs += [C((x - 1.3, 0.8, d), (x + 1.3, 5.0, d + 1.4), 'lona_verde'), C((x - 1.4, 4.2, d), (x + 1.4, 5.3, d + 1.55), 'lona_oscura'),
               C((x - 0.3, 3.4, d + 1.4), (x + 0.3, 4.6, d + 1.65), 'fierro_negro')]
    cs += laterales(w, 1.0, 7.0, d, 1.5, 'lona_verde')
    cs += [C((w / 2 + 1.5, 1.5, d * 0.35), (w / 2 + 3.0, 5.0, d * 0.75), 'nylon_verde'), C((w / 2 + 1.9, 5.0, d * 0.45), (w / 2 + 2.6, 5.8, d * 0.65), 'nylon_negro')]   # cantimplora
    cs += rollo_x(-w / 2 - 0.3, w / 2 + 0.3, -2.2, d * 0.5, 1.5, 'hule')   # colchoneta enrollada bajo la charola
    for y in (2.2, 6.0, 9.5):
        cs += [C((-w / 2 - 0.05, y, 0.6), (-w / 2 + 0.05, y + 0.6, d - 0.6), 'correa'), C((w / 2 - 0.05, y, 0.6), (w / 2 + 0.05, y + 0.6, d - 0.6), 'correa')]
    return cs, h, 'lona_verde', 10.6


def hidratacion():
    """Delgada, con depósito de agua adentro (se asoma la boca y el tapón arriba) y manguera que sale por arriba."""
    w, h, d = 6, 8, 1.9
    cs = cuerpo(w, h, d, 'nylon_azul') + [C((-w / 2 + 0.3, 0.6, d), (w / 2 - 0.3, 5.0, d + 0.4), 'nylon_negro')]   # red elástica
    for y in (1.6, 3.0, 4.4):
        cs.append(C((-w / 2 + 0.3, y, d + 0.4), (w / 2 - 0.3, y + 0.15, d + 0.45), 'correa'))
    cs += cierre(-w / 2 + 0.4, w / 2 - 0.4, h - 0.3, d * 0.5)
    cs += [C((-1.2, h, 0.4), (1.2, h + 0.5, 1.5), 'plastico'), C((-0.6, h + 0.5, 0.6), (0.6, h + 0.9, 1.3), 'azul')]   # boca y tapón del depósito
    cs += [C((-w / 2 + 0.6, h - 0.2, 0.3), (-w / 2 + 1.0, h + 1.6, 0.7), 'hule')]                                       # salida de la manguera
    cs += [C((-w / 2 + 0.3, 6.0, d - 0.02), (w / 2 - 0.3, 6.3, d + 0.05), 'reflejante')]
    return cs, h, 'nylon_negro', 16.2


MOCHILAS = [
    ('bolsa_trapos', 'Bolsa de trapos', 6, 'A mano: 6 trapos + hilo', bolsa_trapos),
    ('huacal', 'Huacal de carga', 9, 'Banco de carpintero: palos, tablas y cuerda. Lleva bloques y cosas grandes', huacal),
    ('morral', 'Morral de mezclilla', 9, 'Costura: retales de mezclilla + hilo. Va cruzado, al costado', morral),
    ('hidratacion', 'Mochila de hidratación', 6, 'Depósito de agua (2 L, ~8 tragos) con manguera al tirante: bebes con una tecla sin abrirla. Se rellena con agua; si no está purificada te puede enfermar (Tough As Nails). Tiendas de deporte', hidratacion),
    ('escolar', 'Mochila escolar', 12, 'Botín: papelerías, escuelas, casas', escolar),
    ('lona', 'Mochila de lona', 15, 'Costura: retales de lona + correas de cuero', lona),
    ('cuero', 'Mochila de cuero', 18, 'Costura: cuero + hilo + hebillas. Aguanta más golpes', cuero),
    ('herramientas', 'Mochila de herramientas', 12, '+6 presillas solo para herramientas. Costura + máquina de coser; ferreterías', herramientas),
    ('medico', 'Mochila de primeros auxilios', 12, '+6 bolsillos solo para medicinas. Botín: hospitales, ambulancias', medico),
    ('termica', 'Mochila térmica', 12, 'La comida se echa a perder más lento (como hielera). Botín: restaurantes', termica),
    ('excursionista', 'Mochila de excursionista', 27, 'Armazón y saco de dormir. Máquina de coser; tiendas de deporte', excursionista),
    ('tactica', 'Mochila táctica', 27, '+4 bolsas solo para munición y cargadores. Bases militares, armerías', tactica),
    ('policiaca', 'Bolsa de lona policiaca', 21, '+3 solo para armas cortas y cargadores. Botín: comisarías y patrullas. Va cruzada a la espalda', policiaca),
    ('militar_grande', 'Mochila militar grande', 45, 'La más grande: 3 bolsas por fuera, armazón, colchoneta y cantimplora. Solo en bases militares (rara); muy pesada', militar_grande),
    ('montanismo', 'Mochila de montañismo', 36, 'La más grande; armazón de aluminio. Máquina de coser, nivel alto', montanismo),
]


# ------------------------------------------------------------------ personaje
def personaje():
    return [dict(c, res=2) for c in _personaje()]


def _personaje():
    cs = [C((4, 0, 6), (8, 12, 10), 'pantalon'), C((8, 0, 6), (12, 12, 10), 'pantalon'),
          C((3.9, 0, 5.6), (8, 1.6, 10.1), 'zapato'), C((8, 0, 5.6), (12.1, 1.6, 10.1), 'zapato'),
          C((4, 12, 6), (12, 24, 10), 'playera'),
          C((0, 18, 6), (4, 24, 10), 'playera'), C((0, 12, 6), (4, 18, 10), 'piel'),
          C((12, 18, 6), (16, 24, 10), 'playera'), C((12, 12, 6), (16, 18, 10), 'piel'),
          C((4, 24, 4), (12, 32, 12), 'piel'),
          C((3.8, 29.5, 3.8), (12.2, 32.3, 12.2), 'pelo'), C((3.8, 25.5, 11.0), (12.2, 32.3, 12.2), 'pelo'),
          C((5.2, 27.6, 3.9), (6.8, 28.6, 4.0), 'ojo'), C((9.2, 27.6, 3.9), (10.8, 28.6, 4.0), 'ojo'),
          C((5.8, 27.6, 3.85), (6.6, 28.6, 3.9), 'negro'), C((9.4, 27.6, 3.85), (10.2, 28.6, 3.9), 'negro')]
    return cs


def tirantes_puestos(m, y_ab):
    cs = []
    for x0 in (5.0, 9.8):
        cs += [C((x0, 23.6, 5.7), (x0 + 1.2, 24.35, 10.3), m),                  # sobre el hombro
               C((x0, 15.0, 5.6), (x0 + 1.2, 24.0, 6.0), m),                    # por el frente
               C((x0, 14.6, 5.5), (x0 + 1.2, 15.2, 6.1), 'nylon_negro')]                # hebilla de ajuste
    cs += [C((5.0, 19.0, 5.45), (11.0, 19.5, 5.6), m)]                          # correa de pecho
    return cs


def puesta(fn, ident):
    cs, h, m_tir, y_ab = fn()
    if ident == 'morral':   # cruzado: correa diagonal y bolsa al costado, a la altura de la cadera
        tir = [C((7.4, 9.0, 5.55), (8.6, 28.0, 5.95), m_tir, rot=('z', -45, (8, 18.5, 5.75))),
               C((7.4, 9.0, 10.05), (8.6, 28.0, 10.45), m_tir, rot=('z', -45, (8, 18.5, 10.25))),
               C((4.4, 23.6, 5.55), (5.8, 24.35, 10.45), m_tir)]
        return personaje() + tir + mover(cs, 11.0, y_ab, 10.0)
    if ident == 'policiaca':   # acostada a lo ancho de la espalda, con la correa cruzada
        tir = [C((7.4, 9.0, 5.55), (8.6, 28.0, 5.95), m_tir, rot=('z', 45, (8, 18.5, 5.75))),
               C((11.4, 23.6, 5.55), (12.0, 24.35, 10.45), m_tir)]
        return personaje() + tir + mover(cs, 8, y_ab, 10.0)
    if ident == 'hidratacion':   # la manguera sale por arriba, pasa sobre el hombro y baja por el tirante izquierdo
        mang = [C((5.4, 24.4, 5.8), (5.9, 24.9, 10.9), 'hule'), C((5.4, 20.0, 5.25), (5.9, 24.9, 5.75), 'hule'),
                C((5.3, 19.4, 5.1), (6.0, 20.1, 5.7), 'azul')]   # válvula de mordida
        return personaje() + tirantes_puestos(m_tir, y_ab) + mang + mover(cs, 8, y_ab, 10.0)
    if ident == 'huacal':
        tir = []
        for x0 in (5.0, 9.8):
            tir += [C((x0, 23.6, 5.7), (x0 + 1.0, 24.3, 10.3), 'cuerda'), C((x0, 15.0, 5.6), (x0 + 1.0, 24.0, 6.0), 'cuerda')]
        tir += [C((4.2, 30.0, 3.7), (11.8, 30.8, 4.0), 'correa_cafe')]      # mecapal en la frente
        return personaje() + tir + mover(cs, 8, y_ab, 10.0)
    z_es = 11.0 if ident in CON_ARMAZON else 10.0   # el armazón va entre la espalda y la mochila
    return personaje() + tirantes_puestos(m_tir, y_ab) + mover(cs, 8, y_ab, z_es)


def suelta(fn):
    cs, h, m_tir, _ = fn()
    cs = cs + tirantes_atras(8 if h > 9 else 7, h, m_tir)
    return mover(cs, 8, 8 - h / 2, 6.5)


# ------------------------------------------------------------------ retales
RETALES = [('trapo', 'Retal de tela (trapo)', 'trapo', 'A mano: cualquier ropa de tela'),
           ('mezclilla', 'Retal de mezclilla', 'mezclilla', 'Pantalones y chamarras de mezclilla (tijeras o cuchillo)'),
           ('lona', 'Retal de lona', 'lona', 'Ropa de trabajo, toldos, costales (tijeras o cuchillo)'),
           ('militar', 'Retal militar', 'camuflaje', 'Ropa militar (tijeras o cuchillo)'),
           ('nylon', 'Retal de nylon', 'nylon_naranja', 'Chamarras, impermeables, mochilas rotas (tijeras o cuchillo)'),
           ('cuero', 'Retal de cuero', 'cuero', 'Chamarras y ropa de cuero (cuchillo)')]


def retal(m):
    cs = []
    for i, (dx, dz, rot) in enumerate(((0, 0, 0), (0.5, 0.3, 22.5), (-0.3, -0.2, -22.5))):
        y = i * 0.55
        cs += [C((3 + dx, y, 6.2 + dz), (13 + dx, y + 0.5, 9.8 + dz), m, rot=('y', rot, (8, y, 8)) if rot else None)]
        for k in range(4):   # orillas deshilachadas
            z = 6.4 + dz + k * 0.9
            cs.append(C((2.5 + dx, y + 0.1, z), (3 + dx, y + 0.35, z + 0.35), m, rot=('y', rot, (8, y, 8)) if rot else None))
            cs.append(C((13 + dx, y + 0.1, z + 0.3), (13.4 + dx, y + 0.35, z + 0.6), m, rot=('y', rot, (8, y, 8)) if rot else None))
    return cs


# ------------------------------------------------------------------ mejoras (vistas sobre la militar grande)
MATERIALES.update({'fieltro': ((150, 150, 146), 'cuero', 0.08), 'bolsa_seca': ((236, 196, 40), 'liso', 0.05)})
MG = dict(w=9, h=12.5, d=5.5, y=10.6)
CON_ARMAZON = ('excursionista', 'montanismo', 'militar_grande')   # medidas de la militar grande y su altura puesta


def _rifle(x0, z0):
    return [C((x0, -1.0, z0), (x0 + 1.1, 3.0, z0 + 1.4), 'madera_oscura'),            # culata
            C((x0 + 0.2, 3.0, z0 + 0.3), (x0 + 0.9, 7.0, z0 + 1.1), 'fierro_negro'),   # cajón
            C((x0 + 0.35, 7.0, z0 + 0.45), (x0 + 0.75, 16.0, z0 + 0.85), 'fierro_negro'),   # cañón
            C((x0 + 0.25, 7.0, z0 + 0.35), (x0 + 0.85, 10.5, z0 + 0.95), 'madera_oscura'),  # guardamanos
            C((x0 - 0.1, 2.0, z0 - 0.1), (x0 + 1.2, 2.5, z0 + 1.5), 'correa'), C((x0 - 0.1, 9.0, z0 - 0.1), (x0 + 1.2, 9.5, z0 + 1.5), 'correa')]


def _mosqueton(x, y, z):
    return [C((x - 0.25, y, z), (x + 0.25, y + 1.2, z + 0.15), 'aluminio'), C((x - 0.25, y, z), (x + 0.25, y + 0.15, z + 0.6), 'aluminio')]


def mejora(n):
    """-> (cajas en coordenadas de la mochila, cajas en coordenadas del personaje, cambio de material o None)"""
    w, h, d = MG['w'], MG['h'], MG['d']
    L, G = [], []
    if n == 'bolsillos':
        for s_ in (-1, 1):
            x0, x1 = (-w / 2 - 1.4, -w / 2) if s_ < 0 else (w / 2, w / 2 + 1.4)
            L += [C((x0, 7.6, 1.2), (x1, 10.6, 4.4), 'lona_verde'), C((min(x0, x1) - 0.05, 10.0, 1.1), (max(x0, x1) + 0.05, 10.8, 4.5), 'lona_oscura')]
    elif n == 'molle':
        for x in (-2.0, 2.0):
            L += [C((x - 1.5, 6.0, d), (x + 1.5, 8.6, d + 1.3), 'lona_verde'), C((x - 1.6, 8.0, d), (x + 1.6, 8.9, d + 1.45), 'lona_oscura'),
                  C((x - 0.3, 7.4, d + 1.3), (x + 0.3, 8.3, d + 1.5), 'fierro_negro')]
    elif n == 'papeles':
        L += [C((-3, 9.2, d + 0.35), (3, 11.9, d + 0.6), 'lona_oscura'), C((-2.5, 11.9, d + 0.4), (2.0, 12.4, d + 0.55), 'papel')]
        L += cierre(-2.7, 2.7, 11.6, d + 0.6)
    elif n == 'termica':
        L += [C((-2.5, h + 0.4, d + 0.2), (2.5, h + 2.0, d + 1.3), 'aluminio'), C((-2.6, h + 1.6, d + 0.15), (2.6, h + 2.1, d + 1.35), 'nylon_negro')]
    elif n == 'correas':
        for x0 in (4.6, 9.6):
            G += [C((x0, 15.5, 5.1), (x0 + 1.8, 23.6, 5.7), 'nylon_negro')]
            for y in (17.0, 19.0, 21.0):
                G.append(C((x0 + 0.1, y, 5.05), (x0 + 1.7, y + 0.15, 5.1), 'correa'))
    elif n == 'cinturon':
        G += [C((3.6, 11.2, 5.3), (12.4, 13.0, 5.9), 'nylon_negro'), C((3.2, 11.2, 5.3), (3.8, 13.0, 10.6), 'nylon_negro'),
              C((12.2, 11.2, 5.3), (12.8, 13.0, 10.6), 'nylon_negro'), C((7.2, 11.4, 5.05), (8.8, 12.8, 5.35), 'fierro_negro'),
              C((3.0, 11.4, 6.6), (3.3, 12.8, 9.2), 'lona_verde'), C((12.7, 11.4, 6.6), (13.0, 12.8, 9.2), 'lona_verde')]   # almohadillas
    elif n == 'impermeable':
        L += [C((-3, h + 2.0, 2.6), (3, h + 3.0, 5.0), 'bolsa_seca'), C((-3.1, h + 2.6, 2.5), (3.1, h + 2.8, 5.1), 'negro')]   # bolsa seca que asoma
    elif n == 'fondo':
        L += [C((-w / 2 - 0.08, -0.05, -0.05), (w / 2 + 0.08, 1.4, d + 0.08), 'cuero_oscuro')]
        for x in (-3.5, -1.2, 1.2, 3.5): L.append(C((x - 0.2, 1.3, d + 0.05), (x + 0.2, 1.5, d + 0.12), 'cuerda'))
    elif n == 'candado':
        L += [C((-0.55, 8.3, d + 0.35), (0.55, 9.5, d + 0.85), 'laton'), C((-0.4, 9.5, d + 0.45), (-0.2, 10.2, d + 0.65), 'hierro'),
              C((0.2, 9.5, d + 0.45), (0.4, 10.2, d + 0.65), 'hierro'), C((-0.4, 10.0, d + 0.45), (0.4, 10.2, d + 0.65), 'hierro')]
    elif n == 'silencioso':
        L += [C((-w / 2 + 0.1, 8.55, d + 0.05), (w / 2 - 0.1, 8.85, d + 0.5), 'fieltro'), C((-w / 2 - 0.05, h - 0.5, 0.4), (w / 2 + 0.05, h - 0.2, d - 0.3), 'fieltro')]
    elif n == 'camuflaje':
        return [], [], {'lona_verde': 'camuflaje', 'lona_oscura': 'camuflaje'}
    elif n == 'reflejantes':
        L += [C((-w / 2 - 0.13, 10.4, d + 0.35), (w / 2 + 0.13, 10.8, d + 0.42), 'reflejante'), C((-w / 2 - 0.13, 6.0, d - 0.02), (w / 2 + 0.13, 6.4, d + 0.05), 'reflejante'),
              C((-w / 2 + 0.6, h + 1.2, d - 0.32), (w / 2 - 0.6, h + 1.6, d - 0.25), 'reflejante')]
    elif n == 'rapido':
        G += [C((10.0, 16.6, 4.5), (11.8, 20.0, 5.6), 'lona_verde'), C((9.9, 19.4, 4.4), (11.9, 20.3, 5.65), 'lona_oscura'), C((10.6, 18.6, 4.3), (11.2, 19.5, 4.5), 'fierro_negro')]
    elif n == 'portaarma':
        L += _rifle(-w / 2 - 2.6, 1.6)
    elif n == 'mosquetones':
        L += _mosqueton(w / 2 + 0.3, 9.6, 2.0) + [C((w / 2 + 0.4, 6.2, 2.0), (w / 2 + 0.8, 9.6, 2.4), 'madera'), C((w / 2 + 0.2, 6.0, 1.6), (w / 2 + 1.0, 7.4, 3.4), 'hierro')]   # hachita
        L += _mosqueton(-w / 2 - 0.3, 9.6, 3.0) + [C((-w / 2 - 1.8, 7.6, 2.4), (-w / 2 - 0.4, 9.4, 3.8), 'hojalata'), C((-w / 2 - 0.5, 8.2, 2.9), (-w / 2 - 0.2, 9.0, 3.3), 'hojalata')]   # taza
    elif n == 'cantimplora':
        L += [C((-w / 2 - 3.0, 1.5, d * 0.35), (-w / 2 - 1.5, 5.0, d * 0.75), 'lona_verde'), C((-w / 2 - 2.6, 5.0, d * 0.45), (-w / 2 - 1.9, 5.8, d * 0.65), 'nylon_negro'),
              C((-w / 2 - 1.6, 2.5, d * 0.4), (-w / 2 - 1.5, 4.0, d * 0.7), 'correa')]
    elif n == 'linterna':
        G += [C((4.9, 20.4, 4.8), (6.3, 22.0, 5.6), 'fierro_negro'), C((5.1, 20.6, 4.7), (6.1, 21.8, 4.8), 'llama'), C((4.7, 21.0, 5.0), (6.5, 21.4, 5.65), 'correa')]
    elif n == 'doble_fondo':
        L += cierre(-w / 2 + 0.5, w / 2 - 0.5, 0.45, d + 0.0) + [C((-w / 2 + 0.3, 0.2, d), (w / 2 - 0.3, 0.9, d + 0.08), 'lona_oscura')]
    return L, G, None


MEJORAS = [('correas', 'Correas acolchadas (−15 % de peso; no ocupa espacio)'), ('cinturon', 'Cinturón de cadera (−25 % de peso; no ocupa espacio)'),
           ('armazon', 'Armazón de aluminio (−35 % de peso; esta ya lo trae de fábrica)'),
           ('bolsillos', 'Bolsillos extra (+3 espacios)'), ('molle', 'Bolsas MOLLE (+2 cada una, hasta 2)'),
           ('papeles', 'Compartimento de papeles (+4 solo papel)'), ('termica', 'Bolsa térmica (4 espacios como hielera)'),
           ('impermeable', 'Forro impermeable (bolsa seca adentro)'), ('fondo', 'Fondo reforzado de cuero (se gasta la mitad)'),
           ('candado', 'Candado'), ('silencioso', 'Forro silencioso (fieltro)'), ('camuflaje', 'Funda de camuflaje'),
           ('reflejantes', 'Tiras reflejantes'), ('rapido', 'Bolsa de acceso rápido (3 con tecla)'), ('portaarma', 'Portaarma lateral'),
           ('mosquetones', 'Mosquetones (2 herramientas por fuera)'), ('cantimplora', 'Portacantimplora'),
           ('linterna', 'Linterna en el tirante'), ('doble_fondo', 'Doble fondo (2 ocultos)')]
VARIAS = ['correas', 'cinturon', 'impermeable', 'candado', 'reflejantes', 'rapido', 'mosquetones', 'cantimplora', 'linterna', 'papeles']


def militar_con(mejoras, puesta_=True):
    cs, h, m_tir, y_ab = militar_grande()
    glob = []
    for n in mejoras:
        L, G, cambio = mejora(n)
        cs = cs + L
        glob += G
        if cambio: cs = [dict(c, m=cambio.get(c['m'], c['m'])) for c in cs]
    if not puesta_:
        return mover(cs + tirantes_atras(9, h, m_tir), 8, 8 - h / 2, 6.5)
    return personaje() + tirantes_puestos(m_tir, y_ab) + glob + mover(cs, 8, y_ab, 11.0)


# ------------------------------------------------------------------ vistas
D_PISO = {'gui': {'rotation': [35, 210, 0], 'translation': [0, 1, 0], 'scale': [0.9, 0.9, 0.9]}}
D_MOCH = {'gui': {'rotation': [12, 160, 0], 'translation': [0, 0, 0], 'scale': [1.0, 1.0, 1.0]}}
D_PJ = {'gui': {'rotation': [10, 150, 0], 'translation': [0, -4, 0], 'scale': [0.5, 0.5, 0.5]}}


def grupos():
    g = [('Retales', [(f'retal_{i}', f'{n} — {o}', retal(m), D_PISO) for i, n, m, o in RETALES])]
    g.append(('Mochilas (objeto)', [(f'mochila_{i}', f'{n}: {e} espacios — {o}', suelta(fn), D_MOCH) for i, n, e, o, fn in MOCHILAS]))
    g.insert(0, ('Mejoras en la militar grande', [('mg_base', 'Militar grande sin mejoras', militar_con([]), D_PJ)] +
              [(f'mg_{i}', t, militar_con([i]) if i != 'armazon' else militar_con([]), D_PJ) for i, t in MEJORAS] +
              [('mg_armazon_suelto', 'Armazón (pieza suelta)', mover(armazon(9, 12.5, 5.5, 'fierro_negro') + [C((-3.4, 2, -1.3), (-2.2, 12, -0.9), 'lona_verde'), C((2.2, 2, -1.3), (3.4, 12, -0.9), 'lona_verde')], 8, 4.5, 6), D_MOCH),
               ('mg_varias', 'Con varias a la vez', militar_con(VARIAS), D_PJ), ('mg_varias_suelta', 'Con varias, suelta', militar_con(VARIAS, False), D_MOCH)]))
    g.append(('Mochilas puestas', [(f'puesta_{i}', f'{n} puesta ({e} espacios)', puesta(fn, i), D_PJ) for i, n, e, o, fn in MOCHILAS]))
    return g


def modelos(que=('retales', 'mochilas')):
    n = 0
    if 'retales' in que:   # el de tela es el trapo (ya tiene su modelo)
        for i, _, m, _ in RETALES:
            if i == 'trapo': continue
            escribir_modelo(f'retal_{i}', retal(m), D_PISO, 'moch3d'); n += 1
    if 'mochilas' in que:
        modelos_mochilas(); n += len(MOCHILAS) * 2
    if 'mejoras' in que:
        n += modelos_mejoras() + modelos_mejoras2()
    if 'bultos' in que:
        escribir_modelo('bolsa_plastico', bolsa_plastico(), D_PISO, 'moch3d')
        escribir_modelo('sabana', sabana(), D_PISO, 'moch3d')
        escribir_modelo('bulto_bolsa', bulto_bolsa(), D_MOCH_MOD, 'moch3d')
        escribir_modelo('bulto_sabana', bulto_sabana(), D_MOCH_MOD, 'moch3d')
        escribir_modelo('pilas', pilas(), D_PISO, 'moch3d')
        n += 5
    print(n, 'modelos')


D_MOCH_MOD = dict(D_MOCH, **{
    'thirdperson_righthand': {'rotation': [0, 180, 0], 'translation': [0, 1.5, 1.5], 'scale': [0.55, 0.55, 0.55]},
    'thirdperson_lefthand': {'rotation': [0, 180, 0], 'translation': [0, 1.5, 1.5], 'scale': [0.55, 0.55, 0.55]},
    'firstperson_righthand': {'rotation': [0, 200, 0], 'translation': [1, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    'firstperson_lefthand': {'rotation': [0, 160, 0], 'translation': [1, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [0.8, 0.8, 0.8]}})


def a_cuerpo(cs):
    """Coordenadas del personaje del visor -> modelo sobre la parte 'body' (el renderer escala -1, -1, 1):
    M = (16 - x, y - 16, z); al voltear x se invierten los giros en 'y' y 'z'."""
    out = []
    for c in cs:
        xa, xb = sorted((16 - c['a'][0], 16 - c['b'][0]))
        r = None
        if c['r']:
            ax, ang, o = c['r']
            r = (ax, ang if ax == 'x' else -ang, (16 - o[0], o[1] - 16, o[2]))
        out.append(dict(c, a=[xa, c['a'][1] - 16, c['a'][2]], b=[xb, c['b'][1] - 16, c['b'][2]], r=r))
    return out


def modelos_mochilas():
    """Por mochila: models/item/mochila_<id> (objeto), item/mochila/<id>_puesta (sobre el cuerpo, Curios)
    e item/mochila/<id>_piso (en el suelo, misma textura que el objeto, con la base en y=0)."""
    import json
    from real3d_core import A
    base = len(personaje())
    for i, _, _, _, fn in MOCHILAS:
        escribir_modelo(f'mochila_{i}', suelta(fn), D_MOCH_MOD, 'moch3d')
        escribir_modelo(f'mochila/{i}_puesta', a_cuerpo(puesta(fn, i)[base:]), None, 'moch3d')
        pm = os.path.join(A, 'models', 'item', f'mochila_{i}.json')
        m = json.load(open(pm, encoding='utf-8'))
        dy = -min(e['from'][1] for e in m['elements'])
        for e in m['elements']:
            e['from'][1] = round(e['from'][1] + dy, 4); e['to'][1] = round(e['to'][1] + dy, 4)
            if 'rotation' in e: e['rotation']['origin'][1] = round(e['rotation']['origin'][1] + dy, 4)
        m.pop('display', None)
        with open(os.path.join(A, 'models', 'item', 'mochila', f'{i}_piso.json'), 'w', encoding='utf-8') as fh:
            json.dump(m, fh, indent=1)


# ------------------------------------------------------------------ 5.13.3 (propuesta): bolsa, sábana y bultos
MATERIALES.update({'plastico_negro': ((30, 31, 35), 'liso', 0.07), 'plastico_brillo': ((92, 94, 102), 'liso', 0.05),
                   'sabana': ((236, 234, 226), 'cuero', 0.05), 'sabana_sombra': ((196, 194, 186), 'cuero', 0.05),
                   'sabana_orilla': ((214, 212, 204), 'cuerda', 0.05)})


def _bulto_cuerpo(m, sombra):
    """Bulto redondeado y abultado (lo de adentro hace bolas)."""
    cs = [C((2.0, 0.4, 2.6), (14.0, 9.4, 13.4), m), C((2.6, 0.0, 3.2), (13.4, 10.0, 12.8), m),
          C((2.4, 0.7, 2.2), (13.6, 9.0, 13.8), m), C((3.4, 0.6, 3.4), (12.6, 9.6, 12.6), m, rot=('y', 22.5, (8, 5, 8))),
          C((1.6, 2.0, 4.0), (3.0, 7.0, 9.5), m), C((12.8, 1.5, 6.0), (14.4, 6.5, 11.5), m),   # bolas de lo de adentro
          C((5.0, 1.2, 1.6), (10.5, 6.0, 2.6), m), C((6.0, 2.5, 13.4), (12.0, 8.0, 14.4), m)]
    for x0, z0, rot in ((4.2, 13.6, 0), (10.4, 1.9, 0)):   # pliegues
        cs.append(C((x0, 1.5, z0), (x0 + 0.35, 8.8, z0 + 0.35), sombra))
    return cs


def bulto_bolsa():
    m = 'plastico_negro'
    cs = _bulto_cuerpo(m, 'plastico_brillo')
    cs += [C((6.4, 9.8, 6.4), (9.6, 11.6, 9.6), m),                                            # cuello fruncido
           C((6.8, 11.4, 6.6), (9.2, 12.9, 9.4), m),                                           # nudo
           C((4.4, 11.8, 7.2), (7.4, 12.4, 8.8), m, rot=('z', 22.5, (7.2, 12.1, 8))),          # orejas del nudo
           C((8.6, 11.8, 7.2), (11.6, 12.4, 8.8), m, rot=('z', -22.5, (8.8, 12.1, 8))),
           C((3.2, 3.0, 13.82), (3.6, 8.4, 13.9), 'plastico_brillo'), C((9.5, 2.0, 13.82), (9.8, 6.5, 13.9), 'plastico_brillo'),
           C((13.62, 2.5, 4.5), (13.7, 7.5, 4.8), 'plastico_brillo')]                          # brillos
    cs += [C((13.4, 0.8, 7.0), (15.0, 1.6, 8.2), 'correa'), C((14.6, 0.2, 7.0), (15.2, 1.6, 8.2), 'correa')]   # tirante que asoma
    return cs


def bulto_sabana():
    m = 'sabana'
    cs = _bulto_cuerpo(m, 'sabana_sombra')
    cs += [C((6.2, 9.8, 6.2), (9.8, 11.2, 9.8), m), C((6.6, 11.0, 6.6), (9.4, 12.6, 9.4), 'sabana_sombra'),   # cuello y nudo
           C((8.6, 12.0, 7.3), (12.4, 12.6, 8.7), 'sabana_orilla', rot=('z', -22.5, (8.6, 12.3, 8))),           # 4 puntas
           C((3.6, 12.0, 7.3), (7.4, 12.6, 8.7), 'sabana_orilla', rot=('z', 22.5, (7.4, 12.3, 8))),
           C((7.3, 12.0, 8.6), (8.7, 12.6, 12.0), 'sabana_orilla', rot=('x', 22.5, (8, 12.3, 8.6))),
           C((7.3, 12.0, 4.0), (8.7, 12.6, 7.4), 'sabana_orilla', rot=('x', -22.5, (8, 12.3, 7.4)))]
    for x in (4.0, 8.0, 12.0):                                                                  # pliegues que bajan del nudo
        cs.append(C((x - 0.2, 4.0, 13.8), (x + 0.2, 9.4, 14.0), 'sabana_sombra'))
        cs.append(C((x - 0.2, 4.0, 2.0), (x + 0.2, 9.4, 2.2), 'sabana_sombra'))
    cs += [C((1.6, 0.6, 8.0), (2.4, 3.2, 9.0), 'correa_cafe')]                                  # tirante que asoma
    return cs


def bolsa_plastico():
    m = 'plastico_negro'
    return [C((4.0, 0.0, 4.5), (12.0, 0.7, 11.5), m), C((4.3, 0.7, 4.8), (11.7, 1.1, 11.2), m),          # doblada
            C((4.2, 1.1, 7.8), (11.8, 1.2, 8.2), 'plastico_brillo'),                                         # doblez
            C((5.5, 0.5, 11.5), (7.0, 0.9, 13.0), m), C((9.0, 0.5, 11.5), (10.5, 0.9, 13.0), m),               # asas
            C((5.0, 1.12, 5.4), (8.5, 1.18, 5.8), 'plastico_brillo')]


def sabana():
    cs = []
    for i, (dx, m) in enumerate(((0, 'sabana'), (0.25, 'sabana'), (-0.15, 'sabana'))):
        y = i * 1.1
        cs += [C((3.0 + dx, y, 4.0), (13.0 + dx, y + 1.05, 12.0), m),
               C((3.0 + dx, y + 0.45, 3.9), (13.0 + dx, y + 0.6, 4.0), 'sabana_sombra')]              # orilla doblada
    cs += [C((12.95, 0, 4.4), (13.4, 3.3, 11.6), 'sabana_orilla')]                                     # costado doblado
    return cs


def pilas():
    """Dos pilas AA acostadas (5.13.5)."""
    cs = []
    for i, z in enumerate((6.2, 8.4)):
        cs += [C((3.5, 0, z), (10.5, 2.0, z + 2.0), 'negro'), C((10.5, 0, z), (12.0, 2.0, z + 2.0), 'cobre'),
               C((12.0, 0.6, z + 0.6), (12.6, 1.4, z + 1.4), 'hierro'), C((3.0, 0.3, z + 0.3), (3.5, 1.7, z + 1.7), 'hierro'),
               C((5.0, 2.0, z + 0.6), (9.0, 2.05, z + 1.4), 'cobre')]
    return cs


def en_brazos(cs):
    """El bulto cargado al frente, a la altura del pecho (en el juego los brazos lo abrazan)."""
    return personaje() + mover([dict(c) for c in cs], 0, 11.5, -10.5)


def grupos_bultos():
    return [('Bolsa, sábana y bultos (5.13.3, propuesta)', [
        ('bolsa_plastico', 'Bolsa de plástico negra (doblada)', bolsa_plastico(), D_PISO),
        ('sabana', 'Sábana blanca (doblada)', sabana(), D_PISO),
        ('bulto_bolsa', 'Bulto: mochila rota envuelta en bolsa negra', bulto_bolsa(), D_MOCH),
        ('bulto_sabana', 'Bulto: mochila rota envuelta en sábana', bulto_sabana(), D_MOCH),
        ('pj_bulto_bolsa', 'Cargando el bulto de bolsa (al frente)', en_brazos(bulto_bolsa()), D_PJ),
        ('pj_bulto_sabana', 'Cargando el bulto de sábana (al frente)', en_brazos(bulto_sabana()), D_PJ)])]


def encuadrar(cs, lado=14.0):
    """Escala y centra unas cajas para que quepan en un ícono (lado máximo en px)."""
    lo = [min(min(c['a'][k], c['b'][k]) for c in cs) for k in range(3)]
    hi = [max(max(c['a'][k], c['b'][k]) for c in cs) for k in range(3)]
    f = min(1.0, lado / max(hi[k] - lo[k] for k in range(3)))
    cen = [(lo[k] + hi[k]) / 2 for k in range(3)]
    t = lambda v: [round(8 + (v[k] - cen[k]) * f, 4) for k in range(3)]
    return [dict(c, a=t(c['a']), b=t(c['b']), r=(c['r'][0], c['r'][1], tuple(t(c['r'][2]))) if c['r'] else None) for c in cs]


# Mejoras que se ven sobre la mochila puesta (5.13.2: las de peso)
MEJORAS_MOD = {'correas': 'correas_acolchadas', 'cinturon': 'cinturon_cadera', 'armazon': 'armazon_aluminio'}


# 5.13.4: el resto de las mejoras (clave -> id del objeto)
MEJORAS_ITEM = {'bolsillos': 'bolsillos_extra', 'molle': 'bolsa_molle', 'papeles': 'compartimento_papeles', 'termica': 'bolsa_termica',
                'impermeable': 'forro_impermeable', 'fondo': 'fondo_reforzado', 'candado': 'candado_mochila',
                'silencioso': 'forro_silencioso', 'camuflaje': 'funda_camuflaje', 'reflejantes': 'tiras_reflejantes',
                'rapido': 'bolsa_rapida', 'portaarma': 'portaarma', 'mosquetones': 'mosquetones', 'cantimplora': 'portacantimplora',
                'linterna': 'linterna_tirante', 'doble_fondo': 'doble_fondo'}
LOCALES = ['bolsillos', 'molle', 'papeles', 'termica', 'impermeable', 'fondo', 'candado', 'silencioso', 'reflejantes',
           'portaarma', 'mosquetones', 'cantimplora', 'doble_fondo']
SOLO_MOLLE = ('tactica', 'militar_grande', 'policiaca')
TELAS = ('lona', 'nylon', 'mezclilla', 'trapo', 'camuflaje', 'cuero', 'playera')


def _medidas(fn):
    cs, h, _, y_ab = fn()
    xs = [v for c in cs for v in (c['a'][0], c['b'][0])]
    zs = [v for c in cs for v in (c['a'][2], c['b'][2])]
    return max(xs) - min(xs), h, max(zs), y_ab


def modelos_mejoras2():
    """Íconos de las 16 mejoras y lo que se ve de cada una sobre cada mochila puesta:
    item/mochila/<mochila>_m_<clave> (locales, según el tamaño de la mochila), item/mochila/mej_<clave> (rápida y linterna,
    sobre el cuerpo) e item/mochila/<mochila>_camo (la mochila puesta con funda de camuflaje)."""
    global MG
    n = 0
    base_mg = dict(MG)
    for k, item in MEJORAS_ITEM.items():
        if k == 'camuflaje':
            cs = retal('camuflaje')
        else:
            L, G, _ = mejora(k)
            cs = L or G
        escribir_modelo(item, encuadrar(cs), D_PISO, 'moch3d'); n += 1
    for k in ('rapido', 'linterna'):
        _, G, _ = mejora(k)
        escribir_modelo(f'mochila/mej_{k}', a_cuerpo(G), None, 'moch3d'); n += 1
    pj = len(personaje())
    for i, _, _, _, fn in MOCHILAS:
        if i == 'bolsa_trapos': continue
        w, h, d, y_ab = _medidas(fn)
        MG.update(w=w, h=h, d=d)
        x0 = 11.0 if i == 'morral' else 8.0
        z0 = 11.0 if i in CON_ARMAZON else 10.0
        for k in LOCALES:
            if k == 'molle' and i not in SOLO_MOLLE: continue
            L, _, _ = mejora(k)
            escribir_modelo(f'mochila/{i}_m_{k}', a_cuerpo(mover(L, x0, y_ab, z0)), None, 'moch3d'); n += 1
        camo = [dict(c, m='camuflaje') if any(c['m'].startswith(t) for t in TELAS) else c for c in puesta(fn, i)[pj:]]
        escribir_modelo(f'mochila/{i}_camo', a_cuerpo(camo), None, 'moch3d'); n += 1
    MG.clear(); MG.update(base_mg)
    return n


def modelos_mejoras():
    """Íconos de las mejoras (models/item/<id>) y lo que se dibuja encima de la mochila puesta:
    item/mochila/mej_<n> (correas y cinturón, sobre el cuerpo) e item/mochila/<mochila>_armazon (armazón según su tamaño)."""
    n = 0
    for k in ('correas', 'cinturon'):
        _, G, _ = mejora(k)
        escribir_modelo(f'mochila/mej_{k}', a_cuerpo(G), None, 'moch3d'); n += 1
        escribir_modelo(MEJORAS_MOD[k], encuadrar(G), D_PISO, 'moch3d'); n += 1
    escribir_modelo('armazon_aluminio', encuadrar(armazon(9, 12.5, 5.5, 'aluminio')), D_MOCH, 'moch3d'); n += 1
    for i, _, _, _, fn in MOCHILAS:
        if i in CON_ARMAZON: continue
        cs, h, _, y_ab = fn()
        xs = [v for c in cs for v in (c['a'][0], c['b'][0])]
        zs = [v for c in cs for v in (c['a'][2], c['b'][2])]
        w, d = max(xs) - min(xs), max(zs)
        escribir_modelo(f'mochila/{i}_armazon', a_cuerpo(mover(armazon(w, h, d, 'aluminio'), 8, y_ab, 10.9)), None, 'moch3d'); n += 1
    return n


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] == 'modelos':
        modelos(tuple(sys.argv[2:]) or ('retales', 'mochilas', 'mejoras', 'bultos'))
        sys.exit()
    if len(sys.argv) > 1 and sys.argv[1] == 'bultos':
        sal = sys.argv[2] if len(sys.argv) > 2 else 'bultos.html'
        print(vista_html(grupos_bultos(), sal, 'Mochila rota: bolsa, sábana y bultos (propuesta 5.13.3)',
                         'Propuesta: nada está en el mod. Gira el modelo. En el juego los brazos abrazan el bulto.'), 'piezas ->', sal)
        sys.exit()
    if len(sys.argv) > 1 and sys.argv[1] == 'mejoras':   # visor aparte, solo las mejoras (más ligero para el celular)
        sal = sys.argv[2] if len(sys.argv) > 2 else 'mejoras_mochila.html'
        g = [x for x in grupos() if x[0].startswith('Mejoras')]
        print(vista_html(g, sal, 'Mejoras de mochila (militar grande)', 'Propuesta: nada está en el mod. Gira el modelo para ver lo que va al frente.'), 'piezas ->', sal)
        sys.exit()
    sal = sys.argv[2] if len(sys.argv) > 2 else 'mochilas3d.html'
    nota = ('Propuesta: nada está en el mod. Espacios: un cofre tiene 27; el inventario del jugador, 36. '
            'Las mochilas puestas se ven por la espalda (gira el modelo para ver los tirantes al frente).')
    print(vista_html(grupos(), sal, 'Mochilas y retales (propuesta)', nota), 'piezas ->', sal)

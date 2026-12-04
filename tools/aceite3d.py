"""Aceite y biodiésel (5.15.3a) en 3D realista (núcleo: tools/real3d_core.py; diseño en docs/PROPUESTA_ENERGIA.md).
Uso:
  python3 tools/aceite3d.py mod   -> al mod: botellas (aceite, aceite usado, biodiésel, glicerina), garrafa de biodiésel,
                                     prensa de tornillo (bloque, manivela que gira y objeto), recetas, etiqueta, botín e idiomas;
                                     5.15.3b: rueda hidráulica (soportes, rueda que gira, alternador) y molino de aceite de piedras
"""
import os, sys, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from real3d_core import caja as C, MATERIALES, escribir_modelo, A, girar
import generador3d as G

MATERIALES.update({
    'aceite_dorado': ((214, 168, 40), 'liso', 0.04), 'aceite_usado': ((96, 62, 24), 'liso', 0.06),
    'biodiesel_ambar': ((232, 196, 72), 'liso', 0.03), 'glicerina': ((232, 226, 206), 'liso', 0.03),
    'vidrio_botella': ((206, 226, 222), 'vidrio', 0.03), 'corcho': ((176, 132, 86), 'piedra', 0.08),
    'pulpa': ((120, 96, 52), 'piedra', 0.16), 'mancha_aceite': ((70, 52, 26), 'piedra', 0.10),
})
D_OBJ = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]},
         'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.4, 0.4, 0.4]},
         'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [0.7, 0.7, 0.7]},
         'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
         'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
         'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]}}
D_BLOQUE = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
            'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
            'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]}}


def redondo_y(cx, cz, r, y0, y1, m, ancho=0.52):
    """Cilindro de pie sin giros (como en lotes234_3d)."""
    k, a = r * 0.8, r * ancho
    return [C((cx - k, y0, cz - k), (cx + k, y1, cz + k), m), C((cx - r, y0, cz - a), (cx + r, y1, cz + a), m),
            C((cx - a, y0, cz - r), (cx + a, y1, cz + r), m)]


def botella(liquido, nivel=8.6, etiqueta=None, turbio=False):
    """Botella de vidrio de 1 L (translúcida): el líquido se ve por dentro; cuello, corcho y etiqueta de papel."""
    cs = redondo_y(8, 8, 2.5, 0.3, nivel, liquido)
    if turbio: cs += redondo_y(8, 8, 2.55, 0.3, 1.3, 'mancha_aceite')
    cs += redondo_y(8, 8, 2.9, 0.0, 9.4, 'vidrio') + redondo_y(8, 8, 2.0, 9.4, 10.4, 'vidrio')
    cs += redondo_y(8, 8, 1.1, 10.4, 13.0, 'vidrio') + redondo_y(8, 8, 1.3, 12.6, 13.2, 'vidrio')
    cs += redondo_y(8, 8, 0.9, 13.2, 14.6, 'corcho')
    if etiqueta: cs += [C((5.4, 3.0, 10.9), (10.6, 7.0, 10.95), etiqueta), C((5.4, 3.6, 10.95), (10.6, 4.0, 11.0), 'blanco')]
    return cs


def prensa_fija():
    """Prensa de tornillo de madera: base, bandeja de lámina con pico al frente (norte), dos postes, travesaño con tuerca,
    plato de presión y pasta debajo."""
    cs = [C((1, 0, 1), (15, 1.6, 15), 'madera_oscura'), C((2, 1.6, 2), (14, 2.0, 14), 'madera')]
    cs += [C((3, 2.0, 3), (13, 4.2, 13), 'hierro'), C((3.6, 3.6, 3.6), (12.4, 3.9, 12.4), 'aceite_dorado'),      # bandeja
           C((7, 2.6, 1.2), (9, 3.6, 3), 'hierro'), C((7.4, 3.0, 1.2), (8.6, 3.5, 3), 'aceite_dorado')]           # pico
    for x0 in (1.2, 12.8):
        cs += [C((x0, 1.6, 6.6), (x0 + 2, 15.4, 9.4), 'madera'), C((x0 - 0.2, 1.6, 6.4), (x0 + 2.2, 3.0, 9.6), 'madera_oscura')]
    cs += [C((1, 12.8, 6.2), (15, 15.6, 9.8), 'madera_oscura'),                                                     # travesaño
           C((6.6, 15.6, 6.6), (9.4, 16.4, 9.4), 'fierro_negro'),                                                   # tuerca
           C((4.0, 6.6, 4.0), (12.0, 7.6, 12.0), 'hierro'), C((4.6, 4.2, 4.6), (11.4, 6.6, 11.4), 'pulpa')]        # plato y pasta
    for x, z in ((1.6, 7.4), (14.4, 7.4)): cs.append(C((x - 0.3, 14.0, z - 0.3), (x + 0.3, 14.6, z + 0.3), 'acero_filo'))
    return cs


def prensa_manivela():
    """Tornillo y manivela (giran en el eje 8, *, 8)."""
    cs = [C((7.4, 7.6, 7.4), (8.6, 18.2, 8.6), 'acero')]
    for k in range(6): cs.append(C((7.2, 9.0 + k * 1.4, 7.2), (8.8, 9.4 + k * 1.4, 8.8), 'acero_filo'))           # rosca
    cs += [C((6.8, 18.2, 6.8), (9.2, 19.2, 9.2), 'fierro_negro'),
           C((1.6, 18.4, 7.6), (14.4, 19.0, 8.4), 'hierro'),                                                        # barra
           C((0.8, 18.0, 7.2), (1.8, 19.4, 8.8), 'madera'), C((14.2, 18.0, 7.2), (15.2, 19.4, 8.8), 'madera')]     # perillas
    return cs


# ------------------------------------------------------------------ 5.15.3b: rueda hidráulica y molino de piedras
R = 20   # radio de la rueda (px); eje en (8, 8, 8), a lo largo de x; la rueda en el plano y-z


def rueda_giro():
    """Rueda de madera: llanta octagonal (8 tablas), 8 paletas, rayos dobles, cubo de fierro y eje."""
    m = R * 0.414
    aro = [C((4, 8 + R - 2, 8 - m), (12, 8 + R, 8 + m), 'madera'), C((4, 8 - R, 8 - m), (12, 8 - R + 2, 8 + m), 'madera'),
           C((4, 8 - m, 8 + R - 2), (12, 8 + m, 8 + R), 'madera'), C((4, 8 - m, 8 - R), (12, 8 + m, 8 - R + 2), 'madera')]
    pal = [C((3.4, 8 + R - 1, 7.3), (12.6, 8 + R + 3, 8.7), 'madera_clara'), C((3.4, 8 - R - 3, 7.3), (12.6, 8 - R + 1, 8.7), 'madera_clara'),
           C((3.4, 7.3, 8 + R - 1), (12.6, 8.7, 8 + R + 3), 'madera_clara'), C((3.4, 7.3, 8 - R - 3), (12.6, 8.7, 8 - R + 1), 'madera_clara')]
    ray = []
    for x0 in (4.6, 10.4):
        ray += [C((x0, 8 - R + 1, 7.3), (x0 + 1, 8 + R - 1, 8.7), 'madera_oscura'), C((x0, 7.3, 8 - R + 1), (x0 + 1, 8.7, 8 + R - 1), 'madera_oscura')]
    cs = aro + pal + ray
    cs += girar(aro + pal + ray, ('x', 45, (8, 8, 8)))
    cs += [C((3, 5, 5), (13, 11, 11), 'fierro_negro'), C((2.6, 6, 6), (13.4, 10, 10), 'fierro_negro'),
           C((-6, 7, 7), (22, 9, 9), 'acero')]
    for x in (4, 12):   # flejes del aro
        cs += [C((x - 0.3, 8 + R - 2.2, 8 - m), (x + 0.3, 8 + R + 0.2, 8 + m), 'fierro_negro'), C((x - 0.3, 8 - R - 0.2, 8 - m), (x + 0.3, 8 - R + 2.2, 8 + m), 'fierro_negro')]
    return cs


def rueda_fija():
    """Soportes: dos postes en A a los lados con chumaceras, plantados en el lecho."""
    cs = []
    for x0 in (-1.0, 14.6):
        cs += [C((x0, -16, 2.0), (x0 + 2.4, 6.6, 4.4), 'madera_oscura', rot=('x', -22.5, (x0 + 1.2, -16, 3.2))),
               C((x0, -16, 11.6), (x0 + 2.4, 6.6, 14.0), 'madera_oscura', rot=('x', 22.5, (x0 + 1.2, -16, 12.8))),
               C((x0 - 0.2, 5.6, 5.4), (x0 + 2.6, 10.6, 10.6), 'fierro_negro'),                      # chumacera
               C((x0, -4, 3.6), (x0 + 2.4, -2.6, 12.4), 'madera')]                                   # travesaño
    return cs


def rueda_alternador():
    """Alternador al final del eje (lado x+), con su base y cable."""
    return [C((19, 4.2, 4.6), (25, 11.8, 11.4), 'pintura_motor'), C((19, 4.8, 4.0), (25, 11.2, 12.0), 'pintura_motor'),
            C((22.2, 4.4, 4.0), (24.6, 11.6, 4.1), 'fierro_negro'), C((18.4, 6.6, 6.6), (19.0, 9.4, 9.4), 'acero'),
            C((19.4, 2.0, 5.0), (24.6, 4.2, 11.0), 'madera_oscura'), C((24.4, 8.0, 11.2), (25.2, 8.6, 13.4), 'rojo')]


def molino_base():
    """Molino de aceite de piedras: pila redonda de piedra con canal, poste central, engrane cónico que toma la fuerza
    del eje de la rueda (lado x-) y caño al frente (norte) con su cubeta."""
    cs = redondo_y(8, 8, 7.6, 0, 5.2, 'piedra') + redondo_y(8, 8, 6.6, 4.4, 5.4, 'pulpa')
    cs += [C((7.2, 5.2, 7.2), (8.8, 15.0, 8.8), 'madera_oscura'), C((6.4, 13.2, 6.4), (9.6, 14.6, 9.6), 'fierro_negro'),
           C((0, 13.4, 7.4), (6.4, 14.6, 8.6), 'acero'), C((-0.6, 12.6, 6.6), (0.6, 15.4, 9.4), 'fierro_negro')]   # eje y acople
    cs += [C((7.2, 2.6, -0.2), (8.8, 3.6, 0.6), 'piedra'), C((7.5, 3.0, -0.2), (8.5, 3.5, 0.6), 'aceite_dorado'),
           C((6.0, 0, -2.6), (10.0, 2.4, -0.4), 'hierro'), C((6.4, 1.8, -2.2), (9.6, 2.2, -0.8), 'aceite_dorado')]    # caño y cubeta
    cs += [C((0.4, 15.0, 0.4), (15.6, 15.6, 1.4), 'madera'), C((0.4, 15.0, 14.6), (15.6, 15.6, 15.6), 'madera'),
           C((0.4, 0, 0.4), (1.4, 15.0, 1.4), 'madera'), C((14.6, 0, 0.4), (15.6, 15.0, 1.4), 'madera'),
           C((0.4, 0, 14.6), (1.4, 15.0, 15.6), 'madera'), C((14.6, 0, 14.6), (15.6, 15.0, 15.6), 'madera'),
           C((7.0, 15.0, 0.4), (9.0, 15.6, 15.6), 'madera')]                                                     # marco y viga
    return cs


def molino_corredera():
    """Dos muelas de canto que ruedan en la pila (giran en el eje 8, *, 8) con su brazo."""
    cs = []
    for x0 in (2.6, 11.2):
        cs += [C((x0, 5.6, 5.0), (x0 + 2.2, 11.4, 11.0), 'piedra_filo'), C((x0, 5.0, 5.6), (x0 + 2.2, 12.0, 10.4), 'piedra_filo'),
               C((x0 - 0.1, 7.9, 7.9), (x0 + 2.3, 8.7, 8.7), 'fierro_negro')]
    cs += [C((4.8, 8.0, 7.7), (11.2, 8.6, 8.3), 'madera_oscura'), C((6.8, 7.4, 6.8), (9.2, 9.2, 9.2), 'fierro_negro')]
    return cs


# ------------------------------------------------------------------ 5.15.3b: planta de biodiésel (frente al norte, z chico)
MATERIALES.update({'verde_maquina': ((70, 112, 86), 'metal', 0.05), 'inox': ((196, 202, 208), 'metal', 0.04),
                   'inox_os': ((150, 156, 162), 'metal', 0.05), 'aislante': ((214, 206, 180), 'piedra', 0.06),
                   'gris_caja': ((112, 118, 124), 'liso', 0.05), 'aluminio': ((188, 192, 196), 'metal', 0.04)})


def prensa_electrica():
    """Prensa expeller: bastidor, motor verde con caja de engranes, barril horizontal con tolva, charola y salida de aceite."""
    cs = [C((1, 0, 3), (15, 1.4, 13), 'fierro_negro'), C((1.6, 1.4, 3.6), (2.6, 3.0, 12.4), 'fierro_negro'), C((13.4, 1.4, 3.6), (14.4, 3.0, 12.4), 'fierro_negro')]
    cs += [C((2.2, 3.0, 5.0), (6.6, 9.0, 11.0), 'verde_maquina'), C((2.0, 3.6, 5.6), (6.8, 8.4, 10.4), 'verde_maquina'),     # motor
           C((6.6, 3.0, 4.6), (9.0, 9.6, 11.4), 'verde_maquina'), C((3.0, 9.0, 6.6), (5.8, 9.6, 9.4), 'gris_caja')]         # caja y bornera
    cs += [C((9.0, 5.0, 6.6), (15.2, 8.0, 9.4), 'inox'), C((9.4, 4.6, 7.0), (14.8, 8.4, 9.0), 'inox')]                    # barril
    for x in (10.0, 11.6, 13.2): cs.append(C((x, 4.4, 6.4), (x + 0.4, 8.6, 9.6), 'inox_os'))                               # anillos
    cs += [C((10.2, 8.0, 6.0), (13.8, 9.0, 10.0), 'inox'), C((9.6, 9.0, 5.4), (14.4, 13.0, 10.6), 'inox_os'),
           C((10.0, 12.6, 5.8), (14.0, 13.0, 10.2), 'pulpa')]                                                              # tolva con semillas
    cs += [C((9.4, 1.4, 5.6), (15.0, 2.6, 10.4), 'inox'), C((9.8, 2.2, 6.0), (14.6, 2.5, 10.0), 'aceite_dorado'),
           C((11.6, 1.6, 1.0), (12.6, 2.4, 5.6), 'inox'), C((11.8, 1.9, 1.0), (12.4, 2.3, 1.2), 'aceite_dorado'),          # charola y caño
           C((15.2, 5.6, 7.2), (15.8, 7.4, 8.8), 'inox_os'), C((15.0, 3.0, 6.0), (15.8, 5.0, 10.0), 'pulpa')]              # salida de torta
    return cs


def prensa_polea():
    """Polea del motor (gira en el eje x, y=6, z=8)."""
    return [C((0.4, 3.4, 5.4), (1.4, 8.6, 10.6), 'fierro_negro'), C((0.4, 2.6, 6.2), (1.4, 9.4, 9.8), 'fierro_negro'),
            C((0.2, 5.4, 7.4), (1.6, 6.6, 8.6), 'acero_filo'), C((0.3, 8.0, 7.6), (1.5, 9.0, 8.4), 'amarillo')]


def reactor():
    """Reactor por lotes: tanque de acero con chaqueta de calentamiento, aislante, patas, tapa, termómetro, mirilla y tubos."""
    cs = [C((3, 0, 3), (4, 2, 4), 'acero'), C((12, 0, 3), (13, 2, 4), 'acero'), C((3, 0, 12), (4, 2, 13), 'acero'), C((12, 0, 12), (13, 2, 13), 'acero')]
    cs += redondo_y(8, 8, 6.2, 2, 14, 'inox') + redondo_y(8, 8, 6.5, 3, 7, 'aislante')
    cs += [C((5.0, 14.0, 5.0), (11.0, 15.0, 11.0), 'inox_os'), C((4.4, 13.6, 4.4), (11.6, 14.2, 11.6), 'inox_os')]
    cs += [C((6.8, 2.6, 1.4), (9.2, 13.0, 1.8), 'inox_os'), C((7.2, 3.0, 1.3), (8.8, 12.0, 1.5), 'vidrio')]                 # mirilla
    cs += [C((10.6, 9.4, 1.6), (12.6, 11.4, 2.0), 'blanco'), C((11.4, 10.2, 1.5), (11.8, 11.2, 1.6), 'rojo')]               # termómetro
    cs += [C((13.8, 4.0, 7.4), (16.0, 5.2, 8.6), 'cobre'), C((0.0, 11.0, 7.4), (2.2, 12.2, 8.6), 'inox'),                    # entrada y vapor
           C((7.4, 1.0, 2.0), (8.6, 2.0, 4.0), 'inox'), C((7.0, 0.6, 1.0), (9.0, 1.6, 2.0), 'pintura_roja')]               # válvula de salida
    return cs


def reactor_agitador():
    return [C((6.4, 15.0, 6.4), (9.6, 15.6, 9.6), 'fierro_negro'), C((6.0, 15.6, 6.0), (10.0, 19.4, 10.0), 'verde_maquina'),
            C((6.8, 19.4, 6.8), (9.2, 20.0, 9.2), 'fierro_negro'), C((9.8, 17.0, 7.4), (10.6, 18.2, 8.6), 'rojo')]


def reactor_agitador_giro():
    """Ventilador del motor del agitador, arriba (gira en el eje y)."""
    return [C((5.4, 20.0, 7.6), (10.6, 20.4, 8.4), 'aluminio'), C((7.6, 20.0, 5.4), (8.4, 20.4, 10.6), 'aluminio'),
            C((7.4, 20.0, 7.4), (8.6, 20.8, 8.6), 'acero_filo')]


def reactor_tanque():
    """Tanque grande: el cuerpo sube 8 px más (con su tapa)."""
    return redondo_y(8, 8, 6.2, 14, 22, 'inox') + [C((5.0, 22.0, 5.0), (11.0, 23.0, 11.0), 'inox_os'), C((4.4, 21.6, 4.4), (11.6, 22.2, 11.6), 'inox_os'),
                                                    C((3.0, 14.6, 3.0), (13.0, 15.0, 13.0), 'fierro_negro')]


def decantador():
    """Decantador de fondo cónico en 4 patas: cuerpo, conos, tapa, mirilla, válvula roja (glicerina, abajo) y amarilla (biodiésel)."""
    cs = []
    for x, z in ((2.6, 2.6), (12.4, 2.6), (2.6, 12.4), (12.4, 12.4)): cs.append(C((x - 0.5, 0, z - 0.5), (x + 0.5, 8, z + 0.5), 'acero'))
    cs += redondo_y(8, 8, 2.0, 2.0, 3.6, 'inox') + redondo_y(8, 8, 3.6, 3.6, 5.0, 'inox') + redondo_y(8, 8, 5.2, 5.0, 6.4, 'inox')
    cs += redondo_y(8, 8, 6.4, 6.4, 14.6, 'inox') + [C((5.0, 14.6, 5.0), (11.0, 15.4, 11.0), 'inox_os')]
    cs += [C((6.8, 5.6, 1.4), (9.2, 14.4, 1.8), 'inox_os'), C((7.2, 6.0, 1.3), (8.8, 14.0, 1.5), 'vidrio')]                 # mirilla
    cs += [C((7.4, 0.6, 7.4), (8.6, 2.0, 8.6), 'inox'), C((6.6, 0.4, 6.6), (9.4, 1.0, 9.4), 'pintura_roja'),             # válvula glicerina
           C((13.8, 8.0, 7.4), (16.0, 9.2, 8.6), 'inox'), C((15.0, 9.2, 7.2), (15.6, 10.4, 8.8), 'amarillo')]             # salida biodiésel
    return cs


def planta_nivel():
    """Columna de líquido en la mirilla (el renderer la escala en y)."""
    return [C((7.3, 0, 1.25), (8.7, 16, 1.32), 'biodiesel_ambar')]


# ------------------------------------------------------------------ 5.15.3c: depósito grande (2×2×3, esquina en 0,0,0; frente z−)
MATERIALES.update({'tanque_pintura': ((206, 210, 196), 'metal', 0.05), 'tanque_franja': ((196, 54, 40), 'liso', 0.04),
                   'concreto_base': ((150, 148, 142), 'piedra', 0.10), 'manguera_negra': ((30, 30, 32), 'piedra', 0.05)})


def redondo_y8(cx, cz, r, y0, y1, m):
    """Cilindro de 8 lados más fino (para el tanque grande)."""
    return redondo_y(cx, cz, r, y0, y1, m, ancho=0.42) + girar(redondo_y(cx, cz, r * 0.97, y0, y1, m, ancho=0.42), ('y', 45, (cx, y0, cz)))


def deposito():
    cs = [C((0, 0, 0), (32, 1.6, 32), 'concreto_base')]
    for z0 in (4, 24):   # cunas
        cs += [C((3, 1.6, z0), (29, 4.0, z0 + 4), 'fierro_negro')]
    cs += redondo_y8(16, 16, 14.6, 3.0, 44.0, 'tanque_pintura')
    cs += redondo_y8(16, 16, 14.8, 30.0, 32.0, 'tanque_franja')
    cs += redondo_y8(16, 16, 12.0, 44.0, 45.6, 'tanque_pintura') + redondo_y8(16, 16, 7.0, 45.6, 46.6, 'tanque_pintura')
    cs += [C((13.6, 46.6, 13.6), (18.4, 47.6, 18.4), 'fierro_negro'),                                                # registro
           C((22.0, 45.0, 22.0), (23.4, 47.8, 23.4), 'acero'), C((21.4, 47.8, 21.4), (24.0, 48.0, 24.0), 'acero')]   # venteo
    # mirilla del nivel (x 22-23.2, al frente) con sus soportes
    cs += [C((21.6, 5.0, 0.6), (23.6, 43.0, 1.4), 'acero'), C((22.0, 6.0, 0.3), (23.2, 42.0, 0.6), 'vidrio')]
    for y in (5.0, 42.0): cs.append(C((21.4, y, 0.2), (23.8, y + 1.0, 1.6), 'fierro_negro'))
    # válvula de salida (al frente, abajo, centro) con volante rojo
    cs += [C((14.8, 3.0, -0.6), (17.2, 5.6, 1.6), 'laton'), C((15.4, 3.6, -1.6), (16.6, 5.0, -0.6), 'laton'),
           C((14.0, 6.0, -0.4), (18.0, 6.6, 0.4), 'pintura_roja'), C((15.7, 5.6, -0.2), (16.3, 6.0, 0.2), 'acero')]
    # escalera al costado (x+)
    for x0 in (29.6, 31.2):
        cs.append(C((x0, 2, 13.4), (x0 + 0.6, 47, 14.0), 'acero'))
        cs.append(C((x0, 2, 18.0), (x0 + 0.6, 47, 18.6), 'acero'))
    for y in range(4, 46, 4): cs.append(C((29.6, y, 14.0), (31.8, y + 0.5, 18.0), 'acero'))
    # letrero
    cs += [C((6.0, 20.0, 1.25), (14.0, 26.0, 1.3), 'blanco'), C((6.4, 23.6, 1.3), (13.6, 25.4, 1.35), 'tanque_franja'),
           C((6.8, 21.0, 1.3), (13.2, 22.4, 1.35), 'negro')]
    return cs


def _cortar(cs, y0, y1, dy):
    out = []
    for c in cs:
        a, b = list(c['a']), list(c['b'])
        if b[1] <= y0 or a[1] >= y1: continue
        a[1] = max(a[1], y0) - dy; b[1] = min(b[1], y1) - dy
        r = c['r']
        if r: r = (r[0], r[1], (r[2][0], r[2][1] - dy, r[2][2]))
        out.append(dict(c, a=a, b=b, r=r))
    return out


NOMBRES = {'aceite': ('Aceite vegetal (1 L)', 'Vegetable oil (1 L)'), 'aceite_usado': ('Aceite usado (1 L)', 'Used cooking oil (1 L)'),
           'biodiesel': ('Biodiésel (1 L)', 'Biodiesel (1 L)'), 'glicerina': ('Glicerina', 'Glycerin'),
           'garrafa_biodiesel': ('Garrafa de biodiésel (10 L)', 'Biodiesel jerrycan (10 L)'),
           'prensa_tornillo': ('Prensa de tornillo', 'Screw press'),
           'rueda_hidraulica': ('Rueda hidráulica', 'Water wheel'), 'molino_aceite': ('Molino de aceite de piedras', 'Stone oil mill'),
           'prensa_electrica': ('Prensa de aceite eléctrica', 'Electric oil press'), 'reactor_biodiesel': ('Reactor de biodiésel', 'Biodiesel reactor'),
           'decantador': ('Decantador', 'Settling tank'), 'agitador_reactor': ('Agitador del reactor', 'Reactor agitator'),
           'tanque_grande_reactor': ('Tanque grande del reactor', 'Large reactor tank'),
           'deposito_grande': ('Depósito grande de combustible (4 000 L)', 'Large fuel tank (4,000 L)')}


def _j(ruta, d):
    os.makedirs(os.path.dirname(ruta), exist_ok=True)
    with open(ruta, 'w', encoding='utf-8') as fh: json.dump(d, fh, indent=1, ensure_ascii=False)


def mod():
    D = os.path.join(A, '..', '..', 'data', 'imcraftprof')
    escribir_modelo('aceite', botella('aceite_dorado', etiqueta='verde'), D_OBJ, 'ace3d', translucido=True)
    escribir_modelo('aceite_usado', botella('aceite_usado', 7.6, turbio=True), D_OBJ, 'ace3d', translucido=True)
    escribir_modelo('biodiesel', botella('biodiesel_ambar', etiqueta='amarillo'), D_OBJ, 'ace3d', translucido=True)
    escribir_modelo('glicerina', botella('glicerina', 6.0), D_OBJ, 'ace3d', translucido=True)
    escribir_modelo('garrafa_biodiesel', G.garrafa('garrafa_verde'), D_OBJ, 'ace3d')
    escribir_modelo('aceite/prensa_tornillo', prensa_fija(), None, 'ace3d', carpeta_modelo='block')
    escribir_modelo('aceite/prensa_tornillo_manivela', prensa_manivela(), None, 'ace3d', carpeta_modelo='block')
    escribir_modelo('prensa_tornillo', prensa_fija() + prensa_manivela(), D_BLOQUE, 'ace3d')
    vs = {}
    for fc, rot in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        vs[f'facing={fc}'] = {'model': 'imcraftprof:block/aceite/prensa_tornillo', 'y': rot}
    _j(os.path.join(A, 'blockstates', 'prensa_tornillo.json'), {'variants': vs})
    # 5.15.3b
    escribir_modelo('aceite/rueda_fija', rueda_fija(), None, 'ace3d', carpeta_modelo='block')
    escribir_modelo('aceite/rueda_giro', rueda_giro(), None, 'ace3d', carpeta_modelo='block')
    escribir_modelo('aceite/rueda_alternador', rueda_alternador(), None, 'ace3d', carpeta_modelo='block')
    escribir_modelo('aceite/molino_aceite', molino_base(), None, 'ace3d', carpeta_modelo='block')
    escribir_modelo('aceite/molino_aceite_corredera', molino_corredera(), None, 'ace3d', carpeta_modelo='block')
    D_GRANDE = dict(D_BLOQUE, gui={'rotation': [20, 225, 0], 'translation': [0, 0, 0], 'scale': [0.3, 0.3, 0.3]})
    escribir_modelo('rueda_hidraulica', rueda_fija() + rueda_giro(), D_GRANDE, 'ace3d')
    escribir_modelo('molino_aceite', molino_base() + molino_corredera(), D_BLOQUE, 'ace3d')
    planta = {'prensa_electrica': prensa_electrica, 'reactor_biodiesel': reactor, 'decantador': decantador}
    for k, f in planta.items(): escribir_modelo('aceite/' + k, f(), None, 'ace3d', carpeta_modelo='block')
    for k, f in (('prensa_electrica_polea', prensa_polea), ('reactor_agitador', reactor_agitador), ('reactor_agitador_giro', reactor_agitador_giro),
                 ('reactor_tanque_grande', reactor_tanque), ('planta_nivel', planta_nivel)):
        escribir_modelo('aceite/' + k, f(), None, 'ace3d', carpeta_modelo='block')
    escribir_modelo('prensa_electrica', prensa_electrica() + prensa_polea(), D_BLOQUE, 'ace3d')
    escribir_modelo('reactor_biodiesel', reactor(), D_BLOQUE, 'ace3d')
    escribir_modelo('decantador', decantador(), D_BLOQUE, 'ace3d')
    import generador3d as G2
    escribir_modelo('agitador_reactor', G2.como_objeto(reactor_agitador() + reactor_agitador_giro()), D_OBJ, 'ace3d')
    escribir_modelo('tanque_grande_reactor', G2.como_objeto(reactor_tanque()), D_OBJ, 'ace3d')
    dep = deposito()
    escribir_modelo('aceite/deposito_abajo', _cortar(dep, -16, 32, 0), None, 'ace3d', carpeta_modelo='block')
    escribir_modelo('aceite/deposito_arriba', _cortar(dep, 32, 48, 32), None, 'ace3d', carpeta_modelo='block')
    escribir_modelo('aceite/deposito_nivel', [C((22.25, 0, 0.2), (22.95, 16, 0.25), 'biodiesel_ambar')], None, 'ace3d', carpeta_modelo='block')
    escribir_modelo('generador/manguera', [C((7.4, 7.4, 0), (8.6, 8.6, 16), 'manguera_negra')], None, 'ace3d', carpeta_modelo='block')
    escribir_modelo('deposito_grande', G2.como_objeto(dep), D_OBJ, 'ace3d')
    _j(os.path.join(A, 'models', 'block', 'aceite', 'vacio.json'), {'textures': {'particle': 'imcraftprof:item/ace3d/aceite_deposito_abajo'}, 'elements': []})
    vs = {}
    for k in range(12):
        vs[f'parte={k}'] = {'model': 'imcraftprof:block/aceite/' + ('deposito_abajo' if k == 0 else 'deposito_arriba' if k == 8 else 'vacio')}
    _j(os.path.join(A, 'blockstates', 'deposito_grande.json'), {'variants': vs})
    _j(os.path.join(D, 'recipes', 'deposito_grande.json'), {'type': 'imcraftprof:con_cantidades', 'ingredientes': [
        {'pieza': 'placa', 'metal': 'acero', 'count': 24}, {'pieza': 'tubo', 'metal': 'acero', 'count': 4},
        {'item': 'imcraftprof:electrodos', 'count': 12}, {'item': 'minecraft:glass_pane', 'count': 1}, {'item': 'minecraft:copper_ingot', 'count': 2}],
        'result': {'item': 'imcraftprof:deposito_grande'}})
    _j(os.path.join(D, 'loot_tables', 'blocks', 'deposito_grande.json'), {'type': 'minecraft:block', 'pools': []})
    for bid, mod in (('rueda_hidraulica', 'rueda_fija'), ('molino_aceite', 'molino_aceite'), ('prensa_electrica', 'prensa_electrica'),
                     ('reactor_biodiesel', 'reactor_biodiesel'), ('decantador', 'decantador')):
        vs = {}
        for fc, rot in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            vs[f'facing={fc}'] = {'model': 'imcraftprof:block/aceite/' + mod, 'y': rot}
        _j(os.path.join(A, 'blockstates', bid + '.json'), {'variants': vs})
    P = 'imcraftprof:'
    _j(os.path.join(D, 'tags', 'items', 'aceites.json'), {'values': [P + 'aceite', P + 'aceite_usado']})
    _j(os.path.join(D, 'recipes', 'biodiesel.json'), {'type': 'imcraftprof:con_cantidades', 'ingredientes': [
        {'tag': P + 'aceites', 'count': 4}, {'item': P + 'etanol', 'count': 1}, {'item': P + 'lejia', 'count': 1}],
        'result': {'item': P + 'biodiesel', 'count': 4}})
    _j(os.path.join(D, 'recipes', 'prensa_tornillo.json'), {'type': 'imcraftprof:con_cantidades', 'ingredientes': [
        {'tag': 'minecraft:planks', 'count': 6}, {'tag': 'minecraft:logs', 'count': 2}, {'pieza': 'varilla', 'metal': 'hierro', 'count': 1},
        {'pieza': 'placa', 'metal': 'hierro', 'count': 2}, {'item': 'minecraft:iron_ingot', 'count': 1}], 'result': {'item': P + 'prensa_tornillo'}})
    _j(os.path.join(D, 'recipes', 'jabon_glicerina.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [
        {'item': P + 'glicerina'}, {'item': P + 'glicerina'}, {'item': P + 'lejia'}], 'result': {'item': P + 'jabon', 'count': 8}})
    _j(os.path.join(D, 'recipes', 'aceite_de_oliva.json'), {'conditions': [{'type': 'forge:mod_loaded', 'modid': 'croptopia'}],
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [{'item': 'croptopia:olive_oil'}] * 4, 'result': {'item': P + 'aceite'}})
    _j(os.path.join(D, 'recipes', 'rueda_hidraulica.json'), {'type': 'imcraftprof:con_cantidades', 'ingredientes': [
        {'tag': 'minecraft:planks', 'count': 24}, {'tag': 'minecraft:logs', 'count': 4}, {'pieza': 'varilla', 'metal': 'hierro', 'count': 2},
        {'item': 'minecraft:iron_ingot', 'count': 2}], 'result': {'item': P + 'rueda_hidraulica'}})
    _j(os.path.join(D, 'recipes', 'molino_aceite.json'), {'type': 'imcraftprof:con_cantidades', 'ingredientes': [
        {'item': 'minecraft:smooth_stone', 'count': 8}, {'item': 'minecraft:stone', 'count': 4}, {'tag': 'minecraft:logs', 'count': 2},
        {'pieza': 'varilla', 'metal': 'hierro', 'count': 1}, {'item': 'minecraft:iron_ingot', 'count': 1}], 'result': {'item': P + 'molino_aceite'}})
    def pz(p, m=None, n=1): return dict({'pieza': p, 'count': n}, **({'metal': m} if m else {}))
    def it(i, n=1): return {'item': i if ':' in i else P + i, 'count': n}
    rec = {'prensa_electrica': [pz('placa', 'acero', 6), pz('tubo', 'acero', 2), it('bobina_cobre', 2), it('refacciones', 2), it('alambre_cobre', 6)],
           'reactor_biodiesel': [pz('placa', 'acero', 10), pz('tubo', 'acero', 3), it('electrodos', 6), it('bobina_cobre', 2), it('minecraft:glass_pane', 1)],
           'decantador': [pz('placa', 'acero', 8), pz('tubo', 'acero', 3), pz('varilla', 'acero', 4), it('electrodos', 4), it('minecraft:glass_pane', 1)],
           'agitador_reactor': [it('bobina_cobre', 2), pz('varilla', 'acero', 2), pz('placa', 'acero', 1), it('alambre_cobre', 4)],
           'tanque_grande_reactor': [pz('placa', 'acero', 8), it('electrodos', 4)]}
    for k, ing in rec.items():
        _j(os.path.join(D, 'recipes', k + '.json'), {'type': 'imcraftprof:con_cantidades', 'ingredientes': ing, 'result': {'item': P + k}})
    for b in ('rueda_hidraulica', 'molino_aceite', 'prensa_electrica', 'reactor_biodiesel', 'decantador'):
        _j(os.path.join(D, 'loot_tables', 'blocks', b + '.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': P + b}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    _j(os.path.join(D, 'loot_tables', 'blocks', 'prensa_tornillo.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1,
        'entries': [{'type': 'minecraft:item', 'name': P + 'prensa_tornillo'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    for idioma, k in (('es_mx', 0), ('es_es', 0), ('en_us', 1)):
        ruta = os.path.join(A, 'lang', idioma + '.json')
        datos = json.load(open(ruta, encoding='utf-8'))
        for i, n in NOMBRES.items(): datos['item.imcraftprof.' + i] = n[k]
        for b in ('prensa_tornillo', 'rueda_hidraulica', 'molino_aceite', 'prensa_electrica', 'reactor_biodiesel', 'decantador', 'deposito_grande'):
            datos['block.imcraftprof.' + b] = NOMBRES[b][k]
        _j(ruta, datos)
    print('aceite 5.15.3a: modelos, recetas, etiqueta e idiomas')


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] == 'mod': mod()
    else: print(__doc__)

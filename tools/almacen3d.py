"""Almacenamiento propio (propuesta 5.14, docs/PROPUESTA_ALMACENAMIENTO.md) en 3D realista (núcleo: tools/real3d_core.py).
Cuatro contenedores (bloques de 16 px, frente = sur), la terminal de acceso directo (sin corriente; se monta en su propio
bloque pegada a la cara del contenedor, z 0..3.6 de su bloque) y la terminal pegada a cada contenedor.
El visor lleva además la maqueta de la ventana de la terminal (tools/almacen_interfaz.html).
Uso:
  python3 tools/almacen3d.py vista salida.html   -> visor 3D + interfaz (no toca el mod)
  python3 tools/almacen3d.py modelos             -> escribe al mod (5.14.0): bloques, objetos, piezas, recetas, botín e idiomas
  python3 tools/almacen3d.py frio                -> solo cámara fría y congelador (5.14.5)
  python3 tools/almacen3d.py ratas               -> solo lo de las ratas (5.14.4): rata, rata muerta, trampa, veneno, agujero y rasguños
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from real3d_core import caja as C, vista_html, MATERIALES, escribir_modelo, A
import json

MATERIALES.update({
    'tablon': ((168, 122, 74), 'veta', 0.10), 'tablon_b': ((150, 106, 62), 'veta', 0.10),
    'lamina_gris': ((104, 116, 108), 'metal', 0.05), 'lamina_gris_os': ((80, 90, 84), 'metal', 0.05),
    'pintura_azul': ((52, 88, 126), 'metal', 0.05), 'pintura_azul_os': ((38, 64, 94), 'metal', 0.05),
    'acero_pesado': ((92, 100, 110), 'metal', 0.06), 'acero_pesado_os': ((66, 72, 80), 'metal', 0.06),
    'aviso_amarillo': ((228, 180, 40), 'liso', 0.05), 'aviso_negro': ((34, 34, 36), 'liso', 0.04),
    'goma': ((36, 36, 38), 'piedra', 0.05),
})

D_BLOQUE = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]}}
D_PIEZA = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.4, 0.4, 0.4]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [0.7, 0.7, 0.7]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
}
D_BLOQUE_ITEM = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.6, 0.6, 0.6]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
}
D_JUNTOS = {'gui': {'rotation': [30, 225, 0], 'translation': [0, -0.5, 0], 'scale': [0.5, 0.5, 0.5]}}


def mover(cs, dx, dy, dz):
    return [dict(c, a=[c['a'][0] + dx, c['a'][1] + dy, c['a'][2] + dz], b=[c['b'][0] + dx, c['b'][1] + dy, c['b'][2] + dz],
                 r=(c['r'][0], c['r'][1], (c['r'][2][0] + dx, c['r'][2][1] + dy, c['r'][2][2] + dz)) if c['r'] else None) for c in cs]


def remache(x, y, z, cara='south', m='acero_filo', r=0.35):
    """Cabeza de remache sobre una cara (z = superficie)."""
    if cara == 'south': return C((x - r, y - r, z), (x + r, y + r, z + 0.3), m)
    if cara == 'north': return C((x - r, y - r, z - 0.3), (x + r, y + r, z), m)
    if cara == 'east': return C((z, y - r, x - r), (z + 0.3, y + r, x + r), m)
    if cara == 'west': return C((z - 0.3, y - r, x - r), (z, y + r, x + r), m)
    if cara == 'up': return C((x - r, z, y - r), (x + r, z + 0.3, y + r), m)


def puerto(z=16.0, m='hierro', borde='fierro_negro'):
    """Toma del frente donde se monta la terminal (igual en los cuatro, para que la terminal siempre case)."""
    cs = [C((4.5, 4.5, z), (11.5, 11.5, z + 0.25), borde), C((5, 5, z + 0.25), (11, 11, z + 0.45), m),
          C((6.5, 7.6, z + 0.45), (9.5, 8.4, z + 0.5), 'molde_hueco')]       # ranura
    for x, y in ((5.6, 5.6), (10.4, 5.6), (5.6, 10.4), (10.4, 10.4)): cs.append(remache(x, y, z + 0.45, r=0.3))
    return cs


def portaetiqueta(y, z=16.0, x0=5.5, x1=10.5):
    return [C((x0, y, z), (x1, y + 1.6, z + 0.25), 'laton'), C((x0 + 0.35, y + 0.3, z + 0.25), (x1 - 0.35, y + 1.3, z + 0.32), 'papel')]


# ------------------------------------------------------------------ contenedores
def arcon_chico():
    """Arcón de tablones: tablones con clavos, postes en las esquinas y escuadras de placa de hierro."""
    cs = [C((0.6, 0.6, 0.6), (15.4, 15.4, 15.4), 'madera_oscura')]
    filas = [(0.8, 4.3), (4.5, 8.0), (8.2, 11.7), (11.9, 15.4)]
    for i, (y0, y1) in enumerate(filas):
        m = 'tablon' if i % 2 == 0 else 'tablon_b'
        cs += [C((1.8, y0, 15.4), (14.2, y1, 16), m), C((1.8, y0, 0), (14.2, y1, 0.6), m),
               C((15.4, y0, 1.8), (16, y1, 14.2), m), C((0, y0, 1.8), (0.6, y1, 14.2), m)]
        for x in (2.6, 13.4):   # clavos en las puntas de cada tablón
            yc = (y0 + y1) / 2
            cs += [C((x - 0.3, yc - 0.3, 16), (x + 0.3, yc + 0.3, 16.2), 'clavo'), C((x - 0.3, yc - 0.3, -0.2), (x + 0.3, yc + 0.3, 0), 'clavo'),
                   C((16, yc - 0.3, x - 0.3), (16.2, yc + 0.3, x + 0.3), 'clavo'), C((-0.2, yc - 0.3, x - 0.3), (0, yc + 0.3, x + 0.3), 'clavo')]
    for i, (x0, x1) in enumerate([(1.8, 5.8), (6.0, 10.0), (10.2, 14.2)]):   # tapa
        cs.append(C((x0, 15.4, 1.8), (x1, 16, 14.2), 'tablon' if i % 2 else 'tablon_b'))
    cs.append(C((1.2, 15.6, 7.2), (14.8, 16.1, 8.8), 'madera'))   # travesaño de la tapa
    for x in (0, 14.2):
        for z in (0, 14.2):
            cs.append(C((x, 0, z), (x + 1.8, 16, z + 1.8), 'madera'))   # postes
    for y0 in (0, 13):   # escuadras de placa de hierro abajo y arriba, con clavos
        y1, yc = y0 + 3, y0 + 1.5
        for x, sx in ((0, 1), (16, -1)):
            for z, sz in ((0, 1), (16, -1)):
                zo = (-0.25, 0) if z == 0 else (16, 16.25)
                xo = (-0.25, 0) if x == 0 else (16, 16.25)
                xr = sorted((x, x + 3.2 * sx)); zr = sorted((z, z + 3.2 * sz))
                cs += [C((xr[0], y0, zo[0]), (xr[1], y1, zo[1]), 'hierro'), C((xo[0], y0, zr[0]), (xo[1], y1, zr[1]), 'hierro')]
                xc, zc = x + 2.2 * sx, z + 2.2 * sz
                zf = (zo[0] - 0.2, zo[0]) if z == 0 else (zo[1], zo[1] + 0.2)
                xf = (xo[0] - 0.2, xo[0]) if x == 0 else (xo[1], xo[1] + 0.2)
                cs += [C((xc - 0.3, yc - 0.3, zf[0]), (xc + 0.3, yc + 0.3, zf[1]), 'clavo'), C((xf[0], yc - 0.3, zc - 0.3), (xf[1], yc + 0.3, zc + 0.3), 'clavo')]
    cs += puerto(16.0)
    cs += portaetiqueta(13.9, 16.0)
    return cs


def gabinete_mediano():
    """Gabinete de lámina pintada: marco de varillas, costillas, remaches y ventilas."""
    cs = [C((0.5, 0.5, 0.5), (15.5, 15.5, 15.5), 'lamina_gris')]
    v = 'fierro_negro'
    for a, b in (((0, 0, 0), (1, 16, 1)), ((15, 0, 0), (16, 16, 1)), ((0, 0, 15), (1, 16, 16)), ((15, 0, 15), (16, 16, 16)),
                 ((0, 0, 0), (16, 1, 1)), ((0, 15, 0), (16, 16, 1)), ((0, 0, 15), (16, 1, 16)), ((0, 15, 15), (16, 16, 16)),
                 ((0, 0, 0), (1, 1, 16)), ((15, 0, 0), (16, 1, 16)), ((0, 15, 0), (1, 16, 16)), ((15, 15, 0), (16, 16, 16))):
        cs.append(C(a, b, v))   # las 12 varillas del marco
    for y in (3.5, 12.5):   # costillas al frente y atrás
        cs += [C((1, y, 15.5), (15, y + 0.6, 15.8), 'lamina_gris_os'), C((1, y, 0.2), (15, y + 0.6, 0.5), 'lamina_gris_os')]
    for k in range(5):   # ventilas a los lados
        y = 4.6 + k * 1.4
        for x in (15.5, 0.2):
            cs += [C((x, y, 4), (x + 0.3, y + 0.7, 12), 'molde_hueco'), C((x - 0.05 if x < 1 else x, y + 0.7, 4), (x + 0.35, y + 0.95, 12), 'lamina_gris_os')]
    for x in (1.6, 4.6, 8, 11.4, 14.4):   # remaches del frente
        for y in (1.6, 14.4):
            cs.append(remache(x, y, 15.5))
    for y in (5, 8, 11):
        for x in (1.6, 14.4): cs.append(remache(x, y, 15.5))
    for x in (2, 14):
        for z in (2, 14): cs.append(remache(x, z, 15.5, 'up'))
    cs += puerto(15.5, borde='lamina_gris_os')
    cs += portaetiqueta(13.9, 15.5)
    return cs


def contenedor_grande():
    """Contenedor de acero pintado: lados acanalados, esquineros de fundición, barras de cierre en el frente."""
    cs = [C((0.5, 0.5, 0.5), (15.5, 15.5, 15.5), 'pintura_azul')]
    for x in range(2, 14, 2):   # acanalado a los lados y atrás
        cs += [C((x, 2, 0), (x + 1, 14, 0.5), 'pintura_azul_os'), C((15.5, 2, x), (16, 14, x + 1), 'pintura_azul_os'),
               C((0, 2, x), (0.5, 14, x + 1), 'pintura_azul_os')]
    for x in (0, 13):   # esquineros (fundición con ojal)
        for y in (0, 13.5):
            for z in (0, 13):
                cs.append(C((x, y, z), (x + 3, y + 2.5, z + 3), 'acero'))
    for x, z in ((1.5, 16), (14.5, 16)):
        for y in (0.8, 14.3):
            cs.append(C((x - 0.6, y, z), (x + 0.6, y + 0.9, z + 0.05), 'molde_hueco'))
    cs += [C((0.5, 2.5, 15.5), (15.5, 13.5, 15.7), 'pintura_azul_os'),   # hojas de la puerta
           C((7.95, 2.5, 15.7), (8.05, 13.5, 15.75), 'molde_hueco')]     # junta entre hojas
    for x in (1.6, 14.4):   # fuera del marco de la terminal   # barras de cierre (varillas) con levas y manija
        cs += [C((x - 0.3, 1.2, 15.8), (x + 0.3, 14.8, 16.4), 'acero_filo'),
               C((x - 0.6, 2.6, 15.7), (x + 0.6, 3.4, 16.5), 'acero'), C((x - 0.6, 12.6, 15.7), (x + 0.6, 13.4, 16.5), 'acero'),
               C((x - 0.2, 6.2, 16.4), (x + 0.2, 6.6, 17.2), 'acero'), C((x - 0.2, 6.2, 17.0), (x + 0.2, 9.8, 17.3), 'acero')]
    for y in (2, 14):
        for x in (5, 6.5, 9.5, 11):
            cs.append(remache(x, y, 15.7, m='acero'))
    cs += puerto(15.7, borde='acero')
    cs += portaetiqueta(13.9, 15.7, 6, 10)
    return cs


def boveda_industrial():
    """Bóveda compactadora: acero pesado, franja de aviso, motor y bobina de cobre arriba, manómetro de llenado."""
    cs = [C((0.4, 2.4, 0.4), (15.6, 12.6, 15.6), 'acero_pesado')]
    for i in range(8):   # franja de aviso (amarillo/negro) en la base
        m = 'aviso_amarillo' if i % 2 == 0 else 'aviso_negro'
        a, b = i * 2, i * 2 + 2
        cs += [C((a, 0, 15.6), (b, 2.4, 16), m), C((a, 0, 0), (b, 2.4, 0.4), m),
               C((15.6, 0, a), (16, 2.4, b), m), C((0, 0, a), (0.4, 2.4, b), m)]
    cs.append(C((0.4, 0, 0.4), (15.6, 2.4, 15.6), 'aviso_negro'))
    cs += [C((0, 12.6, 0), (16, 13.6, 16), 'acero_pesado_os')]   # reborde
    for x in (0, 14.6):   # postes reforzados
        for z in (0, 14.6):
            cs.append(C((x, 2.4, z), (x + 1.4, 12.6, z + 1.4), 'acero_pesado_os'))
    for y in (5.6, 9.6):   # costillas
        cs += [C((1.4, y, 15.6), (14.6, y + 0.7, 16), 'acero_pesado_os'), C((15.6, y, 1.4), (16, y + 0.7, 14.6), 'acero_pesado_os'),
               C((0, y, 1.4), (0.4, y + 0.7, 14.6), 'acero_pesado_os'), C((1.4, y, 0), (14.6, y + 0.7, 0.4), 'acero_pesado_os')]
    # motor (caja de motor pintada) con bobina de cobre y rejilla
    cs += [C((2, 13.6, 3), (10, 16, 13), 'pintura_motor'), C((2.5, 13.6, 2.5), (9.5, 15.5, 13.5), 'pintura_motor')]
    for k in range(4):
        x = 3 + k * 1.8
        cs.append(C((x, 13.6, 2.2), (x + 1.0, 15.2, 13.8), 'cobre'))   # vueltas de la bobina asomando
    cs += [C((2.2, 15.9, 4), (9.8, 16.0, 12), 'molde_hueco')]
    for k in range(5): cs.append(C((2.4, 16.0, 4.4 + k * 1.6), (9.6, 16.1, 4.9 + k * 1.6), 'fierro_negro'))   # rejilla
    cs += [C((11, 13.6, 4), (14.5, 15, 12), 'acero_pesado'),   # caja de la compactadora
           C((11.5, 15, 5), (14, 15.6, 11), 'fierro_negro')]
    # conduit de cobre por el costado (alambre al motor)
    cs += [C((15.6, 3, 11.8), (16.4, 13.6, 12.6), 'cobre'), C((15.6, 13.6, 11.8), (16.4, 14.4, 12.6), 'laton'),
           C((10, 14.2, 11.8), (16.4, 15, 12.6), 'cobre')]
    for y in (5, 9):
        cs.append(C((15.5, y, 11.5), (16.6, y + 0.5, 12.9), 'acero'))   # abrazaderas
    # manómetro de llenado en el costado oeste (al frente lo tapa la terminal)
    cs += [C((-0.2, 6.9, 4.4), (0.4, 9.1, 11.6), 'laton')]
    for z0, z1, m in ((4.8, 7.0, 'verde'), (7.0, 9.0, 'amarillo'), (9.0, 11.2, 'rojo')):
        cs.append(C((-0.3, 7.3, z0), (-0.2, 8.7, z1), m))
    cs.append(C((-0.4, 7.1, 8.1), (-0.3, 8.9, 8.4), 'negro'))   # aguja
    for x in (1.2, 14.8):
        for y in (3.4, 7.6, 11.6): cs.append(remache(x, y, 16, m='acero_filo', r=0.4))
    cs += puerto(15.6, borde='acero_pesado_os')
    return cs


# ------------------------------------------------------------------ terminal de acceso directo (sin corriente)
def terminal():
    """Ventanilla mecánica: fichero tras vidrio, contador de rodillos, manivela para pasar las fichas y charola de entrada/salida.
    Coordenadas de su propio bloque: pegada a la cara norte (z 0) y mirando al sur."""
    cs = [C((2, 1, 0), (14, 15, 0.6), 'fierro_negro'),                 # placa que casa con el puerto
          C((3, 2, 0.6), (13, 14, 1.6), 'pintura_motor')]               # cuerpo (pintura de oficina vieja)
    for a, b in (((2, 1, 0.6), (3, 15, 3.2)), ((13, 1, 0.6), (14, 15, 3.2)), ((2, 14, 0.6), (14, 15, 3.2)), ((2, 1, 0.6), (14, 2, 3.2))):
        cs.append(C(a, b, 'acero'))                                     # marco
    cs += [C((3.4, 7.6, 1.6), (12.6, 13.2, 1.7), 'negro')]              # fondo del fichero
    for k in range(6):                                                  # fichas con pestaña
        x = 3.9 + k * 1.45
        cs += [C((x, 8, 1.7), (x + 1.1, 11.6, 1.9), 'papel'), C((x + (0.1 if k % 2 else 0.5), 11.6, 1.7), (x + (0.6 if k % 2 else 1.0), 12.4, 1.9), 'papel')]
    cs += [C((3.4, 7.6, 2.4), (12.6, 13.2, 2.6), 'vidrio')]             # vidrio
    for a, b in (((3.2, 7.4, 1.6), (12.8, 7.6, 2.8)), ((3.2, 13.2, 1.6), (12.8, 13.4, 2.8))):
        cs.append(C(a, b, 'laton'))
    # contador de rodillos (5 dígitos)
    cs += [C((4.6, 5.0, 1.6), (11.4, 6.9, 2.4), 'laton')]
    for k in range(5):
        x = 5.0 + k * 1.25
        cs += [C((x, 5.3, 2.4), (x + 1.0, 6.6, 2.55), 'blanco'), C((x + 0.3, 5.6, 2.55), (x + 0.7, 6.3, 2.6), 'negro')]
    # charola de entrada/salida
    cs += [C((4, 2, 1.6), (12, 2.4, 3.6), 'acero'), C((4, 2, 3.2), (12, 3.6, 3.6), 'acero'),
           C((4, 2, 1.6), (4.4, 3.6, 3.6), 'acero'), C((11.6, 2, 1.6), (12, 3.6, 3.6), 'acero'),
           C((4.4, 2.4, 1.6), (11.6, 4.4, 1.7), 'molde_hueco')]
    # manivela del lado derecho
    cs += [C((14, 8.6, 1.4), (14.8, 10.4, 2.4), 'laton'),               # eje
           C((14.8, 9.2, 1.6), (15.4, 9.8, 2.2), 'acero'),
           C((15.0, 9.2, 2.0), (15.5, 13.0, 2.4), 'acero'),              # brazo
           C((14.9, 12.4, 2.4), (15.6, 13.1, 4.0), 'madera_oscura')]     # puño
    cs += [C((5.5, 14.0, 3.2), (10.5, 14.8, 3.4), 'laton')]             # chapita del nombre
    for x, y in ((2.5, 1.5), (13.5, 1.5), (2.5, 14.5), (13.5, 14.5)): cs.append(remache(x, y, 3.2, r=0.3))
    k = 12.4 / 14
    ey = lambda y: round(1 + (y - 1) * k, 3)
    return [dict(c, a=[c['a'][0], ey(c['a'][1]), c['a'][2] + 0.7], b=[c['b'][0], ey(c['b'][1]), c['b'][2] + 0.7]) for c in cs]


# ------------------------------------------------------------------ piezas para armarlos (5.14.0)
def p_toma():
    cs = [C((2, 2, 7), (14, 14, 8), 'fierro_negro'), C((3, 3, 8), (13, 13, 8.6), 'hierro'), C((5, 7.3, 8.6), (11, 8.7, 8.7), 'molde_hueco')]
    for x, y in ((4.2, 4.2), (11.8, 4.2), (4.2, 11.8), (11.8, 11.8)): cs.append(remache(x, y, 8.6, r=0.45))
    return cs


def p_escuadras():
    cs = []
    for dx, dz in ((0, 0), (2.5, -2)):
        cs += [C((3 + dx, 3, 7 + dz), (5 + dx, 13, 8 + dz), 'hierro'), C((3 + dx, 3, 7 + dz), (13 + dx, 5, 8 + dz), 'hierro')]
        for x, y in ((4, 8), (4, 11.5), (8, 4), (11.5, 4)):
            cs.append(C((x - 0.4 + dx, y - 0.4, 8 + dz), (x + 0.4 + dx, y + 0.4, 8.1 + dz), 'molde_hueco'))
    return cs


def p_marco():
    a, b, t, m = 3, 13, 1, 'fierro_negro'
    cs = []
    for x in (a, b - t):
        for z in (a, b - t): cs.append(C((x, a, z), (x + t, b, z + t), m))
    for y in (a, b - t):
        for z in (a, b - t): cs.append(C((a, y, z), (b, y + t, z + t), m))
        for x in (a, b - t): cs.append(C((x, y, a), (x + t, y + t, b), m))
    return cs


def p_lamina():
    cs = [C((2, 2, 7.5), (14, 14, 8), 'acero')]
    for x in range(3, 14, 2): cs.append(C((x, 2, 8), (x + 1, 14, 8.6), 'acero_filo'))
    return cs


def p_esquinero():
    cs = [C((4, 4, 4), (12, 12, 12), 'acero')]
    cs += [C((6.5, 6, 12), (9.5, 10, 12.1), 'molde_hueco'), C((12, 6, 6.5), (12.1, 10, 9.5), 'molde_hueco'), C((6.5, 12, 6), (9.5, 12.1, 10), 'molde_hueco')]
    return cs


def p_barra():
    return [C((7.5, 1, 7.5), (8.5, 15, 8.5), 'acero_filo'), C((6.6, 3, 7), (9.4, 4, 9), 'acero'), C((6.6, 12, 7), (9.4, 13, 9), 'acero'),
            C((8.5, 7, 7.7), (11.5, 7.7, 8.3), 'acero'), C((10.8, 7, 7.7), (11.5, 10.5, 8.3), 'acero'), remache(7, 3.5, 9, r=0.35), remache(7, 12.5, 9, r=0.35)]


def p_bobina():
    cs = [C((6.8, 2, 6.8), (9.2, 14, 9.2), 'hierro'), C((4, 2.2, 4), (12, 3.2, 12), 'fierro_negro'), C((4, 12.8, 4), (12, 13.8, 12), 'fierro_negro')]
    for k in range(8):
        y = 3.4 + k * 1.15
        cs.append(C((4.6 + (k % 2) * 0.2, y, 4.6), (11.4 - (k % 2) * 0.2, y + 1.0, 11.4), 'cobre'))
    cs += [C((11.4, 12, 7.6), (14, 12.6, 8.4), 'cobre'), C((11.4, 3.4, 7.6), (14, 4, 8.4), 'cobre')]
    return cs


def p_prensa():
    cs = [C((2, 1, 4), (14, 2.5, 12), 'acero'), C((2, 10, 4), (14, 11.5, 12), 'acero')]
    for x in (3, 10):
        cs += [C((x, 2.5, 6), (x + 3, 7, 10), 'pintura_motor'), C((x + 1, 7, 7), (x + 2, 10, 9), 'acero_filo')]
    for x, z in ((2.3, 4.3), (13, 4.3), (2.3, 11), (13, 11)): cs.append(C((x, 2.5, z), (x + 0.7, 10, z + 0.7), 'acero_filo'))
    return cs


def p_manometro():
    cs = [C((7.3, 1.5, 7.3), (8.7, 4.5, 8.7), 'cobre'), C((4, 5, 7), (12, 11, 8.5), 'laton'), C((5, 4, 7), (11, 12, 8.5), 'laton'),
          C((5, 5.5, 8.5), (11, 10.5, 8.6), 'blanco')]
    for x0, x1, m in ((5.4, 7.2, 'verde'), (7.2, 9, 'amarillo'), (9, 10.6, 'rojo')): cs.append(C((x0, 9, 8.6), (x1, 9.8, 8.7), m))
    cs += [C((7.8, 6.5, 8.7), (8.2, 9.6, 8.8), 'negro', rot=('z', -22.5, (8, 6.5, 8.75))), C((7.6, 6.3, 8.6), (8.4, 7.1, 8.9), 'negro')]
    return cs


def p_contador():
    cs = [C((2, 5, 6), (14, 11, 9), 'laton')]
    for k in range(5):
        x = 2.8 + k * 2.1
        cs += [C((x, 6, 9), (x + 1.7, 10, 9.3), 'blanco'), C((x + 0.5, 7, 9.3), (x + 1.2, 9, 9.4), 'negro')]
    cs += [C((14, 7, 7), (15.5, 9, 8.5), 'acero'), C((15.2, 6.5, 7.2), (15.8, 9.5, 8.3), 'madera_oscura')]
    return cs


def p_fichero():
    cs = [C((3, 2, 4), (13, 8, 12), 'madera'), C((3.6, 2.6, 4.6), (12.4, 8, 11.4), 'madera_oscura')]
    for k in range(6):
        z = 5 + k * 1.1
        cs.append(C((4, 5, z), (12, 10.5, z + 0.6), 'papel'))
        x = 4.5 + (k % 3) * 2.6
        cs.append(C((x, 10.5, z), (x + 1.8, 11.4, z + 0.6), 'papel'))
    return cs


PIEZAS3D = [('toma_almacen', 'Toma de almacenamiento', p_toma), ('escuadras_hierro', 'Escuadras de hierro', p_escuadras),
            ('marco_varillas', 'Marco de varillas', p_marco), ('lamina_acanalada', 'Lámina acanalada', p_lamina),
            ('esquinero_fundicion', 'Esquinero de fundición', p_esquinero), ('barra_cierre', 'Barra de cierre', p_barra),
            ('bobina_cobre', 'Bobina de cobre', p_bobina), ('prensa_compactadora', 'Prensa compactadora', p_prensa),
            ('manometro', 'Manómetro', p_manometro), ('contador_rodillos', 'Contador de rodillos', p_contador), ('fichero', 'Fichero', p_fichero)]


CONTENEDORES = [
    ('arcon_chico', 'Arcón de tablones (chico · 20 736)', arcon_chico),
    ('gabinete_mediano', 'Gabinete de lámina (mediano · 62 208)', gabinete_mediano),
    ('contenedor_grande', 'Contenedor de acero (grande · 186 624)', contenedor_grande),
    ('boveda_industrial', 'Bóveda compactadora (industrial · 559 872)', boveda_industrial),
]


def grupos():
    g1 = [(i, t, fn(), D_BLOQUE) for i, t, fn in CONTENEDORES]
    g2 = [('terminal_directa', 'Terminal de acceso directo (sola)', terminal(), D_BLOQUE)]
    g3 = [(i + '_terminal', t.split(' (')[0] + ' + terminal', fn() + mover(terminal(), 0, 0, 16), D_JUNTOS) for i, t, fn in CONTENEDORES]
    g4 = [(i, t, fn(), D_PIEZA) for i, t, fn in PIEZAS3D]
    return [('Contenedores', g1), ('Terminal', g2), ('Terminal pegada', g3), ('Piezas', g4)]


def con_interfaz(salida):
    """Mete la maqueta de la ventana de la terminal en el visor (botón «Interfaz»)."""
    html = open(salida, encoding='utf-8').read()
    ui = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'almacen_interfaz.html'), encoding='utf-8').read()
    html = html.replace('<button class="m" id="bgiro">Girar</button>', '<button class="m" id="bgiro">Girar</button><button class="m" id="bui">🖥 Interfaz</button>', 1)
    html = html.replace('</body>', ui + '\n</body>', 1)
    open(salida, 'w', encoding='utf-8').write(html)


# ------------------------------------------------------------------ escribir al mod (5.14.0)
NOMBRES = {  # id: (español, inglés)
    'arcon_chico': ('Arcón de tablones (chico)', 'Plank chest (small)'),
    'gabinete_mediano': ('Gabinete de lámina (mediano)', 'Sheet-metal cabinet (medium)'),
    'contenedor_grande': ('Contenedor de acero (grande)', 'Steel container (large)'),
    'boveda_industrial': ('Bóveda compactadora (industrial)', 'Compacting vault (industrial)'),
    'terminal_directa': ('Terminal de acceso directo', 'Direct access terminal'),
    'toma_almacen': ('Toma de almacenamiento', 'Storage port'), 'escuadras_hierro': ('Escuadras de hierro', 'Iron corner brackets'),
    'marco_varillas': ('Marco de varillas', 'Rod frame'), 'lamina_acanalada': ('Lámina acanalada', 'Corrugated sheet'),
    'esquinero_fundicion': ('Esquinero de fundición', 'Cast corner block'), 'barra_cierre': ('Barra de cierre', 'Locking bar'),
    'bobina_cobre': ('Bobina de cobre', 'Copper coil'), 'prensa_compactadora': ('Prensa compactadora', 'Compacting press'),
    'manometro': ('Manómetro', 'Pressure gauge'), 'contador_rodillos': ('Contador de rodillos', 'Drum counter'), 'fichero': ('Fichero', 'Card index'),
}
NOMBRES.update({
    'candado_almacen': ('Candado de bodega', 'Warehouse padlock'),
    'revista_almacenes': ('Revista: Bodegas y almacenes', 'Magazine: Warehouses and storage'),
    'diy_almacenes': ('Hágalo usted mismo: Almacenes', 'Do it yourself: Storage'),
    'ampliacion_mediano': ('Juego de ampliación: a gabinete (mediano)', 'Upgrade kit: to cabinet (medium)'),
    'ampliacion_grande': ('Juego de ampliación: a contenedor (grande)', 'Upgrade kit: to container (large)'),
    'ampliacion_industrial': ('Juego de ampliación: a bóveda (industrial)', 'Upgrade kit: to vault (industrial)'),
})
BLOQUES = ('arcon_chico', 'gabinete_mediano', 'contenedor_grande', 'boveda_industrial', 'terminal_directa')


def I(item, n=1): return {'item': item, 'count': n}
def T(tag, n=1): return {'tag': tag, 'count': n}
def P(forma, metal, n=1): return {'pieza': forma, 'metal': metal, 'count': n}


P_ = 'imcraftprof:'
RECETAS = {  # id: (ingredientes, cantidad que sale, condición de mod)
    'toma_almacen': ([P('placa', 'hierro'), I(P_ + 'varilla_delgada'), I(P_ + 'remaches', 4)], 1, None),
    'escuadras_hierro': ([P('placa', 'hierro')], 4, None),
    'marco_varillas': ([P('varilla', 'hierro', 12)], 1, None),
    'lamina_acanalada': ([P('placa', 'acero')], 1, None),
    'esquinero_fundicion': ([P('placa', 'acero')], 2, None),
    'barra_cierre': ([P('varilla', 'acero'), I(P_ + 'remaches', 2)], 1, None),
    'bobina_cobre': ([I(P_ + 'alambre_cobre', 8)], 1, None),
    'prensa_compactadora': ([I('minecraft:piston', 2), P('placa', 'acero', 2), P('varilla', 'acero', 4)], 1, None),
    'manometro': ([I('minecraft:glass_pane'), P('placa', 'cobre'), I(P_ + 'resortes')], 1, None),
    'contador_rodillos': ([I(P_ + 'varilla_delgada'), I(P_ + 'resortes', 2), T('minecraft:wooden_buttons', 5)], 1, None),
    'fichero': ([I('minecraft:paper', 8), T('minecraft:planks', 2)], 1, None),
    'arcon_chico': ([T('minecraft:planks', 12), T('minecraft:logs', 4), I(P_ + 'escuadras_hierro', 8), I(P_ + 'clavos', 32), I(P_ + 'toma_almacen')], 1, None),
    'gabinete_mediano': ([I(P_ + 'marco_varillas'), P('placa', 'hierro', 6), I(P_ + 'remaches', 32), I(P_ + 'toma_almacen')], 1, None),
    'contenedor_grande': ([I(P_ + 'lamina_acanalada', 4), P('placa', 'acero', 2), I(P_ + 'esquinero_fundicion', 8), I(P_ + 'barra_cierre', 2),
                           I(P_ + 'remaches', 64), I(P_ + 'toma_almacen')], 1, None),
    'boveda_industrial': ([P('placa', 'acero', 8), P('varilla', 'acero', 4), I('vehicle_restored:servo_motor'), I(P_ + 'bobina_cobre'),
                           I(P_ + 'prensa_compactadora'), I(P_ + 'manometro'), I(P_ + 'remaches', 64), I(P_ + 'toma_almacen')], 1, 'vehicle_restored'),
    'terminal_directa': ([P('placa', 'hierro', 2), I('minecraft:glass_pane'), I(P_ + 'contador_rodillos'), I(P_ + 'fichero'),
                          P('varilla', 'hierro'), I('minecraft:stick'), I(P_ + 'remaches', 4)], 1, None),
}


RECETAS.update({'candado_almacen': ([P('placa', 'hierro'), I(P_ + 'varilla_delgada'), I(P_ + 'resortes')], 1, None)})   # 5.14.2
RECETAS.update({   # 5.14.1: juegos de ampliación (lo del contenedor nuevo menos la toma y parte del cuerpo)
    'ampliacion_mediano': ([I(P_ + 'marco_varillas'), P('placa', 'hierro', 4), I(P_ + 'remaches', 24)], 1, None),
    'ampliacion_grande': ([I(P_ + 'lamina_acanalada', 4), I(P_ + 'esquinero_fundicion', 8), I(P_ + 'barra_cierre', 2), I(P_ + 'remaches', 48)], 1, None),
    'ampliacion_industrial': ([P('placa', 'acero', 8), I('vehicle_restored:servo_motor'), I(P_ + 'bobina_cobre'), I(P_ + 'prensa_compactadora'),
                               I(P_ + 'manometro'), I(P_ + 'remaches', 48)], 1, 'vehicle_restored'),
})


def _json(ruta, datos):
    os.makedirs(os.path.dirname(ruta), exist_ok=True)
    with open(ruta, 'w', encoding='utf-8') as fh:
        json.dump(datos, fh, indent=1, ensure_ascii=False)


def modelos():
    D = os.path.join(A, '..', '..', 'data', 'imcraftprof')
    rot = {'south': 0, 'west': 90, 'north': 180, 'east': 270}
    bloques = {i: fn for i, _, fn in CONTENEDORES}
    bloques['terminal_directa'] = terminal
    for i, fn in bloques.items():
        escribir_modelo(i, fn(), D_BLOQUE_ITEM, 'alm3d', 'block')
        if i == 'terminal_directa':
            _json(os.path.join(A, 'blockstates', i + '.json'),
                  {'variants': {f'facing={f}': dict({'model': f'imcraftprof:block/{i}'}, **({'y': y} if y else {})) for f, y in rot.items()}})
        else:   # 5.14.2: con candado puesto o marca de forzado encima
            partes = []
            for f, y in rot.items():
                r = {'y': y} if y else {}
                partes.append({'when': {'facing': f}, 'apply': dict({'model': f'imcraftprof:block/{i}'}, **r)})
                partes.append({'when': {'facing': f, 'candado': 'true'}, 'apply': dict({'model': 'imcraftprof:block/almacen_candado'}, **r)})
                partes.append({'when': {'facing': f, 'candado': 'false', 'forzado': 'true'}, 'apply': dict({'model': 'imcraftprof:block/almacen_forzado'}, **r)})
                mat = 'madera' if i == 'arcon_chico' else 'metal'
                for nv in (1, 2):   # 5.14.3
                    partes.append({'when': {'facing': f, 'desgaste': str(nv)}, 'apply': dict({'model': f'imcraftprof:block/almacen_desgaste_{mat}_{nv}'}, **r)})
            _json(os.path.join(A, 'blockstates', i + '.json'), {'multipart': partes})
        _json(os.path.join(A, 'models', 'item', i + '.json'), {'parent': f'imcraftprof:block/{i}'})
        pool = {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': P_ + i}]}
        if i != 'terminal_directa':   # el contenedor se lleva lo de adentro
            pool['entries'][0]['functions'] = [
                {'function': 'minecraft:copy_name', 'source': 'block_entity'},
                {'function': 'minecraft:copy_nbt', 'source': 'block_entity',
                 'ops': [{'source': 'Almacen', 'target': 'BlockEntityTag.Almacen', 'op': 'replace'}]}]
        else:
            pool['conditions'] = [{'condition': 'minecraft:survives_explosion'}]
        _json(os.path.join(D, 'loot_tables', 'blocks', i + '.json'), {'type': 'minecraft:block', 'pools': [pool]})
    for i, _, fn in PIEZAS3D:
        escribir_modelo(i, fn(), D_PIEZA, 'alm3d')
    escribir_modelo('almacen_candado', candado_puesto(), None, 'alm3d', 'block')
    for mat in ('madera', 'metal'):
        for nv in (1, 2): escribir_modelo(f'almacen_desgaste_{mat}_{nv}', desgaste(mat, nv), None, 'alm3d', 'block')
    escribir_modelo('almacen_forzado', forzado(), None, 'alm3d', 'block')
    escribir_modelo('candado_almacen', candado_obj(), D_PIEZA, 'alm3d')
    for _, items in grupos_5141():   # 5.14.1: revista, librito y juegos de ampliación
        for i, _, cajas, disp in items:
            escribir_modelo(i, cajas, disp, 'alm3d')
    _json(os.path.join(D, 'recipes', 'ampliar_almacen.json'), {'type': 'imcraftprof:ampliar_almacen', 'category': 'misc'})
    for i, (ings, n, mod) in RECETAS.items():
        r = {'type': 'imcraftprof:con_cantidades', 'ingredientes': ings, 'result': dict({'item': P_ + i}, **({'count': n} if n > 1 else {}))}
        if mod: r = dict({'conditions': [{'type': 'forge:mod_loaded', 'modid': mod}]}, **r)
        _json(os.path.join(D, 'recipes', i + '.json'), r)
    for idioma, k in (('es_mx', 0), ('es_es', 0), ('en_us', 1)):
        ruta = os.path.join(A, 'lang', idioma + '.json')
        datos = json.load(open(ruta, encoding='utf-8'))
        for i, nombres in NOMBRES.items():
            datos[('block' if i in BLOQUES else 'item') + '.imcraftprof.' + i] = nombres[k]
        _json(ruta, datos)
    print(len(bloques), 'bloques,', len(PIEZAS3D), 'piezas,', len(RECETAS), 'recetas, idiomas')


# ------------------------------------------------------------------ 5.14.1 (propuesta): revista, librito y juegos de ampliación
from PIL import Image, ImageDraw

D_PLANO = {'gui': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1.1, 1.1, 1.1]},
           'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
           'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]},
           'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 3, 1], 'scale': [0.55, 0.55, 0.55]},
           'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
           'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]}}


def _ruido(im, amp, semilla):
    import random
    r = random.Random(semilla); px = im.load()
    for y in range(im.size[1]):
        for x in range(im.size[0]):
            c = px[x, y]
            if c[3] == 0: continue
            f = 1 + (r.random() * 2 - 1) * amp
            px[x, y] = (min(255, int(c[0] * f)), min(255, int(c[1] * f)), min(255, int(c[2] * f)), c[3])
    return im


def portada_revista():
    """Portada 40×56 de «Bodegas y almacenes»: cabecera de acero azul con letras claras, foto de una bodega con el contenedor
    acanalado, un arcón y una tarima, franja de aviso y textos de portada."""
    im = Image.new('RGBA', (40, 56), (236, 232, 222, 255)); d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 39, 12), fill=(38, 64, 94, 255))                       # cabecera
    for i, x in enumerate(range(3, 37, 4)):                                   # «BODEGAS» (letras como bloques)
        d.rectangle((x, 3, x + 2, 7), fill=(236, 232, 222, 255))
        if i % 3 == 1: d.point((x + 1, 5), fill=(38, 64, 94, 255))
    d.line((3, 10, 24, 10), fill=(228, 180, 40, 255))                         # «y almacenes» en amarillo
    d.rectangle((30, 9, 36, 11), fill=(228, 180, 40, 255))                    # número
    # foto: piso de concreto, pared, contenedor azul acanalado, arcón y tarima
    d.rectangle((2, 14, 37, 41), fill=(150, 152, 150, 255))
    d.rectangle((2, 14, 37, 30), fill=(176, 178, 172, 255))
    d.rectangle((3, 20, 22, 37), fill=(52, 88, 126, 255))
    for x in range(4, 22, 2): d.line((x, 21, x, 36), fill=(38, 64, 94, 255))
    d.rectangle((3, 20, 5, 22), fill=(160, 166, 176, 255)); d.rectangle((20, 20, 22, 22), fill=(160, 166, 176, 255))
    d.rectangle((24, 28, 35, 37), fill=(168, 122, 74, 255))                    # arcón
    for y in (30, 33, 36): d.line((24, y, 35, y), fill=(120, 84, 48, 255))
    d.rectangle((24, 28, 25, 29), fill=(200, 204, 210, 255)); d.rectangle((34, 28, 35, 29), fill=(200, 204, 210, 255))
    d.rectangle((24, 38, 36, 39), fill=(150, 106, 62, 255))                    # tarima
    d.rectangle((27, 31, 31, 34), fill=(190, 194, 200, 255))                   # terminal
    d.rectangle((2, 14, 37, 41), outline=(70, 72, 74, 255))
    for i in range(0, 36, 4):                                                 # franja de aviso
        d.polygon([(2 + i, 43), (4 + i, 43), (2 + i + 2, 45), (2 + i, 45)], fill=(228, 180, 40, 255))
    d.rectangle((2, 43, 37, 45), outline=(34, 34, 36, 255))
    for y, w in ((48, 30), (51, 22), (54, 26)): d.line((3, y, 3 + w, y), fill=(90, 92, 96, 255))   # textos
    d.rectangle((30, 47, 37, 53), fill=(200, 40, 36, 255)); d.point((33, 50), fill=(255, 255, 255, 255))   # sello «nuevo»
    return _ruido(im, 0.035, 1)


def contraportada():
    im = Image.new('RGBA', (40, 56), (226, 222, 210, 255)); d = ImageDraw.Draw(im)
    d.rectangle((4, 6, 35, 30), fill=(200, 196, 186, 255), outline=(150, 146, 138, 255))   # anuncio
    d.rectangle((10, 12, 29, 25), fill=(110, 116, 110, 255))
    for y in range(36, 52, 3): d.line((4, y, 35, y), fill=(150, 146, 138, 255))
    d.rectangle((26, 50, 36, 54), fill=(30, 30, 32, 255))                     # código de barras
    for x in range(27, 36, 2): d.line((x, 50, x, 54), fill=(236, 232, 222, 255))
    return _ruido(im, 0.03, 2)


def portada_librito():
    """Librito «Hágalo usted mismo: Almacenes»: portada crema con franja verde y el dibujo del arcón con su toma."""
    im = Image.new('RGBA', (32, 44), (232, 220, 190, 255)); d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 31, 8), fill=(40, 90, 60, 255))
    d.rectangle((3, 2, 12, 6), fill=(250, 246, 236, 255))
    d.rectangle((15, 3, 28, 5), fill=(170, 200, 176, 255))
    # dibujo a línea del arcón (vista 3/4) con la toma
    tinta = (70, 60, 48, 255)
    d.polygon([(8, 18), (20, 14), (26, 17), (14, 21)], outline=tinta)
    d.line((8, 18, 8, 32), fill=tinta); d.line((14, 21, 14, 36), fill=tinta); d.line((26, 17, 26, 31), fill=tinta)
    d.line((8, 32, 14, 36), fill=tinta); d.line((14, 36, 26, 31), fill=tinta)
    for k in (25, 29): d.line((14, k, 26, k - 4), fill=(150, 130, 100, 255))
    d.rectangle((17, 23, 21, 27), outline=(60, 100, 150, 255))                 # la toma en azul
    d.line((22, 25, 28, 22), fill=(60, 100, 150, 255)); d.point((29, 21), fill=(60, 100, 150, 255))   # flecha de cota
    for y in (39, 41): d.line((4, y, 27, y), fill=(120, 110, 90, 255))
    return _ruido(im, 0.03, 3)


def revista_bodegas():
    w, h = 10, 14
    x0, y0 = 8 - w / 2, 8 - h / 2
    c = [C((x0 + 0.2, y0 + 0.15, 7.62), (x0 + w - 0.1, y0 + h - 0.15, 8.38), 'papel'),                  # hojas (con orilla)
         C((x0, y0, 8.38), (x0 + w, y0 + h, 8.5), ('img', portada_revista()), caras=['south']),
         C((x0, y0, 7.5), (x0 + w, y0 + h, 7.62), ('img', contraportada()), caras=['north'])]
    c += [C((x0 - 0.12, y0, 7.5), (x0 + 0.3, y0 + h, 8.5), (( 38, 64, 94), 'liso', 0.04))]               # lomo azul
    for y in (y0 + 3, y0 + h - 3): c.append(C((x0 + 0.05, y - 0.6, 8.5), (x0 + 0.35, y + 0.6, 8.56), 'hierro'))   # grapas
    for k in range(3): c.append(C((x0 + w - 0.1, y0 + 0.4 + k * 0.2, 7.7 + k * 0.22), (x0 + w + 0.05, y0 + h - 0.4, 7.82 + k * 0.22), 'papel'))
    return c


def librito_almacen():
    w, h = 8, 11
    x0, y0 = 8 - w / 2, 8 - h / 2
    return [C((x0 + 0.15, y0 + 0.15, 7.7), (x0 + w - 0.1, y0 + h - 0.15, 8.3), 'papel'),
            C((x0, y0, 8.3), (x0 + w, y0 + h, 8.4), ('img', portada_librito()), caras=['south']),
            C((x0, y0, 7.6), (x0 + w, y0 + h, 7.7), 'papel', caras=['north']),
            C((x0 - 0.1, y0, 7.6), (x0 + 0.3, y0 + h, 8.4), 'cuero'),
            C((x0 - 0.15, y0 + 2, 8.0), (x0 + 0.05, y0 + h - 2, 8.1), 'cuerda')]                         # costura del lomo


def _fleje(cs, xs, z0, z1, y0, y1, m='acero_filo', w=0.6):
    """Flejes (bandas delgadas) que abrazan el bulto: por el frente, por arriba y por atrás, en cada x de xs."""
    for x in xs:
        cs = cs + [C((x, y0, z0 - 0.15), (x + w, y1, z0), m), C((x, y0, z1), (x + w, y1, z1 + 0.15), m),
                   C((x, y1, z0 - 0.15), (x + w, y1 + 0.15, z1 + 0.15), m)]
    return cs


def etiqueta(x, y, z):
    return [C((x, y, z), (x + 2.6, y + 1.8, z + 0.1), 'papel'), C((x + 0.3, y + 1.1, z + 0.1), (x + 2.2, y + 1.3, z + 0.12), 'negro'),
            C((x - 0.6, y + 1.5, z), (x, y + 1.7, z + 0.08), 'cuerda')]


def juego_mediano():
    """Para pasar del arcón al gabinete: 4 placas de hierro, el marco de varillas desarmado (atado) y una bolsa de remaches."""
    cs = []
    for k in range(4): cs.append(C((2, 1 + k * 0.6, 3.5), (14, 1.5 + k * 0.6, 12.5), 'hierro'))              # placas
    for k in range(6): cs.append(C((2.4, 3.6, 4.5 + k * 1.2), (13.6, 4.5, 5.4 + k * 1.2), 'fierro_negro'))     # varillas
    cs = _fleje(cs, (5, 10), 3.5, 12.5, 1, 4.5, 'cuerda', 1.0)
    cs += [C((9, 4.6, 8), (13, 7.4, 11.5), 'cuero'), C((10.3, 7.4, 9.3), (11.7, 8.0, 10.2), 'cuerda')]     # bolsa de remaches
    cs += etiqueta(3, 4.6, 12.6)
    return cs


def juego_grande():
    """Para pasar del gabinete al contenedor: láminas acanaladas apiladas, esquineros y barras de cierre, con fleje de acero."""
    cs = []
    for k in range(3):
        y = 1 + k * 1.1
        cs.append(C((1.5, y, 3), (14.5, y + 0.5, 13), 'acero'))
        for z in range(4, 13, 2): cs.append(C((1.5, y + 0.5, z), (14.5, y + 0.9, z + 1), 'acero_filo'))
    cs += [C((2, 4.4, 4), (4.5, 6.9, 6.5), 'acero'), C((2, 4.4, 9.5), (4.5, 6.9, 12), 'acero')]        # esquineros
    cs += [C((5.5, 4.4, 5), (14, 5.1, 5.7), 'acero_filo'), C((5.5, 4.4, 10.3), (14, 5.1, 11), 'acero_filo')]   # barras
    cs = _fleje(cs, (4.8, 10.4), 3, 13, 1, 4.4, 'fierro_negro')
    cs += etiqueta(9, 5.2, 7.5)
    return cs


def juego_industrial():
    """Para pasar del contenedor a la bóveda: sobre una tarima, el motor con su bobina, la prensa, el manómetro y placas de acero."""
    cs = [C((1, 0, 2), (15, 0.8, 14), 'madera')]
    for x in (1, 7.25, 13.5): cs.append(C((x, 0.8, 2), (x + 1.5, 1.8, 14), 'madera_oscura'))
    cs += [C((1, 1.8, 2), (15, 2.4, 14), 'madera')]
    for k in range(3): cs.append(C((1.5, 2.4 + k * 0.5, 2.5), (14.5, 2.85 + k * 0.5, 13.5), 'acero'))       # placas
    cs += [C((2.5, 3.9, 3.5), (8.5, 8.5, 8), 'pintura_motor'), C((3, 3.9, 3), (8, 8, 8.5), 'pintura_motor')]  # motor
    for k in range(3): cs.append(C((3.4 + k * 1.6, 8.5, 4), (4.4 + k * 1.6, 9.2, 7.5), 'cobre'))
    cs += [C((9.5, 3.9, 3.5), (14, 5, 8), 'acero'), C((10, 5, 4.5), (11.5, 7.5, 7), 'pintura_motor'), C((12, 5, 4.5), (13.5, 7.5, 7), 'pintura_motor'),
           C((9.5, 7.5, 3.5), (14, 8.3, 8), 'acero')]                                                      # prensa
    cs += [C((10, 3.9, 9.5), (13, 6.9, 10.6), 'laton'), C((10.4, 4.3, 10.6), (12.6, 6.5, 10.7), 'blanco')]   # manómetro
    cs = _fleje(cs, (5.6, 11.4), 2.5, 13.5, 2.4, 3.9, 'fierro_negro')
    cs += etiqueta(3, 4.5, 13.7)
    return cs


def grupos_5141():
    return [('Revista y librito', [('revista_almacenes', 'Revista «Bodegas y almacenes»', revista_bodegas(), D_PLANO),
                                   ('diy_almacenes', 'Hágalo usted mismo: Almacenes', librito_almacen(), D_PLANO)]),
            ('Juegos de ampliación', [('ampliacion_mediano', 'Juego de ampliación: a gabinete (mediano)', juego_mediano(), D_PIEZA),
                                      ('ampliacion_grande', 'Juego de ampliación: a contenedor (grande)', juego_grande(), D_PIEZA),
                                      ('ampliacion_industrial', 'Juego de ampliación: a bóveda (industrial)', juego_industrial(), D_PIEZA)])]


# ------------------------------------------------------------------ 5.14.2: candado de bodega
def candado_obj():
    """El candado de bodega suelto: cuerpo de latón, arco de acero y bocallave."""
    return [C((5, 3, 7), (11, 9.5, 9), 'laton'), C((5.4, 3.4, 9), (10.6, 9.1, 9.1), 'laton'),
            C((6, 9.5, 7.6), (7, 13, 8.4), 'acero_filo'), C((9, 9.5, 7.6), (10, 13, 8.4), 'acero_filo'), C((6, 12.2, 7.6), (10, 13.2, 8.4), 'acero_filo'),
            C((7.6, 5, 9.1), (8.4, 6.8, 9.15), 'negro'), C((7.8, 4.4, 9.1), (8.2, 5.2, 9.15), 'negro')]


def portacandado():
    """Placa y argolla arriba de la toma (a la derecha de la etiqueta): igual en los cuatro, por encima de la terminal."""
    return [C((10.7, 14.3, 15.4), (12.9, 15.9, 16.2), 'acero'), remache(11.1, 15.5, 16.2, r=0.25), remache(12.5, 15.5, 16.2, r=0.25)]


def candado_puesto():
    cs = portacandado()
    cs += [C((11.45, 14.9, 16.2), (12.15, 15.3, 16.9), 'acero_filo')]                              # argolla
    cs += [C((11.0, 13.5, 16.5), (12.6, 14.8, 17.2), 'laton'), C((11.7, 13.8, 17.2), (11.9, 14.3, 17.25), 'negro'),   # cuerpo
           C((11.25, 14.8, 16.7), (11.5, 15.5, 17.0), 'acero_filo'), C((12.1, 14.8, 16.7), (12.35, 15.5, 17.0), 'acero_filo'),
           C((11.25, 15.3, 16.7), (12.35, 15.55, 17.0), 'acero_filo')]                              # arco
    return cs


def forzado():
    """Lo que queda al forzarlo: argolla doblada, rayones brillantes y la marca de la palanca."""
    cs = portacandado()
    cs += [C((11.45, 14.6, 16.2), (12.15, 15.0, 16.9), 'acero_filo', rot=('x', 45, (11.8, 14.8, 16.2)))]   # argolla doblada
    for k, (x0, y0, w) in enumerate(((9.6, 15.0, 2.0), (10.2, 14.5, 2.6), (12.0, 13.9, 1.6))):
        cs.append(C((x0, y0, 16.2), (x0 + w, y0 + 0.15, 16.26), 'hierro_filo', rot=('z', 22.5 if k % 2 else -22.5, (x0, y0, 16.2))))
    cs += [C((10.75, 13.9, 15.9), (11.35, 14.4, 16.25), 'molde_hueco'), C((12.6, 15.0, 15.9), (13.0, 15.6, 16.25), 'oxido')]
    return cs


# ------------------------------------------------------------------ 5.14.3: deterioro visible (encima del contenedor)
def desgaste(material, nivel):
    """Manchas de óxido (metal) o madera podrida con moho (madera) en los costados, atrás, arriba y las orillas del frente
    (lo de en medio del frente lo tapa la terminal). Nivel 1 pocas, nivel 2 muchas y escurridas."""
    import random
    r = random.Random(f'{material}{nivel}')
    mats = ('oxido', 'oxido', 'grieta') if material == 'metal' else ('madera_quemada', 'moho', 'podrido')
    n = 7 if nivel == 1 else 16
    cs = []
    caras = ['east', 'west', 'north', 'up', 'south_izq', 'south_der']
    for k in range(n):
        cara = caras[k % len(caras)]
        w, h = r.uniform(1.2, 3.2), r.uniform(0.8, 2.4) * (1.6 if nivel == 2 and material == 'metal' and cara != 'up' else 1)
        m = mats[r.randrange(len(mats))]
        a, b = r.uniform(1, 15 - w), r.uniform(1, 15 - h)
        if cara == 'east': cs.append(C((16.02, b, a), (16.12, b + h, a + w), m))
        elif cara == 'west': cs.append(C((-0.12, b, a), (-0.02, b + h, a + w), m))
        elif cara == 'north': cs.append(C((a, b, -0.12), (a + w, b + h, -0.02), m))
        elif cara == 'up': cs.append(C((a, 16.02, b), (a + w, 16.12, b + h), m))
        else:
            x0 = r.uniform(0.2, 1.4) if cara == 'south_izq' else r.uniform(14.2, 15.4)
            cs.append(C((x0, b, 16.02), (x0 + 0.5, b + h, 16.12), m))
    if nivel == 2 and material == 'metal':   # escurrimientos de óxido desde las juntas
        for x in (0.6, 15.0):
            cs.append(C((x, 1, 16.02), (x + 0.4, 6, 16.1), 'oxido'))
    return cs


# ------------------------------------------------------------------ 5.14.4: ratas (rata, rata muerta, trampa, veneno, agujero, rasguños)
MATERIALES.update({
    'pelo_rata': ((112, 102, 92), 'cuerda', 0.14), 'pelo_rata_os': ((82, 74, 66), 'cuerda', 0.12),
    'pelo_rata_claro': ((156, 146, 134), 'cuerda', 0.10), 'piel_rosa': ((206, 148, 142), 'cuero', 0.06),
    'bolitas_veneno': ((64, 150, 140), 'piedra', 0.12), 'carton_rojo': ((176, 40, 34), 'liso', 0.05),
    'aserrin': ((214, 176, 120), 'piedra', 0.10), 'excremento': ((44, 34, 28), 'piedra', 0.10),
})
NOMBRES.update({
    'trampa_ratas': ('Trampa para ratas', 'Rat trap'), 'veneno_ratas': ('Veneno para ratas', 'Rat poison'),
    'rata_muerta': ('Rata muerta', 'Dead rat'), 'rata': ('Rata', 'Rat'),
})
RECETAS.update({'trampa_ratas': ([T('minecraft:wooden_slabs'), I(P_ + 'resortes'), I(P_ + 'varilla_delgada')], 1, None)})


def rata():
    """Rata gris de pie, mirando a -x: lomo arqueado, hocico, orejas y patas rosas, cola larga que se enrosca en el piso."""
    cs = [C((4, 1.6, 6.0), (11, 5.6, 10.0), 'pelo_rata'),                     # cuerpo
          C((5, 5.6, 6.6), (10.4, 6.3, 9.4), 'pelo_rata'),                    # lomo arqueado
          C((4.4, 1.4, 6.6), (10.6, 1.6, 9.4), 'pelo_rata_claro'),            # panza
          C((10.6, 1.9, 6.4), (12.2, 5.2, 9.6), 'pelo_rata_os'),              # ancas
          C((2.0, 2.4, 6.6), (4.2, 5.4, 9.4), 'pelo_rata'),                   # cabeza
          C((0.7, 2.6, 7.1), (2.0, 4.4, 8.9), 'pelo_rata_os'),                # hocico
          C((0.2, 3.2, 7.6), (0.7, 3.9, 8.4), 'piel_rosa'),                   # nariz
          C((2.9, 5.1, 6.3), (3.9, 6.6, 7.1), 'piel_rosa'), C((2.9, 5.1, 8.9), (3.9, 6.6, 9.7), 'piel_rosa'),   # orejas
          C((2.2, 4.2, 6.55), (2.8, 4.8, 6.6), 'negro'), C((2.2, 4.2, 9.4), (2.8, 4.8, 9.45), 'negro')]         # ojos
    for x in (0.6, 0.9):   # bigotes
        cs += [C((x, 3.3, 6.2), (x + 0.1, 3.4, 7.1), 'blanco'), C((x, 3.3, 8.9), (x + 0.1, 3.4, 9.8), 'blanco')]
    for x, z in ((4.2, 6.2), (4.2, 8.8), (10.2, 6.0), (10.2, 9.0)):   # patas
        cs += [C((x, 0, z), (x + 1.0, 1.7, z + 1.0), 'piel_rosa'), C((x - 0.5, 0, z), (x + 1.0, 0.3, z + 1.0), 'piel_rosa')]
    cs += [C((12.2, 2.2, 7.6), (14.4, 2.8, 8.4), 'piel_rosa'),                # cola: sale, baja y se enrosca
           C((14.0, 0.2, 7.65), (14.6, 2.4, 8.35), 'piel_rosa'),
           C((14.0, 0, 8.35), (14.6, 0.5, 12.0), 'piel_rosa'),
           C((10.8, 0, 11.6), (14.0, 0.45, 12.1), 'piel_rosa'),
           C((10.4, 0, 10.4), (10.85, 0.4, 12.1), 'piel_rosa')]
    return cs


def rata_muerta():
    """Rata muerta panza arriba: patas tiesas, ojos cerrados y la cola estirada."""
    cs = [C((4, 0.4, 6.0), (11, 3.8, 10.0), 'pelo_rata'),
          C((4.6, 3.8, 6.6), (10.4, 4.4, 9.4), 'pelo_rata_claro'),            # panza arriba
          C((10.6, 0.6, 6.4), (12.0, 3.4, 9.6), 'pelo_rata_os'),
          C((2.0, 0.5, 6.6), (4.2, 3.4, 9.4), 'pelo_rata'),
          C((0.7, 0.8, 7.1), (2.0, 2.6, 8.9), 'pelo_rata_os'),
          C((0.2, 1.4, 7.6), (0.7, 2.1, 8.4), 'piel_rosa'),
          C((2.9, 0.2, 6.3), (3.9, 1.6, 7.1), 'piel_rosa'), C((2.9, 0.2, 8.9), (3.9, 1.6, 9.7), 'piel_rosa'),
          C((2.2, 2.4, 6.55), (2.9, 2.55, 6.6), 'negro'), C((2.2, 2.4, 9.4), (2.9, 2.55, 9.45), 'negro')]      # ojos cerrados
    for x, z, rz in ((4.6, 6.4, 22.5), (4.6, 8.6, -22.5), (9.6, 6.2, 22.5), (9.6, 8.8, -22.5)):            # patas tiesas
        cs.append(C((x, 4.0, z), (x + 0.8, 6.4, z + 0.8), 'piel_rosa', rot=('x', rz, (x + 0.4, 4.0, z + 0.4))))
    cs += [C((12.0, 1.4, 7.7), (15.8, 1.9, 8.3), 'piel_rosa')]               # cola
    return cs


def trampa_ratas():
    """Trampa de resorte: tabla, resorte, arco de alambre, gatillo de latón y seguro."""
    cs = [C((4, 0, 1), (12, 1, 15), 'madera_clara'),
          C((4.6, 1, 7.2), (11.4, 1.4, 8.8), 'acero')]                       # eje
    for k in range(5): cs.append(C((5.2 + k * 0.4, 1.0, 7.0), (5.5 + k * 0.4, 2.2, 9.0), 'acero_filo'))       # resorte izq.
    for k in range(5): cs.append(C((9.0 + k * 0.4, 1.0, 7.0), (9.3 + k * 0.4, 2.2, 9.0), 'acero_filo'))       # resorte der.
    cs += [C((4.4, 1.0, 8.6), (4.8, 1.4, 14.2), 'acero_filo'), C((11.2, 1.0, 8.6), (11.6, 1.4, 14.2), 'acero_filo'),
           C((4.4, 1.0, 13.8), (11.6, 1.4, 14.2), 'acero_filo')]             # arco (abierto)
    cs += [C((6.4, 1.0, 2.2), (9.6, 1.35, 5.2), 'laton'),                    # gatillo con cebo
           C((7.2, 1.35, 3.0), (8.8, 1.9, 4.4), 'amarillo'),                 # queso
           C((7.8, 1.0, 5.2), (8.2, 1.4, 13.6), 'acero')]                    # seguro
    for x in (5.0, 11.0): cs.append(C((x - 0.3, 1.0, 2.6), (x + 0.3, 1.3, 3.2), 'clavo'))
    for x in (4.3, 11.2): cs.append(C((x, 0.2, 1.2), (x + 0.5, 0.8, 14.8), 'madera'))   # orilla
    return cs


def etiqueta_veneno():
    im = Image.new('RGBA', (32, 36), (176, 40, 34, 255)); d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 31, 8), fill=(236, 196, 40, 255))                      # franja amarilla
    for x in range(3, 29, 5): d.rectangle((x, 3, x + 3, 5), fill=(30, 26, 24, 255))   # «RATICIDA»
    # rata negra de perfil
    d.ellipse((7, 13, 22, 21), fill=(26, 24, 22, 255)); d.ellipse((3, 14, 10, 19), fill=(26, 24, 22, 255))
    d.polygon([(3, 16), (0, 17), (3, 18)], fill=(26, 24, 22, 255)); d.ellipse((6, 12, 9, 15), fill=(26, 24, 22, 255))
    d.line((22, 18, 28, 16), fill=(26, 24, 22, 255)); d.line((28, 16, 30, 12), fill=(26, 24, 22, 255))
    d.line((7, 23, 25, 11), fill=(236, 230, 214, 255), width=2)               # tachada
    d.rectangle((2, 26, 29, 34), fill=(240, 236, 226, 255))                   # aviso con calavera
    d.ellipse((4, 27, 10, 32), fill=(30, 26, 24, 255)); d.point((6, 29), fill=(240, 236, 226, 255)); d.point((8, 29), fill=(240, 236, 226, 255))
    for y in (28, 31): d.line((13, y, 27, y), fill=(90, 86, 80, 255))
    return _ruido(im, 0.03, 7)


def veneno_ratas():
    """Caja de raticida de cartón rojo con la tapa abierta y bolitas verdes regadas."""
    cs = [C((4.5, 0, 6), (11.5, 9, 10), 'carton_rojo', mats={'south': ('img', etiqueta_veneno())}),
          C((4.5, 9, 6), (11.5, 9.3, 7.6), 'carton_rojo'),                    # tapa fija
          C((4.5, 9, 4.2), (11.5, 9.3, 6), 'carton_rojo', rot=('x', -45, (8, 9.15, 6))),   # solapa abierta
          C((5, 8.4, 7.6), (11, 9.0, 9.8), 'bolitas_veneno')]                 # bolitas adentro
    for x, z in ((2.2, 11.2), (3.4, 12.6), (12.4, 11.0), (13.2, 12.8), (6.4, 12.2), (9.8, 13.4)):
        cs.append(C((x, 0, z), (x + 0.6, 0.5, z + 0.6), 'bolitas_veneno'))
    return cs


def agujero_rata():
    """Encima del arcón: agujero roído abajo en el costado este y otro chico atrás, con astillas, aserrín y excremento."""
    cs = [C((16.02, 0.8, 9.2), (16.1, 3.4, 12.2), 'negro'),                   # agujero
          C((16.02, 3.4, 9.6), (16.14, 3.9, 11.8), 'madera_clara'), C((16.02, 0.8, 8.7), (16.14, 3.2, 9.2), 'madera_clara'),
          C((16.02, 0.8, 12.2), (16.14, 2.9, 12.7), 'madera_clara'),           # orilla roída (madera fresca)
          C((4.0, 0.8, -0.1), (5.6, 2.2, -0.02), 'negro'), C((3.6, 2.2, -0.14), (6.0, 2.6, -0.02), 'madera_clara'),   # atrás
          C((16, 0, 9.0), (17.4, 0.15, 12.6), 'aserrin'),                     # aserrín en el piso
          C((16.6, 0, 9.4), (17.4, 0.5, 9.8), 'madera_clara', rot=('y', 22.5, (17, 0.25, 9.6))),   # astillas
          C((16.4, 0, 11.6), (17.0, 0.4, 11.9), 'madera_clara', rot=('y', -22.5, (16.7, 0.2, 11.75)))]
    for x, z in ((17.0, 10.4), (17.6, 11.2), (16.4, 13.4), (4.6, -0.8)):
        cs.append(C((x, 0, z), (x + 0.5, 0.3, z + 0.25), 'excremento'))
    for y in (4.6, 5.8):   # mordidas en la orilla del tablón del frente (abajo a la izquierda)
        cs.append(C((1.8, y - 4.4, 16.02), (2.6, y - 3.9, 16.1), 'madera_clara'))
    return cs


def _como_terminal(cs):
    k = 12.4 / 14
    ey = lambda y: round(1 + (y - 1) * k, 3)
    return [dict(c, a=[c['a'][0], ey(c['a'][1]), c['a'][2] + 0.7], b=[c['b'][0], ey(c['b'][1]), c['b'][2] + 0.7]) for c in cs]


def rasgunos_terminal():
    """Encima de la terminal: zarpazos brillantes en el marco y el cuerpo, el puño roído y excremento en la charola."""
    cs = []
    for x0, y0, cara_z in ((2.1, 9.0, 3.2), (13.1, 5.0, 3.2), (3.3, 4.4, 1.6)):
        for k in range(3):
            x = x0 + k * 0.28
            cs.append(C((x, y0 + k * 0.2, cara_z), (x + 0.12, y0 + 2.6 + k * 0.2, cara_z + 0.06), 'hierro_filo',
                        rot=('z', 22.5, (x, y0, cara_z))))
    for x in (5.0, 8.4, 10.6):   # rayones abajo del contador
        cs.append(C((x, 4.55, 1.6), (x + 1.6, 4.65, 1.66), 'hierro_filo', rot=('z', -22.5, (x, 4.6, 1.6))))
    cs += [C((14.85, 12.3, 3.0), (15.1, 12.7, 3.7), 'madera_clara'), C((15.4, 12.6, 3.3), (15.65, 13.0, 3.9), 'madera_clara')]   # puño roído
    for x, z in ((5.2, 2.2), (6.0, 2.9), (9.4, 2.4), (10.4, 3.0)):
        cs.append(C((x, 2.4, z), (x + 0.5, 2.7, z + 0.25), 'excremento'))      # en la charola
    return _como_terminal(cs)


def modelos_ratas():
    D = os.path.join(A, '..', '..', 'data', 'imcraftprof')
    rot = {'south': 0, 'west': 90, 'north': 180, 'east': 270}
    for i, fn in (('rata', rata), ('rata_muerta', rata_muerta), ('trampa_ratas', trampa_ratas), ('veneno_ratas', veneno_ratas)):
        escribir_modelo(i, fn(), D_PIEZA, 'alm3d')
    escribir_modelo('almacen_agujero', agujero_rata(), None, 'alm3d', 'block')
    escribir_modelo('terminal_rasgunos', rasgunos_terminal(), None, 'alm3d', 'block')
    partes = []
    for f, y in rot.items():
        r = {'y': y} if y else {}
        partes.append({'when': {'facing': f}, 'apply': dict({'model': 'imcraftprof:block/terminal_directa'}, **r)})
        partes.append({'when': {'facing': f, 'rasgunos': 'true'}, 'apply': dict({'model': 'imcraftprof:block/terminal_rasgunos'}, **r)})
    _json(os.path.join(A, 'blockstates', 'terminal_directa.json'), {'multipart': partes})
    ruta = os.path.join(A, 'blockstates', 'arcon_chico.json')
    bs = json.load(open(ruta, encoding='utf-8'))
    bs['multipart'] = [x for x in bs['multipart'] if 'agujero' not in x['when']]
    for f, y in rot.items():
        r = {'y': y} if y else {}
        bs['multipart'].append({'when': {'facing': f, 'agujero': 'true'}, 'apply': dict({'model': 'imcraftprof:block/almacen_agujero'}, **r)})
    _json(ruta, bs)
    ings, n, mod = RECETAS['trampa_ratas']
    _json(os.path.join(D, 'recipes', 'trampa_ratas.json'), {'type': 'imcraftprof:con_cantidades', 'ingredientes': ings, 'result': {'item': P_ + 'trampa_ratas'}})
    for idioma, k in (('es_mx', 0), ('es_es', 0), ('en_us', 1)):
        ruta = os.path.join(A, 'lang', idioma + '.json')
        datos = json.load(open(ruta, encoding='utf-8'))
        for i in ('trampa_ratas', 'veneno_ratas', 'rata_muerta', 'rata'):
            datos['item.imcraftprof.' + i] = NOMBRES[i][k]
        _json(ruta, datos)
    print('ratas: 4 objetos, agujero, rasguños, estados, receta e idiomas')


# ------------------------------------------------------------------ 5.14.5: cámara fría y congelador
MATERIALES.update({
    'blanco_aparato': ((222, 224, 220), 'metal', 0.04), 'blanco_aparato_os': ((176, 180, 178), 'metal', 0.05),
    'escarcha': ((214, 236, 248), 'piedra', 0.10), 'escarcha_b': ((236, 248, 255), 'piedra', 0.06),
    'aletas': ((150, 160, 168), 'metal', 0.05),
})
NOMBRES.update({'camara_fria': ('Equipo de cámara fría', 'Cold room unit'), 'equipo_congelador': ('Equipo de congelador', 'Freezer unit')})
RECETAS.update({
    'camara_fria': ([I('vehicle_restored:servo_motor'), I(P_ + 'bobina_cobre', 2), I(P_ + 'manometro'), P('placa', 'hierro', 2),
                     I(P_ + 'alambre_cobre', 8)], 1, 'vehicle_restored'),
    'equipo_congelador': ([I('vehicle_restored:servo_motor'), I(P_ + 'bobina_cobre'), I(P_ + 'manometro'), P('placa', 'acero', 2),
                           I(P_ + 'alambre_cobre', 8), I('minecraft:glass_pane')], 1, 'vehicle_restored'),
})


def unidad_condensadora(x0, congelador=False):
    """Unidad colgada atrás (z negativo, pegada a la cara norte): gabinete blanco con rejilla, ventilador, compresor,
    tubos de cobre que entran al contenedor y la placa de datos. El congelador lleva franja azul y su manómetro."""
    x1 = x0 + 6.4
    cs = [C((x0, 2, -2.8), (x1, 10, -0.2), 'blanco_aparato'),
          C((x0 - 0.2, 1.6, -3.0), (x1 + 0.2, 2.0, -0.2), 'blanco_aparato_os')]                       # base
    cs += [C((x0 + 0.6, 2.6, -2.95), (x1 - 0.6, 9.4, -2.8), 'molde_hueco')]                           # hueco de la rejilla
    for k in range(7): cs.append(C((x0 + 0.6, 2.9 + k * 0.95, -3.05), (x1 - 0.6, 3.25 + k * 0.95, -2.85), 'aletas'))   # rejilla
    xc = (x0 + x1) / 2
    cs += [C((xc - 0.5, 5.6, -2.9), (xc + 0.5, 6.6, -2.7), 'fierro_negro'),                            # eje del ventilador
           C((xc - 2.2, 5.9, -2.85), (xc + 2.2, 6.3, -2.75), 'acero', rot=('z', 45, (xc, 6.1, -2.8))),
           C((xc - 2.2, 5.9, -2.85), (xc + 2.2, 6.3, -2.75), 'acero', rot=('z', -45, (xc, 6.1, -2.8)))]   # aspas
    cs += [C((x1 - 0.1, 3, -2.2), (x1 + 0.4, 6, -0.8), 'pintura_motor'),                               # compresor asomado
           C((x0 + 1, 10, -1.2), (x0 + 1.6, 11.6, -0.6), 'cobre'), C((x0 + 1, 11.0, -0.6), (x0 + 1.6, 11.6, 0.2), 'cobre'),   # tubos
           C((x0 + 2.4, 10, -1.2), (x0 + 3.0, 11.0, -0.6), 'cobre'), C((x0 + 2.4, 10.4, -0.6), (x0 + 3.0, 11.0, 0.2), 'cobre'),
           C((x0 + 0.8, 10.8, -0.1), (x0 + 3.2, 11.8, 0.1), 'hule')]                                   # pasamuros
    cs += [C((x0 + 3.6, 8.4, -2.95), (x1 - 0.8, 9.2, -2.85), 'laton')]                                # placa de datos
    for x in (x0 + 0.4, x1 - 0.4):
        cs += [C((x - 0.3, 6, -0.2), (x + 0.3, 7, 0.1), 'acero_filo')]                                 # soportes
    if congelador:
        cs += [C((x0, 9.2, -2.9), (x1, 9.8, -2.8), 'azul'),                                            # franja azul
               C((x0 + 1, 8.1, -3.1), (x0 + 2.6, 9.7, -2.9), 'laton'), C((x0 + 1.3, 8.4, -3.15), (x0 + 2.3, 9.4, -3.1), 'blanco')]
    return cs


def camara_puesta():
    return unidad_condensadora(1.0)


def congelador_puesto():
    return unidad_condensadora(8.6, True)


def escarcha():
    """Escarcha cuando está encendida: en las esquinas del frente (lo que la terminal no tapa), arriba y en las unidades."""
    import random
    r = random.Random('escarcha')
    cs = []
    for x0, x1 in ((0.05, 1.0), (15.0, 15.95)):
        y = 0.6
        while y < 15.4:
            h = r.uniform(0.6, 2.2)
            m = 'escarcha' if r.random() < 0.6 else 'escarcha_b'
            cs.append(C((x0, y, 16.02), (x1, min(15.6, y + h), 16.12), m))
            y += h + r.uniform(0.3, 1.4)
    for k in range(6):
        a, b = r.uniform(1, 12.5), r.uniform(1, 12.5)
        cs.append(C((a, 16.02, b), (a + r.uniform(1, 3), 16.1, b + r.uniform(1, 3)), 'escarcha'))
    for x0 in (1.0, 8.6):   # sobre las rejillas de las unidades
        cs.append(C((x0 + 0.4, 2.4, -3.12), (x0 + 6.0, 3.2, -3.06), 'escarcha_b'))
        cs.append(C((x0 + 0.4, 9.6, -3.12), (x0 + 6.0, 10.0, -3.06), 'escarcha'))
    return cs


def camara_obj():
    return mover(unidad_condensadora(4.8), 0, 1.0, 9.5)


def congelador_obj():
    return mover(unidad_condensadora(4.8, True), 0, 1.0, 9.5)


def modelos_frio():
    D = os.path.join(A, '..', '..', 'data', 'imcraftprof')
    rot = {'south': 0, 'west': 90, 'north': 180, 'east': 270}
    escribir_modelo('camara_fria', camara_obj(), D_PIEZA, 'alm3d')
    escribir_modelo('equipo_congelador', congelador_obj(), D_PIEZA, 'alm3d')
    escribir_modelo('almacen_camara', camara_puesta(), None, 'alm3d', 'block')
    escribir_modelo('almacen_congelador', congelador_puesto(), None, 'alm3d', 'block')
    escribir_modelo('almacen_escarcha', escarcha(), None, 'alm3d', 'block')
    for i in ('gabinete_mediano', 'contenedor_grande', 'boveda_industrial'):
        ruta = os.path.join(A, 'blockstates', i + '.json')
        bs = json.load(open(ruta, encoding='utf-8'))
        bs['multipart'] = [x for x in bs['multipart'] if 'camara' not in x['when'] and 'helado' not in x['when']]
        for f, y in rot.items():
            r = {'y': y} if y else {}
            bs['multipart'] += [{'when': {'facing': f, 'camara': '1|2'}, 'apply': dict({'model': 'imcraftprof:block/almacen_camara'}, **r)},
                                {'when': {'facing': f, 'camara': '2'}, 'apply': dict({'model': 'imcraftprof:block/almacen_congelador'}, **r)},
                                {'when': {'facing': f, 'helado': 'true'}, 'apply': dict({'model': 'imcraftprof:block/almacen_escarcha'}, **r)}]
        _json(ruta, bs)
    for i in ('camara_fria', 'equipo_congelador'):
        ings, n, mod = RECETAS[i]
        r = {'type': 'imcraftprof:con_cantidades', 'ingredientes': ings, 'result': {'item': P_ + i}}
        if mod: r = dict({'conditions': [{'type': 'forge:mod_loaded', 'modid': mod}]}, **r)
        _json(os.path.join(D, 'recipes', i + '.json'), r)
    for idioma, k in (('es_mx', 0), ('es_es', 0), ('en_us', 1)):
        ruta = os.path.join(A, 'lang', idioma + '.json')
        datos = json.load(open(ruta, encoding='utf-8'))
        for i in ('camara_fria', 'equipo_congelador'):
            datos['item.imcraftprof.' + i] = NOMBRES[i][k]
        _json(ruta, datos)
    print('frío: 2 equipos, unidades puestas, escarcha, estados, recetas e idiomas')


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] == 'vista':
        sal = sys.argv[2] if len(sys.argv) > 2 else 'almacen3d.html'
        nota = ('Propuesta: nada está en el mod. Los contenedores no tienen ventana: se usan con la terminal, que casa con la toma '
                'del frente (igual en los cuatro). La terminal de acceso directo no usa corriente: fichero, contador de rodillos, '
                'manivela y charola. Botón «Interfaz» = cómo se vería su ventana (se puede usar).')
        n = vista_html(grupos(), sal, 'Almacenamiento propio (propuesta 5.14)', nota)
        con_interfaz(sal)
        print(n, 'piezas ->', sal)
    elif len(sys.argv) > 1 and sys.argv[1] == 'vista5141':
        sal = sys.argv[2] if len(sys.argv) > 2 else 'almacen5141.html'
        n = vista_html(grupos_5141(), sal, 'Almacenamiento 5.14.1 (propuesta)',
                       'Propuesta: nada está en el mod. Revista «Bodegas y almacenes» (portada y contraportada), librito DIY y los '
                       'tres juegos de ampliación (mejoran el contenedor sin vaciarlo). Gira el modelo; «Como en el inventario» = el ícono.')
        print(n, 'piezas ->', sal)
    elif len(sys.argv) > 1 and sys.argv[1] == 'modelos':
        modelos()
        modelos_ratas()
        modelos_frio()
    elif len(sys.argv) > 1 and sys.argv[1] == 'ratas':
        modelos_ratas()
    elif len(sys.argv) > 1 and sys.argv[1] == 'frio':
        modelos_frio()
    else:
        print(__doc__)

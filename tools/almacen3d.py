"""Almacenamiento propio (propuesta 5.14, docs/PROPUESTA_ALMACENAMIENTO.md) en 3D realista (núcleo: tools/real3d_core.py).
Cuatro contenedores (bloques de 16 px, frente = sur), la terminal de acceso directo (sin corriente; se monta en su propio
bloque pegada a la cara del contenedor, z 0..3.6 de su bloque) y la terminal pegada a cada contenedor.
El visor lleva además la maqueta de la ventana de la terminal (tools/almacen_interfaz.html).
Uso:
  python3 tools/almacen3d.py vista salida.html   -> visor 3D + interfaz (no toca el mod)
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from real3d_core import caja as C, vista_html, MATERIALES

MATERIALES.update({
    'tablon': ((168, 122, 74), 'veta', 0.10), 'tablon_b': ((150, 106, 62), 'veta', 0.10),
    'lamina_gris': ((104, 116, 108), 'metal', 0.05), 'lamina_gris_os': ((80, 90, 84), 'metal', 0.05),
    'pintura_azul': ((52, 88, 126), 'metal', 0.05), 'pintura_azul_os': ((38, 64, 94), 'metal', 0.05),
    'acero_pesado': ((92, 100, 110), 'metal', 0.06), 'acero_pesado_os': ((66, 72, 80), 'metal', 0.06),
    'aviso_amarillo': ((228, 180, 40), 'liso', 0.05), 'aviso_negro': ((34, 34, 36), 'liso', 0.04),
    'goma': ((36, 36, 38), 'piedra', 0.05),
})

D_BLOQUE = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]}}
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
    return [('Contenedores', g1), ('Terminal', g2), ('Terminal pegada', g3)]


def con_interfaz(salida):
    """Mete la maqueta de la ventana de la terminal en el visor (botón «Interfaz»)."""
    html = open(salida, encoding='utf-8').read()
    ui = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'almacen_interfaz.html'), encoding='utf-8').read()
    html = html.replace('<button class="m" id="bgiro">Girar</button>', '<button class="m" id="bgiro">Girar</button><button class="m" id="bui">🖥 Interfaz</button>', 1)
    html = html.replace('</body>', ui + '\n</body>', 1)
    open(salida, 'w', encoding='utf-8').write(html)


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] == 'vista':
        sal = sys.argv[2] if len(sys.argv) > 2 else 'almacen3d.html'
        nota = ('Propuesta: nada está en el mod. Los contenedores no tienen ventana: se usan con la terminal, que casa con la toma '
                'del frente (igual en los cuatro). La terminal de acceso directo no usa corriente: fichero, contador de rodillos, '
                'manivela y charola. Botón «Interfaz» = cómo se vería su ventana (se puede usar).')
        n = vista_html(grupos(), sal, 'Almacenamiento propio (propuesta 5.14)', nota)
        con_interfaz(sal)
        print(n, 'piezas ->', sal)
    else:
        print(__doc__)

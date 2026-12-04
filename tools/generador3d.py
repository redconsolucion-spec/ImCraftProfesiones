"""Generador armado (propuesta 5.15.2, docs/PROPUESTA_ENERGIA.md) en 3D realista (núcleo: tools/real3d_core.py).
Ocupa 2 bloques (x 0..32, frente = sur, z 16). El bastidor lleva el depósito; encima: centralita, alternador, poste de izaje,
motor (de Vehicle Restored -> diésel -> con turbo), filtro de aire, salida de gases, radiador, baterías y carcasa.
Uso:
  python3 tools/generador3d.py vista salida.html   -> visor 3D + maqueta de la ventana (no toca el mod)
  python3 tools/generador3d.py mod                 -> 5.15.2: escribe al mod modelos (bastidor, piezas puestas, objetos),
                                                       blockstate, recetas, botín del bloque e idiomas
"""
import os, sys, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from real3d_core import caja as C, vista_html, MATERIALES, escribir_modelo, A

MATERIALES.update({
    'naranja_gen': ((214, 98, 26), 'metal', 0.05), 'naranja_gen_os': ((168, 72, 18), 'metal', 0.05),
    'motor_negro': ((42, 43, 46), 'metal', 0.07), 'motor_negro_b': ((62, 64, 68), 'metal', 0.06),
    'motor_gris': ((128, 132, 136), 'metal', 0.06), 'motor_gris_os': ((92, 96, 100), 'metal', 0.06),
    'aleta_rad': ((70, 72, 76), 'metal', 0.05), 'pantalla_lcd': ((88, 170, 110), 'liso', 0.03),
    'pintura_roja': ((196, 36, 30), 'liso', 0.04), 'manguera_negra': ((30, 30, 32), 'piedra', 0.05),
    'cable_rojo': ((200, 52, 34), 'liso', 0.04), 'bateria_negra': ((34, 36, 40), 'liso', 0.04),
    'garrafa_roja': ((178, 40, 32), 'liso', 0.05), 'garrafa_verde': ((70, 130, 60), 'liso', 0.05),
    'garrafa_amarilla': ((214, 170, 40), 'liso', 0.05), 'aluminio': ((188, 192, 196), 'metal', 0.04),
})


def mover(cs, dx, dy, dz):
    return [dict(c, a=[c['a'][0] + dx, c['a'][1] + dy, c['a'][2] + dz], b=[c['b'][0] + dx, c['b'][1] + dy, c['b'][2] + dz],
                 r=(c['r'][0], c['r'][1], (c['r'][2][0] + dx, c['r'][2][1] + dy, c['r'][2][2] + dz)) if c['r'] else None) for c in cs]


def escalar(cs, k, centro=(8, 0, 8)):
    def p(v): return [round(centro[i] + (v[i] - centro[i]) * k, 3) for i in range(3)]
    return [dict(c, a=p(c['a']), b=p(c['b']), r=(c['r'][0], c['r'][1], tuple(p(c['r'][2]))) if c['r'] else None) for c in cs]


def como_objeto(cs, lado=14):
    """Centra y escala unas cajas para que quepan en el cubo de un objeto."""
    xs = [v for c in cs for v in (c['a'][0], c['b'][0])]
    ys = [v for c in cs for v in (c['a'][1], c['b'][1])]
    zs = [v for c in cs for v in (c['a'][2], c['b'][2])]
    k = min(1.0, lado / max(max(xs) - min(xs), max(ys) - min(ys), max(zs) - min(zs)))
    cx, cz = (max(xs) + min(xs)) / 2, (max(zs) + min(zs)) / 2
    cs = mover(cs, 8 - cx, -min(ys), 8 - cz)
    return mover(escalar(cs, k, (8, 0, 8)), 0, (16 - (max(ys) - min(ys)) * k) / 2, 0)


def tornillo(x, y, z, r=0.3, m='acero_filo'):
    return C((x - r, y - r, z), (x + r, y + r, z + 0.25), m)


# ------------------------------------------------------------------ bastidor con depósito
def bastidor():
    cs = []
    for z0, z1 in ((0, 1.4), (14.6, 16)):   # largueros en C
        cs += [C((0, 0.6, z0), (32, 2.6, z1), 'naranja_gen'), C((0.4, 1.0, z0 + (0.4 if z0 else 0)), (31.6, 2.2, z1 - (0 if z0 else 0.4)), 'naranja_gen_os', caras=['north' if z0 else 'south'])]
    for x in (0, 30.4):   # cabezales
        cs.append(C((x, 0.6, 1.4), (x + 1.6, 2.6, 14.6), 'naranja_gen'))
    for x in (5.5, 24.5):   # patines
        cs += [C((x, 0, 0), (x + 2.2, 0.6, 16), 'naranja_gen_os')]
    cs += [C((2, 0.8, 2), (30, 2.4, 14), 'naranja_gen_os')]                               # depósito integrado
    for x in range(4, 29, 6): cs.append(C((x, 2.4, 2.5), (x + 0.8, 2.6, 13.5), 'naranja_gen'))   # costillas del depósito
    for x0 in (3, 11, 19):   # ventanas de aligerado en el larguero del frente
        cs.append(C((x0, 1.2, 16), (x0 + 5, 2.0, 16.05), 'molde_hueco'))
    cs += [C((26.5, 2.6, 12.2), (28, 3.4, 13.7), 'motor_negro'), C((26.3, 3.4, 12.0), (28.2, 3.8, 13.9), 'motor_gris')]   # tapón de llenado
    cs += [C((21, 1.0, 16), (24, 2.2, 16.15), 'laton'), C((21.3, 1.15, 16.15), (23.7, 2.05, 16.2), 'blanco'),
           C((21.5, 1.3, 16.2), (22.6, 1.9, 16.25), 'verde')]                             # medidor de nivel
    for x in (1.0, 31.0):
        for z in (0.7, 15.3): cs.append(C((x - 0.5, 2.6, z - 0.5), (x + 0.5, 2.9, z + 0.5), 'acero_filo'))   # orejas de izaje
    for x in (2, 8, 14, 20, 26, 30):
        cs.append(tornillo(x, 1.6, 16.0))
    return cs


def tanque_extra():
    """Tanque de silla en el larguero de atrás (más autonomía)."""
    cs = [C((3, 2.6, 0.2), (12.5, 5.4, 3.2), 'naranja_gen_os'), C((3.2, 2.8, 0.0), (12.3, 5.2, 0.2), 'naranja_gen_os')]
    for x in (4, 11.4): cs.append(C((x, 2.5, 0), (x + 0.6, 5.6, 3.4), 'fierro_negro'))   # flejes
    cs += [C((11.6, 5.4, 1.2), (12.4, 6.0, 2.0), 'motor_gris'), C((7, 2.8, 3.2), (7.6, 3.4, 4.6), 'manguera_negra')]
    return cs


def toma_deposito():
    """Toma rápida para el depósito grande: válvula de latón, acople y manguera corta al frente del bastidor."""
    return [C((27.2, 1.0, 16), (29.4, 2.4, 16.6), 'laton'), C((27.6, 1.3, 16.6), (29.0, 2.1, 17.6), 'laton'),
            C((28.0, 1.5, 17.6), (28.6, 1.9, 18.4), 'acero_filo'), C((26.9, 2.4, 16.1), (29.7, 2.7, 16.5), 'pintura_roja'),   # palanca
            C((27.9, 0.6, 17.0), (28.7, 1.4, 17.4), 'manguera_negra')]


# ------------------------------------------------------------------ centralita
def centralita(transferencia=False):
    cs = [C((0.6, 2.6, 3), (7, 14.5, 13.4), 'naranja_gen'),
          C((0.8, 14.5, 2.8), (6.8, 15.0, 13.6), 'naranja_gen_os')]                        # techo
    cs += [C((1.2, 9.6, 13.4), (6.4, 13.8, 13.55), 'naranja_gen_os'),                     # puerta superior
           C((1.8, 11.2, 13.55), (5.8, 13.4, 13.7), 'motor_negro'),                       # controlador
           C((2.2, 12.2, 13.7), (4.6, 13.1, 13.75), 'pantalla_lcd')]
    for k, m in enumerate(('verde', 'rojo', 'blanco', 'blanco')):
        cs.append(C((2.2 + k * 0.9, 11.5, 13.7), (2.8 + k * 0.9, 11.9, 13.8), m))      # botones
    cs += [C((2.8, 8.2, 13.4), (4.8, 9.6, 13.6), 'amarillo'),                             # paro de emergencia
           C((3.3, 8.5, 13.6), (4.3, 9.3, 14.1), 'pintura_roja')]
    cs += [C((1.2, 3.0, 13.4), (6.4, 7.8, 13.55), 'naranja_gen_os'),                      # puerta inferior
           C((2.6, 4.6, 13.55), (4.6, 6.6, 13.7), 'motor_negro'), C((3.2, 5.2, 13.7), (4.0, 6.0, 13.8), 'azul'),   # disyuntor
           C((5.8, 5.0, 13.55), (6.2, 6.2, 13.75), 'acero_filo')]                         # manija
    cs += [C((5.6, 12.6, 13.4), (6.2, 13.2, 13.55), 'blanco')]                            # etiqueta
    cs += [C((7, 6, 6), (8.2, 6.8, 6.8), 'motor_gris'), C((7, 7.2, 6), (8.2, 8.0, 6.8), 'motor_gris')]   # conduit al alternador
    if transferencia:   # caja de transferencia automática colgada al costado izquierdo
        cs += [C((-1.6, 5, 4.5), (0.6, 11, 11.5), 'motor_gris'), C((-1.8, 9.6, 5.2), (-1.6, 10.4, 6.0), 'verde'),
               C((-1.8, 9.6, 6.6), (-1.6, 10.4, 7.4), 'amarillo'), C((-1.8, 6.0, 5.4), (-1.6, 8.8, 10.6), 'motor_negro'),
               C((-1.8, 6.4, 5.8), (-1.65, 8.4, 10.2), 'pantalla_lcd')]
    return cs


# ------------------------------------------------------------------ alternador y poste
def alternador(reforzado=False):
    cs = [C((7.6, 3.6, 4.4), (12.6, 10.8, 11.6), 'naranja_gen'), C((7.6, 4.2, 3.8), (12.6, 10.2, 12.2), 'naranja_gen'),
          C((7.6, 3.0, 5.0), (12.6, 11.4, 11.0), 'naranja_gen')]                           # cuerpo redondeado
    for k in range(8): cs.append(C((7.9 + k * 0.6, 4.4, 12.2), (8.2 + k * 0.6, 9.6, 12.3), 'motor_negro'))   # rejilla
    for k in range(8): cs.append(C((7.9 + k * 0.6, 4.4, 3.7), (8.2 + k * 0.6, 9.6, 3.8), 'motor_negro'))
    if reforzado:
        for k in range(8): cs.append(C((7.95 + k * 0.6, 4.6, 12.15), (8.15 + k * 0.6, 9.4, 12.2), 'cobre'))
        cs.append(C((9, 10.4, 12.0), (11.4, 11.0, 12.25), 'cobre'))
    cs += [C((12.6, 5, 5.5), (13.2, 9.6, 10.5), 'motor_negro'),                           # brida al motor
           C((8.6, 2.6, 5), (11.6, 3.0, 11), 'fierro_negro'),                              # pata
           C((8.8, 10.6, 11.2), (11.0, 11.2, 12.4), 'blanco')]                            # placa de datos
    return cs


def poste():
    return [C((12.8, 2.6, 7), (14.2, 15.6, 9), 'naranja_gen'), C((12.6, 15.6, 6.8), (14.4, 16.0, 9.2), 'naranja_gen_os'),
            C((13.2, 14.2, 9.0), (13.8, 15.2, 9.3), 'amarillo'), C((12.9, 14.6, 7.6), (14.1, 15.0, 8.4), 'acero_filo')]


# ------------------------------------------------------------------ motores
def motor_vr():
    """Motor de gasolina tomado de un auto (Vehicle Restored): bloque gris, tapa de punterías, múltiple y bujías."""
    cs = [C((14.4, 3.2, 5), (22, 9.4, 11), 'motor_gris'), C((14.8, 9.4, 5.6), (21.6, 10.6, 10.4), 'motor_gris_os'),   # bloque y cabeza
          C((15.2, 10.6, 6.2), (21.2, 11.4, 9.8), 'pintura_roja'),                                                   # tapa de punterías
          C((14.4, 2.6, 5.4), (22, 3.2, 10.6), 'motor_negro')]                                                       # cárter
    for k in range(4): cs += [C((15.8 + k * 1.5, 10.2, 10.4), (16.4 + k * 1.5, 10.8, 11.6), 'manguera_negra'),
                              C((15.8 + k * 1.5, 10.2, 11.6), (16.4 + k * 1.5, 10.4, 12.2), 'blanco')]           # cables de bujía
    cs += [C((15, 7.6, 11), (21, 8.6, 12.2), 'motor_negro'), C((19, 7.8, 12.2), (20.4, 8.4, 12.8), 'motor_negro')]   # múltiple
    cs += [C((22, 4, 6.5), (23, 8, 9.5), 'motor_negro'), C((23, 5, 7.0), (23.4, 7, 9.0), 'acero_filo')]            # polea
    cs += [C((13.2, 6, 6.8), (14.4, 8.4, 9.2), 'motor_negro')]                                                       # acople
    cs += [C((16, 3.6, 11), (17.6, 5.4, 12.0), 'motor_negro')]                                                       # bomba de gasolina
    return cs


def motor_diesel():
    """Motor diésel industrial: bloque negro largo de 6 cilindros, inyectores, múltiples, filtro de aceite y bomba."""
    cs = [C((13.6, 3.0, 4.4), (23.6, 10.4, 11.6), 'motor_negro'), C((13.8, 10.4, 5.0), (23.4, 12.0, 11.0), 'motor_negro_b'),
          C((14.2, 12.0, 5.6), (23.0, 12.8, 10.4), 'motor_negro'), C((13.6, 2.2, 5), (23.6, 3.0, 11), 'motor_negro_b')]
    for k in range(6):
        x = 14.6 + k * 1.45
        cs += [C((x, 12.8, 7.4), (x + 0.6, 13.6, 8.0), 'acero_filo'), C((x + 0.1, 13.2, 8.0), (x + 0.4, 13.4, 9.6), 'acero_filo')]   # inyectores
    cs += [C((14.2, 8.6, 11.6), (23, 9.8, 12.6), 'motor_gris'),                                          # múltiple de escape
           C((15.4, 3.6, 11.6), (18.2, 7.6, 12.8), 'motor_gris_os'),                                    # bomba de inyección
           C((19.2, 4.0, 11.6), (20.6, 6.6, 12.9), 'aluminio'), C((19.2, 6.6, 11.8), (20.6, 7.0, 12.7), 'motor_negro'),   # filtro de aceite
           C((21.4, 3.6, 11.6), (23.2, 7.6, 12.6), 'motor_negro_b')]                                    # enfriador
    cs += [C((23.6, 4, 6), (24.6, 9, 10), 'motor_negro_b'), C((24.6, 5.6, 7.2), (25, 7.4, 8.8), 'acero_filo')]   # polea
    cs += [C((12.8, 5.2, 6), (13.6, 9.6, 10), 'motor_negro_b')]                                         # carcasa del volante
    cs += [C((14, 10.6, 11.0), (16.6, 11.6, 12.4), 'cable_rojo')]                                       # cableado
    return cs


def turbo():
    """Turbocompresor: caracol de escape, carcasa del compresor y tubos al múltiple y al filtro."""
    return [C((19.4, 10.0, 12.6), (22.0, 12.6, 14.4), 'motor_gris_os'), C((19.8, 10.4, 14.4), (21.6, 12.2, 15.2), 'aluminio'),
            C((20.3, 10.9, 15.2), (21.1, 11.7, 15.6), 'motor_negro'), C((22.0, 10.6, 12.8), (23.0, 11.8, 14.0), 'motor_gris'),
            C((19.6, 9.6, 12.4), (21.8, 10.0, 13.0), 'motor_gris'), C((17.4, 12.0, 13.2), (19.4, 12.8, 14.0), 'manguera_negra'),
            C((16.6, 12.0, 11.2), (17.4, 12.8, 14.0), 'manguera_negra')]


# ------------------------------------------------------------------ filtro, escape, radiador, arranque, carcasa
def filtro(doble=False):
    cs = [C((14.4, 11.2, 12.4), (17.2, 14.0, 15.4), 'motor_negro'), C((14.0, 11.6, 12.8), (17.6, 13.6, 15.0), 'motor_negro'),
          C((15.4, 12.2, 15.4), (16.2, 13.0, 15.7), 'pintura_roja'),                                    # tuerca roja
          C((15.4, 10.4, 13.4), (16.4, 11.2, 14.2), 'manguera_negra'), C((15.4, 9.8, 12.0), (16.4, 10.6, 14.2), 'manguera_negra')]
    if doble:   # prefiltro ciclónico arriba
        cs += [C((14.8, 14.0, 13.0), (16.8, 15.6, 15.0), 'vidrio'), C((14.6, 15.6, 12.8), (17.0, 16.0, 15.2), 'motor_negro'),
               C((15.4, 14.0, 13.6), (16.2, 14.8, 14.4), 'tierra')]
    return cs


def salida_gases(silenciador=0):
    cs = [C((18.6, 12.0, 9.6), (19.6, 15.0, 10.6), 'motor_gris'), C((18.4, 13.0, 9.4), (19.8, 13.4, 10.8), 'motor_negro')]
    if silenciador == 0:   # tubo con tapa de lluvia
        cs += [C((18.6, 15.0, 9.6), (19.6, 16.0, 10.6), 'oxido'), C((18.4, 16.0, 9.4), (19.8, 16.2, 10.8), 'motor_gris_os')]
    elif silenciador == 1:   # silenciador horizontal
        cs += [C((15.6, 14.6, 8.2), (22.6, 16.4, 11.8), 'motor_gris'), C((15.4, 14.8, 8.4), (15.6, 16.2, 11.6), 'motor_gris_os'),
               C((22.6, 15.2, 9.6), (24.0, 15.8, 10.4), 'oxido'), C((17, 14.4, 9.4), (17.6, 14.6, 10.6), 'fierro_negro'),
               C((21, 14.4, 9.4), (21.6, 14.6, 10.6), 'fierro_negro')]
    else:   # silenciador residencial: más largo, doble cámara y aislante
        cs += [C((14.6, 14.6, 7.6), (24.6, 16.8, 12.4), 'aluminio'), C((14.4, 14.8, 7.8), (14.6, 16.6, 12.2), 'motor_gris_os'),
               C((24.6, 14.8, 7.8), (24.8, 16.6, 12.2), 'motor_gris_os'), C((19.4, 14.6, 7.5), (19.8, 16.9, 12.5), 'motor_gris_os'),
               C((24.8, 15.4, 9.6), (26.0, 16.0, 10.4), 'oxido')]
    return cs


def radiador(ventilador=False):
    cs = [C((25.4, 2.6, 2.6), (26.4, 15.2, 13.4), 'motor_negro'), C((25.2, 15.2, 2.4), (30.8, 15.8, 13.6), 'motor_negro'),
          C((30, 2.6, 2.6), (31, 15.2, 13.4), 'motor_negro'),                                           # marco
          C((26.4, 3.2, 3.0), (30, 14.6, 13.0), 'aleta_rad')]                                           # panal
    for k in range(10): cs.append(C((26.4, 3.6 + k * 1.1, 13.0), (30, 3.9 + k * 1.1, 13.1), 'motor_negro_b'))   # aletas al frente
    cs += [C((26.4, 14.6, 4), (30, 15.2, 12), 'motor_negro_b'), C((27.6, 15.8, 6), (28.8, 16.4, 7.2), 'motor_gris')]   # tanque y tapón
    cs += [C((24, 11, 9), (25.4, 12, 10), 'manguera_negra'), C((24, 4, 9), (25.4, 5, 10), 'manguera_negra')]          # mangueras
    cs += [C((25.0, 2.6, 2.6), (31.4, 3.0, 13.4), 'fierro_negro')]                                        # soporte
    if ventilador:   # ventilador eléctrico del lado del motor
        cs += [C((24.4, 4, 4), (25.4, 14, 12), 'motor_gris_os'), C((24.0, 7.8, 7.6), (24.4, 10.2, 8.4), 'motor_negro'),
               C((24.1, 6, 7.8), (24.3, 12, 8.2), 'aluminio', rot=('x', 45, (24.2, 9, 8))),
               C((24.1, 6, 7.8), (24.3, 12, 8.2), 'aluminio', rot=('x', -45, (24.2, 9, 8))),
               C((24.4, 13.2, 11.2), (25.4, 14.0, 13.0), 'cable_rojo')]
    return cs


def arranque():
    """Puesta en marcha: dos baterías en el bastidor y el motor de arranque con sus cables."""
    cs = [C((14.2, 2.6, 12.4), (17.4, 5.0, 15.0), 'bateria_negra'), C((17.8, 2.6, 12.4), (21.0, 5.0, 15.0), 'bateria_negra')]
    for x in (14.8, 16.6, 18.4, 20.2): cs.append(C((x, 5.0, 13.2), (x + 0.5, 5.4, 13.7), 'pintura_roja' if x in (14.8, 18.4) else 'motor_gris'))
    cs += [C((14.0, 3.4, 11.6), (16.0, 5.0, 12.4), 'motor_gris_os'), C((14.6, 5.0, 11.8), (15.2, 6.4, 12.4), 'cable_rojo'),
           C((15.0, 5.2, 12.4), (15.4, 5.6, 13.2), 'cable_rojo')]
    return cs


def carcasa():
    """Carcasa insonorizada: paneles con rejillas, puertas con manijas, salida arriba y bisagras."""
    cs = [C((0, 2.6, 0.2), (32, 16.6, 0.8), 'naranja_gen'), C((0, 2.6, 15.2), (32, 16.6, 15.8), 'naranja_gen'),
          C((0, 2.6, 0.8), (0.6, 16.6, 15.2), 'naranja_gen'), C((31.2, 2.6, 0.8), (31.8, 16.6, 15.2), 'naranja_gen'),
          C((0, 16.6, 0.2), (32, 17.2, 15.8), 'naranja_gen_os')]
    for x0 in (1.5, 11.5, 21.5):   # puertas al frente
        cs += [C((x0, 3.4, 15.8), (x0 + 9, 15.6, 15.9), 'naranja_gen_os'), C((x0 + 7.6, 8.4, 15.9), (x0 + 8.2, 10.4, 16.3), 'acero_filo')]
        for k in range(6): cs.append(C((x0 + 1, 11 + k * 0.7, 15.9), (x0 + 6.5, 11.3 + k * 0.7, 16.05), 'molde_hueco'))
    for k in range(8): cs.append(C((31.8, 5 + k * 1.2, 3), (31.95, 5.5 + k * 1.2, 13), 'molde_hueco'))   # rejilla del radiador
    cs += [C((17.6, 17.2, 8.6), (20.6, 18.4, 11.4), 'motor_gris'), C((17.4, 18.4, 8.4), (20.8, 18.6, 11.6), 'motor_gris_os')]   # salida
    cs += [C((2, 13.8, 15.9), (6, 15.0, 16.0), 'blanco'), C((2.4, 14.1, 16.0), (5.6, 14.7, 16.05), 'pintura_roja')]   # letrero
    return cs


# ------------------------------------------------------------------ combustible
def garrafa(m):
    return [C((5, 0, 5.5), (11, 9, 10.5), m), C((5.2, 9, 5.7), (10.8, 9.4, 10.3), m),
            C((6, 9.4, 7.4), (9, 10.6, 8.6), m), C((9.6, 9.4, 6.8), (10.6, 11, 7.8), 'motor_negro'),
            C((5.6, 3, 10.5), (10.4, 6.5, 10.6), 'blanco'), C((6.2, 3.6, 10.6), (9.8, 5.9, 10.65), m)]


# ------------------------------------------------------------------ armados
def base_comun(t=None):
    return bastidor() + poste()


def armado(nivel):
    """0 bastidor; 1 obligatorias (motor de VR); 2 con diésel; 3 todo al máximo; 4 con carcasa."""
    cs = base_comun()
    if nivel == 0: return cs
    cs += centralita(nivel >= 3) + alternador(nivel >= 3) + radiador(nivel >= 3)
    cs += motor_vr() if nivel == 1 else motor_diesel()
    cs += salida_gases(2 if nivel >= 3 else 0)
    if nivel >= 3: cs += turbo() + filtro(True) + arranque() + tanque_extra() + toma_deposito()
    if nivel >= 4: cs += carcasa()
    return cs


def grupos():
    D = {'gui': {'rotation': [25, 210, 0], 'translation': [0, 0, 0], 'scale': [0.42, 0.42, 0.42]}}
    P = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]}}
    g1 = [('gen_0', 'Bastidor con depósito (bloque principal)', armado(0), D),
          ('gen_1', 'Lo obligatorio: motor de Vehicle Restored, alternador, radiador y centralita', armado(1), D),
          ('gen_2', 'Mejora del motor: diésel', armado(2), D),
          ('gen_3', 'Todo al máximo (turbo, filtros, silenciador residencial, arranque, tanque extra y toma)', armado(3), D),
          ('gen_4', 'Con carcasa insonorizada', armado(4), D)]
    piezas = [('p_motor_vr', 'Motor de Vehicle Restored (gasolina)', motor_vr()),
              ('p_motor_diesel', 'Motor diésel (mejora 1 del motor)', motor_diesel()),
              ('p_turbo', 'Turbocompresor (mejora 2 del motor)', turbo()),
              ('p_alternador', 'Alternador', alternador()),
              ('p_devanado', 'Alternador con devanado reforzado', alternador(True)),
              ('p_radiador', 'Radiador', radiador()),
              ('p_ventilador', 'Radiador con ventilador eléctrico', radiador(True)),
              ('p_centralita', 'Centralita (paro de emergencia y disyuntor)', centralita()),
              ('p_transferencia', 'Centralita con transferencia automática', centralita(True)),
              ('p_tanque', 'Tanque extra', tanque_extra()),
              ('p_toma', 'Toma para depósito grande', toma_deposito()),
              ('p_filtro', 'Filtro de aire', filtro()),
              ('p_filtro2', 'Filtro de doble etapa', filtro(True)),
              ('p_silenciador', 'Silenciador', salida_gases(1)),
              ('p_silenciador2', 'Silenciador residencial', salida_gases(2)),
              ('p_arranque', 'Puesta en marcha (baterías + marcha)', arranque()),
              ('p_carcasa', 'Carcasa insonorizada', carcasa())]
    g2 = [(i, t, como_objeto(cs), P) for i, t, cs in piezas]
    g3 = [('garrafa_gasolina', 'Garrafa de gasolina', garrafa('garrafa_roja'), P),
          ('garrafa_diesel', 'Garrafa de diésel', garrafa('garrafa_amarilla'), P),
          ('garrafa_biodiesel', 'Garrafa de biodiésel', garrafa('garrafa_verde'), P)]
    return [('Armado paso a paso', g1), ('Piezas y mejoras', g2), ('Combustible', g3)]


# ------------------------------------------------------------------ al mod (5.15.2)
D_OBJ = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]},
         'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.4, 0.4, 0.4]},
         'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [0.7, 0.7, 0.7]},
         'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
         'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
         'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]}}

# piezas puestas (las dibuja GeneradorRenderer según la casilla y su nivel)
PUESTAS = {'motor_vr': motor_vr, 'motor_diesel': motor_diesel, 'turbo': turbo, 'alternador': alternador,
           'alternador_reforzado': lambda: alternador(True), 'radiador': radiador, 'radiador_ventilador': lambda: radiador(True),
           'centralita': centralita, 'centralita_transferencia': lambda: centralita(True), 'tanque_extra': tanque_extra,
           'toma_deposito': toma_deposito, 'filtro': filtro, 'filtro_doble': lambda: filtro(True), 'escape': lambda: salida_gases(0),
           'silenciador': lambda: salida_gases(1), 'silenciador_residencial': lambda: salida_gases(2), 'arranque': arranque,
           'carcasa': carcasa}
# objetos sueltos: id -> (cajas, es, en)
def objetos():
    return {'bastidor_generador': (como_objeto(base_comun()), 'Bastidor de generador (con depósito)', 'Generator frame (with tank)'),
            'motor_diesel': (como_objeto(motor_diesel()), 'Motor diésel', 'Diesel engine'),
            'turbocompresor': (como_objeto(turbo()), 'Turbocompresor', 'Turbocharger'),
            'devanado_cobre': (como_objeto([c for c in alternador(True) if c['m'] == 'cobre'] + [C((7.6, 3.6, 4.4), (12.6, 4.0, 11.6), 'fierro_negro')]),
                               'Devanado de cobre reforzado', 'Reinforced copper winding'),
            'radiador': (como_objeto(radiador()), 'Radiador', 'Radiator'),
            'ventilador_electrico': (como_objeto([c for c in radiador(True)][-5:]), 'Ventilador eléctrico', 'Electric fan'),
            'centralita': (como_objeto(centralita()), 'Centralita (paro de emergencia y disyuntor)', 'Control panel (e-stop and breaker)'),
            'transferencia_automatica': (como_objeto(centralita(True)[-5:]), 'Transferencia automática', 'Automatic transfer switch'),
            'tanque_extra': (como_objeto(tanque_extra()), 'Tanque extra de combustible', 'Extra fuel tank'),
            'toma_deposito': (como_objeto(toma_deposito()), 'Toma para depósito grande', 'Bulk tank inlet'),
            'filtro_aire': (como_objeto(filtro()), 'Filtro de aire', 'Air filter'),
            'prefiltro_ciclonico': (como_objeto(filtro(True)[-3:]), 'Prefiltro ciclónico (doble etapa)', 'Cyclonic pre-filter (two-stage)'),
            'silenciador': (como_objeto(salida_gases(1)), 'Silenciador', 'Muffler'),
            'silenciador_residencial': (como_objeto(salida_gases(2)), 'Silenciador residencial', 'Residential muffler'),
            'arranque_electrico': (como_objeto(arranque()), 'Arranque eléctrico (baterías y marcha)', 'Electric starter (batteries and motor)'),
            'carcasa_insonorizada': (como_objeto(carcasa()), 'Carcasa insonorizada', 'Soundproof enclosure'),
            'garrafa': (garrafa('plastico'), 'Garrafa vacía', 'Empty jerrycan'),
            'garrafa_diesel': (garrafa('garrafa_amarilla'), 'Garrafa de diésel (10 L)', 'Diesel jerrycan (10 L)')}


def _j(ruta, d):
    os.makedirs(os.path.dirname(ruta), exist_ok=True)
    with open(ruta, 'w', encoding='utf-8') as fh: json.dump(d, fh, indent=1, ensure_ascii=False)


def al_mod():
    D = os.path.join(A, '..', '..', 'data', 'imcraftprof')
    escribir_modelo('generador/bastidor', base_comun(), None, 'gen3d', carpeta_modelo='block')
    _j(os.path.join(A, 'models', 'block', 'generador', 'vacio.json'),
       {'textures': {'particle': 'imcraftprof:item/gen3d/generador_bastidor'}, 'elements': []})
    for k, f in PUESTAS.items(): escribir_modelo('generador/' + k, f(), None, 'gen3d', carpeta_modelo='block')
    vs = {}
    for fc, rot in (('south', 0), ('west', 90), ('north', 180), ('east', 270)):
        vs[f'cola=false,facing={fc}'] = {'model': 'imcraftprof:block/generador/bastidor', 'y': rot}
        vs[f'cola=true,facing={fc}'] = {'model': 'imcraftprof:block/generador/vacio'}
    _j(os.path.join(A, 'blockstates', 'generador.json'), {'variants': vs})
    obj = objetos()
    for k, (cs, es, en) in obj.items(): escribir_modelo(k, cs, D_OBJ, 'gen3d')
    _j(os.path.join(A, 'models', 'item', 'generador.json'), {'parent': 'imcraftprof:item/bastidor_generador'})
    P = 'imcraftprof:'
    VR = [{'type': 'forge:mod_loaded', 'modid': 'vehicle_restored'}]
    def pz(p, m=None, n=1): return dict({'pieza': p, 'count': n}, **({'metal': m} if m else {}))
    def it(i, n=1): return {'item': i if ':' in i else P + i, 'count': n}
    rec = {
        'generador': [pz('placa', 'acero', 8), pz('tubo', 'acero', 4), pz('varilla', 'acero', 4), it('electrodos', 8), it('minecraft:iron_block', 1)],
        'motor_diesel': [pz('placa', 'acero', 8), pz('tubo', 'acero', 4), pz('varilla', 'acero', 4), it('refacciones', 4), it('resortes', 2)],
        'turbocompresor': [pz('placa', 'acero', 3), pz('tubo', 'acero', 2), it('refacciones', 2), it('resortes', 1)],
        'devanado_cobre': [it('alambre_cobre', 12), it('bobina_cobre', 2)],
        'radiador': [pz('placa', 'hierro', 4), pz('tubo', 'hierro', 4), it('minecraft:iron_bars', 2), it('minecraft:copper_ingot', 2)],
        'ventilador_electrico': [pz('placa', 'hierro', 2), it('bobina_cobre', 1), it('alambre_cobre', 4)],
        'centralita': [it('vehicle_restored:circuit_board', 1), pz('placa', 'acero', 3), it('alambre_cobre', 6), it('minecraft:comparator', 1),
                       it('minecraft:red_dye', 1)],
        'transferencia_automatica': [it('vehicle_restored:circuit_board', 1), it('minecraft:repeater', 2), it('alambre_cobre', 6), pz('placa', None, 1)],
        'tanque_extra': [pz('placa', 'acero', 6), it('electrodos', 4)],
        'toma_deposito': [pz('tubo', 'hierro', 2), pz('placa', None, 1), it('minecraft:copper_ingot', 2)],
        'filtro_aire': [it('minecraft:paper', 4), pz('placa', 'hierro', 1), it('trapo', 1)],
        'prefiltro_ciclonico': [it('minecraft:glass', 2), pz('placa', None, 1), pz('tubo', None, 1)],
        'silenciador': [pz('tubo', 'acero', 3), pz('placa', 'acero', 2), it('electrodos', 2)],
        'silenciador_residencial': [pz('tubo', 'acero', 4), pz('placa', 'acero', 4), it('minecraft:white_wool', 4), it('electrodos', 4)],
        'arranque_electrico': [it('bateria_auto', 2), it('bobina_cobre', 2), it('alambre_cobre', 4), pz('placa', 'hierro', 2)],
        'carcasa_insonorizada': [pz('placa', 'acero', 12), it('minecraft:white_wool', 8), it('electrodos', 6)],
    }
    for k, ing in rec.items():
        d = {'type': 'imcraftprof:con_cantidades', 'ingredientes': ing, 'result': {'item': P + k}}
        if any('vehicle_restored' in i.get('item', '') for i in ing): d = {'conditions': VR, **d}
        _j(os.path.join(D, 'recipes', k + '.json'), d)
    _j(os.path.join(D, 'loot_tables', 'blocks', 'generador.json'), {'type': 'minecraft:block', 'pools': []})
    for idioma, k in (('es_mx', 0), ('es_es', 0), ('en_us', 1)):
        ruta = os.path.join(A, 'lang', idioma + '.json')
        datos = json.load(open(ruta, encoding='utf-8'))
        for i, (_, es, en) in obj.items():
            if i == 'bastidor_generador': continue
            datos['item.imcraftprof.' + i] = (es, en)[k]
        datos['block.imcraftprof.generador'] = ('Generador armado', 'Assembled generator')[k]
        _j(ruta, datos)
    print('generador 5.15.2: modelos, blockstate, recetas e idiomas')


def con_interfaz(salida):
    html = open(salida, encoding='utf-8').read()
    ui = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'generador_interfaz.html'), encoding='utf-8').read()
    html = html.replace('<button class="m" id="bgiro">Girar</button>', '<button class="m" id="bgiro">Girar</button><button class="m" id="bui">🖥 Interfaz</button>', 1)
    html = html.replace('</body>', ui + '\n</body>', 1)
    open(salida, 'w', encoding='utf-8').write(html)


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] == 'mod':
        al_mod()
    elif len(sys.argv) > 1 and sys.argv[1] == 'vista':
        sal = sys.argv[2] if len(sys.argv) > 2 else 'generador3d.html'
        nota = ('Propuesta 5.15.2: nada está en el mod. Ocupa 2 bloques. El bastidor (con el depósito) es el bloque principal: '
                'clic = su ventana. Botón «Interfaz» = la ventana con el contorno y las casillas (rojo obligatoria, azul acepta '
                'mejora, verde al máximo); se puede usar.')
        n = vista_html(grupos(), sal, 'Generador armado (propuesta 5.15.2)', nota)
        con_interfaz(sal)
        print(n, 'modelos ->', sal)
    else:
        print(__doc__)

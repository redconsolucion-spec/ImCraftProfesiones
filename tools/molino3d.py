"""Molino (5.10) y sus mejoras en 3D realista con relieve (núcleo: tools/real3d_core.py). Frente hacia -z (norte).
Molino de mano para hueso: bastidor de madera con clavos, dos muelas de piedra, manivela, canaleta y charola.
Estados: 0 limpio, 1 sucio (polvo de hueso regado), 2 roto/asqueroso (muela rajada, manivela caída).
Mejoras puestas: m0 motor (con banda), m1 criba (bajo la canaleta), m2 muelas labradas (estrías) o cuchilla (alternativa).
Objetos de mejora: motor, criba, muelas labradas, cuchilla, y su versión «rota».
Uso:
  python3 tools/molino3d.py vista salida.html
  python3 tools/molino3d.py modelos   -> blockstate del molino, partes (models/block/mesas/molino_*), objeto y mejoras (con «rota»)
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from real3d_core import caja as C, vista_html


def octa(cx, cz, r, y0, y1, m):
    """Disco aproximado sin giros: un cuadrado con esquinas recortadas y dos franjas en cruz (contorno redondeado)."""
    k, a = r * 0.78, r * 0.5
    return [C((cx - k, y0, cz - k), (cx + k, y1, cz + k), m), C((cx - r, y0, cz - a), (cx + r, y1, cz + a), m),
            C((cx - a, y0, cz - r), (cx + a, y1, cz + r), m)]


# ------------------------------------------------------------------ molino (bloque)
def bastidor():
    c = []
    for x, z in ((1, 1), (13.5, 1), (1, 13.5), (13.5, 13.5)):
        c.append(C((x, 0, z), (x + 1.5, 9, z + 1.5), 'madera'))                     # patas
    c += [C((2.5, 7, 1.2), (13.5, 9, 2.2), 'madera'), C((2.5, 7, 13.8), (13.5, 9, 14.8), 'madera'),
          C((1.2, 7, 2.5), (2.2, 9, 13.5), 'madera'), C((13.8, 7, 2.5), (14.8, 9, 13.5), 'madera')]   # faldones
    c += [C((2.5, 2, 1.6), (13.5, 3, 2.4), 'madera'), C((2.5, 2, 13.6), (13.5, 3, 14.4), 'madera')]  # travesaños
    for i in range(4):                                                              # tablones de la cubierta
        x0 = 0.5 + i * 3.75
        c.append(C((x0 + 0.08, 9, 0.5), (x0 + 3.67, 10, 15.5), 'madera_clara'))
        for z in (1.2, 14.4):
            c.append(C((x0 + 1.5, 10, z), (x0 + 2.1, 10.12, z + 0.6), 'clavo'))       # cabezas de clavo
    c += [C((2.5, 5.5, 0.6), (13.5, 6.0, 4.6), 'madera'), C((2.5, 6.0, 0.6), (13.5, 6.6, 1.0), 'madera')]   # repisa al frente
    return c


def muela_abajo():
    """Muela de abajo (fija) y la junta oscura entre las dos."""
    return octa(8, 8.5, 5.2, 10, 11.6, 'piedra') + octa(8, 8.5, 4.3, 11.6, 12.4, 'grieta')


def estrias():
    """Muelas labradas: las estrías de las caras de molienda se asoman por la junta, todo alrededor."""
    c, r = [], 4.55
    for i in range(-3, 4):
        t = i * 1.2
        for x0, z0, x1, z1 in ((8 + t - 0.25, 8.5 - r, 8 + t + 0.25, 8.5 - r + 0.6), (8 + t - 0.25, 8.5 + r - 0.6, 8 + t + 0.25, 8.5 + r),
                               (8 - r, 8.5 + t - 0.25, 8 - r + 0.6, 8.5 + t + 0.25), (8 + r - 0.6, 8.5 + t - 0.25, 8 + r, 8.5 + t + 0.25)):
            c.append(C((x0, 11.6, z0), (x1, 12.4, z1), 'piedra_filo'))
    return c


def muela_arriba(estado):
    """Muela de arriba (gira, la dibuja el renderer): piedra, ojo y eje; rajada si el molino está roto."""
    c = octa(8, 8.5, 4.7, 12.4, 14.6, 'piedra')
    c += [C((7.2, 14.6, 7.7), (8.8, 14.7, 9.3), 'grieta'), C((7.6, 14.6, 8.1), (8.4, 15.6, 8.9), 'hierro')]
    if estado == 2:
        c += [C((9.5, 12.41, 5.6), (9.8, 14.62, 8.0), 'grieta'), C((9.8, 14.62, 5.4), (10.1, 14.7, 9.6), 'grieta')]
    return c


def muelas(estado, labradas=False):
    return muela_abajo() + muela_arriba(estado) + (estrias() if labradas else [])


def manivela(estado):
    return manivela_zafada() if estado == 2 else manivela_puesta()


def manivela_puesta():
    """Gira con la muela (la dibuja el renderer)."""
    return [C((7.4, 15.6, 7.9), (12.4, 16.3, 9.1), 'madera'), C((11.5, 16.3, 8.0), (12.4, 19.0, 9.0), 'madera_oscura'),
            C((11.35, 18.6, 7.85), (12.55, 19.2, 9.15), 'madera_oscura')]


def manivela_zafada():
    """Molino roto: la manivela tirada sobre la cubierta."""
    return [C((10.5, 10.0, 3.0), (15.0, 10.7, 3.8), 'madera'), C((14.2, 10.0, 3.8), (15.0, 10.7, 6.2), 'madera_oscura')]


def canaleta():
    return [C((6.6, 10.4, 1.0), (9.4, 10.9, 4.2), 'madera_clara', ('x', -22.5, (8, 10.6, 4.2))),
            C((6.4, 10.4, 1.0), (6.7, 11.3, 4.2), 'madera', ('x', -22.5, (8, 10.6, 4.2))),
            C((9.3, 10.4, 1.0), (9.6, 11.3, 4.2), 'madera', ('x', -22.5, (8, 10.6, 4.2)))]


def charola():
    return [C((5.0, 6.6, 1.2), (11.0, 7.0, 4.4), 'madera_oscura'), C((5.6, 7.0, 1.8), (10.4, 7.5, 3.8), 'polvo_hueso'),
            C((6.6, 7.5, 2.3), (9.2, 7.9, 3.3), 'polvo_hueso')]


def suciedad(estado):
    if estado == 0: return []
    c = [C((3.0, 10.0, 2.0), (5.5, 10.08, 4.0), 'polvo_hueso'), C((11.0, 10.0, 12.0), (13.5, 10.08, 14.5), 'polvo_hueso'),
         C((4.0, 0.0, 1.0), (8.0, 0.08, 4.0), 'polvo_hueso')]
    if estado == 2:
        c += [C((1.0, 10.0, 5.0), (4.0, 10.1, 11.0), 'polvo_hueso'), C((2.0, 6.6, 0.8), (5.0, 6.7, 4.0), 'polvo_hueso'),
              C((9.0, 0.0, 5.0), (14.0, 0.1, 10.0), 'polvo_hueso'), C((5.0, 14.6, 6.0), (6.5, 14.7, 7.5), 'polvo_hueso')]
    return c


# mejoras puestas en el molino
def puesta_motor():
    """Motor al centro, abajo de la cubierta, sobre una tabla entre los travesaños; mueve la muela con una flecha."""
    c = [C((3.5, 2.6, 2.4), (12.5, 3.1, 13.6), 'madera')]                                 # tabla de montaje
    c += [C((5.2, 3.1, 5.6), (10.8, 7.0, 11.4), 'pintura_motor'), C((5.5, 3.4, 5.2), (10.5, 6.7, 5.6), 'fierro_negro'),
          C((5.5, 3.4, 11.4), (10.5, 6.7, 11.8), 'fierro_negro')]                           # cuerpo y tapas
    for y in (3.8, 4.7, 5.6):
        c.append(C((5.1, y, 5.6), (10.9, y + 0.3, 11.4), 'fierro_negro'))                  # aletas
    c += [C((7.2, 7.0, 7.7), (8.8, 7.6, 9.3), 'hierro'), C((7.6, 7.6, 8.1), (8.4, 10.0, 8.9), 'hierro')]   # cople y flecha
    c += [C((10.8, 4.4, 8.0), (11.6, 5.6, 9.0), 'laton'), C((11.6, 4.8, 8.2), (14.8, 5.2, 8.8), 'cobre'),
          C((14.4, 0.0, 8.2), (14.8, 5.2, 8.8), 'cobre')]                                   # caja de conexión y cable
    return c


def puesta_criba():
    c = [C((3.6, 6.6, 0.4), (12.4, 7.6, 0.8), 'madera'), C((3.6, 6.6, 4.4), (12.4, 7.6, 4.8), 'madera'),
         C((3.6, 6.6, 0.8), (4.0, 7.6, 4.4), 'madera'), C((12.0, 6.6, 0.8), (12.4, 7.6, 4.4), 'madera')]
    for i in range(7):
        x = 4.4 + i * 1.1
        c.append(C((x, 7.1, 0.8), (x + 0.18, 7.25, 4.4), 'hierro'))
    for j in range(3):
        z = 1.5 + j * 1.0
        c.append(C((4.0, 7.15, z), (12.0, 7.3, z + 0.18), 'hierro'))
    return c


def puesta_cuchilla():
    """Cuchillas raspadoras en V acostada y cerrada (22.5°), una a cada lado (>=<): dos hojas que salen de un poste y se juntan
    en la orilla de las muelas; solo el filo entra a la junta, sin tocar las piedras, y raspa el hueso pegado a las dos caras.
    Diseño del usuario 3-dic."""
    c = []
    d = 2.0                                                         # de la punta al poste (en x)
    L = d / 0.9239                                                  # largo de cada hoja a 22.5°
    for lado in (-1, 1):
        tx = 8 + lado * 4.7                                         # punta: orilla de la muela de arriba, fuera de la de abajo
        px = tx + lado * d
        org = (tx, 12, 8.5)
        for arriba in (True, False):
            if lado < 0:
                a0, a1, ang = tx - L, tx, (-22.5 if arriba else 22.5)
            else:
                a0, a1, ang = tx, tx + L, (22.5 if arriba else -22.5)
            c.append(C((a0, 11.9, 7.2), (a1, 12.1, 9.8), 'hierro', ('z', ang, org)))
        f0, f1 = (tx - 0.2, tx + 1.1) if lado < 0 else (tx - 1.1, tx + 0.2)
        c += [C((f0, 11.9, 7.2), (f1, 12.1, 9.8), 'hierro_filo')]                             # filo: entra a la junta
        c += [C((px - 0.35, 10.0, 7.8), (px + 0.35, 13.2, 9.2), 'hierro'),                     # poste
              C((px - 0.8, 10.0, 7.4), (px + 0.8, 10.4, 9.6), 'hierro'),                       # pie atornillado
              C((px - 0.6, 10.4, 7.6), (px - 0.2, 10.55, 8.0), 'laton'), C((px + 0.2, 10.4, 9.0), (px + 0.6, 10.55, 9.4), 'laton')]
    c += [C((0.8, 10.0, 7.0), (2.2, 10.1, 8.0), 'polvo_hueso'), C((13.8, 10.0, 9.0), (15.2, 10.1, 10.0), 'polvo_hueso')]   # raspaduras
    return c


def molino(estado=0, motor=False, criba=False, m2=None):
    c = bastidor() + muelas(estado, labradas=(m2 == 'muelas')) + canaleta()
    if not motor: c += manivela(estado)          # con motor ya no hay manivela
    c += puesta_criba() if criba else charola()
    if motor: c += puesta_motor()
    if m2 == 'cuchilla': c += puesta_cuchilla()
    return c + suciedad(estado)


# ------------------------------------------------------------------ objetos de mejora
def motor(rota=False):
    c = [C((4.0, 0, 3.0), (12.0, 1.0, 13.0), 'fierro_negro')]                               # base
    c += [C((4.5, 1.0, 4.0), (11.5, 8.0, 12.0), 'pintura_motor'), C((4.8, 1.3, 3.4), (11.2, 7.7, 4.0), 'fierro_negro'),
          C((4.8, 1.3, 12.0), (11.2, 7.7, 12.6), 'fierro_negro')]
    for y in (2.2, 3.8, 5.4):
        c.append(C((4.4, y, 4.0), (11.6, y + 0.5, 12.0), 'fierro_negro'))
    c += [C((7.5, 4.0, 1.4), (8.5, 5.0, 3.4), 'hierro'), C((6.6, 3.1, 0.6), (9.4, 5.9, 1.4), 'hierro')]   # eje y polea
    c += [C((11.5, 5.0, 7.0), (12.5, 7.0, 9.0), 'laton'), C((12.5, 5.6, 7.6), (15.0, 6.4, 8.4), 'cobre')]   # caja y cable
    if rota:
        c = [dict(x, m='madera_quemada') if x['m'] == 'pintura_motor' else x for x in c]
        c += [C((6.0, 8.0, 6.0), (9.0, 8.1, 9.0), 'grieta'), C((12.5, 5.6, 7.6), (13.4, 6.4, 8.4), 'cobre')]
        c = [x for x in c if not (x['m'] == 'cobre' and x['b'][0] == 15.0)]
    return c


def criba(rota=False):
    c = [C((2, 0, 2), (14, 1.6, 3), 'madera'), C((2, 0, 13), (14, 1.6, 14), 'madera'),
         C((2, 0, 3), (3, 1.6, 13), 'madera'), C((13, 0, 3), (14, 1.6, 13), 'madera')]
    for i in range(9):
        x = 3.6 + i * 1.1
        if rota and 6 < x < 10: continue
        c.append(C((x, 0.7, 3), (x + 0.2, 0.9, 13), 'oxido' if rota else 'hierro'))
    for j in range(9):
        z = 3.6 + j * 1.1
        if rota and 7 < z < 10: continue
        c.append(C((3, 0.75, z), (13, 0.95, z + 0.2), 'oxido' if rota else 'hierro'))
    for x, z in ((2.3, 2.3), (13.1, 2.3), (2.3, 13.1), (13.1, 13.1)):
        c.append(C((x, 1.6, z), (x + 0.6, 1.72, z + 0.6), 'clavo'))
    return c


def muelas_obj(rota=False):
    c = octa(8, 8, 6.2, 0, 3.0, 'piedra') + [C((7, 3.0, 7), (9, 3.1, 9), 'grieta')]
    for a in (0, 45):
        c.append(C((2.8, 3.0, 7.7), (13.2, 3.18, 8.3), 'piedra_filo', ('y', a, (8, 3, 8))))
        c.append(C((7.7, 3.0, 2.8), (8.3, 3.18, 13.2), 'piedra_filo', ('y', a, (8, 3, 8))))
    if rota:
        c += [C((8.9, 0, 2.0), (9.3, 3.2, 14.0), 'grieta')]
    return c


def cuchilla(rota=False):
    c = [C((7.3, 0, 3), (8.7, 1.4, 13), 'hierro')]                                        # varilla
    for z, giro in ((5.0, 22.5), (11.0, -22.5)):
        c += [C((2.5, 1.4, z - 0.8), (13.5, 1.8, z + 0.8), 'hierro', ('y', giro, (8, 1.4, z))),
              C((2.5, 1.4, z + 0.8), (13.5, 1.8, z + 1.2), 'grieta' if rota and z > 8 else 'hierro_filo', ('y', giro, (8, 1.4, z)))]
        c += [C((7.6, 1.8, z - 0.3), (8.4, 2.1, z + 0.3), 'laton')]                       # remache
    if rota:
        c += [C((2.5, 1.0, 3.6), (5.0, 1.3, 5.0), 'oxido'), C((11.0, 1.4, 4.2), (12.0, 1.82, 5.4), 'oxido')]
    return c


D_BLOQUE = {'gui': {'rotation': [30, 225, 0], 'translation': [0, -1.2, 0], 'scale': [0.56, 0.56, 0.56]}}
D_PISO = {'gui': {'rotation': [35, 210, 0], 'translation': [0, 1, 0], 'scale': [0.8, 0.8, 0.8]}}


def grupos():
    m = [('molino_0', 'Molino (limpio, sin mejoras)', molino(0), D_BLOQUE),
         ('molino_motor', 'Con motor', molino(0, motor=True), D_BLOQUE),
         ('molino_criba', 'Con criba', molino(0, criba=True), D_BLOQUE),
         ('molino_muelas', 'Con muelas labradas', molino(0, m2='muelas'), D_BLOQUE),
         ('molino_cuchilla', 'Con cuchilla', molino(0, m2='cuchilla'), D_BLOQUE),
         ('molino_todo', 'Con motor, criba y muelas', molino(0, True, True, 'muelas'), D_BLOQUE),
         ('molino_1', 'Sucio', molino(1), D_BLOQUE),
         ('molino_2', 'Asqueroso / roto', molino(2), D_BLOQUE)]
    j = [('mejora_motor_molino', 'Motor', motor(), D_PISO), ('mejora_criba', 'Criba', criba(), D_PISO),
         ('mejora_muelas_labradas', 'Muelas labradas', muelas_obj(), D_PISO), ('mejora_cuchilla_molino', 'Cuchilla', cuchilla(), D_PISO),
         ('mejora_motor_molino_rota', 'Motor (roto: quemado)', motor(True), D_PISO), ('mejora_criba_rota', 'Criba (rota: malla rota)', criba(True), D_PISO),
         ('mejora_muelas_labradas_rota', 'Muelas labradas (rotas: rajada)', muelas_obj(True), D_PISO),
         ('mejora_cuchilla_molino_rota', 'Cuchilla (rota: mellada y oxidada)', cuchilla(True), D_PISO)]
    return [('Molino', m), ('Mejoras del molino', j)]


# ------------------------------------------------------------------ al mod
D_BLOQUE_ITEM = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, -1, 0], 'scale': [0.56, 0.56, 0.56]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
}
D_MEJORA = {
    'gui': {'rotation': [35, 210, 0], 'translation': [0, 1, 0], 'scale': [0.8, 0.8, 0.8]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.4, 0.4, 0.4]},
    'fixed': {'rotation': [-90, 0, 0], 'translation': [0, 0, -2], 'scale': [0.7, 0.7, 0.7]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
}
MEJORAS_OBJ = {'motor_molino': motor, 'criba': criba, 'muelas_labradas': muelas_obj, 'cuchilla_molino': cuchilla}


def modelos():
    """Bloque por partes (blockstate multipart), partes que gira el renderer, objeto del molino y mejoras con su versión rota."""
    import json
    from real3d_core import escribir_modelo, A
    B = 'block/mesas'
    partes = {}
    for e in (0, 1, 2):
        partes[f'molino_base_{e}'] = bastidor() + muela_abajo() + canaleta() + suciedad(e)
    partes.update({'molino_charola': charola(), 'molino_criba': puesta_criba(), 'molino_motor': puesta_motor(),
                   'molino_estrias': estrias(), 'molino_cuchillas': puesta_cuchilla(), 'molino_manivela_zafada': manivela_zafada(),
                   # las dibuja el renderer (giran):
                   'molino_muela': muela_arriba(0), 'molino_muela_rajada': muela_arriba(2), 'molino_manivela': manivela_puesta()})
    for n, cajas in partes.items():
        escribir_modelo(n, cajas, None, 'molino3d', B)
    mp = []
    for fac, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        def pon(when, modelo):
            w = {'facing': fac, 'lado': 'false'}; w.update(when)
            mp.append({'when': w, 'apply': {'model': f'imcraftprof:{B}/{modelo}', 'y': y}})
        for e in (0, 1, 2): pon({'estado': str(e)}, f'molino_base_{e}')
        pon({'m1': '0|2'}, 'molino_charola'); pon({'m1': '1'}, 'molino_criba')
        pon({'m0': '1'}, 'molino_motor')
        pon({'m2': '1'}, 'molino_estrias'); pon({'m2': '2'}, 'molino_cuchillas')
        pon({'estado': '2', 'm0': '0|2'}, 'molino_manivela_zafada')
    mp.append({'when': {'lado': 'true'}, 'apply': {'model': 'imcraftprof:block/mesas/vacio'}})
    with open(os.path.join(A, 'blockstates', 'molino.json'), 'w', encoding='utf-8') as fh:
        json.dump({'multipart': mp}, fh, indent=1)
    escribir_modelo('molino', molino(0), D_BLOQUE_ITEM, 'molino3d', 'item')
    for idm, fn in MEJORAS_OBJ.items():
        escribir_modelo(f'mejora_{idm}_rota', fn(True), D_MEJORA, 'molino3d', 'item')
        escribir_modelo(f'mejora_{idm}', fn(False), D_MEJORA, 'molino3d', 'item')
        p = os.path.join(A, 'models', 'item', f'mejora_{idm}.json')
        m = json.load(open(p, encoding='utf-8'))
        m['overrides'] = [{'predicate': {'imcraftprof:rota': 1}, 'model': f'imcraftprof:item/mejora_{idm}_rota'}]
        json.dump(m, open(p, 'w', encoding='utf-8'), indent=1)
    print(len(partes), 'partes del bloque, molino y', len(MEJORAS_OBJ) * 2, 'modelos de mejora')


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] == 'modelos':
        modelos(); sys.exit()
    sal = sys.argv[2] if len(sys.argv) > 2 else 'molino3d.html'
    print(vista_html(grupos(), sal, 'Molino y sus mejoras en 3D',
                     'Vista previa: nada está en el mod todavía. Clic en el nombre de un grupo para ver su galería.'), 'piezas ->', sal)

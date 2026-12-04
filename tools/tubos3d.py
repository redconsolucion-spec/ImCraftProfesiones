"""Red de tubos de la 5.16.0 en 3D realista (núcleo: tools/real3d_core.py): tubos de metal, vidrio y vidrio esmerilado
(brazo hacia el norte + tapa de cada cara, multipart que se gira por cara), compresor de aire, fuelle de pedal y juntas.
Frente de los aparatos al norte (z chico).
Uso:
  python3 tools/tubos3d.py mod   -> modelos, blockstates, botín de bloques, recetas, etiqueta de pico e idiomas
"""
import os, sys, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from real3d_core import caja as C, MATERIALES, escribir_modelo, A

MATERIALES.update({
    'galvanizado': ((150, 158, 164), 'metal', 0.06), 'galv_oscuro': ((104, 110, 116), 'metal', 0.06),
    'vidrio_tubo': ((206, 232, 238), 'vidrio', 0.03), 'esmerilado': ((226, 232, 234), 'esmerilado', 0.05),
    'rojo_comp': ((176, 34, 30), 'metal', 0.05), 'rojo_comp_osc': ((128, 24, 22), 'metal', 0.05),
    'motor_azul': ((52, 78, 120), 'metal', 0.05), 'aluminio': ((196, 200, 204), 'metal', 0.04),
    'empaque': ((40, 40, 42), 'piedra', 0.06),
    'vidrio_sucio1': ((170, 160, 128), 'vidrio', 0.08), 'vidrio_sucio2': ((112, 98, 72), 'esmerilado', 0.10),
    'esm_sucio1': ((196, 188, 164), 'esmerilado', 0.08), 'esm_sucio2': ((118, 104, 78), 'esmerilado', 0.10),
    'pantalla': ((34, 52, 44), 'liso', 0.04), 'led_verde': ((90, 230, 110), 'liso', 0.03), 'tela_moch': ((70, 84, 58), 'cuero', 0.08), 'gris_caja': ((112, 118, 124), 'liso', 0.05),
})
D_BLOQUE = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
            'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
            'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]}}
D_OBJ = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]},
         'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.4, 0.4, 0.4]},
         'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
         'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
         'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]}}

# material del cuerpo, de la brida y de los tornillos por tipo de tubo
TUBOS = {'metal': ('galvanizado', 'galv_oscuro', 'fierro_negro'), 'vidrio': ('vidrio_tubo', 'laton', 'laton'),
         'esmerilado': ('esmerilado', 'laton', 'laton')}
LADOS = ('east', 'west', 'up', 'down')


SUCIOS = {'vidrio': ('vidrio_sucio1', 'vidrio_sucio2'), 'esmerilado': ('esm_sucio1', 'esm_sucio2')}


def _cuerpo(t, sucio=0):
    return TUBOS[t][0] if sucio == 0 else SUCIOS[t][sucio - 1]


def brazo(t, sucio=0):
    """Tramo hacia el norte (z 0..5): cuerpo sin tapas (se une con el vecino y con el centro) y brida con empaque y tornillos
    en la punta (se junta con la brida del tubo de al lado)."""
    _, brida, torn = TUBOS[t]
    cuerpo = _cuerpo(t, sucio)
    cs = [C((5, 5, 1.4), (11, 11, 5), cuerpo, caras=list(LADOS)),
          C((4.3, 4.3, 0), (11.7, 11.7, 1.0), brida, caras=['south', 'east', 'west', 'up', 'down']),
          C((4.6, 4.6, 1.0), (11.4, 11.4, 1.4), 'empaque', caras=['south', 'east', 'west', 'up', 'down'])]
    for x, y in ((4.5, 4.5), (10.7, 4.5), (4.5, 10.7), (10.7, 10.7)):
        cs.append(C((x, y, 1.0), (x + 0.8, y + 0.8, 1.5), torn))
    if t == 'metal':   # costura longitudinal del tubo
        cs.append(C((7.7, 11.0, 1.4), (8.3, 11.15, 5.0), 'galv_oscuro', caras=['up']))
    return cs


def tapa(t, sucio=0):
    """La cara norte del centro (5..11) cuando no hay tubo de ese lado."""
    cuerpo = _cuerpo(t, sucio)
    return [C((5, 5, 5), (11, 11, 5), cuerpo, caras=['north'])]


def _espejo_z(cs):
    out = []
    for c in cs:
        a, b = c['a'], c['b']
        f = c['f']
        cambio = {'north': 'south', 'south': 'north'}
        out.append(dict(c, a=[a[0], a[1], round(16 - b[2], 3)], b=[b[0], b[1], round(16 - a[2], 3)],
                        f=[cambio.get(x, x) for x in f] if f else None))
    return out


def tubo_objeto(t):
    """Tramo recto norte-sur para el objeto: dos brazos y las tapas de los lados."""
    cuerpo = TUBOS[t][0]
    cs = brazo(t) + _espejo_z(brazo(t))
    cs += [C((11, 5, 5), (11, 11, 11), cuerpo, caras=['east']), C((5, 5, 5), (5, 11, 11), cuerpo, caras=['west']),
           C((5, 11, 5), (11, 11, 11), cuerpo, caras=['up']), C((5, 5, 5), (11, 5, 11), cuerpo, caras=['down'])]
    return cs


def compresor():
    """Compresor de tanque horizontal rojo con patas y ruedas, motor eléctrico azul con aletas, cabezal de bomba de
    aluminio, guarda de banda, manómetro y presostato al frente, válvula de purga y salida de cobre atrás."""
    cs = [C((1.0, 2.0, 4.0), (15.0, 9.0, 12.0), 'rojo_comp'), C((1.0, 2.8, 3.2), (15.0, 8.2, 12.8), 'rojo_comp'),
          C((1.0, 3.4, 12.8), (15.0, 7.6, 13.3), 'rojo_comp'), C((1.0, 3.4, 2.7), (15.0, 7.6, 3.2), 'rojo_comp'),
          C((0.4, 3.0, 4.6), (1.0, 8.0, 11.4), 'rojo_comp_osc'), C((15.0, 3.0, 4.6), (15.6, 8.0, 11.4), 'rojo_comp_osc')]   # tanque
    for x in (3.0, 8.0, 13.0): cs.append(C((x, 1.9, 3.9), (x + 0.4, 9.1, 12.1), 'rojo_comp_osc'))                          # costuras
    cs += [C((2.0, 0.0, 5.0), (3.4, 2.4, 6.4), 'fierro_negro'), C((2.0, 0.0, 9.6), (3.4, 2.4, 11.0), 'fierro_negro'),       # patas
           C((12.6, 0.0, 4.0), (14.0, 2.6, 7.0), 'hule'), C((12.6, 0.0, 9.0), (14.0, 2.6, 12.0), 'hule'),                   # ruedas
           C((12.4, 1.0, 5.2), (14.2, 1.6, 10.8), 'acero')]
    cs += [C((1.6, 9.0, 5.0), (15.0, 9.6, 11.0), 'fierro_negro')]                                                            # base de arriba
    cs += [C((2.0, 9.6, 5.6), (7.4, 14.0, 10.4), 'motor_azul'), C((1.6, 10.2, 6.2), (2.0, 13.4, 9.8), 'fierro_negro')]       # motor
    for k in range(4): cs.append(C((2.6 + k * 1.2, 14.0, 6.0), (3.0 + k * 1.2, 14.4, 10.0), 'motor_azul'))
    cs += [C((3.2, 10.0, 4.8), (5.6, 12.0, 5.6), 'gris_caja')]           # caja de conexiones
    cs += [C((9.6, 9.6, 6.2), (13.4, 11.4, 9.8), 'aluminio')]                                                                # cárter de la bomba
    for k in range(4): cs.append(C((9.4, 11.4 + k * 0.8, 6.0), (13.6, 11.8 + k * 0.8, 10.0), 'aluminio'))                    # aletas del cilindro
    cs += [C((10.2, 14.6, 6.6), (12.8, 15.0, 9.4), 'fierro_negro')]
    cs += [C((7.4, 9.8, 10.4), (9.6, 14.2, 11.6), 'rojo_comp'), C((7.4, 9.8, 4.4), (9.6, 14.2, 5.6), 'rojo_comp')]          # guarda de banda
    cs += [C((7.6, 10.2, 5.6), (9.4, 13.8, 10.4), 'negro')]
    cs += [C((12.0, 12.0, 10.0), (12.8, 12.8, 13.4), 'cobre'), C((12.0, 6.0, 13.0), (12.8, 12.8, 13.8), 'cobre')]           # tubo de descarga
    cs += [C((5.6, 6.6, 2.4), (8.0, 9.0, 2.9), 'laton'), C((5.8, 6.8, 2.3), (7.8, 8.8, 2.4), 'blanco'),
           C((6.8, 7.6, 2.2), (7.6, 7.9, 2.3), 'rojo')]                                                                       # manómetro
    cs += [C((9.0, 6.0, 2.2), (11.6, 8.6, 3.0), 'gris_caja'),
           C((10.6, 7.6, 2.0), (11.2, 8.2, 2.2), 'rojo')]                                                                     # presostato con botón
    cs += [C((3.6, 8.2, 3.2), (4.4, 9.8, 4.0), 'laton'), C((3.4, 9.8, 3.0), (4.6, 10.2, 4.2), 'laton')]                       # válvula de alivio
    cs += [C((7.6, 1.2, 7.6), (8.4, 2.0, 8.4), 'laton')]                                                                      # purga
    cs += [C((7.0, 5.0, 13.3), (9.0, 7.0, 16.0), 'laton'), C((6.6, 4.6, 15.2), (9.4, 7.4, 16.0), 'laton')]                    # salida a la red
    return cs


def fuelle():
    """Fuelle de pedal: tabla de base, fuelle de cuero plegado entre dos tablas, resorte, pedal de hule, boquilla de latón
    atrás que da a la red."""
    cs = [C((1.0, 0.0, 1.0), (15.0, 1.4, 15.0), 'madera_oscura'), C((2.0, 1.4, 2.0), (14.0, 2.2, 14.0), 'madera')]
    for k in range(5):
        y = 2.2 + k * 0.8
        g = 0.0 if k % 2 == 0 else 0.6
        cs.append(C((2.2 - g, y, 2.2 - g), (13.8 + g, y + 0.8, 13.8 + g), 'cuero' if k % 2 == 0 else 'cuero_oscuro'))
    cs += [C((2.0, 6.2, 2.0), (14.0, 7.2, 14.0), 'madera'), C((3.4, 7.2, 3.0), (12.6, 7.6, 7.0), 'hule')]                    # tabla y pedal
    for k in range(3): cs.append(C((3.6, 7.6, 3.4 + k * 1.2), (12.4, 7.8, 3.8 + k * 1.2), 'empaque'))                       # estrías
    cs += [C((2.6, 6.0, 12.6), (13.4, 6.4, 13.4), 'fierro_negro'), C((2.6, 1.8, 12.6), (13.4, 2.2, 13.4), 'fierro_negro')]   # bisagras
    cs += [C((7.2, 2.2, 7.2), (8.8, 6.2, 8.8), 'acero')]                                                                      # resorte
    cs += [C((7.0, 2.6, 14.0), (9.0, 4.6, 16.0), 'laton'), C((6.6, 2.2, 15.2), (9.4, 5.0, 16.0), 'laton')]                    # boquilla
    for x in (1.6, 13.6): cs.append(C((x, 1.4, 1.6), (x + 0.8, 1.8, 2.4), 'clavo'))
    return cs


def juntas():
    """Tres bridas con empaque (objeto)."""
    cs = []
    for k, (x, z) in enumerate(((3, 5), (8, 4), (5.5, 9))):
        cs += [C((x, 0, z), (x + 5, 1.0, z + 5), 'galv_oscuro'), C((x + 1.4, 1.0, z + 1.4), (x + 3.6, 1.2, z + 3.6), 'negro'),
               C((x + 0.6, 1.0, z + 0.6), (x + 4.4, 1.3, z + 1.2), 'empaque')]
        for dx, dz in ((0.4, 0.4), (3.8, 0.4), (0.4, 3.8), (3.8, 3.8)): cs.append(C((x + dx, 1.0, z + dz), (x + dx + 0.8, 1.4, z + dz + 0.8), 'fierro_negro'))
    return cs


def terminal_red():
    """Pupitre de estación neumática: gabinete de acero con remaches, cubierta inclinada con chapa de latón, ventanilla
    con contador de rodillos, manómetro, manivela, buzón de llegada (tubo vertical con compuerta de latón) atrás."""
    cs = [C((2, 0, 4), (14, 9, 14), 'acero'), C((1.6, 0, 3.6), (14.4, 0.8, 14.4), 'fierro_negro'),
          C((2.6, 1.2, 3.8), (13.4, 8.0, 4.0), 'galv_oscuro')]                                                         # gabinete y puerta
    for x, y in ((3.0, 1.6), (12.6, 1.6), (3.0, 7.2), (12.6, 7.2)): cs.append(C((x, y, 3.7), (x + 0.5, y + 0.5, 3.8), 'clavo'))
    cs += [C((9.8, 4.0, 3.6), (10.6, 5.2, 3.8), 'laton')]                                                             # manija
    tapa = [C((1.6, 8.6, 2.0), (14.4, 9.8, 12.0), 'acero'), C((3.0, 9.8, 3.0), (13.0, 10.2, 6.0), 'laton'),
            C((3.6, 9.8, 6.6), (12.4, 10.0, 10.6), 'vidrio'), C((4.2, 9.6, 7.2), (11.8, 9.9, 10.0), 'blanco')]
    for k in range(6): tapa.append(C((4.6 + k * 1.2, 9.85, 7.6), (5.4 + k * 1.2, 9.95, 9.6), 'negro'))                   # rodillos
    cs += [dict(c, r=('x', -22.5, (8, 9, 12))) for c in tapa]
    cs += [C((14.4, 7.0, 6.0), (15.0, 8.0, 7.0), 'acero'), C((15.0, 4.0, 6.2), (15.6, 8.0, 6.8), 'acero'),
           C((15.0, 3.4, 6.0), (16.0, 4.2, 7.0), 'madera_oscura')]                                                    # manivela
    cs += [C((5.6, 9.0, 12.2), (10.4, 16.0, 15.8), 'laton'), C((6.2, 9.0, 11.8), (9.8, 15.4, 12.2), 'vidrio'),
           C((5.2, 15.4, 11.8), (10.8, 16.0, 16.0), 'laton'), C((7.4, 12.0, 11.7), (8.6, 12.6, 11.8), 'fierro_negro')]   # buzón
    cs += [C((1.0, 6.0, 9.0), (2.0, 8.4, 11.4), 'laton'), C((0.9, 6.3, 9.3), (1.0, 8.1, 11.1), 'blanco'),
           C((0.8, 7.1, 10.1), (0.9, 7.4, 10.6), 'rojo')]                                                             # manómetro al costado
    cs += [C((7, 4, 14), (9, 6, 16), 'laton')]                                                                         # toma de tubo
    return cs


def succionador():
    """Succionador: caja de acero con rejilla, motor atrás, embudo de boca al norte con faldón de hule, toma de tubo
    arriba y casilla con correas para una mochila."""
    cs = [C((3, 3, 4), (13, 13, 13), 'acero'), C((2.6, 2.6, 6.0), (13.4, 13.4, 6.6), 'fierro_negro'),
          C((2.6, 2.6, 10.4), (13.4, 13.4, 11.0), 'fierro_negro')]
    for k in range(4): cs.append(C((13.0, 5.0 + k * 1.6, 6.8), (13.2, 5.8 + k * 1.6, 10.2), 'negro'))                     # rejilla
    cs += [C((4.6, 4.6, 13.0), (11.4, 11.4, 15.6), 'motor_azul'), C((5.6, 5.6, 15.6), (10.4, 10.4, 16.0), 'fierro_negro')]
    cs += [C((2.0, 2.0, 2.4), (14.0, 14.0, 4.0), 'galvanizado'), C((1.0, 1.0, 0.6), (15.0, 15.0, 2.4), 'galvanizado', caras=['north', 'south', 'east', 'west', 'up', 'down']),
           C((1.2, 1.2, 0.0), (14.8, 14.8, 0.6), 'hule'), C((3.0, 3.0, 0.55), (13.0, 13.0, 0.6), 'negro')]               # embudo y boca
    cs += [C((6.4, 13.0, 7.0), (9.6, 16.0, 10.2), 'laton'), C((6.0, 15.2, 6.6), (10.0, 16.0, 10.6), 'laton')]              # toma arriba
    cs += [C((3.6, 12.4, 11.2), (5.0, 13.4, 12.4), 'led_verde')]
    return cs


def succionador_mochila():
    """La mochila puesta en la casilla (al costado oeste) con sus correas."""
    return [C((0.2, 4.0, 5.0), (3.0, 12.0, 11.0), 'tela_moch'), C((0.0, 9.0, 5.4), (0.4, 11.4, 10.6), 'tela_moch'),
            C((0.6, 4.6, 6.0), (3.2, 5.2, 6.6), 'cuero_oscuro'), C((0.6, 4.6, 9.4), (3.2, 5.2, 10.0), 'cuero_oscuro'),
            C((0.6, 10.8, 6.0), (3.2, 11.4, 6.6), 'cuero_oscuro'), C((0.6, 10.8, 9.4), (3.2, 11.4, 10.0), 'cuero_oscuro'),
            C((-0.1, 6.0, 7.4), (0.2, 8.0, 8.6), 'laton')]


def terminal_mano():
    """Terminal de mano: carcasa con agarre de hule, ventanilla con rodillos, botones, antena de bobina y pila."""
    cs = [C((5, 1, 7), (11, 13, 9.4), 'galv_oscuro'), C((5.2, 1, 9.4), (10.8, 6, 9.8), 'hule'),
          C((5.8, 8.2, 6.8), (10.2, 12.0, 7.0), 'pantalla'), C((6.2, 9.4, 6.7), (9.8, 10.8, 6.8), 'blanco')]
    for k in range(4): cs.append(C((6.5 + k * 0.85, 9.6, 6.65), (7.1 + k * 0.85, 10.6, 6.7), 'negro'))
    for r in range(2):
        for c in range(3): cs.append(C((6.0 + c * 1.4, 4.6 + r * 1.6, 6.7), (7.0 + c * 1.4, 5.6 + r * 1.6, 7.0), 'laton'))
    cs += [C((9.6, 13, 7.8), (10.4, 16, 8.6), 'cobre'), C((9.4, 15.6, 7.6), (10.6, 16.2, 8.8), 'rojo'),
           C((5.6, 12.0, 6.9), (6.4, 12.8, 7.0), 'led_verde')]
    return cs


NOMBRES = {'tubo_metal': ('Tubo de metal', 'Metal tube'), 'tubo_vidrio': ('Tubo de vidrio', 'Glass tube'),
           'tubo_esmerilado': ('Tubo de vidrio esmerilado', 'Frosted glass tube'),
           'compresor_aire': ('Compresor de aire', 'Air compressor'), 'fuelle_pedal': ('Fuelle de pedal', 'Foot bellows'),
           'terminal_red': ('Terminal de red', 'Network terminal'), 'succionador': ('Succionador', 'Vacuum intake')}


def _j(ruta, d):
    os.makedirs(os.path.dirname(ruta), exist_ok=True)
    with open(ruta, 'w', encoding='utf-8') as fh: json.dump(d, fh, indent=1, ensure_ascii=False)


ROT = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}


def mod():
    D = os.path.join(A, '..', '..', 'data', 'imcraftprof')
    P = 'imcraftprof:'
    for t in TUBOS:
        tr = t != 'metal'
        escribir_modelo(f'tubo/{t}_brazo', brazo(t), None, 'tub3d', carpeta_modelo='block', translucido=tr)
        escribir_modelo(f'tubo/{t}_tapa', tapa(t), None, 'tub3d', carpeta_modelo='block', translucido=tr)
        escribir_modelo('tubo_' + t, tubo_objeto(t), D_BLOQUE, 'tub3d', translucido=tr)
        partes = []
        niveles = (0, 1, 2) if tr else (None,)
        for sc in niveles:
            suf = '' if not sc else f'_s{sc}'
            if sc: 
                escribir_modelo(f'tubo/{t}_brazo{suf}', brazo(t, sc), None, 'tub3d', carpeta_modelo='block', translucido=True)
                escribir_modelo(f'tubo/{t}_tapa{suf}', tapa(t, sc), None, 'tub3d', carpeta_modelo='block', translucido=True)
            for cara, r in ROT.items():
                w1, w0 = {cara: 'true'}, {cara: 'false'}
                if sc is not None: w1['sucio'] = w0['sucio'] = str(sc)
                partes.append({'when': w1, 'apply': dict({'model': f'{P}block/tubo/{t}_brazo{suf}'}, **r)})
                partes.append({'when': w0, 'apply': dict({'model': f'{P}block/tubo/{t}_tapa{suf}'}, **r)})
        _j(os.path.join(A, 'blockstates', 'tubo_' + t + '.json'), {'multipart': partes})
    escribir_modelo('tubo/compresor_aire', compresor(), None, 'tub3d', carpeta_modelo='block')
    escribir_modelo('tubo/fuelle_pedal', fuelle(), None, 'tub3d', carpeta_modelo='block')
    escribir_modelo('compresor_aire', compresor(), D_BLOQUE, 'tub3d')
    escribir_modelo('fuelle_pedal', fuelle(), D_BLOQUE, 'tub3d')
    escribir_modelo('juntas_tubo', juntas(), D_OBJ, 'tub3d')
    escribir_modelo('tubo/terminal_red', terminal_red(), None, 'tub3d', carpeta_modelo='block')
    escribir_modelo('terminal_red', terminal_red(), D_BLOQUE, 'tub3d')
    escribir_modelo('tubo/succionador', succionador(), None, 'tub3d', carpeta_modelo='block')
    escribir_modelo('tubo/succionador_mochila', succionador_mochila(), None, 'tub3d', carpeta_modelo='block')
    escribir_modelo('succionador', succionador(), D_BLOQUE, 'tub3d')
    escribir_modelo('terminal_mano', terminal_mano(), D_OBJ, 'tub3d')
    _j(os.path.join(A, 'blockstates', 'terminal_red.json'), {'variants': {f'facing={fc}': {'model': f'{P}block/tubo/terminal_red', 'y': rot}
        for fc, rot in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
    partes = []
    for fc, r in ROT.items():
        partes.append({'when': {'facing': fc}, 'apply': dict({'model': f'{P}block/tubo/succionador'}, **r)})
        partes.append({'when': {'facing': fc, 'mochila': 'true'}, 'apply': dict({'model': f'{P}block/tubo/succionador_mochila'}, **r)})
    _j(os.path.join(A, 'blockstates', 'succionador.json'), {'multipart': partes})
    for bid in ('compresor_aire', 'fuelle_pedal'):
        vs = {}
        for fc, rot in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            for lit in ('false', 'true'):
                vs[f'facing={fc},lit={lit}'] = {'model': f'{P}block/tubo/{bid}', 'y': rot}
        _j(os.path.join(A, 'blockstates', bid + '.json'), {'variants': vs})
    for bid in NOMBRES:
        _j(os.path.join(D, 'loot_tables', 'blocks', bid + '.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': P + bid}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

    def pz(p, m=None, n=1): return dict({'pieza': p, 'count': n}, **({'metal': m} if m else {}))
    def it(i, n=1): return {'item': i if ':' in i else P + i, 'count': n}
    rec = {'juntas_tubo': ([pz('placa', 'hierro'), it('minecraft:leather')], 8),
           'tubo_metal': ([pz('tubo', None, 2), it('juntas_tubo', 2), it('electrodos', 2)], 4),
           'tubo_vidrio': ([it('minecraft:glass', 2), it('juntas_tubo', 2)], 4),
           'tubo_esmerilado': ([it('tubo_vidrio', 4), it('minecraft:sand')], 4),
           'compresor_aire': ([it('vehicle_restored:servo_motor'), pz('placa', 'acero', 4), pz('tubo', 'acero'), it('manometro'),
                               it('alambre_cobre', 4), it('resortes'), it('juntas_tubo', 2)], 1),
           'terminal_red': ([pz('placa', 'hierro', 4), it('minecraft:glass_pane'), it('contador_rodillos'), it('fichero'), it('manometro'),
                             it('juntas_tubo', 2), it('remaches', 8)], 1),
           'succionador': ([it('vehicle_restored:servo_motor'), pz('tubo', 'acero'), pz('placa', 'acero', 2), it('bobina_cobre'),
                            it('juntas_tubo', 2), it('minecraft:hopper')], 1),
           'terminal_mano': ([it('vehicle_restored:circuit_board'), it('minecraft:glass_pane'), pz('placa', 'hierro'), it('alambre_cobre', 2),
                              it('contador_rodillos')], 1),
           'fuelle_pedal': ([it('minecraft:leather', 6), {'tag': 'minecraft:planks', 'count': 4}, pz('tubo'), it('resortes', 2),
                             it('juntas_tubo'), it('clavos', 8)], 1)}
    for k, (ing, n) in rec.items():
        d = {'type': 'imcraftprof:con_cantidades', 'ingredientes': ing, 'result': dict({'item': P + k}, **({'count': n} if n > 1 else {}))}
        if any('vehicle_restored' in i.get('item', '') for i in ing): d = {'conditions': [{'type': 'forge:mod_loaded', 'modid': 'vehicle_restored'}], **d}
        _j(os.path.join(D, 'recipes', k + '.json'), d)
    pico = os.path.join(A, '..', '..', 'data', 'minecraft', 'tags', 'blocks', 'mineable', 'pickaxe.json')
    tg = json.load(open(pico, encoding='utf-8'))
    for b in ('imcraftprof:tubo_metal', 'imcraftprof:compresor_aire', 'imcraftprof:terminal_red', 'imcraftprof:succionador'):
        if b not in tg['values']: tg['values'].append(b)
    _j(pico, tg)
    hacha = os.path.join(A, '..', '..', 'data', 'minecraft', 'tags', 'blocks', 'mineable', 'axe.json')
    tg = json.load(open(hacha, encoding='utf-8'))
    if 'imcraftprof:fuelle_pedal' not in tg['values']: tg['values'].append('imcraftprof:fuelle_pedal')
    _j(hacha, tg)
    for idioma, k in (('es_mx', 0), ('es_es', 0), ('en_us', 1)):
        ruta = os.path.join(A, 'lang', idioma + '.json')
        datos = json.load(open(ruta, encoding='utf-8'))
        for i, n in NOMBRES.items():
            datos['item.imcraftprof.' + i] = n[k]
            datos['block.imcraftprof.' + i] = n[k]
        datos['item.imcraftprof.juntas_tubo'] = ('Juntas para tubo', 'Pipe flanges')[k]
        datos['item.imcraftprof.terminal_mano'] = ('Terminal de mano', 'Handheld terminal')[k]
        _j(ruta, datos)
    print('tubos 5.16.0: modelos, blockstates, botín, recetas, etiquetas e idiomas')


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] == 'mod': mod()
    else: print(__doc__)

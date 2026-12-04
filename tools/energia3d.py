"""Energía 5.15 en 3D realista (núcleo: tools/real3d_core.py; diseño en docs/PROPUESTA_ENERGIA.md).
Uso:
  python3 tools/energia3d.py modelos   -> escribe al mod: multímetro (5.15.0), receta e idiomas
  python3 tools/energia3d.py mejoras   -> 5.15.1: anemómetro (bloque, cazoletas y de mano) y mejoras visibles de los
                                          generadores (seguidor solar, aspas de fibra, freno de tormenta, volante, regulador)
"""
import os, sys, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from real3d_core import caja as C, MATERIALES, escribir_modelo, A, girar

MATERIALES.update({
    'amarillo_multi': ((226, 178, 34), 'liso', 0.05), 'gris_multi': ((52, 54, 58), 'liso', 0.04),
    'lcd_gris': ((168, 178, 160), 'liso', 0.03),
    # 5.15.1
    'galvanizado': ((168, 174, 178), 'metal', 0.06), 'aluminio': ((196, 200, 204), 'metal', 0.04),
    'fibra_vidrio': ((236, 236, 228), 'liso', 0.035), 'pintura_roja': ((186, 38, 32), 'liso', 0.04),
    'gris_caja': ((112, 118, 124), 'liso', 0.05), 'concreto': ((150, 148, 142), 'piedra', 0.10),
    'fierro_fundido': ((70, 72, 76), 'metal', 0.07), 'disco_freno': ((150, 152, 156), 'metal', 0.05),
    'led_verde': ((90, 230, 120), 'liso', 0.02), 'led_ambar': ((240, 180, 40), 'liso', 0.02),
    'sensor_azul': ((40, 64, 120), 'liso', 0.04), 'negro_mate': ((38, 38, 40), 'liso', 0.04), 'punta_roja': ((196, 40, 32), 'liso', 0.04), 'punta_negra': ((30, 30, 32), 'liso', 0.04),
})
D_OBJ = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.4, 0.4, 0.4]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [0.7, 0.7, 0.7]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
}
P_ = 'imcraftprof:'


def multimetro():
    """Multímetro de mano: funda amarilla de hule, cuerpo gris, pantalla, perilla con escala, bornes y puntas roja y negra."""
    cs = [C((4.4, 1, 6.8), (11.6, 14, 9.6), 'amarillo_multi'),                       # funda
          C((5, 1.6, 9.6), (11, 13.4, 9.9), 'gris_multi'),                          # cara
          C((5.6, 9.4, 9.9), (10.4, 12.6, 10.0), 'negro'), C((5.9, 9.7, 10.0), (10.1, 12.3, 10.05), 'lcd_gris'),   # pantalla
          C((6.4, 10.4, 10.05), (9.6, 11.6, 10.08), 'negro')]                       # dígitos
    cs += [C((6.6, 5.2, 9.9), (9.4, 8.0, 10.5), 'negro'), C((7.8, 6.8, 10.5), (8.2, 7.9, 10.6), 'blanco')]   # perilla
    for x, y in ((6.0, 8.4), (7.8, 8.6), (9.6, 8.4), (5.8, 5.0), (10.2, 5.0)): cs.append(C((x - 0.2, y - 0.2, 9.9), (x + 0.2, y + 0.2, 9.95), 'blanco'))
    for x, m in ((6.4, 'punta_negra'), (8.0, 'punta_roja'), (9.6, 'punta_roja')):
        cs.append(C((x - 0.5, 2.4, 9.9), (x + 0.5, 3.4, 10.3), m))                   # bornes
    cs += [C((5.9, 2.6, 10.3), (6.9, 3.2, 11.6), 'punta_negra'), C((7.5, 2.6, 10.3), (8.5, 3.2, 11.6), 'punta_roja'),   # cables
           C((5.9, 0.2, 11.0), (6.9, 2.6, 11.6), 'punta_negra'), C((7.5, 0.2, 11.0), (8.5, 2.6, 11.6), 'punta_roja'),
           C((2.0, 0.2, 11.0), (5.9, 0.8, 11.6), 'punta_negra'), C((8.5, 0.2, 11.0), (13.6, 0.8, 11.6), 'punta_roja'),
           C((0.6, 0.3, 11.1), (2.0, 0.7, 11.5), 'acero_filo'), C((13.6, 0.3, 11.1), (15.2, 0.7, 11.5), 'acero_filo')]   # puntas
    cs += [C((4.6, 13.2, 7.4), (11.4, 13.6, 9.0), 'amarillo_multi')]                 # pata
    return cs


def _json(ruta, datos):
    os.makedirs(os.path.dirname(ruta), exist_ok=True)
    with open(ruta, 'w', encoding='utf-8') as fh:
        json.dump(datos, fh, indent=1, ensure_ascii=False)


NOMBRES = {'multimetro': ('Multímetro', 'Multimeter')}


# ------------------------------------------------------------------ 5.15.1: anemómetro y mejoras visibles
def anemometro_poste():
    """Poste del anemómetro (bloque): placa con pernos, tubo galvanizado, caja de la electrónica con cable y rodamiento arriba."""
    cs = [C((4, 0, 4), (12, 0.8, 12), 'galvanizado'), C((6.5, 0.8, 6.5), (9.5, 1.6, 9.5), 'galvanizado')]
    for x, z in ((4.6, 4.6), (10.6, 4.6), (4.6, 10.6), (10.6, 10.6)): cs.append(C((x, 0.8, z), (x + 0.8, 1.3, z + 0.8), 'fierro_negro'))
    cs += [C((7.3, 1.6, 7.3), (8.7, 11.4, 8.7), 'galvanizado'),                       # tubo
           C((6.2, 4.0, 8.7), (9.8, 7.6, 10.6), 'gris_caja'), C((6.6, 4.4, 10.6), (9.4, 7.2, 10.75), 'gris_caja'),   # caja
           C((7.0, 6.3, 10.75), (7.6, 6.7, 10.85), 'led_verde'),
           C((7.6, 3.2, 9.0), (8.2, 4.0, 9.6), 'negro'), C((7.6, 1.6, 9.0), (8.2, 3.2, 9.6), 'negro'),   # cable
           C((7.6, 0.8, 9.6), (8.2, 1.2, 11.4), 'negro'),
           C((7.0, 11.4, 7.0), (9.0, 12.6, 9.0), 'aluminio'), C((7.3, 12.6, 7.3), (8.7, 12.9, 8.7), 'fierro_negro')]
    return cs


def anemometro_cazoletas(y0=12.9):
    """Cabeza que gira (eje en 8, *, 8): cubo y 4 brazos con cazoletas (abiertas hacia un lado: todas empujan igual)."""
    cs = [C((7.1, y0, 7.1), (8.9, y0 + 1.4, 8.9), 'aluminio'), C((7.5, y0 + 1.4, 7.5), (8.5, y0 + 1.9, 8.5), 'aluminio')]
    yb = y0 + 0.5
    cs += [C((8.9, yb, 7.75), (13.0, yb + 0.5, 8.25), 'aluminio'), C((3.0, yb, 7.75), (7.1, yb + 0.5, 8.25), 'aluminio'),
           C((7.75, yb, 8.9), (8.25, yb + 0.5, 13.0), 'aluminio'), C((7.75, yb, 3.0), (8.25, yb + 0.5, 7.1), 'aluminio')]
    yc = y0 - 0.6
    # cazoleta: casco blanco + boca negra hacia el sentido del giro
    for (a, b, boca) in (((13.0, yc, 6.6), (15.2, yc + 2.2, 8.8), 'south'), ((0.8, yc, 7.2), (3.0, yc + 2.2, 9.4), 'north'),
                         ((7.2, yc, 13.0), (9.4, yc + 2.2, 15.2), 'west'), ((6.6, yc, 0.8), (8.8, yc + 2.2, 3.0), 'east')):
        cs.append(C(a, b, 'blanco', mats={boca: 'negro_mate'}))
    return cs


def anemometro_mano():
    """Anemómetro digital de mano: cuerpo de hule negro y amarillo, pantalla, botones y aro con la hélice arriba."""
    cs = [C((5.6, 0.6, 7.0), (10.4, 9.6, 9.4), 'negro_mate'), C((5.4, 0.4, 6.8), (10.6, 3.0, 9.6), 'amarillo_multi'),
          C((5.4, 7.6, 6.8), (10.6, 9.8, 9.6), 'amarillo_multi'),
          C((6.2, 4.4, 9.4), (9.8, 7.2, 9.55), 'negro'), C((6.4, 4.6, 9.55), (9.6, 7.0, 9.6), 'lcd_gris'),
          C((6.8, 5.4, 9.6), (9.2, 6.2, 9.65), 'negro'),
          C((6.4, 3.3, 9.4), (7.4, 3.9, 9.7), 'gris_multi'), C((8.6, 3.3, 9.6), (9.6, 3.9, 9.7), 'gris_multi'),
          C((7.6, 9.8, 7.6), (8.4, 10.4, 8.8), 'negro_mate')]
    # aro (8 piezas) con hélice
    cx, cy, r = 8.0, 12.8, 2.6
    cs += [C((cx - r, cy - 2.2, 7.4), (cx - r + 0.6, cy + 2.2, 9.0), 'negro_mate'), C((cx + r - 0.6, cy - 2.2, 7.4), (cx + r, cy + 2.2, 9.0), 'negro_mate'),
           C((cx - 2.2, cy + r - 0.6, 7.4), (cx + 2.2, cy + r, 9.0), 'negro_mate'), C((cx - 2.2, cy - r, 7.4), (cx + 2.2, cy - r + 0.6, 9.0), 'negro_mate')]
    cs += girar([C((cx - r + 0.4, cy - 0.3, 7.4), (cx + r - 0.4, cy + 0.3, 9.0), 'negro_mate'),
                 C((cx - 0.3, cy - r + 0.4, 7.4), (cx + 0.3, cy + r - 0.4, 9.0), 'negro_mate')], ('z', 45, (cx, cy, 8.2)))
    cs += [C((cx - 0.5, cy - 0.5, 7.9), (cx + 0.5, cy + 0.5, 8.7), 'aluminio')]
    cs += girar([C((cx - 1.9, cy - 0.35, 8.1), (cx + 1.9, cy + 0.35, 8.4), 'blanco'),
                 C((cx - 0.35, cy - 1.9, 8.1), (cx + 0.35, cy + 1.9, 8.4), 'blanco')], ('z', 22.5, (cx, cy, 8.2)))
    cs += [C((cx - 0.5, cy - 0.5, 9.0), (cx + 0.5, cy + 0.5, 9.1), 'rojo')]
    return cs


def seguidor(nv):
    """Seguidor solar: motor de giro, actuador lineal hasta el panel y caja de control (el sensor gira aparte)."""
    if nv == 'b':
        cs = [C((6, 0, 6), (10, 0.8, 10), 'galvanizado'), C((6.5, 0.8, 6.5), (9.5, 3.6, 9.5), 'fierro_fundido'),   # motor de giro
              C((9.5, 1.2, 7.0), (11.4, 3.0, 8.8), 'gris_caja'), C((11.4, 1.6, 7.4), (11.8, 2.6, 8.4), 'negro')]
        # actuador: cilindro (bajo) y vástago cromado que sube al panel (escalonado)
        cs += [C((7.4, 3.6, 8.2), (8.6, 5.6, 9.4), 'gris_caja'), C((7.6, 5.6, 8.6), (8.4, 7.0, 9.4), 'acero_filo'),
               C((7.6, 7.0, 9.2), (8.4, 8.4, 10.0), 'acero_filo'), C((7.4, 8.4, 9.6), (8.6, 9.4, 10.6), 'fierro_negro')]
        cs += [C((3, 0, 13.6), (7, 3.4, 15.6), 'gris_caja'), C((3.3, 0.4, 15.6), (6.7, 3.0, 15.75), 'gris_caja'),
               C((3.7, 2.2, 15.75), (4.3, 2.6, 15.85), 'led_verde'), C((4.7, 2.2, 15.75), (5.3, 2.6, 15.85), 'led_ambar'),
               C((4.75, 3.4, 14.35), (5.25, 5.6, 14.85), 'galvanizado'),
               C((7.0, 0.4, 14.2), (9.0, 0.8, 14.6), 'negro'), C((8.6, 0.4, 9.5), (9.0, 0.8, 14.6), 'negro')]   # cable
        return cs
    cs = [C((6.2, 9.0, 6.2), (9.8, 10.6, 9.8), 'fierro_fundido'), C((5.8, 9.4, 5.8), (10.2, 10.2, 10.2), 'galvanizado'),   # anillo de giro
          C((9.8, 8.4, 7.2), (12.6, 11.0, 9.4), 'gris_caja'), C((12.6, 9.0, 7.7), (13.1, 10.4, 8.9), 'negro')]
    # actuador del poste (y 5) al panel (z 15, y 19.5)
    cs += [C((8.6, 5.0, 8.6), (9.8, 7.0, 9.8), 'fierro_negro'), C((8.7, 7.0, 9.2), (9.7, 10.0, 10.6), 'gris_caja')]
    for i in range(6):
        cs.append(C((8.8, 10.0 + i * 1.55, 10.6 + i * 0.8), (9.6, 11.6 + i * 1.55, 11.6 + i * 0.8), 'acero_filo'))
    cs += [C((8.6, 19.0, 14.6), (9.8, 19.8, 15.8), 'fierro_negro')]
    cs += [C((3, 2, 7), (6, 6, 9.5), 'gris_caja'), C((2.85, 2.4, 7.3), (3, 5.6, 9.2), 'gris_caja'),
           C((2.75, 4.6, 7.6), (2.85, 5.0, 8.0), 'led_verde'), C((2.75, 4.6, 8.4), (2.85, 5.0, 8.8), 'led_ambar'),
           C((4.25, 6.0, 8.0), (4.75, 8.6, 8.5), 'galvanizado'), C((6.0, 3.0, 8.0), (7.0, 3.4, 8.4), 'negro')]
    return cs


# dónde va el sensor (px del modelo, centro de su base) en cada nivel; lo usa MolinoRenderer
SENSOR = {'b': (5.0, 5.6, 14.6), 'm': (4.5, 8.6, 8.25)}


def seguidor_sensor():
    """Sensor del seguidor (eje en 8, *, 8): cabeza con 4 fotoceldas separadas por aletas; mira hacia z+ (al sol)."""
    return [C((7.0, 0, 7.0), (9.0, 0.6, 9.0), 'gris_caja'), C((7.2, 0.6, 7.2), (8.8, 1.8, 8.8), 'sensor_azul', mats={'up': 'negro'}),
            C((7.9, 0.6, 7.0), (8.1, 2.4, 9.0), 'negro_mate'), C((7.0, 0.6, 7.9), (9.0, 2.4, 8.1), 'negro_mate'),
            C((7.6, 0.8, 8.8), (8.4, 1.4, 9.6), 'blanco')]


def _aspas_fibra(nv):
    """Las aspas del molino en fibra de vidrio con puntas rojas (misma forma que las de madera/aluminio del modelo)."""
    from PIL import Image
    B = os.path.join(A, 'models', 'block', 'energia')
    pal = Image.open(os.path.join(A, 'textures', 'block', 'energia', 'paleta.png')).convert('RGBA')
    m = json.load(open(os.path.join(B, f'molino_viento_{nv}_aspas.json'), encoding='utf-8'))
    hub = (8.0, 8.0)
    els = []
    for e in m['elements']:
        uv = e['faces']['north']['uv']; c = pal.getpixel((int(uv[0]), int(uv[1])))[:3]
        a, b = list(e['from']), list(e['to'])
        lejos = max(abs(a[0] - hub[0]), abs(b[0] - hub[0]), abs(a[1] - hub[1]), abs(b[1] - hub[1]))
        cerca_hub = lejos <= 2.2
        mat = 'acero' if (c == (96, 100, 106) or cerca_hub) else 'fibra_vidrio'
        els.append((a, b, mat, lejos))
    rmax = max(l for _, _, m_, l in els if m_ == 'fibra_vidrio')
    corte = rmax - 3.0
    rcen = max((((a[0] + b[0]) / 2 - hub[0]) ** 2 + ((a[1] + b[1]) / 2 - hub[1]) ** 2) ** 0.5 for a, b, m_, _ in els if m_ == 'fibra_vidrio')
    cs = []
    for a, b, mat, _ in els:
        if mat != 'fibra_vidrio': cs.append(C(a, b, mat)); continue
        # parte la pieza en la punta (más allá de 'corte' desde el eje) para pintarla de rojo
        hecho = False
        for k in (0, 1):
            lo, hi = a[k] - hub[k], b[k] - hub[k]
            if hi > corte and lo < corte:   # brazo hacia + y cruza el corte
                m1, m2 = list(b), list(a); m1[k] = hub[k] + corte; m2[k] = hub[k] + corte
                cs += [C(a, m1, 'fibra_vidrio'), C(m2, b, 'pintura_roja')]; hecho = True; break
            if lo < -corte and hi > -corte:  # brazo hacia −
                m1, m2 = list(b), list(a); m1[k] = hub[k] - corte; m2[k] = hub[k] - corte
                cs += [C(a, m1, 'pintura_roja'), C(m2, b, 'fibra_vidrio')]; hecho = True; break
        if not hecho:   # piezas chicas (aspas del mejorado): roja si su centro está en la punta
            cx, cy = (a[0] + b[0]) / 2 - hub[0], (a[1] + b[1]) / 2 - hub[1]
            cs.append(C(a, b, 'pintura_roja' if (cx * cx + cy * cy) ** 0.5 > rcen - 2.6 else 'fibra_vidrio'))
    return cs


def freno_disco(z0):
    """Disco del freno (gira con las aspas; eje en 8, 8)."""
    cs = [C((5.6, 6.6, z0), (10.4, 9.4, z0 + 0.5), 'disco_freno'), C((6.6, 5.6, z0), (9.4, 10.4, z0 + 0.5), 'disco_freno')]
    cs += girar([C((5.9, 6.9, z0), (10.1, 9.1, z0 + 0.5), 'disco_freno')], ('z', 45, (8, 8, z0)))
    cs += [C((7.2, 7.2, z0 - 0.1), (8.8, 8.8, z0 + 0.6), 'fierro_negro')]
    return cs


def freno_pinza(z0):
    """Pinza roja del freno arriba del disco y su solenoide con cable (no gira)."""
    return [C((7.0, 9.6, z0 - 0.05), (9.0, 11.0, z0 + 0.9), 'pintura_roja'), C((7.3, 11.0, z0 - 0.1), (8.7, 11.4, z0 + 0.6), 'fierro_negro'),
            C((7.4, 11.0, z0 + 0.9), (8.6, 12.4, z0 + 2.2), 'gris_caja'), C((7.8, 11.4, z0 + 2.2), (8.2, 11.8, z0 + 3.4), 'negro')]


def volante():
    """Volante de inercia de fierro fundido con rayos (eje en 8, 8; del lado sur del pedal, z 14-16)."""
    r, z0, z1 = 5.4, 14.2, 15.6
    cs = []
    for rot in (None, ('z', 45, (8, 8, 15))):
        aro = [C((8 - r, 8 - 2.3, z0), (8 - r + 1.1, 8 + 2.3, z1), 'fierro_fundido'), C((8 + r - 1.1, 8 - 2.3, z0), (8 + r, 8 + 2.3, z1), 'fierro_fundido'),
               C((8 - 2.3, 8 + r - 1.1, z0), (8 + 2.3, 8 + r, z1), 'fierro_fundido'), C((8 - 2.3, 8 - r, z0), (8 + 2.3, 8 - r + 1.1, z1), 'fierro_fundido')]
        cs += girar(aro, rot) if rot else aro
    cs += [C((8 - r + 1, 7.6, z0 + 0.3), (8 + r - 1, 8.4, z1 - 0.3), 'fierro_negro'), C((7.6, 8 - r + 1, z0 + 0.3), (8.4, 8 + r - 1, z1 - 0.3), 'fierro_negro')]
    cs += [C((6.8, 6.8, 13.4), (9.2, 9.2, 16.0), 'fierro_negro'), C((7.4, 7.4, 16.0), (8.6, 8.6, 16.3), 'acero_filo'),
           C((8 + r - 1.0, 7.0, z1), (8 + r - 0.4, 9.0, z1 + 0.15), 'pintura_roja')]   # marca roja para ver el giro
    return cs


def regulador():
    """Regulador de carga atornillado al costado oeste del banco: caja con disipador, pantalla, LEDs y cables a las baterías."""
    cs = [C((-1.8, 5.0, 4.5), (0, 13.0, 11.5), 'gris_caja'), C((-2.0, 5.4, 4.8), (-1.8, 12.6, 11.2), 'negro_mate'),
          C((-2.1, 10.2, 5.6), (-2.0, 12.0, 10.4), 'lcd_gris'), C((-2.15, 10.8, 6.2), (-2.1, 11.4, 9.8), 'negro'),
          C((-2.1, 8.8, 6.0), (-2.0, 9.4, 6.6), 'led_verde'), C((-2.1, 8.8, 7.2), (-2.0, 9.4, 7.8), 'led_ambar'),
          C((-2.1, 8.8, 8.4), (-2.0, 9.4, 9.0), 'rojo')]
    for i in range(5): cs.append(C((-1.8, 5.2 + i * 0.4, 11.5), (-0.2, 5.4 + i * 0.4, 12.4), 'aluminio'))   # aletas
    cs += [C((-1.4, 3.8, 6.0), (-0.8, 5.0, 6.6), 'rojo'), C((-1.4, 3.8, 9.4), (-0.8, 5.0, 10.0), 'negro'),
           C((-0.8, 3.8, 6.0), (0.4, 4.4, 6.6), 'rojo'), C((-0.8, 3.8, 9.4), (0.4, 4.4, 10.0), 'negro')]
    return cs


D_BLOQUE_OBJ = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]},
                'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
                'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
                'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
                'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
                'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]}}


def _centrar(cs):
    """Para objetos de mano: mueve las cajas para que queden dentro del cubo 0-16 centradas."""
    mn = [min(c['a'][k] for c in cs) for k in range(3)]; mx = [max(c['b'][k] for c in cs) for k in range(3)]
    d = [8 - (mn[k] + mx[k]) / 2 for k in range(3)]
    out = []
    for c in cs:
        n = dict(c, a=[round(c['a'][k] + d[k], 3) for k in range(3)], b=[round(c['b'][k] + d[k], 3) for k in range(3)])
        if c['r']:
            ax, ang, org = c['r']; n['r'] = (ax, ang, [org[k] + d[k] for k in range(3)])
        out.append(n)
    return out


NOMBRES_1 = {'anemometro': ('Anemómetro de poste', 'Pole anemometer'), 'anemometro_mano': ('Anemómetro de mano', 'Handheld anemometer'),
             'seguidor_solar': ('Seguidor solar', 'Solar tracker'), 'aspas_fibra': ('Aspas de fibra de vidrio', 'Fiberglass blades'),
             'freno_tormenta': ('Freno de tormenta', 'Storm brake'), 'volante_inercia': ('Volante de inercia', 'Flywheel')}


def mejoras():
    D = os.path.join(A, '..', '..', 'data', 'imcraftprof')
    # anemómetro: bloque (poste), cabeza que gira, objeto del bloque (completo) y de mano
    escribir_modelo('energia/anemometro', anemometro_poste(), None, 'ene3d', carpeta_modelo='block')
    escribir_modelo('energia/anemometro_cazoletas', anemometro_cazoletas(), None, 'ene3d', carpeta_modelo='block')
    escribir_modelo('anemometro', anemometro_poste() + anemometro_cazoletas(), D_BLOQUE_OBJ, 'ene3d')
    escribir_modelo('anemometro_mano', anemometro_mano(), D_OBJ, 'ene3d')
    _json(os.path.join(A, 'blockstates', 'anemometro.json'), {'variants': {'': {'model': 'imcraftprof:block/energia/anemometro'}}})
    # mejoras puestas (las dibuja MolinoRenderer)
    for nv in ('b', 'm'):
        escribir_modelo(f'energia/mejora/seguidor_{nv}', seguidor(nv), None, 'ene3d', carpeta_modelo='block')
        escribir_modelo(f'energia/mejora/aspas_fibra_{nv}', _aspas_fibra(nv), None, 'ene3d', carpeta_modelo='block')
    escribir_modelo('energia/mejora/seguidor_sensor', seguidor_sensor(), None, 'ene3d', carpeta_modelo='block')
    escribir_modelo('energia/mejora/freno_disco', freno_disco(3.2), None, 'ene3d', carpeta_modelo='block')
    escribir_modelo('energia/mejora/freno_pinza', freno_pinza(3.2), None, 'ene3d', carpeta_modelo='block')
    escribir_modelo('energia/mejora/volante', volante(), None, 'ene3d', carpeta_modelo='block')
    escribir_modelo('energia/mejora/regulador', regulador(), None, 'ene3d', carpeta_modelo='block')
    # las mejoras sueltas como objetos (en la mano)
    escribir_modelo('seguidor_solar', _centrar(seguidor('b') + [dict(c, a=[c['a'][0] - 3, c['a'][1] + 5.6, c['a'][2] + 6.6],
                    b=[c['b'][0] - 3, c['b'][1] + 5.6, c['b'][2] + 6.6]) for c in seguidor_sensor()]), D_OBJ, 'ene3d')
    escribir_modelo('aspas_fibra', _centrar(_aspas_fibra('b')), {**D_OBJ, 'gui': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.42, 0.42, 0.42]}}, 'ene3d')
    escribir_modelo('freno_tormenta', _centrar(freno_disco(3.2) + freno_pinza(3.2)), {**D_OBJ, 'gui': {'rotation': [20, 200, 0], 'translation': [0, 0, 0], 'scale': [1.3, 1.3, 1.3]}}, 'ene3d')
    escribir_modelo('volante_inercia', _centrar(volante()), {**D_OBJ, 'gui': {'rotation': [20, 200, 0], 'translation': [0, 0, 0], 'scale': [1.1, 1.1, 1.1]}}, 'ene3d')
    # recetas
    P = P_
    rec = {
        'anemometro': [{'pieza': 'tubo', 'metal': 'hierro', 'count': 2}, {'pieza': 'placa', 'metal': 'hierro', 'count': 1},
                       {'item': 'minecraft:bowl', 'count': 4}, {'item': P + 'alambre_cobre', 'count': 2}, {'item': 'minecraft:redstone', 'count': 2},
                       {'item': 'minecraft:comparator', 'count': 1}],
        'anemometro_mano': [{'item': 'minecraft:glass_pane', 'count': 1}, {'item': P + 'alambre_cobre', 'count': 2},
                            {'item': 'minecraft:redstone', 'count': 1}, {'pieza': 'placa', 'count': 1}, {'tag': 'minecraft:stone_buttons', 'count': 1}],
        'seguidor_solar': [{'item': 'minecraft:daylight_detector', 'count': 1}, {'item': 'minecraft:piston', 'count': 1},
                           {'item': 'vehicle_restored:circuit_board', 'count': 1}, {'pieza': 'tubo', 'metal': 'acero', 'count': 2},
                           {'item': P + 'alambre_cobre', 'count': 4}],
        'aspas_fibra': [{'item': 'minecraft:glass', 'count': 4}, {'item': 'minecraft:slime_ball', 'count': 2}, {'item': 'minecraft:string', 'count': 6},
                        {'item': 'minecraft:red_dye', 'count': 1}],
        'freno_tormenta': [{'pieza': 'placa', 'metal': 'acero', 'count': 2}, {'item': 'minecraft:piston', 'count': 1},
                           {'item': 'minecraft:red_dye', 'count': 1}, {'item': P + 'alambre_cobre', 'count': 2}],
        'volante_inercia': [{'pieza': 'placa', 'metal': 'hierro', 'count': 6}, {'pieza': 'varilla', 'metal': 'acero', 'count': 1},
                            {'item': 'minecraft:iron_block', 'count': 1}],
    }
    for k, ing in rec.items():
        d = {'type': 'imcraftprof:con_cantidades', 'ingredientes': ing, 'result': {'item': P + k}}
        if any('vehicle_restored' in i.get('item', '') for i in ing): d = {'conditions': [{'type': 'forge:mod_loaded', 'modid': 'vehicle_restored'}], **d}
        _json(os.path.join(D, 'recipes', k + '.json'), d)
    _json(os.path.join(D, 'loot_tables', 'blocks', 'anemometro.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1,
          'entries': [{'type': 'minecraft:item', 'name': P + 'anemometro'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    for idioma, k in (('es_mx', 0), ('es_es', 0), ('en_us', 1)):
        ruta = os.path.join(A, 'lang', idioma + '.json')
        datos = json.load(open(ruta, encoding='utf-8'))
        for i, n in NOMBRES_1.items(): datos['item.imcraftprof.' + i] = n[k]
        datos['block.imcraftprof.anemometro'] = NOMBRES_1['anemometro'][k]
        _json(ruta, datos)
    print('energía 5.15.1: anemómetro, mejoras, recetas e idiomas')


def modelos():
    D = os.path.join(A, '..', '..', 'data', 'imcraftprof')
    escribir_modelo('multimetro', multimetro(), D_OBJ, 'ene3d')
    _json(os.path.join(D, 'recipes', 'multimetro.json'), {'type': 'imcraftprof:con_cantidades', 'ingredientes': [
        {'item': 'minecraft:glass_pane', 'count': 1}, {'item': P_ + 'alambre_cobre', 'count': 2}, {'item': P_ + 'cables', 'count': 1},
        {'item': 'minecraft:redstone', 'count': 1}, {'tag': 'minecraft:stone_buttons', 'count': 1}], 'result': {'item': P_ + 'multimetro'}})
    for idioma, k in (('es_mx', 0), ('es_es', 0), ('en_us', 1)):
        ruta = os.path.join(A, 'lang', idioma + '.json')
        datos = json.load(open(ruta, encoding='utf-8'))
        for i, n in NOMBRES.items(): datos['item.imcraftprof.' + i] = n[k]
        _json(ruta, datos)
    print('energía: multímetro, receta e idiomas')


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] == 'modelos': modelos()
    elif len(sys.argv) > 1 and sys.argv[1] == 'mejoras': mejoras()
    else: print(__doc__)

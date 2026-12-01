"""Genera los modelos JSON del equipo de protección a partir de las cajas de proteccion.py.

Salida (en src/main/resources/assets/imcraftprof/):
  models/item/<id>.json                      ícono del inventario (toda la pieza)
  models/item/proteccion/<id>_<parte>.json   lo que se dibuja sobre el jugador (cabeza, cuerpo, brazo)
  textures/item/proteccion/paleta.png        un píxel por color
  textures/slot/imc_*.png                    íconos de los espacios vacíos de Curios

Coordenadas: proteccion.py usa píxeles del jugador (cabeza y=16..24, cuerpo y=4..16, brazo derecho x=0..4; frente hacia -z).
En el juego, ModelPart.translateAndRotate deja el origen en el pivote de la parte con y hacia abajo; el renderer escala
(-1, -1, 1), así que el modelo se guarda con x e y volteadas:
  cabeza y cuerpo: M = (16 - x, y - 8, z)
  brazo derecho:   M = (11 - x, y - 6, z)
Uso: python3 tools/proteccion_vista/modelos.py
"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import proteccion as P
from PIL import Image, ImageDraw

RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'imcraftprof')

CAJAS = []
def caja_reg(fr, to, color, rot=None, caras=None, alpha=255, etiqueta=None, tex=None):
    return [(tuple(fr), tuple(to), tuple(color), alpha)]
P.caja = caja_reg

def dedal():
    return P.caja((-0.2, 3.6, 5.8), (1.0, 4.8, 7.0), (190, 190, 196))

NITRILO, NITRILO_B = (60, 150, 90), (45, 120, 70)
PIEZAS = {
    'casco_minero': P.casco_minero,
    'gorro_cocina': P.gorro_cocina,
    'careta_soldar': P.careta,
    'respirador': P.respirador,
    'cubrebocas': P.cubrebocas,
    'careta_esmerilar': P.careta_esmerilar,
    'gafas_seguridad': P.gafas,
    'gafas_soldador': P.gafas_soldador,
    'orejeras': P.orejeras,
    'guantes_cuero': lambda: P.guantes(),
    'guantes_latex': lambda: P.guantes((235, 225, 170), (215, 200, 140), 5),
    'guantes_nitrilo': lambda: P.guantes(NITRILO, NITRILO_B, 6),
    'manopla': P.manopla,
    'dedal': dedal,
    'mandil_cuero': P.mandil,
    'delantal_cocina': P.delantal_cocina,
    'bata': P.bata,
}
# Partes donde se dibuja cada pieza (igual que data/Proteccion.java)
PARTES = {k: ['cabeza'] for k in ['casco_minero', 'gorro_cocina', 'careta_soldar', 'respirador', 'cubrebocas',
                                  'careta_esmerilar', 'gafas_seguridad', 'gafas_soldador', 'orejeras']}
PARTES.update({'guantes_cuero': ['brazo'], 'guantes_latex': ['brazo'], 'guantes_nitrilo': ['brazo'],
               'manopla': ['brazo'], 'dedal': ['brazo'], 'mandil_cuero': ['cuerpo'], 'delantal_cocina': ['cuerpo'],
               'bata': ['cuerpo', 'brazo']})


def de_brazo_derecho(c):
    return c[1][0] <= 6          # el brazo derecho va de x=0 a x=4


def de_brazo_izquierdo(c):
    return c[0][0] >= 11.5


def a_modelo(c, parte):
    (x0, y0, z0), (x1, y1, z1), col, a = c
    if parte == 'brazo':
        fx, fy = (lambda x: 11 - x), (lambda y: y - 6)
    else:
        fx, fy = (lambda x: 16 - x), (lambda y: y - 8)
    xs = sorted([fx(x0), fx(x1)]); ys = sorted([fy(y0), fy(y1)])
    return (xs[0], ys[0], z0), (xs[1], ys[1], z1), col, a


def paleta(todas):
    colores = []
    for c in todas:
        k = (*c[2], c[3])
        if k not in colores: colores.append(k)
    assert len(colores) <= 256, len(colores)
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for i, k in enumerate(colores): im.putpixel((i % 16, i // 16), k)
    return colores, im


def elementos(cajas, colores):
    out = []
    for fr, to, col, a in cajas:
        i = colores.index((*col, a))
        u, v = i % 16, i // 16
        uv = [u + 0.25, v + 0.25, u + 0.75, v + 0.75]
        fr = [round(max(-16, min(32, t)), 3) for t in fr]
        to = [round(max(-16, min(32, t)), 3) for t in to]
        for k in range(3):
            if to[k] - fr[k] < 0.01: to[k] = fr[k] + 0.01
        out.append({'from': fr, 'to': to,
                    'faces': {f: {'uv': uv, 'texture': '#p'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}})
    return out


def modelo(elems, translucido, display=None):
    m = {'textures': {'p': 'imcraftprof:item/proteccion/paleta', 'particle': 'imcraftprof:item/proteccion/paleta'},
         'render_type': 'minecraft:translucent' if translucido else 'minecraft:cutout',
         'elements': elems}
    if display: m['display'] = display
    return m


def icono(cajas):
    """Toda la pieza centrada en el cubo 0..16, con su escala para el inventario."""
    mn = [min(c[0][k] for c in cajas) for k in range(3)]
    mx = [max(c[1][k] for c in cajas) for k in range(3)]
    cen = [(mn[k] + mx[k]) / 2 for k in range(3)]
    ext = max(mx[k] - mn[k] for k in range(3))
    mov = [(fr[0] - cen[0] + 8, fr[1] - cen[1] + 8, fr[2] - cen[2] + 8) for fr, to, col, a in cajas]
    cs = [((fr[0] - cen[0] + 8, fr[1] - cen[1] + 8, fr[2] - cen[2] + 8),
           (to[0] - cen[0] + 8, to[1] - cen[1] + 8, to[2] - cen[2] + 8), col, a) for fr, to, col, a in cajas]
    s = round(min(1.4, 0.625 * 16 / ext * 0.95), 3)
    disp = {
        'gui': {'rotation': [20, 225, 0], 'translation': [0, 0, 0], 'scale': [s, s, s]},
        'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [s * 0.5] * 3},
        'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [s * 0.8] * 3},
        'thirdperson_righthand': {'rotation': [75, 225, 0], 'translation': [0, 2.5, 0], 'scale': [s * 0.55] * 3},
        'thirdperson_lefthand': {'rotation': [75, 225, 0], 'translation': [0, 2.5, 0], 'scale': [s * 0.55] * 3},
        'firstperson_righthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [s * 0.6] * 3},
        'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [s * 0.6] * 3},
    }
    return cs, disp


def iconos_espacios():
    d = os.path.join(RAIZ, 'textures', 'slot'); os.makedirs(d, exist_ok=True)
    C = (55, 55, 55, 150)
    def nuevo():
        im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); return im, ImageDraw.Draw(im)
    im, g = nuevo(); g.pieslice((2, 3, 13, 14), 180, 360, fill=C); g.rectangle((1, 8, 14, 9), fill=C); g.rectangle((6, 4, 9, 6), fill=(0, 0, 0, 0)); im.save(os.path.join(d, 'imc_cabeza.png'))
    im, g = nuevo(); g.rounded_rectangle((3, 2, 12, 14), 3, fill=C); g.rectangle((5, 6, 10, 8), fill=(0, 0, 0, 0)); im.save(os.path.join(d, 'imc_cara.png'))
    im, g = nuevo(); g.ellipse((1, 5, 7, 11), fill=C); g.ellipse((8, 5, 14, 11), fill=C); g.rectangle((6, 7, 9, 8), fill=C)
    g.ellipse((3, 7, 5, 9), fill=(0, 0, 0, 0)); g.ellipse((10, 7, 12, 9), fill=(0, 0, 0, 0)); im.save(os.path.join(d, 'imc_ojos.png'))
    im, g = nuevo(); g.arc((3, 1, 12, 12), 180, 360, fill=C, width=2); g.rounded_rectangle((1, 7, 5, 13), 2, fill=C); g.rounded_rectangle((10, 7, 14, 13), 2, fill=C); im.save(os.path.join(d, 'imc_oidos.png'))
    im, g = nuevo(); g.rounded_rectangle((4, 5, 12, 14), 2, fill=C)
    for x in (4, 6, 8, 10): g.rectangle((x, 2, x + 1, 6), fill=C)
    g.rectangle((1, 7, 4, 9), fill=C); im.save(os.path.join(d, 'imc_manos.png'))
    im, g = nuevo(); g.polygon([(5, 2), (10, 2), (12, 6), (13, 14), (2, 14), (3, 6)], fill=C); g.rectangle((6, 9, 9, 11), fill=(0, 0, 0, 0)); im.save(os.path.join(d, 'imc_delantal.png'))


def main():
    por_pieza = {}
    todas = []
    for pid, f in PIEZAS.items():
        cajas = f()
        por_pieza[pid] = cajas
        todas += cajas
    colores, pal = paleta(todas)
    dtex = os.path.join(RAIZ, 'textures', 'item', 'proteccion'); os.makedirs(dtex, exist_ok=True)
    pal.save(os.path.join(dtex, 'paleta.png'))
    dmod = os.path.join(RAIZ, 'models', 'item', 'proteccion'); os.makedirs(dmod, exist_ok=True)
    for pid, cajas in por_pieza.items():
        trans = any(c[3] < 255 for c in cajas)
        partes = PARTES[pid]
        # ícono: sin el brazo izquierdo (los guantes se ven como uno solo)
        vis = [c for c in cajas if not de_brazo_izquierdo(c)] if 'brazo' in partes else cajas
        cs, disp = icono(vis)
        json.dump(modelo(elementos(cs, colores), trans, disp), open(os.path.join(RAIZ, 'models', 'item', pid + '.json'), 'w'), indent=1)
        for parte in partes:
            if parte == 'brazo':
                sel = [c for c in cajas if de_brazo_derecho(c)]
            elif parte == 'cuerpo':
                sel = [c for c in cajas if not de_brazo_derecho(c) and not de_brazo_izquierdo(c)]
            else:
                sel = cajas
            assert sel, (pid, parte)
            json.dump(modelo(elementos([a_modelo(c, parte) for c in sel], colores), trans),
                      open(os.path.join(dmod, f'{pid}_{parte}.json'), 'w'), indent=1)
    iconos_espacios()
    print(len(por_pieza), 'piezas,', len(colores), 'colores')


if __name__ == '__main__':
    main()

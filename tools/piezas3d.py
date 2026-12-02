"""Modelos 3D de las piezas de la fragua (hoja de espada, cabezas de hacha/pico/pala/azada, placa, varilla, tubo, púa).
Van en grises (paleta `textures/item/pieza3d_paleta.png`) con tintindex 0 en todas las caras: el juego las pinta según
el estado (caliente: de rojo anaranjado a rojo oscuro; frágil: casi negro; templada o normal: color del metal).
Las piezas se dibujan en el plano XY (Y arriba, mirando a +Z, como un ícono plano) con algo de grosor.
Uso: python3 tools/piezas3d.py  (forja_recursos.py lo llama al final para no pisar los modelos 3D con los 2D)."""
import json, os
from PIL import Image

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
A = os.path.join(RES, 'assets', 'imcraftprof')
TEX = 'imcraftprof:item/pieza3d_paleta'

# tonos de gris (se multiplican por el color del estado): brillo, cuerpo, sombra, oscuro, hueco
TONOS = {'B': 255, 'C': 214, 'S': 168, 'O': 112, 'H': 52}
ORDEN = list(TONOS)


def caja(a, b, t='C', r=None):
    return {'a': a, 'b': b, 't': t, 'r': r}


R45 = ('z', -45, (8, 8, 8))


def espada():
    r = R45
    return [caja((7, 3, 7.4), (9, 15, 8.6), 'C', r),            # hoja
            caja((6.4, 3, 7.7), (7, 14.2, 8.3), 'B', r),         # filo izquierdo
            caja((9, 3, 7.7), (9.6, 14.2, 8.3), 'S', r),         # filo derecho
            caja((7.7, 4, 7.3), (8.3, 13.5, 8.7), 'S', r),       # canal (vaceo)
            caja((7.4, 15, 7.6), (8.6, 16, 8.4), 'B', r),        # punta
            caja((5.8, 2.4, 7.2), (10.2, 3, 8.8), 'O', r),       # hombros de la hoja
            caja((7.5, 0, 7.6), (8.5, 2.4, 8.4), 'O', r)]        # espiga


def hacha():
    return [caja((4, 5, 7), (10, 11, 9), 'C'),
            caja((2.6, 3.6, 7.4), (4, 12.4, 8.6), 'B'),          # filo
            caja((3.6, 4.4, 7.2), (4.6, 11.6, 8.8), 'C'),
            caja((10, 6, 6.4), (13.4, 10, 9.6), 'S'),            # ojo (donde entra el mango)
            caja((11, 7, 6.3), (12.4, 9, 9.7), 'H'),
            caja((4, 10.6, 6.9), (10, 11, 9.1), 'S')]


def pico():
    return [caja((2, 9, 7.2), (14, 11, 8.8), 'C'),
            caja((0.6, 8.2, 7.5), (2, 10.2, 8.5), 'B'),           # punta izquierda (cae)
            caja((14, 8.2, 7.5), (15.4, 10.2, 8.5), 'B'),
            caja((0.2, 7.4, 7.7), (1.2, 8.4, 8.3), 'S'),
            caja((14.8, 7.4, 7.7), (15.8, 8.4, 8.3), 'S'),
            caja((6.4, 8.2, 6.4), (9.6, 12, 9.6), 'S'),           # ojo
            caja((7.3, 11.9, 7.3), (8.7, 12.1, 8.7), 'H'),
            caja((2, 10.6, 7.1), (14, 11, 8.9), 'B')]


def pala():
    return [caja((4, 3, 7.5), (12, 11, 8.5), 'C'),
            caja((5, 2, 7.6), (11, 3, 8.4), 'C'),
            caja((6.2, 1.2, 7.7), (9.8, 2, 8.3), 'B'),            # punta
            caja((3.5, 4, 7.4), (4, 11, 8.6), 'B'),               # bordes doblados
            caja((12, 4, 7.4), (12.5, 11, 8.6), 'S'),
            caja((7.7, 4, 7.3), (8.3, 10, 8.7), 'S'),             # nervio
            caja((6.8, 11, 6.8), (9.2, 15, 9.2), 'S'),            # cubo del mango
            caja((7.4, 14.9, 7.4), (8.6, 15.1, 8.6), 'H')]


def azada():
    return [caja((3, 9, 7.5), (13, 12, 8.5), 'C'),
            caja((3, 8.4, 7.6), (13, 9, 8.4), 'B'),               # filo
            caja((10.8, 12, 7.2), (12.8, 13.6, 8.8), 'S'),        # cuello
            caja((10.2, 13.4, 6.6), (13.4, 15.4, 9.4), 'S'),      # ojo
            caja((11.2, 15.3, 7.4), (12.4, 15.5, 8.6), 'H')]


def placa():
    out = [caja((2, 2, 7.5), (14, 14, 8.5), 'C'),
           caja((2, 13.4, 7.4), (14, 14, 8.6), 'B'), caja((2, 2, 7.4), (2.6, 14, 8.6), 'B'),
           caja((13.4, 2, 7.4), (14, 14, 8.6), 'S'), caja((2, 2, 7.4), (14, 2.6, 8.6), 'S')]
    for x, y in ((3.4, 3.4), (11.6, 3.4), (3.4, 11.6), (11.6, 11.6)):
        out.append(caja((x, y, 7.4), (x + 1, y + 1, 8.6), 'H'))
    return out


def varilla():
    out = []
    for x in (3.2, 7.2, 11.2):
        out.append(caja((x, 1, 7.2), (x + 1.6, 15, 8.8), 'C'))
        out.append(caja((x, 1, 8.6), (x + 0.5, 15, 8.9), 'B'))
        for y in (2.5, 5, 7.5, 10, 12.5):
            out.append(caja((x - 0.15, y, 7.05), (x + 1.75, y + 0.5, 8.95), 'S'))   # corrugado
    for y in (4, 11):
        out.append(caja((2.6, y, 6.9), (13.4, y + 0.6, 9.1), 'O'))                  # alambre de amarre
    return out


def tubo():
    return [caja((5, 2, 6), (11, 14, 10), 'C'), caja((6, 2, 5), (10, 14, 11), 'C'),
            caja((5.2, 2, 9.8), (6.2, 14, 10.4), 'B'),
            caja((9.8, 2, 5.6), (10.8, 14, 6.2), 'S'),
            caja((6.6, 13.9, 6.6), (9.4, 14.1, 9.4), 'H'),        # hueco de arriba
            caja((6.6, 1.9, 6.6), (9.4, 2.1, 9.4), 'H')]


def pua():
    return [caja((1.5, 7.4, 7.4), (14.5, 8.6, 8.6), 'C'),
            caja((7.4, 1.5, 7.4), (8.6, 14.5, 8.6), 'C'),
            caja((7.4, 7.4, 1.5), (8.6, 8.6, 14.5), 'S'),
            caja((0.5, 7.7, 7.7), (1.5, 8.3, 8.3), 'B'), caja((14.5, 7.7, 7.7), (15.5, 8.3, 8.3), 'B'),
            caja((7.7, 0.5, 7.7), (8.3, 1.5, 8.3), 'B'), caja((7.7, 14.5, 7.7), (8.3, 15.5, 8.3), 'B'),
            caja((6.9, 6.9, 6.9), (9.1, 9.1, 9.1), 'O')]


PIEZAS = {'espada': espada, 'hacha': hacha, 'pico': pico, 'pala': pala, 'azada': azada, 'placa': placa,
          'varilla': varilla, 'tubo': tubo, 'pua': pua}

DISPLAY = {
    'gui': {'rotation': [18, -28, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
    'head': {'rotation': [0, 180, 0], 'translation': [0, 13, 7], 'scale': [1, 1, 1]},
    'thirdperson_righthand': {'rotation': [0, -90, 55], 'translation': [0, 4, 0.5], 'scale': [0.85, 0.85, 0.85]},
    'thirdperson_lefthand': {'rotation': [0, 90, -55], 'translation': [0, 4, 0.5], 'scale': [0.85, 0.85, 0.85]},
    'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
    'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
}


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=1, ensure_ascii=False)


def main():
    pal = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for i, k in enumerate(ORDEN):
        g = TONOS[k]
        for x in range(4):
            for y in range(4):
                pal.putpixel((i * 4 % 16 + x, (i * 4 // 16) * 4 + y), (g, g, g, 255))
    os.makedirs(os.path.join(A, 'textures', 'item'), exist_ok=True)
    pal.save(os.path.join(A, 'textures', 'item', 'pieza3d_paleta.png'))
    for f, fn in PIEZAS.items():
        els = []
        for c in fn():
            i = ORDEN.index(c['t'])
            u, v = i * 4 % 16 + 1, (i * 4 // 16) * 4 + 1
            cara = {'uv': [u, v, u + 2, v + 2], 'texture': '#p', 'tintindex': 0}
            fr = [round(t, 3) for t in c['a']]
            to = [round(t, 3) for t in c['b']]
            el = {'from': fr, 'to': to, 'faces': {n: dict(cara) for n in ('north', 'south', 'east', 'west', 'up', 'down')}}
            if c['r']:
                ax, ang, org = c['r']
                el['rotation'] = {'origin': list(org), 'axis': ax, 'angle': ang}
            els.append(el)
        w(os.path.join(A, 'models', 'item', 'pieza_' + f + '.json'),
          {'textures': {'p': TEX, 'particle': TEX}, 'elements': els, 'display': DISPLAY})


if __name__ == '__main__':
    main()

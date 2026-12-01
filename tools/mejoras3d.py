"""Mejoras de las mesas en 3D: cajas en píxeles (cubo 0..16), frente hacia -z.
Sirven para el modelo del objeto (ícono 3D en el inventario) y, después, para verlas puestas en la mesa.
Uso:
  python3 tools/mejoras3d.py vista salida.html   -> vista 3D (plantilla de tools/mesas_vista)
  python3 tools/mejoras3d.py modelos             -> models/item/mejora_<id>.json + textures/item/mejoras/paleta.png
"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mejoras import MEJORAS

A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'imcraftprof')


def B(a, b, c, k='base'):
    return {'a': [round(v, 2) for v in a], 'b': [round(v, 2) for v in b], 'c': '#%02x%02x%02x' % c, 'k': k}


FE, FE_O, FE_C = (170, 174, 180), (96, 100, 106), (215, 218, 222)
MAD, MAD_O = (176, 132, 80), (110, 76, 42)
ROJO, ROJO_O, AMAR, NAR = (200, 40, 36), (140, 26, 24), (240, 200, 50), (240, 130, 40)
AZUL, VERDE, BLANCO, NEGRO = (60, 110, 200), (70, 160, 80), (238, 238, 234), (40, 40, 44)


def extintor():
    return [B((5, 0, 6), (11, 11, 10), ROJO), B((5.5, 4, 5.8), (10.5, 7, 6), BLANCO), B((7, 11, 7), (9, 13, 9), NEGRO),
            B((6, 13, 7.5), (11, 14, 8.5), NEGRO), B((10.5, 9, 7.6), (11.5, 13, 8.4), NEGRO), B((9, 1, 5.6), (12, 2, 6.2), NEGRO)]


def extractor(col=FE, tubo=FE_O):
    return [B((2, 6, 2), (14, 8, 14), col), B((4, 8, 4), (12, 11, 12), col), B((6, 11, 6), (10, 16, 10), tubo),
            B((3, 5, 3), (13, 6, 13), (60, 60, 64))]


def lampara(foco=AMAR):
    return [B((4, 0, 5), (10, 1, 11), NEGRO), B((6.5, 1, 7.5), (7.5, 8, 8.5), NEGRO), B((6.5, 8, 7.5), (12, 9, 8.5), NEGRO),
            B((10, 6, 6), (15, 10, 10), FE_O), B((11, 5.8, 6.5), (14, 6, 9.5), foco, 'luz')]


def bascula(plato=FE):
    return [B((2, 0, 3), (14, 3, 13), FE_C), B((4, 1, 2.8), (12, 2.5, 3), (120, 200, 140), 'luz'),
            B((3, 3, 4), (13, 4, 12), plato), B((7, 3, 7), (9, 3.5, 9), NEGRO)]


def tornillo_banco():
    return [B((2, 0, 4), (14, 2, 12), FE_O), B((2, 2, 6), (6, 9, 10), FE_O), B((10, 2, 6), (14, 9, 10), FE_O),
            B((1, 5, 7.5), (15, 6, 8.5), FE_C), B((0, 3, 7), (1, 8, 9), NEGRO), B((6, 7, 6.5), (10, 8, 9.5), MAD)]


def juego_herramientas():
    return [B((1, 0, 4), (15, 7, 12), ROJO), B((1, 7, 4), (15, 7.5, 12), ROJO_O), B((5, 7.5, 7.5), (11, 10, 8.5), NEGRO),
            B((6, 3, 3.8), (10, 4.5, 4), FE_C)]


def guarda_sierra():
    return [B((2, 0, 4), (14, 2, 12), FE_O), B((7.7, 2, 3), (8.3, 10, 13), FE_C), B((6.5, 9, 2.5), (9.5, 12, 13.5), AMAR),
            B((6.5, 6, 2), (9.5, 9.5, 3), AMAR), B((6.5, 2, 12.5), (9.5, 9, 13.5), AMAR)]


def sierra_electrica():
    return [B((1, 3, 5), (10, 10, 11), AZUL), B((2, 0, 6), (6, 3, 10), NEGRO), B((10, 1, 7.6), (11, 13, 8.4), FE_C),
            B((9.5, 6, 7), (11.5, 8, 9), NEGRO)]


def crisol():
    return [B((3, 0, 3), (13, 10, 13), (120, 120, 128)), B((4, 10, 4), (12, 10.5, 12), NAR, 'luz'), B((2, 8, 7), (3, 9, 9), FE_O),
            B((13, 8, 7), (14, 9, 9), FE_O)]


def fuelle():
    return [B((1, 2, 4), (9, 3, 12), MAD_O), B((1, 7, 4), (9, 8, 12), MAD_O), B((2, 3, 5), (8, 7, 11), (150, 90, 60)),
            B((9, 4, 7), (15, 6, 9), FE_O), B((0, 3, 7), (1, 7, 9), MAD)]


def soldadora_inversora():
    return [B((2, 0, 4), (14, 9, 12), AZUL), B((3, 4, 3.8), (9, 8, 4), (40, 60, 80)), B((4, 5, 3.6), (8, 7, 3.8), (120, 255, 160), 'luz'),
            B((10, 2, 3.8), (12, 4, 4), AMAR), B((4, 9, 7.5), (12, 10, 8.5), NEGRO), B((4, 10, 7.5), (5, 11, 8.5), NEGRO),
            B((11, 10, 7.5), (12, 11, 8.5), NEGRO)]


def mesa_sujecion():
    return [B((1, 6, 2), (15, 8, 14), FE_O), B((2, 0, 3), (3, 6, 4), NEGRO), B((13, 0, 3), (14, 6, 4), NEGRO),
            B((2, 0, 12), (3, 6, 13), NEGRO), B((13, 0, 12), (14, 6, 13), NEGRO), B((6, 8, 6), (10, 13, 10), FE_C),
            B((4, 12, 7), (12, 13, 9), FE_C)]


def gato_hidraulico():
    return [B((1, 0, 4), (15, 3, 12), ROJO), B((5, 3, 6), (9, 10, 10), FE_C), B((4, 10, 5), (10, 11, 11), FE_O),
            B((10, 2, 7.5), (16, 3, 8.5), NEGRO)]


def compresor():
    return [B((1, 2, 4), (13, 9, 12), ROJO), B((2, 0, 3), (5, 2, 5), NEGRO), B((9, 0, 3), (12, 2, 5), NEGRO),
            B((9, 9, 6), (13, 13, 10), FE_C), B((10, 10, 5.8), (12, 12, 6), BLANCO)]


def olla_expres():
    return [B((3, 0, 3), (13, 8, 13), FE_C), B((2, 8, 2), (14, 9, 14), FE_O), B((7, 9, 7), (9, 12, 9), NEGRO),
            B((13, 6, 7), (16, 7, 9), NEGRO), B((7.5, 12, 7.5), (8.5, 14, 8.5), (230, 230, 230), 'luz')]


def juego_agujas():
    m = [B((2, 0, 4), (14, 4, 12), ROJO)]
    for x in (4, 6.5, 9, 11.5):
        m.append(B((x, 4, 7.6), (x + 0.6, 12, 8.4), FE_C))
    return m


def carrete_grande():
    return [B((3, 0, 3), (13, 2, 13), MAD), B((3, 12, 3), (13, 14, 13), MAD), B((5, 2, 5), (11, 12, 11), AZUL)]


def maquina_coser():
    return [B((1, 0, 4), (15, 2, 12), MAD_O), B((2, 2, 5), (5, 11, 11), BLANCO), B((2, 9, 5), (13, 12, 11), BLANCO),
            B((10.5, 5, 7.5), (11.5, 9, 8.5), FE_O), B((13, 8, 6), (15, 13, 10), NEGRO)]


def autoclave():
    return [B((1, 0, 2), (15, 11, 14), FE_C), B((4, 2, 1.6), (12, 9, 2), FE), B((6, 4, 1.4), (10, 7, 1.6), (120, 200, 230)),
            B((12, 8, 1.6), (14, 10, 2), ROJO)]


def lupa_luz():
    return [B((4, 0, 5), (10, 1, 11), NEGRO), B((6.5, 1, 7.5), (7.5, 9, 8.5), NEGRO), B((3, 9, 7), (13, 10, 9), NEGRO),
            B((4, 10, 6), (12, 14, 10), NEGRO), B((5, 10.5, 5.8), (11, 13.5, 6), (190, 225, 240), 'luz')]


def multimetro():
    return [B((3, 0, 6), (13, 14, 9), AMAR), B((5, 9, 5.8), (11, 12, 6), (180, 220, 190), 'luz'), B((6, 4, 5.8), (10, 7, 6), NEGRO),
            B((1, 0, 7), (3, 1, 8), ROJO), B((13, 0, 7), (15, 1, 8), NEGRO)]


def pared_antiexplosion():
    return [B((1, 0, 6), (15, 15, 9), (110, 120, 90)), B((1, 7, 5.8), (15, 8, 6), (80, 90, 60)), B((6, 10, 5.8), (10, 13, 6), AMAR)]


def prensa_progresiva():
    return [B((2, 0, 3), (14, 2, 13), FE_O), B((6, 2, 6), (10, 14, 10), FE), B((3, 6, 4), (13, 9, 12), FE_O),
            B((10, 13, 7.5), (16, 14, 8.5), NEGRO), B((4, 9, 5), (5, 10, 6), AMAR), B((7.5, 9, 5), (8.5, 10, 6), AMAR),
            B((11, 9, 5), (12, 10, 6), AMAR)]


FORMAS = {
    'tornillo_banco': tornillo_banco, 'juego_herramientas': juego_herramientas, 'lampara_trabajo': lampara,
    'guarda_sierra': guarda_sierra, 'extractor_aserrin': lambda: extractor((200, 180, 120)), 'sierra_electrica': sierra_electrica,
    'crisol': crisol, 'fuelle': fuelle, 'campana': lambda: extractor((70, 64, 60), (50, 46, 44)),
    'soldadora_inversora': soldadora_inversora, 'extractor_humo': extractor, 'mesa_sujecion': mesa_sujecion,
    'gato_hidraulico': gato_hidraulico, 'compresor': compresor, 'extintor': extintor,
    'campana_cocina': lambda: extractor(BLANCO, FE_C), 'extintor_cocina': extintor, 'olla_expres': olla_expres,
    'juego_agujas': juego_agujas, 'carrete_grande': carrete_grande, 'maquina_coser': maquina_coser,
    'autoclave': autoclave, 'lampara_quirurgica': lambda: lampara((200, 240, 255)), 'bascula_precision': bascula,
    'lupa_luz': lupa_luz, 'multimetro': multimetro, 'extractor_humo_elec': lambda: extractor((60, 120, 80), (40, 90, 60)),
    'pared_antiexplosion': pared_antiexplosion, 'bascula_polvora': lambda: bascula((120, 120, 110)),
    'prensa_progresiva': prensa_progresiva,
}


def hexrgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def modelos():
    from PIL import Image
    colores = {}
    for f in FORMAS.values():
        for b in f(): colores.setdefault(hexrgb(b['c']), len(colores))
    pal = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for c, n in colores.items(): pal.putpixel((n % 16, n // 16), (*c, 255))
    d = os.path.join(A, 'textures', 'item', 'mejoras'); os.makedirs(d, exist_ok=True)
    pal.save(os.path.join(d, 'paleta.png'))
    tex = 'imcraftprof:item/mejoras/paleta'
    for mid, f in FORMAS.items():
        elems = []
        for b in f():
            n = colores[hexrgb(b['c'])]
            u, v = n % 16, n // 16
            cara = {'uv': [u + 0.25, v + 0.25, u + 0.75, v + 0.75], 'texture': '#p'}
            if b['k'] == 'luz': cara['forge_data'] = {'block_light': 15, 'sky_light': 15}
            to = [max(b['b'][k], b['a'][k] + 0.01) for k in range(3)]
            elems.append({'from': b['a'], 'to': to, 'faces': {x: dict(cara) for x in ('north', 'south', 'east', 'west', 'up', 'down')}})
        m = {'textures': {'p': tex, 'particle': tex}, 'elements': elems, 'display': {
            'gui': {'rotation': [25, 200, 0], 'translation': [0, 0, 0], 'scale': [0.7, 0.7, 0.7]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.35, 0.35, 0.35]},
            'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [0.6, 0.6, 0.6]},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
            'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]}}}
        with open(os.path.join(A, 'models', 'item', 'mejora_' + mid + '.json'), 'w', encoding='utf-8') as fh:
            json.dump(m, fh, indent=1)
    print(len(FORMAS), 'modelos,', len(colores), 'colores')


def vista(salida):
    datos = []
    for mesa, mej in MEJORAS.items():
        for mid, nom, efe in mej:
            datos.append({'t': f'{mesa}: {nom}', 'd': efe, 'p': FORMAS[mid]()})
    plantilla = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'mesas_vista', 'plantilla.html'), encoding='utf-8').read()
    plantilla = plantilla.replace('Mesas de trabajo en 3D', 'Mejoras de las mesas en 3D').replace('<h1>Mesas de trabajo</h1>', '<h1>Mejoras</h1>')
    plantilla = plantilla.replace('cam.position.set(-40,44,-74)', 'cam.position.set(-20,22,-36)').replace('ctl.target.set(0,11,0)', 'ctl.target.set(0,6,0)')
    # sin control de suciedad
    plantilla = plantilla.replace('<label id="suc">', '<label id="suc" style="display:none">')
    plantilla = plantilla.replace('grupo.position.set(-Math.round((mn[0]+mx[0])/32)*16,0,-8);', 'grupo.position.set(-(mn[0]+mx[0])/2,0,-(mn[2]+mx[2])/2);')
    plantilla = plantilla.replace('new THREE.GridHelper(96,6,', 'new THREE.GridHelper(48,3,')
    plantilla = plantilla.replace('<br><span id="estado"></span>', '<span id="estado" style="display:none"></span>')
    plantilla = plantilla.replace('cada cuadro del piso = 1 bloque', 'cada cuadro del piso = 1 bloque (las mejoras van encima o al lado de la mesa)')
    open(salida, 'w', encoding='utf-8').write(plantilla.replace('/*DATOS*/', json.dumps(datos, separators=(',', ':'))))
    print(salida)


if __name__ == '__main__':
    if sys.argv[1] == 'vista': vista(sys.argv[2])
    else: modelos()

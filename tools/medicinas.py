"""Íconos, modelos, recetas e idiomas de las medicinas (data/Tratamientos.java).
Uso: python3 tools/medicinas.py"""
import json, os
from PIL import Image, ImageDraw

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
A = os.path.join(RES, 'assets', 'imcraftprof')
N = (24, 20, 18, 255)
VID = (200, 225, 235, 255)


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=1, ensure_ascii=False)


def lienzo():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); return im, ImageDraw.Draw(im)


def gotero(liquido, tapa):
    im, g = lienzo()
    g.rectangle((6, 1, 9, 4), fill=tapa, outline=N)
    g.rounded_rectangle((4, 4, 11, 14), 2, fill=VID, outline=N)
    g.rectangle((5, 8, 10, 13), fill=liquido)
    g.rectangle((5, 6, 10, 7), fill=(245, 245, 245, 255))
    return im


def frasco(pastillas, tapa, etiqueta):
    im, g = lienzo()
    g.rectangle((4, 1, 11, 4), fill=tapa, outline=N)
    g.rounded_rectangle((3, 4, 12, 15), 1, fill=(235, 160, 60, 220), outline=N)
    g.rectangle((4, 7, 11, 12), fill=etiqueta)
    g.point([(6, 9), (9, 10)], fill=pastillas)
    return im


def inhalador():
    im, g = lienzo()
    g.rounded_rectangle((5, 1, 11, 11), 2, fill=(70, 120, 200, 255), outline=N)
    g.rectangle((3, 10, 12, 14), fill=(220, 220, 225, 255), outline=N)
    g.rectangle((6, 3, 10, 6), fill=(230, 230, 230, 255))
    return im


def pomada():
    im, g = lienzo()
    g.polygon([(2, 5), (11, 5), (14, 8), (11, 11), (2, 11)], fill=(240, 240, 235, 255), outline=N)
    g.rectangle((12, 7, 15, 9), fill=(60, 160, 80, 255), outline=N)
    g.rectangle((4, 7, 9, 9), fill=(255, 140, 40, 255))
    return im


def carbon():
    im, g = lienzo()
    g.rounded_rectangle((3, 3, 12, 14), 2, fill=(40, 40, 44, 255), outline=N)
    g.rectangle((4, 6, 11, 10), fill=(240, 240, 240, 255))
    g.rectangle((5, 7, 10, 9), fill=(20, 20, 20, 255))
    g.rectangle((5, 1, 10, 3), fill=(220, 220, 220, 255), outline=N)
    return im


def ferula():
    im, g = lienzo()
    g.rectangle((3, 1, 6, 14), fill=(190, 150, 90, 255), outline=N)
    g.rectangle((9, 1, 12, 14), fill=(190, 150, 90, 255), outline=N)
    for y in (4, 9):
        g.rectangle((2, y, 13, y + 2), fill=(240, 240, 235, 255), outline=N)
    return im


def te():
    im, g = lienzo()
    g.rectangle((3, 6, 11, 14), fill=(240, 240, 235, 255), outline=N)
    g.rectangle((4, 7, 10, 9), fill=(200, 160, 60, 255))
    g.arc((10, 8, 14, 12), 270, 90, fill=N)
    g.line((5, 2, 6, 4), fill=(220, 220, 220, 255)); g.line((8, 1, 8, 4), fill=(220, 220, 220, 255))
    return im


ICONOS = {
    'gotas_ojos': lambda: gotero((80, 150, 230, 255), (40, 90, 170, 255)),
    'gotas_oidos': lambda: gotero((230, 200, 80, 255), (170, 130, 30, 255)),
    'inhalador': inhalador,
    'pomada_quemaduras': pomada,
    'antibioticos': lambda: frasco((240, 240, 240, 255), (240, 240, 240, 255), (240, 240, 235, 255)),
    'carbon_activado': carbon,
    'analgesicos': lambda: frasco((210, 40, 40, 255), (210, 40, 40, 255), (250, 250, 250, 255)),
    'ferula': ferula,
    'complejo_b': lambda: frasco((240, 200, 40, 255), (240, 200, 40, 255), (255, 240, 180, 255)),
    'te_tila': te,
}
NOMBRES = {'gotas_ojos': 'Gotas para los ojos', 'gotas_oidos': 'Gotas para los oídos', 'inhalador': 'Inhalador',
           'pomada_quemaduras': 'Pomada para quemaduras', 'antibioticos': 'Antibióticos', 'carbon_activado': 'Carbón activado',
           'analgesicos': 'Analgésicos', 'ferula': 'Férula', 'complejo_b': 'Complejo B', 'te_tila': 'Té de tila'}
RECETAS = {
    'gotas_ojos': (['minecraft:glass_bottle', 'minecraft:sugar', 'minecraft:blue_dye'], 2),
    'gotas_oidos': (['minecraft:glass_bottle', 'minecraft:honeycomb'], 2),
    'inhalador': (['minecraft:iron_nugget', 'minecraft:glass_bottle', 'minecraft:dried_kelp'], 1),
    'pomada_quemaduras': (['minecraft:cactus', 'minecraft:slime_ball', 'minecraft:bowl'], 2),
    'antibioticos': (['minecraft:red_mushroom', 'minecraft:brown_mushroom', 'minecraft:paper'], 2),
    'carbon_activado': (['minecraft:charcoal', 'minecraft:charcoal', 'minecraft:glass_bottle'], 2),
    'analgesicos': (['minecraft:sugar', 'minecraft:paper', 'minecraft:sweet_berries'], 2),
    'ferula': (['minecraft:stick', 'minecraft:stick', 'imcraftprof:trapo'], 1),
    'complejo_b': (['minecraft:wheat', 'minecraft:beetroot', 'minecraft:glass_bottle'], 2),
    'te_tila': (['minecraft:glass_bottle', '#minecraft:small_flowers', 'minecraft:sugar'], 2),
}


def main():
    T = os.path.join(A, 'textures', 'item'); os.makedirs(T, exist_ok=True)
    for k, f in ICONOS.items():
        f().save(os.path.join(T, k + '.png'))
        w(os.path.join(A, 'models', 'item', k + '.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'imcraftprof:item/{k}'}})
        ing, n = RECETAS[k]
        w(os.path.join(RES, 'data', 'imcraftprof', 'recipes', k + '.json'), {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc',
            'ingredients': [({'tag': i[1:]} if i.startswith('#') else {'item': i}) for i in ing],
            'result': {'item': 'imcraftprof:' + k, 'count': n}})
    for f in ('en_us', 'es_es', 'es_mx'):
        p = os.path.join(A, 'lang', f + '.json')
        d = json.load(open(p, encoding='utf-8'))
        for k, v in NOMBRES.items(): d['item.imcraftprof.' + k] = v
        w(p, d)
    print(len(ICONOS), 'medicinas')


if __name__ == '__main__':
    main()
    # las medicinas usan modelos 3D (tools/medicina3d.py)
    import medicina3d
    medicina3d.main()

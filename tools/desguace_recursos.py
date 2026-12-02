"""Recursos del desguace: íconos y modelos de chatarra, alambre de cobre, desarmador, cizalla y soplete; recetas; idiomas.
Uso: python3 tools/desguace_recursos.py"""
import json, os
from PIL import Image, ImageDraw
from forja_recursos import A, R, w, L, gen, N


def chatarra():
    im, g = L()
    g.polygon([(2, 11), (6, 6), (9, 8), (8, 13)], fill=(150, 110, 80, 255), outline=N)
    g.polygon([(7, 5), (12, 3), (14, 8), (10, 9)], fill=(170, 170, 176, 255), outline=N)
    g.polygon([(9, 10), (14, 10), (13, 14), (8, 14)], fill=(120, 80, 60, 255), outline=N)
    g.point([(4, 10), (11, 5), (11, 12)], fill=(200, 120, 60, 255))
    return im


def alambre():
    im, g = L()
    g.ellipse((2, 3, 13, 13), outline=(200, 110, 60, 255), width=2)
    g.ellipse((5, 6, 10, 10), outline=(230, 140, 80, 255), width=1)
    g.line((12, 9, 15, 14), fill=(200, 110, 60, 255), width=1)
    return im


def desarmador():
    im, g = L()
    g.line((2, 14, 6, 10), fill=(200, 40, 36, 255), width=3)
    g.line((3, 13, 5, 11), fill=(240, 90, 80, 255))
    g.line((7, 9, 13, 3), fill=(190, 190, 196, 255), width=1)
    g.point([(14, 2)], fill=(120, 120, 126, 255))
    return im


def cizalla():
    im, g = L()
    g.line((2, 14, 7, 8), fill=(220, 160, 40, 255), width=2)
    g.line((5, 15, 9, 9), fill=(220, 160, 40, 255), width=2)
    g.polygon([(7, 8), (13, 1), (14, 3), (9, 9)], fill=(180, 180, 186, 255), outline=N)
    g.polygon([(9, 9), (15, 4), (15, 6), (10, 10)], fill=(150, 150, 156, 255), outline=N)
    return im


def soplete():
    im, g = L()
    g.line((2, 14, 9, 7), fill=(60, 60, 64, 255), width=3)
    g.line((9, 7, 12, 4), fill=(200, 160, 60, 255), width=1)
    g.line((3, 15, 1, 15), fill=(60, 130, 70, 255)); g.line((1, 13, 1, 15), fill=(170, 40, 36, 255))
    g.point([(13, 3)], fill=(120, 190, 255, 255)); g.point([(14, 2), (13, 2)], fill=(200, 230, 255, 255))
    return im


def main():
    gen('chatarra', chatarra()); gen('alambre_cobre', alambre())
    for k, f in (('desarmador', desarmador), ('cizalla', cizalla), ('soplete', soplete)):
        f().save(os.path.join(A, 'textures', 'item', k + '.png'))
        w(os.path.join(A, 'models', 'item', k + '.json'), {'parent': 'minecraft:item/handheld', 'textures': {'layer0': f'imcraftprof:item/{k}'}})
    def sl(nombre, ings, res, n=1):
        w(os.path.join(R, nombre + '.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'equipment',
            'ingredients': [{'item': i} for i in ings], 'result': {'item': res, 'count': n} if n > 1 else {'item': res}})
    sl('desarmador', ['imcraftprof:varilla_delgada', 'minecraft:stick', 'minecraft:red_dye'], 'imcraftprof:desarmador')
    sl('cizalla', ['imcraftprof:pieza_placa', 'imcraftprof:pieza_placa', 'imcraftprof:remaches', 'minecraft:stick', 'minecraft:stick'],
       'imcraftprof:cizalla')
    sl('soplete', ['imcraftprof:pieza_tubo', 'imcraftprof:boquilla', 'imcraftprof:varilla_delgada'], 'imcraftprof:soplete')
    sl('alambre_cobre', ['minecraft:copper_ingot'], 'imcraftprof:alambre_cobre', 3)
    nombres = {'chatarra': 'Chatarra', 'alambre_cobre': 'Alambre de cobre', 'desarmador': 'Desarmador', 'cizalla': 'Cizalla',
               'soplete': 'Soplete de corte'}
    for lf in ('en_us', 'es_es', 'es_mx'):
        p = os.path.join(A, 'lang', lf + '.json')
        d = json.load(open(p, encoding='utf-8'))
        for k, v in nombres.items(): d['item.imcraftprof.' + k] = v
        w(p, d)
    print(len(nombres), 'nombres')


if __name__ == '__main__':
    main()
    # desarmador, cizalla y soplete usan modelos 3D (tools/herramientas3d.py)
    import herramientas3d
    herramientas3d.main()
    import materiales3d   # materiales y química en 3D (4.20.4): no dejar los 2D
    materiales3d.main()

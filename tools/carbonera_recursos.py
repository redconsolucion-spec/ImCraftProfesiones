"""Recursos de la carbonera (bloque con texturas de vanilla) y de la manguera. Uso: python3 tools/carbonera_recursos.py"""
import json, os
from forja_recursos import A, R, RES, w, L, gen, N

D = os.path.join(RES, 'data', 'imcraftprof')


def caja(fr, to, tex, arriba=None):
    caras = {}
    for c in ('north', 'south', 'east', 'west', 'down'):
        caras[c] = {'texture': '#' + tex}
    caras['up'] = {'texture': '#' + (arriba or tex)}
    return {'from': fr, 'to': to, 'faces': caras}


def modelo(estado):
    top = {0: 'tierra', 1: 'tierra', 2: 'brasa', 3: 'carbon'}[estado]
    els = [caja([0, 0, 0], [16, 6, 16], 'tierra'), caja([2, 6, 2], [14, 10, 14], 'tierra'),
           caja([5, 10, 5], [11, 13, 11], 'tierra', top)]
    if estado >= 1:  # leña asomando por la boca
        els.append(caja([6, 1, -0.2], [10, 4, 0.5], 'lena'))
    return {'parent': 'minecraft:block/block', 'ambientocclusion': False,
            'textures': {'particle': 'minecraft:block/coarse_dirt', 'tierra': 'minecraft:block/coarse_dirt',
                         'lena': 'minecraft:block/oak_log_top', 'brasa': 'minecraft:block/magma',
                         'carbon': 'minecraft:block/coal_block'}, 'elements': els}


def manguera():
    im, g = L()
    g.ellipse((2, 3, 12, 13), outline=(40, 120, 60, 255), width=2)
    g.ellipse((5, 6, 9, 10), outline=(60, 160, 80, 255), width=1)
    g.line((11, 10, 15, 15), fill=(40, 120, 60, 255), width=2)
    return im


def main():
    for e in range(4):
        w(os.path.join(A, 'models', 'block', f'carbonera_{e}.json'), modelo(e))
    w(os.path.join(A, 'blockstates', 'carbonera.json'), {'variants': {
        f'estado={e},humo={h}': {'model': f'imcraftprof:block/carbonera_{e}'} for e in range(4) for h in ('true', 'false')}})
    w(os.path.join(A, 'models', 'item', 'carbonera.json'), {'parent': 'imcraftprof:block/carbonera_1'})
    w(os.path.join(D, 'loot_tables', 'blocks', 'carbonera.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1,
        'entries': [{'type': 'minecraft:item', 'name': 'imcraftprof:carbonera'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    gen('manguera', manguera())
    def sl(nombre, ings, res):
        w(os.path.join(R, nombre + '.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
            'ingredients': ings, 'result': {'item': res}})
    sl('carbonera', [{'item': 'minecraft:dirt'}] * 5 + [{'item': 'minecraft:coarse_dirt'}] * 2 + [{'item': 'minecraft:stick'}] * 2,
       'imcraftprof:carbonera')
    sl('manguera', [{'item': 'marbledsarsenal:rubber'}, {'item': 'marbledsarsenal:rubber'}, {'item': 'minecraft:string'}], 'imcraftprof:manguera')
    sl('manguera_kelp', [{'item': 'minecraft:dried_kelp'}] * 4 + [{'item': 'minecraft:slime_ball'}], 'imcraftprof:manguera')
    for lf in ('en_us', 'es_es', 'es_mx'):
        p = os.path.join(A, 'lang', lf + '.json')
        d = json.load(open(p, encoding='utf-8'))
        d['block.imcraftprof.carbonera'] = 'Carbonera'
        d['item.imcraftprof.manguera'] = 'Manguera'
        w(p, d)
    print('ok')


if __name__ == '__main__':
    main()
    import materiales3d   # materiales y química en 3D (4.20.4): no dejar los 2D
    materiales3d.main()

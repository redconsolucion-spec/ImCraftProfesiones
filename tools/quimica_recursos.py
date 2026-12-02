"""Recursos de química casera: biodigestor, alambique (bloques con texturas de vanilla), etanol, ceniza, lejía, sebo,
cal viva, cemento, salitre, azufre; recetas. Uso: python3 tools/quimica_recursos.py"""
import json, os
from forja_recursos import A, R, RES, w, L, gen, N

D = os.path.join(RES, 'data', 'imcraftprof')


def el(fr, to, tex, top=None):
    f = {c: {'texture': '#' + tex} for c in ('north', 'south', 'east', 'west', 'down')}
    f['up'] = {'texture': '#' + (top or tex)}
    return {'from': fr, 'to': to, 'faces': f}


def biodigestor(activo):
    t = {'particle': 'minecraft:block/green_terracotta', 'cuerpo': 'minecraft:block/green_terracotta',
         'tapa': 'minecraft:block/black_concrete', 'tubo': 'minecraft:block/iron_block', 'liq': 'minecraft:block/brown_mushroom_block'}
    e = [el([1, 0, 1], [15, 12, 15], 'cuerpo', 'tapa'), el([3, 12, 3], [13, 14, 13], 'cuerpo'), el([6, 14, 6], [10, 15, 10], 'tapa'),
         el([13, 8, 7], [16, 10, 9], 'tubo'), el([7, 15, 7], [9, 16, 9], 'tubo')]
    return {'parent': 'minecraft:block/block', 'textures': t, 'elements': e}


def alambique(activo):
    t = {'particle': 'minecraft:block/copper_block', 'cobre': 'minecraft:block/copper_block', 'tubo': 'minecraft:block/cut_copper',
         'tapa': 'minecraft:block/exposed_copper', 'fuego': 'minecraft:block/magma' if activo else 'minecraft:block/exposed_copper'}
    e = [el([3, 0, 3], [13, 8, 13], 'cobre', 'tapa'), el([5, 8, 5], [11, 11, 11], 'cobre'), el([7, 11, 7], [9, 15, 9], 'tubo'),
         el([9, 13, 7], [15, 15, 9], 'tubo'), el([13, 2, 7], [15, 13, 9], 'tubo'), el([4, 0, 2.9], [12, 2, 3], 'fuego')]
    return {'parent': 'minecraft:block/block', 'textures': t, 'elements': e}


def botella(liq):
    im, g = L()
    g.rectangle((6, 1, 9, 3), fill=(150, 110, 70, 255))
    g.polygon([(6, 4), (9, 4), (12, 8), (12, 14), (3, 14), (3, 8)], fill=(200, 220, 230, 200), outline=N)
    g.rectangle((4, 9, 11, 13), fill=liq)
    return im


def polvo(c1, c2):
    im, g = L()
    g.polygon([(2, 13), (5, 8), (9, 6), (12, 9), (14, 13)], fill=c1, outline=N)
    g.point([(6, 10), (9, 9), (11, 11), (5, 12)], fill=c2)
    return im


def bolsa(c, letra):
    im, g = L()
    g.polygon([(3, 3), (12, 3), (13, 14), (2, 14)], fill=c, outline=N)
    g.line((4, 5, 11, 5), fill=(90, 80, 60, 255))
    g.rectangle((6, 8, 9, 11), fill=(240, 240, 240, 255))
    return im


def sebo():
    im, g = L()
    g.rounded_rectangle((3, 6, 13, 12), 2, fill=(236, 226, 190, 255), outline=N)
    g.line((5, 8, 11, 8), fill=(250, 245, 225, 255))
    return im


def main():
    for nom, f in (('biodigestor', biodigestor), ('alambique', alambique)):
        for a in (False, True):
            w(os.path.join(A, 'models', 'block', f'{nom}_{"on" if a else "off"}.json'), f(a))
        w(os.path.join(A, 'blockstates', nom + '.json'), {'variants': {
            f'activo={str(a).lower()},facing={fc}': {'model': f'imcraftprof:block/{nom}_{"on" if a else "off"}', 'y': rot}
            for a in (False, True) for fc, rot in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
        w(os.path.join(A, 'models', 'item', nom + '.json'), {'parent': f'imcraftprof:block/{nom}_off'})
        w(os.path.join(D, 'loot_tables', 'blocks', nom + '.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': 'imcraftprof:' + nom}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    gen('etanol', botella((220, 230, 240, 230)))
    gen('lejia', botella((210, 200, 120, 230)))
    gen('ceniza', polvo((150, 150, 150, 255), (100, 100, 100, 255)))
    gen('cal_viva', polvo((240, 238, 228, 255), (210, 208, 196, 255)))
    gen('salitre', polvo((232, 232, 240, 255), (190, 200, 215, 255)))
    gen('azufre', polvo((230, 210, 60, 255), (190, 160, 30, 255)))
    gen('cemento', bolsa((170, 150, 110, 255), 'C'))
    gen('sebo', sebo())

    I = lambda x: {'item': x}
    def sl(n, ings, res, k=1):
        w(os.path.join(R, n + '.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ings,
                                         'result': {'item': res, 'count': k} if k > 1 else {'item': res}})
    sl('biodigestor', [I('minecraft:barrel'), I('imcraftprof:tanque_vacio'), I('imcraftprof:pieza_tubo'), I('imcraftprof:pieza_tubo'),
                       I('minecraft:slime_ball'), I('imcraftprof:remaches')], 'imcraftprof:biodigestor')
    sl('alambique', [I('minecraft:copper_ingot')] * 5 + [I('minecraft:bucket'), I('imcraftprof:pieza_tubo'), I('minecraft:glass_bottle')],
       'imcraftprof:alambique')
    sl('lejia', [I('imcraftprof:ceniza')] * 3 + [I('minecraft:water_bucket'), I('minecraft:glass_bottle'), I('minecraft:glass_bottle')],
       'imcraftprof:lejia', 2)
    sl('sebo', [[I('minecraft:beef'), I('minecraft:porkchop'), I('minecraft:mutton')]] * 2, 'imcraftprof:sebo')
    sl('jabon_sebo', [I('imcraftprof:sebo'), I('imcraftprof:sebo'), I('imcraftprof:lejia')], 'imcraftprof:jabon', 6)
    sl('cemento', [I('imcraftprof:cal_viva'), I('minecraft:clay_ball'), I('minecraft:gravel')], 'imcraftprof:cemento', 2)
    sl('concreto', [I('imcraftprof:cemento')] + [I('minecraft:sand')] * 4 + [I('minecraft:gravel')] * 4,
       'minecraft:light_gray_concrete_powder', 8)
    sl('salitre', [I('minecraft:bone_meal')] * 3 + [I('imcraftprof:ceniza'), I('minecraft:water_bucket')], 'imcraftprof:salitre', 2)
    sl('polvora', [I('imcraftprof:salitre')] * 3 + [I('imcraftprof:azufre'), I('minecraft:charcoal')], 'minecraft:gunpowder', 4)
    for tipo in ('smelting', 'blasting'):
        w(os.path.join(R, f'cal_viva_{tipo}.json'), {'type': 'minecraft:' + tipo, 'category': 'misc', 'ingredient': I('minecraft:calcite'),
                                                     'result': 'imcraftprof:cal_viva', 'experience': 0.2,
                                                     'cookingtime': 200 if tipo == 'smelting' else 100})
    w(os.path.join(R, 'ceniza_fogata.json'), {'type': 'minecraft:campfire_cooking', 'category': 'misc',
                                              'ingredient': {'tag': 'minecraft:logs_that_burn'}, 'result': 'imcraftprof:ceniza',
                                              'experience': 0.05, 'cookingtime': 600})
    nombres = {'block.imcraftprof.biodigestor': 'Biodigestor', 'block.imcraftprof.alambique': 'Alambique', 'item.imcraftprof.etanol': 'Etanol',
               'item.imcraftprof.ceniza': 'Ceniza', 'item.imcraftprof.lejia': 'Lejía', 'item.imcraftprof.sebo': 'Sebo',
               'item.imcraftprof.cal_viva': 'Cal viva', 'item.imcraftprof.cemento': 'Cemento', 'item.imcraftprof.salitre': 'Salitre',
               'item.imcraftprof.azufre': 'Azufre'}
    for lf in ('en_us', 'es_es', 'es_mx'):
        p = os.path.join(A, 'lang', lf + '.json')
        d = json.load(open(p, encoding='utf-8'))
        d.update(nombres)
        w(p, d)
    print('ok')


if __name__ == '__main__':
    main()
    import materiales3d   # materiales y química en 3D (4.20.4): no dejar los 2D
    materiales3d.main()

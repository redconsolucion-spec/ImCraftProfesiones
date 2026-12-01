"""Genera los recursos de las mesas propias a partir de mesas.py.

Salida en src/main/resources:
  assets/imcraftprof/models/block/mesas/<id>_<estado>.json  (0 limpia, 1 sucia, 2 muy sucia/dañada) y vacio.json
  assets/imcraftprof/blockstates/<id>.json
  assets/imcraftprof/models/item/<id>.json
  assets/imcraftprof/textures/block/mesas/paleta.png
  assets/imcraftprof/textures/item/<limpieza y repuestos>.png + models/item/<id>.json
  data/imcraftprof/loot_tables/blocks/<id>.json, recipes, tags de herramienta, receta vanilla de la mesa quitada
  lang (es_mx, es_es, en_us)
Uso: python3 tools/mesas_vista/recursos.py
"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import mesas as M
from PIL import Image, ImageDraw

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources')
A = os.path.join(RES, 'assets', 'imcraftprof')
D = os.path.join(RES, 'data')

IDS = ['mesa_trabajo', 'banco_carpintero', 'fragua', 'soldadura', 'taller_mecanico', 'cocina', 'costura', 'medicina',
       'banco_electronica', 'banco_municion']
ANCHO = {'banco_carpintero': 2, 'fragua': 2, 'taller_mecanico': 2}
METAL = {'fragua', 'soldadura', 'taller_mecanico', 'banco_municion'}
SUCIO = (60, 50, 35)


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=1, ensure_ascii=False)


def hexrgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def lerp(c, t):
    return tuple(round(c[i] + (SUCIO[i] - c[i]) * t) for i in range(3))


def cajas(fun, estado, q='todas'):
    """q='todas': todo; None: solo lo que no reemplaza ninguna mejora; 0/1/2: solo lo que quita esa mejora."""
    out = []
    for b in fun():
        if q != 'todas' and b.get('q') != q: continue
        k = b['k']
        if k == 'sucio' and estado < 1: continue
        if k == 'roto' and estado < 2: continue
        c = hexrgb(b['c'])
        if k == 'base': c = lerp(c, (0, 0.27, 0.42)[estado])
        out.append((b['a'], b['b'], c, k == 'luz'))
    return out


def main():
    funs = dict(zip(IDS, [f for _, _, f in M.MESAS]))
    # paleta común
    todas = {}
    for i in IDS:
        for e in range(3):
            for a, b, c, luz in cajas(funs[i], e):
                todas.setdefault(c, len(todas))
    from mejoras_en_mesa import COLOCACION, cajas as _cm
    for i in IDS:
        for j in range(3):
            for b in _cm(i, j): todas.setdefault(hexrgb(b['c']), len(todas))
    from mejoras_en_mesa import ALTERNATIVAS as _alt
    for (i, j) in _alt:
        for b in _cm(i, j, True): todas.setdefault(hexrgb(b['c']), len(todas))
    assert len(todas) <= 256, len(todas)
    pal = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for c, n in todas.items(): pal.putpixel((n % 16, n // 16), (*c, 255))
    os.makedirs(os.path.join(A, 'textures', 'block', 'mesas'), exist_ok=True)
    pal.save(os.path.join(A, 'textures', 'block', 'mesas', 'paleta.png'))
    TEX = 'imcraftprof:block/mesas/paleta'

    from mejoras_en_mesa import cajas as cajas_mejora, ALTERNATIVAS

    def elementos(lista):
        elems = []
        for a, b, c, luz in lista:
            n = todas[c]
            u, v = n % 16, n // 16
            fr = [round(max(-16, min(32, t)), 3) for t in a]
            to = [round(max(-16, min(32, t)), 3) for t in b]
            for k in range(3):
                if to[k] - fr[k] < 0.01: to[k] = fr[k] + 0.01
            cara = {'uv': [u + 0.25, v + 0.25, u + 0.75, v + 0.75], 'texture': '#p'}
            if luz: cara['forge_data'] = {'block_light': 15, 'sky_light': 15}
            el = {'from': fr, 'to': to, 'faces': {f: dict(cara) for f in ('north', 'south', 'east', 'west', 'up', 'down')}}
            if luz: el['shade'] = False
            elems.append(el)
        return elems

    def modelo(nombre, lista):
        w(os.path.join(A, 'models', 'block', 'mesas', nombre + '.json'),
          {'textures': {'p': TEX, 'particle': TEX}, 'ambientocclusion': False, 'elements': elementos(lista)})

    def mej(i_mesa, j):
        return [(b['a'], b['b'], hexrgb(b['c']), b['k'] == 'luz') for b in cajas_mejora(i_mesa, j)]

    for i in IDS:
        partes = []
        for e in range(3):
            modelo(f'{i}_{e}', cajas(funs[i], e, None))
            for q in range(3):
                l = cajas(funs[i], e, q)
                if l: modelo(f'{i}_{e}_sin{q}', l)
        modelo(f'{i}_item', cajas(funs[i], 0))
        for j in range(3):
            modelo(f'{i}_m{j}', mej(i, j))
            if (i, j) in ALTERNATIVAS:
                modelo(f'{i}_m{j}b', [(b['a'], b['b'], hexrgb(b['c']), b['k'] == 'luz') for b in cajas_mejora(i, j, True)])
        # blockstate por partes: la mesa, lo que quitan las mejoras (si no están) y las mejoras puestas
        for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            for e in range(3):
                partes.append({'when': {'facing': f, 'lado': 'false', 'estado': str(e)}, 'apply': {'model': f'imcraftprof:block/mesas/{i}_{e}', 'y': y}})
                for q in range(3):
                    if cajas(funs[i], e, q):
                        partes.append({'when': {'facing': f, 'lado': 'false', 'estado': str(e), f'm{q}': '0'},
                                       'apply': {'model': f'imcraftprof:block/mesas/{i}_{e}_sin{q}', 'y': y}})
            for j in range(3):
                partes.append({'when': {'facing': f, 'lado': 'false', f'm{j}': '1'}, 'apply': {'model': f'imcraftprof:block/mesas/{i}_m{j}', 'y': y}})
                if (i, j) in ALTERNATIVAS:
                    partes.append({'when': {'facing': f, 'lado': 'false', f'm{j}': '2'}, 'apply': {'model': f'imcraftprof:block/mesas/{i}_m{j}b', 'y': y}})
        partes.append({'when': {'lado': 'true'}, 'apply': {'model': 'imcraftprof:block/mesas/vacio'}})
        w(os.path.join(A, 'blockstates', f'{i}.json'), {'multipart': partes})
        s = 0.625 / ANCHO.get(i, 1)
        w(os.path.join(A, 'models', 'item', f'{i}.json'), {'parent': f'imcraftprof:block/mesas/{i}_item', 'display': {
            'gui': {'rotation': [30, 225, 0], 'translation': [0, -1, 0] if ANCHO.get(i, 1) == 1 else [-2, -1, 0], 'scale': [s, s, s]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
            'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [s * 0.8] * 3},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375 / ANCHO.get(i, 1)] * 3},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4 / ANCHO.get(i, 1)] * 3},
            'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4 / ANCHO.get(i, 1)] * 3}}})
        # botín: la mitad que rompes suelta la mesa (la otra mitad se quita sola, sin soltar nada)
        w(os.path.join(D, 'imcraftprof', 'loot_tables', 'blocks', f'{i}.json'), {
            'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'imcraftprof:{i}'}],
                                                  'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    w(os.path.join(A, 'models', 'block', 'mesas', 'vacio.json'), {'textures': {'particle': TEX}, 'elements': []})

    # herramientas para romperlas más rápido
    for tag, ids in (('axe', [i for i in IDS if i not in METAL]), ('pickaxe', [i for i in IDS if i in METAL])):
        p = os.path.join(D, 'minecraft', 'tags', 'blocks', 'mineable', f'{tag}.json')
        cur = json.load(open(p)) if os.path.exists(p) else {'replace': False, 'values': []}
        for i in ids:
            if f'imcraftprof:{i}' not in cur['values']: cur['values'].append(f'imcraftprof:{i}')
        w(p, cur)

    # objetos de limpieza y repuestos: íconos
    iconos()

    # recetas
    R = os.path.join(D, 'imcraftprof', 'recipes')
    def shaped(id, pat, key, n=1):
        k = {c: ({'tag': v[1:]} if v.startswith('#') else {'item': v}) for c, v in key.items()}
        w(os.path.join(R, id + '.json'), {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pat, 'key': k,
                                          'result': {'item': 'imcraftprof:' + id, 'count': n}})
    def shapeless(id, items, n=1):
        w(os.path.join(R, id + '.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                          'ingredients': [({'tag': i[1:]} if i.startswith('#') else {'item': i}) for i in items],
                                          'result': {'item': 'imcraftprof:' + id, 'count': n}})
    MT = 'imcraftprof:mesa_trabajo'
    shaped('mesa_trabajo', ['PP', 'PP'], {'P': '#minecraft:planks'})
    shaped('banco_carpintero', ['I I', 'PMP'], {'I': 'minecraft:iron_ingot', 'P': '#minecraft:planks', 'M': MT})
    shaped('fragua', ['BBB', 'BFB', 'III'], {'B': 'minecraft:bricks', 'F': 'minecraft:furnace', 'I': 'minecraft:iron_ingot'})
    shaped('soldadura', ['IRI', 'IMI'], {'I': 'minecraft:iron_ingot', 'R': 'minecraft:redstone', 'M': MT})
    shaped('taller_mecanico', ['ICI', 'RMR'], {'I': 'minecraft:iron_ingot', 'C': 'minecraft:chest', 'R': 'minecraft:red_dye', 'M': MT})
    shaped('cocina', ['SSS', 'IFI', 'III'], {'S': 'minecraft:smooth_stone', 'I': 'minecraft:iron_ingot', 'F': 'minecraft:furnace'})
    shaped('costura', ['SSS', 'WMW'], {'S': 'minecraft:string', 'W': 'minecraft:white_wool', 'M': MT})
    shaped('medicina', ['GRG', 'WMW'], {'G': 'minecraft:glass_pane', 'R': 'minecraft:red_dye', 'W': 'minecraft:white_wool', 'M': MT})
    shaped('banco_electronica', ['RCR', 'IMI'], {'R': 'minecraft:redstone', 'C': 'minecraft:copper_ingot', 'I': 'minecraft:iron_ingot', 'M': MT})
    shaped('banco_municion', ['IGI', 'PMP'], {'I': 'minecraft:iron_ingot', 'G': 'minecraft:gunpowder', 'P': '#minecraft:planks', 'M': MT})
    N, ING, CU = 'minecraft:iron_nugget', 'minecraft:iron_ingot', 'minecraft:copper_ingot'
    shapeless('cepillo_alambre', [N, N, 'minecraft:stick'])
    shapeless('jabon', ['minecraft:bone_meal', 'minecraft:bone_meal', 'minecraft:water_bucket'], 4)
    shapeless('solvente', ['minecraft:glass_bottle', 'minecraft:coal', 'minecraft:flint'], 2)
    shapeless('hoja_sierra', [ING, N, 'minecraft:flint'])
    shapeless('ladrillo_refractario', ['minecraft:brick', 'minecraft:brick', 'minecraft:clay_ball'], 2)
    shapeless('boquilla', [CU, N])
    shapeless('refacciones', [ING, CU, 'minecraft:string'])
    shapeless('quemador', [ING, CU, 'minecraft:flint'])
    shapeless('instrumental', [N, N, 'minecraft:glass_pane'])
    shapeless('cables', [CU, 'minecraft:string', 'minecraft:string'], 2)
    shapeless('resortes', [ING, N, N], 2)
    shapeless('agujas_maquina', [N, 'minecraft:flint'], 2)
    # Ya no se fabrica la mesa de vanilla (la de las casas se cambia por la de trabajo al usarla)
    w(os.path.join(D, 'minecraft', 'recipes', 'crafting_table.json'),
      {'conditions': [{'type': 'forge:false'}], 'type': 'minecraft:crafting_shaped', 'pattern': ['##', '##'],
       'key': {'#': {'tag': 'minecraft:planks'}}, 'result': {'item': 'minecraft:crafting_table'}})

    # idiomas
    nombres = {t_id: t for t_id, (t, _, _) in zip(IDS, M.MESAS)}
    items = {'cepillo_alambre': 'Cepillo de alambre', 'jabon': 'Jabón', 'solvente': 'Solvente', 'hoja_sierra': 'Hoja de sierra',
             'ladrillo_refractario': 'Ladrillo refractario', 'boquilla': 'Boquilla de soldar', 'refacciones': 'Refacciones',
             'quemador': 'Quemador de estufa', 'instrumental': 'Instrumental médico', 'cables': 'Cables',
             'resortes': 'Resortes', 'agujas_maquina': 'Agujas de máquina'}
    for f in ('en_us', 'es_es', 'es_mx'):
        p = os.path.join(A, 'lang', f + '.json')
        d = json.load(open(p, encoding='utf-8'))
        for k, v in nombres.items(): d['block.imcraftprof.' + k] = v
        for k, v in items.items(): d['item.imcraftprof.' + k] = v
        w(p, d)
    print(len(todas), 'colores')


def iconos():
    T = os.path.join(A, 'textures', 'item'); os.makedirs(T, exist_ok=True)
    def nuevo():
        im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); return im, ImageDraw.Draw(im)
    def guardar(im, id):
        im.save(os.path.join(T, id + '.png'))
        w(os.path.join(A, 'models', 'item', id + '.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'imcraftprof:item/{id}'}})
    MAD, MAD_O, FE, FE_O, CU = (150, 104, 60), (100, 68, 38), (170, 174, 180), (96, 100, 106), (196, 116, 72)
    im, g = nuevo(); g.line((3, 13, 9, 7), fill=MAD, width=2); g.rectangle((8, 2, 13, 7), fill=FE_O)
    for x in range(8, 14, 2): g.line((x, 2, x, 0), fill=FE)
    guardar(im, 'cepillo_alambre')
    im, g = nuevo(); g.rounded_rectangle((2, 5, 13, 11), 2, fill=(236, 222, 170)); g.rectangle((3, 6, 12, 7), fill=(250, 244, 210))
    g.ellipse((10, 1, 13, 4), outline=(200, 230, 250)); g.ellipse((12, 3, 15, 6), outline=(200, 230, 250)); guardar(im, 'jabon')
    im, g = nuevo(); g.rectangle((6, 1, 9, 3), fill=(60, 60, 60)); g.rounded_rectangle((4, 3, 11, 14), 1, fill=(120, 160, 70))
    g.rectangle((5, 7, 10, 11), fill=(236, 230, 200)); g.line((6, 9, 9, 9), fill=(200, 40, 30)); guardar(im, 'solvente')
    im, g = nuevo(); g.ellipse((2, 2, 13, 13), fill=FE); g.ellipse((6, 6, 9, 9), fill=(0, 0, 0, 0))
    for a in range(0, 360, 30):
        import math
        x, y = 7.5 + 6.6 * math.cos(math.radians(a)), 7.5 + 6.6 * math.sin(math.radians(a)); g.point((x, y), fill=FE_O)
    guardar(im, 'hoja_sierra')
    im, g = nuevo(); g.rectangle((1, 5, 14, 11), fill=(210, 190, 150)); g.line((1, 8, 14, 8), fill=(170, 150, 110)); g.line((7, 5, 7, 8), fill=(170, 150, 110))
    guardar(im, 'ladrillo_refractario')
    im, g = nuevo(); g.polygon([(3, 12), (9, 6), (12, 9), (6, 15)], fill=CU); g.line((10, 7, 14, 3), fill=FE_O, width=2); guardar(im, 'boquilla')
    im, g = nuevo(); g.rectangle((2, 9, 8, 14), fill=FE_O); g.ellipse((8, 2, 14, 8), fill=FE); g.ellipse((10, 4, 12, 6), fill=(0, 0, 0, 0))
    g.line((3, 3, 7, 7), fill=(176, 44, 40), width=2); guardar(im, 'refacciones')
    im, g = nuevo(); g.ellipse((2, 4, 13, 13), fill=(40, 40, 44)); g.ellipse((4, 6, 11, 11), outline=(90, 90, 96)); g.ellipse((6, 8, 9, 9), fill=(60, 140, 230))
    guardar(im, 'quemador')
    im, g = nuevo(); g.line((2, 13, 13, 2), fill=FE, width=1); g.line((4, 13, 13, 4), fill=FE_O, width=1)
    g.rectangle((2, 11, 5, 14), fill=(220, 220, 225)); g.line((8, 13, 14, 13), fill=(176, 44, 40)); guardar(im, 'instrumental')
    im, g = nuevo(); g.arc((2, 2, 13, 13), 0, 300, fill=(176, 44, 40), width=2); g.arc((4, 4, 11, 11), 60, 360, fill=(40, 90, 170), width=2)
    g.rectangle((11, 9, 14, 11), fill=CU); guardar(im, 'cables')
    im, g = nuevo()
    for y in range(3, 14, 2): g.line((4, y, 11, y + 1), fill=FE)
    g.line((4, 2, 4, 14), fill=FE_O); guardar(im, 'resortes')
    im, g = nuevo()
    for x in (4, 8, 12): g.line((x, 2, x, 13), fill=FE); g.point((x, 3), fill=(0, 0, 0, 0))
    g.rectangle((2, 12, 14, 14), fill=(60, 110, 170)); guardar(im, 'agujas_maquina')


if __name__ == '__main__':
    main()

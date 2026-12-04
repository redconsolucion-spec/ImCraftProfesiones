"""Recursos de la fragua y las mejoras: texturas y modelos de piezas, moldes, escoria y atizador; recetas de moldes,
mejoras y atizador; recetas vanilla de herramientas/armaduras quitadas (se forjan); idiomas.
Uso: python3 tools/forja_recursos.py"""
import json, os, sys
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mejoras import MEJORAS, ALT_MEJORAS

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
A = os.path.join(RES, 'assets', 'imcraftprof')
R = os.path.join(RES, 'data', 'imcraftprof', 'recipes')
N = (30, 28, 26, 255)


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=1, ensure_ascii=False)


def L():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); return im, ImageDraw.Draw(im)


# Siluetas en gris claro: el juego las pinta del color del metal (capa 0)
def forma(f, col=(235, 235, 235, 255), sombra=(170, 170, 170, 255)):
    im, g = L()
    if f == 'espada':
        g.polygon([(2, 14), (12, 4), (14, 2), (13, 5), (3, 15)], fill=col, outline=sombra); g.line((3, 14, 13, 4), fill=sombra)
    elif f == 'hacha':
        g.polygon([(5, 2), (12, 2), (14, 6), (12, 10), (5, 10), (7, 6)], fill=col, outline=sombra); g.rectangle((3, 9, 6, 12), fill=sombra)
    elif f == 'pico':
        g.arc((1, 2, 15, 14), 190, 350, fill=col, width=3); g.rectangle((7, 4, 9, 7), fill=sombra)
    elif f == 'pala':
        g.ellipse((4, 2, 12, 12), fill=col, outline=sombra); g.rectangle((7, 11, 9, 14), fill=sombra)
    elif f == 'azada':
        g.polygon([(3, 3), (13, 3), (13, 6), (6, 6), (6, 9), (3, 9)], fill=col, outline=sombra)
    elif f == 'placa':
        g.rectangle((2, 3, 13, 12), fill=col, outline=sombra); g.line((3, 5, 12, 5), fill=sombra); g.point([(3, 4), (12, 4), (3, 11), (12, 11)], fill=sombra)
    elif f == 'varilla':
        for x in (3, 6, 9, 12): g.line((x, 1, x - 1, 14), fill=col)
        g.line((2, 5, 13, 5), fill=sombra); g.line((2, 10, 13, 10), fill=sombra)
    elif f == 'tubo':
        g.rectangle((3, 2, 12, 13), fill=col, outline=sombra); g.rectangle((5, 2, 10, 4), fill=(60, 60, 60, 255))
        g.line((4, 5, 4, 12), fill=sombra)
    elif f == 'pua':
        g.line((2, 8, 14, 8), fill=col, width=2); g.line((8, 2, 8, 14), fill=col, width=2)
        g.line((4, 4, 12, 12), fill=sombra); g.line((12, 4, 4, 12), fill=sombra)
    elif f == 'lingote':
        g.polygon([(1, 11), (4, 6), (15, 6), (12, 11)], fill=col, outline=sombra); g.line((4, 6, 2, 10), fill=sombra)
    return im


def molde(f, metal):
    base = (120, 122, 128, 255) if metal else (150, 96, 64, 255)
    borde = (70, 72, 78, 255) if metal else (100, 60, 38, 255)
    im, g = L()
    g.rounded_rectangle((0, 1, 15, 14), 2, fill=base, outline=borde)
    hueco = forma(f, (40, 30, 28, 255), (60, 46, 40, 255))
    im.paste(hueco, (0, 0), hueco)
    return im


def escoria():
    im, g = L()
    g.polygon([(2, 10), (5, 5), (9, 4), (13, 7), (14, 12), (8, 14), (3, 13)], fill=(96, 90, 86, 255), outline=(50, 46, 44, 255))
    g.point([(6, 8), (10, 9), (8, 11), (11, 6)], fill=(60, 56, 54, 255)); g.point((7, 6), fill=(140, 70, 40, 255))
    return im


def atizador():
    im, g = L()
    g.line((3, 14, 12, 3), fill=(80, 82, 88, 255), width=2); g.line((12, 3, 14, 5), fill=(80, 82, 88, 255), width=2)
    g.line((2, 15, 4, 13), fill=(110, 76, 42, 255), width=3)
    return im


def tanque_ico(col):
    im, g = L()
    g.rounded_rectangle((4, 3, 11, 15), 3, fill=col, outline=N)
    g.rectangle((6, 0, 9, 3), fill=(110, 114, 120, 255), outline=N)
    g.line((5, 6, 10, 6), fill=tuple(max(0, c - 40) for c in col[:3]) + (255,))
    return im


def carburo():
    im, g = L()
    for x, y in ((3, 8), (7, 5), (10, 9), (6, 11)):
        g.polygon([(x, y), (x + 3, y - 2), (x + 5, y + 1), (x + 2, y + 3)], fill=(120, 120, 140, 255), outline=N)
    return im


def gen(id, im):
    im.save(os.path.join(A, 'textures', 'item', id + '.png'))
    w(os.path.join(A, 'models', 'item', id + '.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'imcraftprof:item/{id}'}})


FORMAS = ['espada', 'hacha', 'pico', 'pala', 'azada', 'placa', 'lingote', 'clavos', 'remaches', 'varilla_delgada', 'pepitas',
          'varilla', 'tubo', 'eslabones', 'pua']
PIEZA = {'espada', 'hacha', 'pico', 'pala', 'azada', 'placa', 'varilla', 'tubo', 'pua'}
NOMBRE_FORMA = {'espada': 'hoja de espada', 'hacha': 'cabeza de hacha', 'pico': 'cabeza de pico', 'pala': 'cabeza de pala',
                'azada': 'cabeza de azada', 'placa': 'placa', 'lingote': 'lingote', 'clavos': 'clavos', 'remaches': 'remaches',
                'varilla_delgada': 'varilla delgada', 'pepitas': 'pepitas', 'varilla': 'varillas', 'tubo': 'tubo',
                'eslabones': 'cadena', 'pua': 'púas'}
PATRON_BARRO = {'espada': ['C', 'C', 'S'], 'hacha': ['CC', 'CS', ' S'], 'pico': ['CCC', ' S ', ' S '], 'pala': ['C', 'S', 'S'],
                'azada': ['CC', ' S', ' S'], 'placa': ['CCC', 'CCC'], 'lingote': ['C C', 'CCC'],
                'clavos': ['CSC'], 'remaches': ['SCS'], 'varilla_delgada': ['C', 'C', 'C'], 'pepitas': ['CC', 'SS'],
                'varilla': ['CSC', 'CSC'], 'tubo': ['CCC', 'S S', 'CCC'], 'eslabones': ['SCS', 'CSC'], 'pua': ['C C', ' S ', 'C C']}

PL, II, CU, IN = '#minecraft:planks', 'minecraft:iron_ingot', 'minecraft:copper_ingot', 'minecraft:iron_nugget'
RECETA_MEJORA = {
    'tornillo_banco': ['minecraft:iron_block', II, II],
    'juego_herramientas': ['minecraft:red_dye', II, II, 'minecraft:chest'],
    'lampara_trabajo': ['minecraft:lantern', II, 'minecraft:redstone'],
    'guarda_sierra': [II, II, 'minecraft:yellow_dye', 'imcraftprof:hoja_sierra'],
    'extractor_aserrin': [II, II, 'minecraft:hopper', 'minecraft:redstone'],
    'sierra_electrica': ['imcraftprof:hoja_sierra', 'minecraft:redstone_block', II, 'minecraft:blue_dye'],
    'crisol': ['imcraftprof:ladrillo_refractario', 'imcraftprof:ladrillo_refractario', 'imcraftprof:ladrillo_refractario', 'minecraft:magma_cream'],
    'fuelle': ['minecraft:leather', 'minecraft:leather', PL, II],
    'campana': [II, II, II, 'minecraft:hopper'],
    'soldadora_inversora': ['imcraftprof:cables', CU, II, 'minecraft:redstone_block'],
    'equipo_oxiacetileno': ['imcraftprof:tanque_vacio', 'imcraftprof:tanque_vacio', 'imcraftprof:boquilla', 'minecraft:string', II],
    'quemador_gas': ['imcraftprof:quemador', 'imcraftprof:boquilla', II, 'minecraft:string'],
    'extractor_humo': [II, II, 'minecraft:hopper', 'minecraft:redstone', CU],
    'mesa_sujecion': [II, II, II, 'imcraftprof:resortes'],
    'gato_hidraulico': ['minecraft:iron_block', 'imcraftprof:resortes', 'minecraft:red_dye'],
    'compresor': [II, II, 'imcraftprof:refacciones', 'minecraft:red_dye', 'minecraft:redstone'],
    'extintor': [II, II, 'minecraft:red_dye', 'minecraft:water_bucket'],
    'campana_cocina': [II, II, 'minecraft:hopper', 'minecraft:white_dye'],
    'extintor_cocina': [II, 'minecraft:red_dye', 'minecraft:water_bucket', 'minecraft:white_dye'],
    'olla_expres': ['minecraft:cauldron', 'imcraftprof:resortes'],
    'juego_agujas': ['imcraftprof:agujas_maquina', 'imcraftprof:agujas_maquina', 'minecraft:red_wool'],
    'carrete_grande': ['minecraft:string', 'minecraft:string', 'minecraft:string', 'minecraft:string', PL],
    'maquina_coser': ['imcraftprof:agujas_maquina', II, II, 'minecraft:redstone', 'minecraft:white_dye'],
    'autoclave': [II, II, II, 'imcraftprof:quemador', 'minecraft:glass_pane'],
    'lampara_quirurgica': ['minecraft:lantern', 'minecraft:glass_pane', 'minecraft:white_dye', II],
    'bascula_precision': [II, 'imcraftprof:resortes', 'minecraft:glass_pane', 'minecraft:white_dye'],
    'lupa_luz': ['minecraft:glass', 'minecraft:black_dye', IN, 'minecraft:glowstone_dust'],
    'multimetro': ['imcraftprof:cables', 'minecraft:yellow_dye', 'minecraft:redstone', 'minecraft:glass_pane'],
    'extractor_humo_elec': [CU, CU, 'minecraft:hopper', 'minecraft:redstone'],
    'pared_antiexplosion': ['minecraft:iron_block', 'minecraft:iron_block', 'minecraft:green_dye'],
    'bascula_polvora': [II, 'imcraftprof:resortes', 'minecraft:glass_pane', 'minecraft:gunpowder'],
    'prensa_progresiva': ['minecraft:iron_block', 'imcraftprof:resortes', II, 'minecraft:piston'],
}


def ing(i):
    return {'tag': i[1:]} if i.startswith('#') else {'item': i}


def main():
    os.makedirs(os.path.join(A, 'textures', 'item'), exist_ok=True)
    for f in FORMAS:
        if f in PIEZA: gen('pieza_' + f, forma(f))
        # 5.12.1: los modelos de los moldes los hace tools/componentes3d.py (3D realista)
        w(os.path.join(R, f'molde_{f}_barro.json'), {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': PATRON_BARRO[f],
            'key': {'C': {'item': 'minecraft:clay_ball'}, 'S': {'item': 'minecraft:stick'}}, 'result': {'item': f'imcraftprof:molde_{f}_barro'}})
        w(os.path.join(R, f'molde_{f}_metal.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
            'ingredients': [{'item': f'imcraftprof:molde_{f}_barro'}] + [{'item': II}] * 4, 'result': {'item': f'imcraftprof:molde_{f}_metal'}})
    gen('escoria', escoria()); gen('atizador', atizador())
    gen('tanque_vacio', tanque_ico((150, 150, 156, 255))); gen('tanque_oxigeno', tanque_ico((60, 130, 70, 255)))
    gen('tanque_acetileno', tanque_ico((170, 40, 36, 255))); gen('tanque_gas', tanque_ico((225, 225, 225, 255)))
    gen('carburo_calcio', carburo())
    w(os.path.join(R, 'atizador.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'equipment',
        'ingredients': [{'item': II}, {'item': II}, {'item': 'minecraft:stick'}, {'item': IN}], 'result': {'item': 'imcraftprof:atizador'}})
    w(os.path.join(R, 'grava_de_escoria.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'building',
        'ingredients': [{'item': 'imcraftprof:escoria'}] * 4, 'result': {'item': 'minecraft:gravel'}})
    w(os.path.join(R, 'tanque_acetileno.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [{'item': 'imcraftprof:tanque_vacio'}, {'item': 'imcraftprof:carburo_calcio'}, {'item': 'minecraft:water_bucket'}],
        'result': {'item': 'imcraftprof:tanque_acetileno'}})
    w(os.path.join(RES, 'data', 'imcraftprof', 'recipes', 'secar_electrodos.json'), {'type': 'minecraft:smelting', 'category': 'misc',
        'ingredient': {'item': 'imcraftprof:electrodos'}, 'result': 'imcraftprof:electrodos', 'experience': 0, 'cookingtime': 100})
    w(os.path.join(R, 'fundente.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [{'item': 'minecraft:calcite'}, {'item': 'minecraft:clay_ball'}, {'item': 'minecraft:coal'}],
        'result': {'item': 'imcraftprof:fundente', 'count': 2}})
    w(os.path.join(R, 'electrodos.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [{'item': 'imcraftprof:varilla_delgada'}] * 8 + [{'item': 'imcraftprof:fundente'}],
        'result': {'item': 'imcraftprof:electrodos', 'count': 8}})
    # recetas de las mejoras (sin repetir combinaciones)
    vistos = set()
    for mid, ings in RECETA_MEJORA.items():
        clave = tuple(sorted(ings))
        assert clave not in vistos, mid
        vistos.add(clave)
        w(os.path.join(R, f'mejora_{mid}.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
            'ingredients': [ing(i) for i in ings], 'result': {'item': f'imcraftprof:mejora_{mid}'}})
    # herramientas y armaduras de metal: ya no por receta, se forjan (o se incrusta el diamante)
    V = os.path.join(RES, 'data', 'minecraft', 'recipes')
    piezas = ['sword', 'axe', 'pickaxe', 'shovel', 'hoe', 'helmet', 'chestplate', 'leggings', 'boots']
    for metal in ('iron', 'golden', 'diamond'):
        for p in piezas:
            w(os.path.join(V, f'{metal}_{p}.json'), {'conditions': [{'type': 'forge:false'}], 'type': 'minecraft:crafting_shapeless',
                'ingredients': [{'item': 'minecraft:stick'}], 'result': {'item': f'minecraft:{metal}_{p}'}})
    # todo lo de metal se forja: barrotes, cadena, cubeta, caldero, puertas, rieles, tolva, yunque, linterna, lingote<->pepitas
    for r in ('iron_bars', 'chain', 'bucket', 'cauldron', 'iron_door', 'iron_trapdoor', 'rail', 'hopper', 'anvil', 'lantern',
              'iron_nugget', 'iron_ingot_from_nuggets', 'gold_nugget', 'gold_ingot_from_nuggets'):
        w(os.path.join(V, r + '.json'), {'conditions': [{'type': 'forge:false'}], 'type': 'minecraft:crafting_shapeless',
            'ingredients': [{'item': 'minecraft:stick'}], 'result': {'item': 'minecraft:stick'}})
    for p in piezas:
        w(os.path.join(V, f'netherite_{p}_smithing.json'), {'conditions': [{'type': 'forge:false'}], 'type': 'minecraft:crafting_shapeless',
            'ingredients': [{'item': 'minecraft:stick'}], 'result': {'item': f'minecraft:netherite_{p}'}})
    # idiomas
    nombres = {}
    for f in FORMAS:
        if f in PIEZA: nombres['pieza_' + f] = NOMBRE_FORMA[f].capitalize()
        nombres[f'molde_{f}_barro'] = f'Molde de {NOMBRE_FORMA[f]} (barro)'
        nombres[f'molde_{f}_metal'] = f'Molde de {NOMBRE_FORMA[f]} (metal)'
    nombres['escoria'] = 'Escoria'; nombres['atizador'] = 'Atizador'
    nombres.update({'clavos': 'Clavos', 'remaches': 'Remaches', 'varilla_delgada': 'Varilla delgada', 'electrodos': 'Electrodos',
                    'fundente': 'Fundente'})
    for mesa, mej in MEJORAS.items():
        for mid, nom, _ in mej: nombres['mejora_' + mid] = nom
    for mesa, alts in ALT_MEJORAS.items():
        for _, mid, nom, _ in alts: nombres['mejora_' + mid] = nom
    nombres.update({'tanque_vacio': 'Tanque vacío', 'tanque_oxigeno': 'Tanque de oxígeno', 'tanque_acetileno': 'Tanque de acetileno',
                    'tanque_gas': 'Tanque de gas LP', 'carburo_calcio': 'Carburo de calcio'})
    for lf in ('en_us', 'es_es', 'es_mx'):
        p = os.path.join(A, 'lang', lf + '.json')
        d = json.load(open(p, encoding='utf-8'))
        for k, v in nombres.items(): d['item.imcraftprof.' + k] = v
        d['container.imcraftprof.fragua'] = 'Fragua'
        w(p, d)
    print(len(nombres), 'nombres')


if __name__ == '__main__':
    main()
    # las piezas usan modelos 3D (tools/piezas3d.py): rehacerlos para no dejar los 2D
    import piezas3d
    piezas3d.main()
    # herramientas y tanques usan modelos 3D (tools/herramientas3d.py)
    import herramientas3d
    herramientas3d.main()
    import medicina3d   # instrumental médico (y las medicinas) en 3D
    medicina3d.main()
    import materiales3d   # materiales y química en 3D (4.20.4): no dejar los 2D
    materiales3d.main()

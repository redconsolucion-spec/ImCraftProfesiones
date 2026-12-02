"""Recursos de la energía casera: modelos de bloque (paleta), blockstates, objetos, recetas, botín de bloques e idiomas.
Molino: el bloque lleva la base (y<32); lo de arriba va en segmentos (s1, s2) y las aspas aparte (las dibuja y gira
MolinoRenderer). Uso: python3 tools/energia_recursos.py"""
import json, os, sys
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import energia3d as E
import energia_piezas3d as P3
from forja_recursos import w, L, gen, N

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
A = os.path.join(RES, 'assets', 'imcraftprof')
D = os.path.join(RES, 'data', 'imcraftprof')
R = os.path.join(D, 'recipes')
TEX = 'imcraftprof:block/energia/paleta'
# al romper el bloque, el objeto guarda si está mejorado, la carga y el desgaste
def copiar(bid):
    return [{'function': 'minecraft:copy_state', 'block': 'imcraftprof:' + bid, 'properties': ['mejorado']},
          {'function': 'minecraft:copy_nbt', 'source': 'block_entity',
           'ops': [{'source': 'carga', 'target': 'BlockEntityTag.carga', 'op': 'replace'},
                   {'source': 'desgaste', 'target': 'BlockEntityTag.desgaste', 'op': 'replace'}]}]

HUB = {'b': (8, 52, 2.6), 'm': (8, 83, 1.9)}

MODELOS = {('panel_solar', 'b'): E.panel, ('panel_solar', 'm'): E.panel_mejorado, ('molino_viento', 'b'): E.molino,
           ('molino_viento', 'm'): E.molino_mejorado, ('generador_pedal', 'b'): E.pedal, ('generador_pedal', 'm'): E.pedal_mejorado,
           ('banco_baterias', 'b'): E.baterias, ('banco_baterias', 'm'): E.baterias_mejorado}

PIEZAS3D = {'bateria_auto': P3.bateria, 'alternador': P3.alternador, 'celda_solar': P3.celda, 'regulador_carga': P3.regulador,
            'inversor': P3.inversor, 'kit_panel_solar': P3.kit_panel, 'kit_molino_viento': P3.kit_molino,
            'kit_generador_pedal': P3.kit_pedal, 'kit_banco_baterias': P3.kit_baterias}
# como un bloque de vanilla (misma vista de inventario que los bloques de energía: 30, 225)
ITEM_DISPLAY = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]},
                'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
                'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
                'head': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
                'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
                'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
                'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
                'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]}}


def hexrgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def recortar(cajas, y0, y1, dy=0, dz=0):
    out = []
    for c in cajas:
        a, b = list(c['a']), list(c['b'])
        if b[1] <= y0 or a[1] >= y1: continue
        a[1] = max(a[1], y0) - dy; b[1] = min(b[1], y1) - dy
        a[2] -= dz; b[2] -= dz
        out.append(dict(c, a=a, b=b))
    return out


def main():
    todas = {}
    cajas = {k: f() for k, f in MODELOS.items()}
    for l in cajas.values():
        for c in l: todas.setdefault(hexrgb(c['c']), len(todas))
    piezas = {k: f() for k, f in PIEZAS3D.items()}
    for l in piezas.values():
        for c in l: todas.setdefault(hexrgb(c['c']), len(todas))
    assert len(todas) <= 256, len(todas)
    pal = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for c, n in todas.items(): pal.putpixel((n % 16, n // 16), (*c, 255))
    os.makedirs(os.path.join(A, 'textures', 'block', 'energia'), exist_ok=True)
    pal.save(os.path.join(A, 'textures', 'block', 'energia', 'paleta.png'))

    def elementos(lista):
        els = []
        for c in lista:
            n = todas[hexrgb(c['c'])]; u, v = n % 16, n // 16
            fr = [round(max(-16, min(32, t)), 3) for t in c['a']]; to = [round(max(-16, min(32, t)), 3) for t in c['b']]
            for k in range(3):
                if to[k] - fr[k] < 0.01: to[k] = fr[k] + 0.01
            cara = {'uv': [u + 0.25, v + 0.25, u + 0.75, v + 0.75], 'texture': '#p'}
            if c.get('k') == 'luz': cara['forge_data'] = {'block_light': 15, 'sky_light': 15}
            el = {'from': fr, 'to': to, 'faces': {f: dict(cara) for f in ('north', 'south', 'east', 'west', 'up', 'down')}}
            if c.get('k') == 'luz': el['shade'] = False
            if c.get('r'):
                ax, ang, org = c['r']
                el['rotation'] = {'origin': [round(t, 3) for t in org], 'axis': ax, 'angle': ang}
            els.append(el)
        return els

    def modelo(nombre, lista, display=None):
        m = {'textures': {'p': TEX, 'particle': TEX}, 'ambientocclusion': False, 'elements': elementos(lista)}
        if display: m['display'] = display
        w(os.path.join(A, 'models', 'block', 'energia', nombre + '.json'), m)

    GUI = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.42, 0.42, 0.42]},
           'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.2, 0.2, 0.2]},
           'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
           'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.25, 0.25, 0.25]},
           'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.3, 0.3, 0.3]},
           'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.3, 0.3, 0.3]}}
    for (bid, nv), l in cajas.items():
        if bid == 'molino_viento':
            fijo = [c for c in l if c.get('k') != 'aspa']
            aspas = [c for c in l if c.get('k') == 'aspa']
            modelo(f'{bid}_{nv}', recortar(fijo, -16, 32), GUI)
            modelo(f'{bid}_{nv}_s1', recortar(fijo, 32, 80, 48))
            modelo(f'{bid}_{nv}_s2', recortar(fijo, 80, 128, 96))
            hx, hy, hz = HUB[nv]
            modelo(f'{bid}_{nv}_aspas', recortar(aspas, -999, 999, hy - 8))
        else:
            modelo(f'{bid}_{nv}', l, GUI)
        # blockstate
    for bid in ('panel_solar', 'molino_viento', 'generador_pedal', 'banco_baterias'):
        vs = {}
        for fc, rot in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            for nv, val in (('b', 'false'), ('m', 'true')):
                for act in ('false', 'true'):
                    vs[f'activo={act},facing={fc},mejorado={val}'] = {'model': f'imcraftprof:block/energia/{bid}_{nv}', 'y': rot}
        w(os.path.join(A, 'blockstates', bid + '.json'), {'variants': vs})
        w(os.path.join(A, 'models', 'item', bid + '.json'), {'parent': f'imcraftprof:block/energia/{bid}_b',
            'overrides': [{'predicate': {'imcraftprof:mejorado': 1}, 'model': f'imcraftprof:block/energia/{bid}_m'}]})
        w(os.path.join(D, 'loot_tables', 'blocks', bid + '.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': 'imcraftprof:' + bid, 'functions': copiar(bid)}],
            'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

    # íconos 2D de piezas y kits
    def alternador():
        im, g = L(); g.ellipse((2, 3, 13, 14), fill=(130, 130, 136, 255), outline=N); g.ellipse((5, 6, 10, 11), fill=(90, 90, 96, 255), outline=N)
        for x in range(4, 12, 2): g.line((x, 4, x, 13), fill=(105, 105, 110, 255))
        g.ellipse((6, 7, 9, 10), fill=(60, 60, 64, 255)); g.rectangle((12, 7, 15, 9), fill=(180, 120, 60, 255), outline=N); return im
    def bateria():
        im, g = L(); g.rectangle((1, 5, 14, 14), fill=(32, 32, 36, 255), outline=N); g.rectangle((1, 5, 14, 6), fill=(70, 70, 76, 255))
        g.rectangle((3, 3, 5, 5), fill=(200, 40, 36, 255)); g.rectangle((10, 3, 12, 5), fill=(60, 60, 64, 255))
        g.rectangle((3, 9, 12, 11), fill=(230, 190, 40, 255)); return im
    def celda():
        im, g = L(); g.rectangle((2, 2, 13, 13), fill=(60, 100, 170, 255), outline=(190, 192, 196, 255))
        for x in (5, 8, 11): g.line((x, 2, x, 13), fill=(40, 70, 130, 255))
        for y in (5, 8, 11): g.line((2, y, 13, y), fill=(40, 70, 130, 255))
        g.point([(3, 3), (4, 3)], fill=(200, 220, 255, 255)); return im
    def regulador():
        im, g = L(); g.rectangle((2, 3, 13, 13), fill=(210, 210, 205, 255), outline=N); g.rectangle((4, 5, 11, 8), fill=(30, 40, 30, 255))
        g.point([(5, 6), (6, 6), (7, 6)], fill=(60, 200, 80, 255)); g.rectangle((4, 10, 5, 11), fill=(200, 40, 36, 255))
        g.rectangle((10, 10, 11, 11), fill=(40, 40, 44, 255)); return im
    def inversor():
        im, g = L(); g.rectangle((1, 4, 14, 13), fill=(200, 200, 196, 255), outline=N)
        for x in range(3, 13, 2): g.line((x, 5, x, 8), fill=(120, 120, 120, 255))
        g.rectangle((3, 10, 8, 12), fill=(30, 40, 30, 255)); g.point([(4, 11), (5, 11), (6, 11)], fill=(60, 200, 80, 255))
        g.rectangle((10, 10, 12, 12), fill=(40, 40, 44, 255)); return im
    def kit(color, simbolo):
        im, g = L(); g.rectangle((1, 4, 14, 14), fill=(150, 104, 60, 255), outline=N); g.rectangle((1, 4, 14, 6), fill=(108, 74, 42, 255))
        g.rectangle((5, 2, 10, 4), outline=(60, 60, 60, 255)); g.rectangle((4, 8, 11, 13), fill=color, outline=N)
        simbolo(g); return im
    gen('alternador', alternador()); gen('bateria_auto', bateria()); gen('celda_solar', celda())
    gen('regulador_carga', regulador()); gen('inversor', inversor())
    gen('kit_panel_solar', kit((60, 100, 170, 255), lambda g: [g.line((5, 10, 10, 10), fill=(200, 220, 255, 255)), g.line((7, 9, 7, 12), fill=(200, 220, 255, 255))]))
    gen('kit_molino_viento', kit((235, 235, 232, 255), lambda g: [g.line((7, 9, 7, 12), fill=(80, 80, 80, 255)), g.line((5, 11, 10, 11), fill=(80, 80, 80, 255))]))
    gen('kit_generador_pedal', kit((40, 90, 160, 255), lambda g: g.ellipse((5, 9, 10, 12), outline=(230, 230, 230, 255))))
    gen('kit_banco_baterias', kit((40, 60, 120, 255), lambda g: [g.rectangle((5, 9, 10, 12), fill=(30, 30, 30, 255)), g.point([(6, 8), (9, 8)], fill=(200, 40, 36, 255))]))

    # modelos 3D realistas de piezas y kits (tools/energia_piezas3d.py); reemplazan los íconos 2D (quedan de respaldo)
    for iid, l in piezas.items():
        w(os.path.join(A, 'models', 'item', iid + '.json'), {'textures': {'p': TEX, 'particle': TEX}, 'gui_light': 'side',
            'elements': elementos(l), 'display': ITEM_DISPLAY})

    # recetas con cantidades
    PL = {'tag': 'minecraft:planks'}
    def I(x): return {'item': x}
    def pz(f, metal=None):
        d = {'pieza': f}
        if metal: d['metal'] = metal
        return d
    def c(i, n): d = dict(i); d['count'] = n; return d
    P = 'imcraftprof:'
    RECETAS = {
        'regulador_carga': [c(I('vehicle_restored:circuit_board'), 1), c(I(P + 'alambre_cobre'), 4), c(pz('placa'), 1)],
        'inversor': [c(I('vehicle_restored:circuit_board'), 2), c(I(P + 'alambre_cobre'), 8), c(pz('placa'), 2), c(I('vehicle_restored:servo_motor'), 1)],
        'panel_solar': [c(I(P + 'celda_solar'), 6), c(pz('placa'), 2), c(pz('tubo'), 2), c(I(P + 'remaches'), 8), c(I(P + 'alambre_cobre'), 4)],
        'molino_viento': [c(I(P + 'alternador'), 1), c(pz('placa'), 4), c(pz('tubo'), 12), c(pz('varilla'), 4), c(I(P + 'remaches'), 24),
                          c(I(P + 'alambre_cobre'), 8)],
        'generador_pedal': [c(I(P + 'alternador'), 1), c(pz('tubo'), 6), c(I('vehicle_restored:standard_wheel'), 2), c(PL, 6),
                            c(I('marbledsarsenal:rubber'), 1), c(I(P + 'alambre_cobre'), 4)],
        'banco_baterias': [c(I(P + 'bateria_auto'), 4), c(I(P + 'regulador_carga'), 1), c(pz('tubo'), 4), c(pz('placa'), 2),
                           c(I(P + 'alambre_cobre'), 6)],
        'kit_panel_solar': [c(I(P + 'celda_solar'), 18), c(pz('placa', 'acero'), 6), c(pz('tubo', 'acero'), 4), c(I('vehicle_restored:servo_motor'), 1),
                            c(I(P + 'regulador_carga'), 1), c(I(P + 'alambre_cobre'), 12)],
        'kit_molino_viento': [c(pz('placa', 'acero'), 6), c(pz('tubo', 'acero'), 10), c(pz('varilla', 'acero'), 4),
                              c(I('vehicle_restored:iron_small_engine'), 1), c(I('vehicle_restored:circuit_board'), 1), c(I(P + 'electrodos'), 16)],
        'kit_generador_pedal': [c(pz('placa', 'acero'), 8), c(pz('tubo', 'acero'), 4), c(I(P + 'bateria_auto'), 1), c(I(P + 'regulador_carga'), 1),
                                c(I('vehicle_restored:circuit_board'), 1)],
        'kit_banco_baterias': [c(I(P + 'bateria_auto'), 6), c(I(P + 'inversor'), 1), c(pz('placa', 'acero'), 6),
                               c(I('vehicle_restored:circuit_board'), 1), c(I(P + 'alambre_cobre'), 16)],
    }
    for k, ings in RECETAS.items():
        w(os.path.join(R, k + '.json'), {'type': 'imcraftprof:con_cantidades', 'ingredientes': ings, 'result': {'item': P + k}})
    w(os.path.join(R, 'celda_solar.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [
        I('minecraft:glass_pane'), I(P + 'alambre_cobre'), I(P + 'alambre_cobre'), I('minecraft:redstone')], 'result': {'item': P + 'celda_solar'}})

    nombres = {'block.imcraftprof.panel_solar': 'Panel solar', 'block.imcraftprof.molino_viento': 'Molino de viento casero',
               'block.imcraftprof.generador_pedal': 'Generador de pedal', 'block.imcraftprof.banco_baterias': 'Banco de baterías',
               'item.imcraftprof.alternador': 'Alternador', 'item.imcraftprof.bateria_auto': 'Batería de auto',
               'item.imcraftprof.celda_solar': 'Celda solar', 'item.imcraftprof.regulador_carga': 'Regulador de carga',
               'item.imcraftprof.inversor': 'Inversor', 'item.imcraftprof.kit_panel_solar': 'Kit: paneles con seguidor solar',
               'item.imcraftprof.kit_molino_viento': 'Kit: molino de 3 palas con freno',
               'item.imcraftprof.kit_generador_pedal': 'Kit: bici con volante de inercia',
               'item.imcraftprof.kit_banco_baterias': 'Kit: baterías de ciclo profundo con inversor'}
    for lf in ('en_us', 'es_es', 'es_mx'):
        p = os.path.join(A, 'lang', lf + '.json')
        d = json.load(open(p, encoding='utf-8')); d.update(nombres); w(p, d)
    print('colores', len(todas))


if __name__ == '__main__':
    main()
    import materiales3d   # materiales y química en 3D (4.20.4): no dejar los 2D
    materiales3d.main()

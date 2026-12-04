"""Fuentes de la 5.15.4 en 3D realista (núcleo: tools/real3d_core.py): turbina de río (con hélice aparte, gira),
termopar de fogata y caldera de vapor (apagada y encendida; volante aparte, gira). Frente al norte (z chico).
5.15.5: generador de biogás (volante aparte), cable rojo de las pinzas y pinzas de batería.
Uso:
  python3 tools/fuentes3d.py mod   -> modelos, blockstates, recetas, botín de bloques e idiomas
"""
import os, sys, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from real3d_core import caja as C, MATERIALES, escribir_modelo, A, girar

MATERIALES.update({
    'amarillo_ind': ((226, 176, 36), 'metal', 0.05), 'acero': ((128, 138, 152), 'metal', 0.05),
    'gris_caja': ((112, 118, 124), 'liso', 0.05), 'caldera_negra': ((46, 46, 50), 'metal', 0.07),
})
D_BLOQUE = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
            'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
            'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]}}


def turbina():
    """Góndola amarilla con nariz, poste de anclaje al lecho, aletas y anillo difusor atrás (la hélice va aparte)."""
    cs = [C((5.6, 5.0, 4.0), (10.4, 11.0, 13.4), 'amarillo_ind'), C((5.0, 5.6, 4.4), (11.0, 10.4, 13.0), 'amarillo_ind'),
          C((6.2, 6.2, 2.4), (9.8, 9.8, 4.0), 'amarillo_ind'), C((7.0, 7.0, 1.4), (9.0, 9.0, 2.4), 'acero'),          # nariz
          C((7.2, 7.2, 13.4), (8.8, 8.8, 14.4), 'acero')]                                                               # eje
    cs += [C((7.0, 0, 7.0), (9.0, 5.0, 9.0), 'acero'), C((5.0, 0, 5.0), (11.0, 1.0, 11.0), 'piedra'),                     # poste y lastre
           C((7.6, 11.0, 7.6), (8.4, 16.0, 8.4), 'acero'), C((6.8, 15.0, 6.8), (9.2, 16.0, 9.2), 'fierro_negro')]       # mástil y cable
    cs += [C((7.6, 11.0, 9.0), (8.4, 13.4, 12.6), 'amarillo_ind'), C((10.4, 7.6, 9.0), (12.6, 8.4, 12.6), 'amarillo_ind'),
           C((3.4, 7.6, 9.0), (5.6, 8.4, 12.6), 'amarillo_ind')]                                                        # aletas
    cs += [C((1.4, 1.4, 15.2), (14.6, 2.4, 16.0), 'acero'), C((1.4, 13.6, 15.2), (14.6, 14.6, 16.0), 'acero'),
           C((1.4, 2.4, 15.2), (2.4, 13.6, 16.0), 'acero'), C((13.6, 2.4, 15.2), (14.6, 13.6, 16.0), 'acero')]          # difusor
    return cs


def turbina_helice():
    """Hélice de 4 palas torcidas (gira en z; centro 8, 8)."""
    cs = [C((7.0, 7.0, 14.0), (9.0, 9.0, 15.2), 'fierro_negro')]
    palas = [C((7.3, 9.0, 14.2), (8.7, 13.4, 14.8), 'acero'), C((7.3, 2.6, 14.4), (8.7, 7.0, 15.0), 'acero'),
             C((9.0, 7.3, 14.2), (13.4, 8.7, 14.8), 'acero'), C((2.6, 7.3, 14.4), (7.0, 8.7, 15.0), 'acero')]
    cs += girar(palas, ('z', 22.5, (8, 8, 14.6)))
    return cs


def termopar():
    """Pie con poste, módulo con LED, sonda larga hacia atrás (a la fogata) con punta de cobre y cable."""
    return [C((5.0, 0, 5.0), (11.0, 1.0, 11.0), 'fierro_negro'), C((7.4, 1.0, 7.4), (8.6, 8.0, 8.6), 'acero'),
            C((5.4, 2.0, 4.6), (10.6, 6.4, 7.4), 'gris_caja'), C((6.0, 5.2, 4.5), (6.8, 5.8, 4.6), 'verde'),
            C((7.6, 6.6, 8.0), (8.4, 7.4, 15.0), 'acero_filo'), C((7.5, 6.5, 15.0), (8.5, 7.5, 16.0), 'cobre'),
            C((7.6, 1.0, 3.6), (8.4, 1.6, 4.6), 'rojo'), C((7.6, 0.2, 0.6), (8.4, 1.0, 3.6), 'rojo')]


def caldera(encendida=False):
    """Hogar de ladrillo con puerta, tambor de acero con bandas de latón, chimenea atrás, manómetro, válvula de seguridad,
    cilindro de vapor al lado (el volante va aparte)."""
    cs = [C((2, 0, 2), (14, 6, 14), 'ladrillo'), C((1.6, 0, 1.6), (14.4, 0.8, 14.4), 'piedra'),
          C((5, 1, 1.6), (11, 5, 2.0), 'fierro_negro'), C((6, 2, 1.5), (10, 4, 1.6), 'brasa' if encendida else 'hollin'),
          C((10.4, 2.6, 1.3), (11.0, 3.4, 1.6), 'laton')]                                                              # puerta y manija
    if encendida: cs += [C((5.4, 1.2, 2.0), (10.6, 4.8, 6.0), 'llama')]
    cs += [C((1.0, 6.0, 3.0), (13.0, 12.0, 11.0), 'caldera_negra'), C((1.4, 5.6, 3.4), (12.6, 12.4, 10.6), 'caldera_negra')]  # tambor
    for x in (3.0, 7.0, 11.0): cs.append(C((x, 5.5, 2.9), (x + 0.6, 12.5, 11.1), 'laton'))
    cs += [C((6.6, 12.0, 11.4), (9.4, 24.0, 14.2), 'caldera_negra'), C((6.2, 23.0, 11.0), (9.8, 24.4, 14.6), 'fierro_negro'),   # chimenea
           C((5.4, 12.0, 11.0), (10.6, 13.0, 13.4), 'fierro_negro')]
    cs += [C((9.6, 12.2, 2.6), (12.0, 14.6, 3.2), 'laton'), C((9.9, 12.5, 2.5), (11.7, 14.3, 2.6), 'blanco'),
           C((10.7, 13.3, 2.4), (11.6, 13.6, 2.5), 'rojo')]                                                              # manómetro
    cs += [C((3.4, 12.0, 6.4), (4.6, 14.0, 7.6), 'laton'), C((3.0, 14.0, 6.0), (5.0, 14.6, 8.0), 'laton')]              # válvula
    cs += [C((13.0, 10.0, 4.0), (15.6, 13.4, 9.0), 'acero'), C((14.0, 10.8, 9.0), (14.6, 11.6, 11.0), 'acero_filo'),
           C((13.6, 5.0, 10.4), (15.0, 13.0, 11.6), 'fierro_negro')]                                                    # cilindro y soporte
    return cs


def caldera_volante():
    """Volante de la máquina de vapor (gira en x; centro y=9, z=11) al costado x+."""
    cs = []
    r = 4.4
    aro = [C((15.0, 9 + r - 1, 11 - 1.8), (15.9, 9 + r, 11 + 1.8), 'fierro_negro'), C((15.0, 9 - r, 11 - 1.8), (15.9, 9 - r + 1, 11 + 1.8), 'fierro_negro'),
           C((15.0, 9 - 1.8, 11 + r - 1), (15.9, 9 + 1.8, 11 + r), 'fierro_negro'), C((15.0, 9 - 1.8, 11 - r), (15.9, 9 + 1.8, 11 - r + 1), 'fierro_negro')]
    cs += aro + girar(aro, ('x', 45, (15.45, 9, 11)))
    cs += [C((15.2, 9 - r + 1, 10.6), (15.7, 9 + r - 1, 11.4), 'acero'), C((15.2, 8.6, 11 - r + 1), (15.7, 9.4, 11 + r - 1), 'acero'),
           C((14.8, 8.2, 10.2), (16.0, 9.8, 11.8), 'laton'), C((15.9, 12.0, 10.6), (16.0, 13.0, 11.4), 'rojo')]
    return cs


MATERIALES.update({'verde_motor': ((64, 108, 70), 'metal', 0.05), 'cable_rojo2': ((190, 40, 32), 'piedra', 0.05),
                   'pinza_roja': ((200, 36, 30), 'liso', 0.04), 'pinza_negra': ((34, 34, 36), 'liso', 0.04)})


def biogas():
    """Generador de biogás: bastidor, motor verde de un cilindro con cabeza y bujía, regulador de gas con manguera amarilla,
    alternador, escape atrás (el volante va aparte, en x+)."""
    cs = [C((1, 0, 3), (15, 1.4, 13), 'fierro_negro'), C((1.6, 1.4, 4), (2.6, 2.6, 12), 'fierro_negro'), C((13.4, 1.4, 4), (14.4, 2.6, 12), 'fierro_negro')]
    cs += [C((6.0, 1.4, 4.6), (12.4, 8.0, 11.4), 'verde_motor'), C((6.4, 8.0, 5.4), (12.0, 9.4, 10.6), 'verde_motor'),
           C((7.0, 9.4, 6.2), (11.4, 10.4, 9.8), 'fierro_negro')]
    for k in range(4): cs.append(C((6.0, 3.0 + k * 1.2, 4.2), (12.4, 3.5 + k * 1.2, 4.6), 'verde_motor'))      # aletas
    cs += [C((8.8, 10.4, 7.6), (9.4, 11.6, 8.2), 'blanco'), C((8.9, 11.6, 7.7), (9.3, 12.0, 8.1), 'negro')]          # bujía
    cs += [C((1.8, 1.4, 5.0), (5.8, 6.6, 11.0), 'naranja'), C((2.2, 6.6, 6.0), (5.4, 7.0, 10.0), 'fierro_negro')]     # alternador
    cs += [C((9.0, 4.0, 1.6), (11.4, 6.4, 4.6), 'laton'), C((9.6, 6.4, 2.4), (10.8, 7.4, 3.6), 'rojo'),              # regulador
           C((9.8, 1.4, 1.0), (10.6, 4.0, 1.8), 'amarillo'), C((9.8, 0.6, 1.0), (10.6, 1.4, 0.2), 'amarillo')]        # manguera de gas
    cs += [C((7.6, 6.0, 11.4), (9.0, 7.4, 14.4), 'acero'), C((6.8, 5.4, 13.0), (9.8, 8.0, 15.4), 'acero'),
           C((7.8, 8.0, 14.0), (8.8, 9.6, 15.0), 'oxido')]                                                            # escape
    return cs


def biogas_volante():
    """Volante del motor de biogás (gira en x; centro y=6, z=8) del lado x+."""
    r = 3.6
    aro = [C((14.0, 6 + r - 0.9, 8 - 1.5), (14.9, 6 + r, 8 + 1.5), 'fierro_negro'), C((14.0, 6 - r, 8 - 1.5), (14.9, 6 - r + 0.9, 8 + 1.5), 'fierro_negro'),
           C((14.0, 6 - 1.5, 8 + r - 0.9), (14.9, 6 + 1.5, 8 + r), 'fierro_negro'), C((14.0, 6 - 1.5, 8 - r), (14.9, 6 + 1.5, 8 - r + 0.9), 'fierro_negro')]
    return aro + girar(aro, ('x', 45, (14.45, 6, 8))) + [C((12.4, 5.4, 7.4), (14.2, 6.6, 8.6), 'acero'),
                                                         C((14.9, 8.4, 7.6), (15.1, 9.2, 8.4), 'rojo')]


def pinzas():
    """Par de pinzas de batería (roja y negra) con sus cables enrollados."""
    cs = [C((3.0, 2.0, 7.0), (6.0, 4.0, 9.0), 'pinza_roja'), C((3.0, 4.4, 7.0), (6.0, 5.6, 9.0), 'pinza_roja'),
          C((1.6, 3.6, 7.6), (3.0, 4.6, 8.4), 'cobre'),
          C((10.0, 2.0, 7.0), (13.0, 4.0, 9.0), 'pinza_negra'), C((10.0, 4.4, 7.0), (13.0, 5.6, 9.0), 'pinza_negra'),
          C((13.0, 3.6, 7.6), (14.4, 4.6, 8.4), 'cobre')]
    for k in range(4):
        cs += [C((5.4 + k * 0.6, 6.0 + k * 1.2, 7.4), (8.0, 6.8 + k * 1.2, 8.2), 'cable_rojo2'),
               C((8.0, 6.0 + k * 1.2, 7.8), (10.6 - k * 0.6, 6.8 + k * 1.2, 8.6), 'pinza_negra')]
    return cs


NOMBRES = {'turbina_rio': ('Turbina de río', 'River turbine'), 'termopar': ('Termopar de fogata', 'Campfire thermocouple'),
           'caldera_vapor': ('Caldera de vapor', 'Steam boiler'), 'generador_biogas': ('Generador de biogás', 'Biogas generator')}


def _j(ruta, d):
    os.makedirs(os.path.dirname(ruta), exist_ok=True)
    with open(ruta, 'w', encoding='utf-8') as fh: json.dump(d, fh, indent=1, ensure_ascii=False)


def mod():
    D = os.path.join(A, '..', '..', 'data', 'imcraftprof')
    P = 'imcraftprof:'
    escribir_modelo('fuente/turbina_rio', turbina(), None, 'fue3d', carpeta_modelo='block')
    escribir_modelo('fuente/turbina_helice', turbina_helice(), None, 'fue3d', carpeta_modelo='block')
    escribir_modelo('fuente/termopar', termopar(), None, 'fue3d', carpeta_modelo='block')
    escribir_modelo('fuente/caldera_vapor', caldera(), None, 'fue3d', carpeta_modelo='block')
    escribir_modelo('fuente/caldera_vapor_encendida', caldera(True), None, 'fue3d', carpeta_modelo='block')
    escribir_modelo('fuente/caldera_volante', caldera_volante(), None, 'fue3d', carpeta_modelo='block')
    escribir_modelo('turbina_rio', turbina() + turbina_helice(), D_BLOQUE, 'fue3d')
    escribir_modelo('termopar', termopar(), D_BLOQUE, 'fue3d')
    escribir_modelo('caldera_vapor', caldera() + caldera_volante(), dict(D_BLOQUE, gui={'rotation': [30, 225, 0], 'translation': [0, -2, 0], 'scale': [0.5, 0.5, 0.5]}), 'fue3d')
    escribir_modelo('fuente/generador_biogas', biogas(), None, 'fue3d', carpeta_modelo='block')
    escribir_modelo('fuente/biogas_volante', biogas_volante(), None, 'fue3d', carpeta_modelo='block')
    escribir_modelo('generador_biogas', biogas() + biogas_volante(), D_BLOQUE, 'fue3d')
    escribir_modelo('energia/mejora/cable_rojo', [C((7.4, 7.4, 0), (8.6, 8.6, 16), 'cable_rojo2')], None, 'fue3d', carpeta_modelo='block')
    D_OBJ = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]},
             'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.4, 0.4, 0.4]},
             'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
             'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
             'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]}}
    escribir_modelo('pinzas_bateria', pinzas(), D_OBJ, 'fue3d')
    for bid in NOMBRES:
        vs = {}
        for fc, rot in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            for lit in ('false', 'true'):
                for w in ('false', 'true'):
                    m = bid + ('_encendida' if bid == 'caldera_vapor' and lit == 'true' else '')
                    vs[f'facing={fc},lit={lit},waterlogged={w}'] = {'model': 'imcraftprof:block/fuente/' + m, 'y': rot}
        _j(os.path.join(A, 'blockstates', bid + '.json'), {'variants': vs})
        _j(os.path.join(D, 'loot_tables', 'blocks', bid + '.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': P + bid}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    def pz(p, m=None, n=1): return dict({'pieza': p, 'count': n}, **({'metal': m} if m else {}))
    def it(i, n=1): return {'item': i if ':' in i else P + i, 'count': n}
    rec = {'turbina_rio': [it('alternador'), pz('placa', 'acero', 4), pz('varilla', 'acero', 2), pz('tubo', 'acero', 2), it('alambre_cobre', 4),
                           it('minecraft:yellow_dye')],
           'termopar': [it('minecraft:copper_ingot', 2), it('minecraft:iron_ingot'), it('alambre_cobre', 4), it('minecraft:redstone', 2)],
           'caldera_vapor': [it('minecraft:bricks', 6), pz('placa', 'acero', 10), pz('tubo', 'acero', 4), it('electrodos', 8), it('alternador'),
                             it('imcraftprof:manometro')],
           'generador_biogas': [it('vehicle_restored:iron_small_engine'), it('alternador'), pz('placa', 'acero', 2), pz('tubo', None, 1), it('manguera')],
           'pinzas_bateria': [it('alambre_cobre', 6), it('minecraft:iron_ingot', 2), it('minecraft:red_dye'), it('minecraft:black_dye')]}
    for k, ing in rec.items():
        d = {'type': 'imcraftprof:con_cantidades', 'ingredientes': ing, 'result': {'item': P + k}}
        if any('vehicle_restored' in i.get('item', '') for i in ing): d = {'conditions': [{'type': 'forge:mod_loaded', 'modid': 'vehicle_restored'}], **d}
        _j(os.path.join(D, 'recipes', k + '.json'), d)
    for idioma, k in (('es_mx', 0), ('es_es', 0), ('en_us', 1)):
        ruta = os.path.join(A, 'lang', idioma + '.json')
        datos = json.load(open(ruta, encoding='utf-8'))
        for i, n in NOMBRES.items():
            datos['item.imcraftprof.' + i] = n[k]
            datos['block.imcraftprof.' + i] = n[k]
        datos['item.imcraftprof.pinzas_bateria'] = ('Pinzas de batería', 'Jumper cables')[k]
        _j(ruta, datos)
    print('fuentes 5.15.4: modelos, blockstates, recetas e idiomas')


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] == 'mod': mod()
    else: print(__doc__)

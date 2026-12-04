"""Energía 5.15 en 3D realista (núcleo: tools/real3d_core.py; diseño en docs/PROPUESTA_ENERGIA.md).
Uso:
  python3 tools/energia3d.py modelos   -> escribe al mod: multímetro (5.15.0), receta e idiomas
"""
import os, sys, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from real3d_core import caja as C, MATERIALES, escribir_modelo, A

MATERIALES.update({
    'amarillo_multi': ((226, 178, 34), 'liso', 0.05), 'gris_multi': ((52, 54, 58), 'liso', 0.04),
    'lcd_gris': ((168, 178, 160), 'liso', 0.03), 'punta_roja': ((196, 40, 32), 'liso', 0.04), 'punta_negra': ((30, 30, 32), 'liso', 0.04),
})
D_OBJ = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.4, 0.4, 0.4]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [0.7, 0.7, 0.7]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
}
P_ = 'imcraftprof:'


def multimetro():
    """Multímetro de mano: funda amarilla de hule, cuerpo gris, pantalla, perilla con escala, bornes y puntas roja y negra."""
    cs = [C((4.4, 1, 6.8), (11.6, 14, 9.6), 'amarillo_multi'),                       # funda
          C((5, 1.6, 9.6), (11, 13.4, 9.9), 'gris_multi'),                          # cara
          C((5.6, 9.4, 9.9), (10.4, 12.6, 10.0), 'negro'), C((5.9, 9.7, 10.0), (10.1, 12.3, 10.05), 'lcd_gris'),   # pantalla
          C((6.4, 10.4, 10.05), (9.6, 11.6, 10.08), 'negro')]                       # dígitos
    cs += [C((6.6, 5.2, 9.9), (9.4, 8.0, 10.5), 'negro'), C((7.8, 6.8, 10.5), (8.2, 7.9, 10.6), 'blanco')]   # perilla
    for x, y in ((6.0, 8.4), (7.8, 8.6), (9.6, 8.4), (5.8, 5.0), (10.2, 5.0)): cs.append(C((x - 0.2, y - 0.2, 9.9), (x + 0.2, y + 0.2, 9.95), 'blanco'))
    for x, m in ((6.4, 'punta_negra'), (8.0, 'punta_roja'), (9.6, 'punta_roja')):
        cs.append(C((x - 0.5, 2.4, 9.9), (x + 0.5, 3.4, 10.3), m))                   # bornes
    cs += [C((5.9, 2.6, 10.3), (6.9, 3.2, 11.6), 'punta_negra'), C((7.5, 2.6, 10.3), (8.5, 3.2, 11.6), 'punta_roja'),   # cables
           C((5.9, 0.2, 11.0), (6.9, 2.6, 11.6), 'punta_negra'), C((7.5, 0.2, 11.0), (8.5, 2.6, 11.6), 'punta_roja'),
           C((2.0, 0.2, 11.0), (5.9, 0.8, 11.6), 'punta_negra'), C((8.5, 0.2, 11.0), (13.6, 0.8, 11.6), 'punta_roja'),
           C((0.6, 0.3, 11.1), (2.0, 0.7, 11.5), 'acero_filo'), C((13.6, 0.3, 11.1), (15.2, 0.7, 11.5), 'acero_filo')]   # puntas
    cs += [C((4.6, 13.2, 7.4), (11.4, 13.6, 9.0), 'amarillo_multi')]                 # pata
    return cs


def _json(ruta, datos):
    os.makedirs(os.path.dirname(ruta), exist_ok=True)
    with open(ruta, 'w', encoding='utf-8') as fh:
        json.dump(datos, fh, indent=1, ensure_ascii=False)


NOMBRES = {'multimetro': ('Multímetro', 'Multimeter')}


def modelos():
    D = os.path.join(A, '..', '..', 'data', 'imcraftprof')
    escribir_modelo('multimetro', multimetro(), D_OBJ, 'ene3d')
    _json(os.path.join(D, 'recipes', 'multimetro.json'), {'type': 'imcraftprof:con_cantidades', 'ingredientes': [
        {'item': 'minecraft:glass_pane', 'count': 1}, {'item': P_ + 'alambre_cobre', 'count': 2}, {'item': P_ + 'cables', 'count': 1},
        {'item': 'minecraft:redstone', 'count': 1}, {'tag': 'minecraft:stone_buttons', 'count': 1}], 'result': {'item': P_ + 'multimetro'}})
    for idioma, k in (('es_mx', 0), ('es_es', 0), ('en_us', 1)):
        ruta = os.path.join(A, 'lang', idioma + '.json')
        datos = json.load(open(ruta, encoding='utf-8'))
        for i, n in NOMBRES.items(): datos['item.imcraftprof.' + i] = n[k]
        _json(ruta, datos)
    print('energía: multímetro, receta e idiomas')


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] == 'modelos': modelos()
    else: print(__doc__)

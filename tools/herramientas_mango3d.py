"""Herramientas armadas según su mango (5.12): pico, hacha, pala, azada y espada vanilla en 3D realista,
con la cabeza de su material y el mango con que se armaron (improvisado de palos, tallado, forrado o de hueso).
Usa las cabezas y mangos del lote 1 (tools/componentes3d.py) y el núcleo tools/real3d_core.py.

En el juego: los modelos vanilla (assets/minecraft/models/item/<herramienta>.json) llevan overrides con dos propiedades
que pone client/HerramientaMangoClient a partir del NBT imcraft_comp:
  imcraftprof:mango   0 improvisado (o sin componentes: botín, /give), 1 tallado, 2 forrado, 3 hueso
  imcraftprof:cabeza  0 la normal del objeto, 1 la otra (piedra -> pedernal, hierro -> acero)
Uso:
  python3 tools/herramientas_mango3d.py vista salida.html   -> visor 3D (no toca el mod)
  python3 tools/herramientas_mango3d.py modelos             -> escribe modelos y texturas al mod
"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from real3d_core import caja as C, girar, escribir_modelo, vista_html, A
import componentes3d as K

Z45 = ('z', -45, (8, 8, 8))
FORMAS = {'pico': 'pickaxe', 'hacha': 'axe', 'pala': 'shovel', 'azada': 'hoe', 'espada': 'sword'}
MANGOS = ('improvisado', 'tallado', 'forrado', 'hueso')
# cabeza: (base, filo, grueso como piedra, muescas de pedernal)
CABEZAS = {'madera': ('madera_clara', 'madera_quemada', False, False),
           'pedernal': ('pedernal', 'pedernal_filo', False, True),
           'piedra': ('piedra', 'piedra_filo', True, False),
           'hierro': ('hierro', 'hierro_filo', False, False),
           'acero': ('acero', 'acero_filo', False, False),
           'oro': ('oro', 'oro_filo', False, False),
           'diamante': ('hierro', 'diamante', False, False),     # hierro con filos de diamante incrustado
           'netherita': ('netherita', 'netherita_filo', False, False)}
# objeto vanilla: prefijo -> (cabeza con cabeza=0, cabeza con cabeza=1 o None)
OBJETOS = {'wooden': ('madera', None), 'stone': ('piedra', 'pedernal'), 'iron': ('hierro', 'acero'),
           'golden': ('oro', None), 'diamond': ('diamante', None), 'netherite': ('netherita', None)}
# centro del ojo (x) donde entra el mango, y dónde empieza la cabeza (y) para el amarre
OJO = {'pico': (8.0, 7.0), 'hacha': (8.5, 6.0), 'azada': (9.5, 8.4), 'pala': (8.0, 8.0), 'espada': (8.0, 6.6)}


def _sin_rot(cs):
    return [dict(c, r=None) for c in cs]


def _mover(cs, dx=0.0, dy=0.0):
    return [dict(c, a=[c['a'][0] + dx, c['a'][1] + dy, c['a'][2]], b=[c['b'][0] + dx, c['b'][1] + dy, c['b'][2]]) for c in cs]


def _voltear_y(cs, k):
    return [dict(c, a=[c['a'][0], k - c['b'][1], c['a'][2]], b=[c['b'][0], k - c['a'][1], c['b'][2]]) for c in cs]


def _escalar_y(cs, k):
    return [dict(c, a=[c['a'][0], c['a'][1] * k, c['a'][2]], b=[c['b'][0], c['b'][1] * k, c['b'][2]]) for c in cs]


def cabeza(forma, mat):
    """La cabeza de pie (sin girar), con el material de CABEZAS y sin la marca del hueco (ahí va el mango)."""
    b, f, gruesa, muescas = CABEZAS[mat]
    base = 'piedra' if gruesa else 'madera'
    cs = _sin_rot(K.cabeza(forma, base if not muescas else 'pedernal'))
    # cambia los materiales del lote 1 por los de esta cabeza
    ob, of = K.MATS_CAB[base if not muescas else 'pedernal']
    cs = [dict(c, m=(b if c['m'] == ob else f if c['m'] == of else c['m'])) for c in cs]
    cs = [c for c in cs if not (c['m'] == 'madera_oscura' and c['b'][1] - c['a'][1] < 0.2)]
    if forma == 'pala':
        cs = _voltear_y(cs, 21.35)          # hoja arriba, cubo abajo
    elif forma == 'espada':
        cs = _mover(cs, dy=3.6)             # hoja arriba de la empuñadura (la espiga queda adentro)
        cs += [C((5.6, 6.2, 7.4), (10.4, 7.0, 8.6), b), C((5.2, 6.3, 7.55), (5.6, 6.9, 8.45), f),
               C((10.4, 6.3, 7.55), (10.8, 6.9, 8.45), f)]                      # guarda
    return cs


def mango(tipo, forma):
    cx, y_cab = OJO[forma]
    if tipo == 'improvisado':
        cs = K.redondo(8, 8, 1.35, 0, 11.2, 'madera') + K.redondo(8, 8, 1.5, -0.3, 0, 'corteza')
        cs += [C((6.95, 2.4, 7.7), (7.35, 3.2, 8.3), 'corteza'), C((8.7, 5.2, 7.75), (9.1, 6.0, 8.25), 'corteza')]   # muñones de ramitas
        y = (y_cab / 0.6 if forma == 'espada' else y_cab) - 1.6
        for i in range(3):                                                    # amarre de cuerda bajo la cabeza
            cs += K.redondo(8, 8, 1.85, y + i * 0.5, y + i * 0.5 + 0.38, 'cuerda')
        cs += [C((7.6, y - 0.8, 8.9), (8.2, y, 9.3), 'cuerda')]             # cola del nudo
    elif tipo == 'tallado':
        cs = K.mango_corto()
    elif tipo == 'forrado':
        cs = K.mango_forrado()
    else:
        cs = K.mango_hueso()
    if forma == 'espada':
        cs = _escalar_y(cs, 0.6)           # empuñadura más corta que un mango de herramienta
    return _mover(cs, dx=cx - 8)


def herramienta(forma, mat, tipo):
    cs = mango(tipo, forma) + cabeza(forma, mat)
    y0 = min(c['a'][1] for c in cs)
    y1 = max(c['b'][1] for c in cs)
    cs = _mover(cs, dy=8 - (y0 + y1) / 2)    # centrada en el origen del giro
    return girar(cs, Z45), y1 - y0


def display(largo):
    d = K.d_diag(max(0.55, min(1.25, 19.5 / largo)))
    f = max(0.65, min(1.3, 17.0 / largo))
    for k in ('thirdperson_righthand', 'thirdperson_lefthand', 'firstperson_righthand', 'firstperson_lefthand'):
        d[k] = dict(d[k], scale=[round(v * f, 3) for v in d[k]['scale']])
    return d


N_MANGO = {'improvisado': 'mango improvisado', 'tallado': 'mango tallado', 'forrado': 'mango forrado', 'hueso': 'mango de hueso'}


def piezas():
    """[(nombre del modelo, título, cajas, display)] de todas las combinaciones."""
    out = []
    for forma in FORMAS:
        for mat in CABEZAS:
            for tipo in MANGOS:
                cs, largo = herramienta(forma, mat, tipo)
                out.append((f'{forma}_{mat}_{tipo}', f'{forma.capitalize()} de {mat}, {N_MANGO[tipo]}', cs, display(largo)))
    return out


def grupos():
    g = {}
    for p in piezas():
        g.setdefault(p[0].split('_')[0].capitalize(), []).append(p)
    return list(g.items())


def modelos():
    n = 0
    for nombre, _, cs, disp in piezas():
        escribir_modelo('armada/' + nombre, cs, disp, 'armada3d')
        n += 1
    # modelos vanilla con overrides
    d = os.path.join(A, '..', 'minecraft', 'models', 'item')
    os.makedirs(d, exist_ok=True)
    for pre, (m0, m1) in OBJETOS.items():
        for forma, en in FORMAS.items():
            mats = [m0] + ([m1] if m1 else [])
            ov = []
            for ci, mat in enumerate(mats):
                for mi, tipo in enumerate(MANGOS):
                    ov.append({'predicate': {'imcraftprof:mango': mi, 'imcraftprof:cabeza': ci},
                               'model': f'imcraftprof:item/armada/{forma}_{mat}_{tipo}'})
            j = {'parent': f'imcraftprof:item/armada/{forma}_{m0}_improvisado', 'overrides': ov}
            with open(os.path.join(d, f'{pre}_{en}.json'), 'w', encoding='utf-8') as fh:
                json.dump(j, fh, indent=1)
    print(n, 'modelos; 30 modelos vanilla con overrides')


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] == 'modelos':
        modelos()
    else:
        sal = sys.argv[2] if len(sys.argv) > 2 else 'herramientas_mango3d.html'
        print(vista_html(grupos(), sal, 'Herramientas armadas según su mango', 'Vista previa: no toca el mod.'), 'piezas ->', sal)

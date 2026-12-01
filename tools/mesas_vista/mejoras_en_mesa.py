"""Dónde va cada mejora sobre su mesa: (id de la mejora, escala, desplazamiento en píxeles de la mesa).
La mejora i (0, 1, 2) quita las piezas base marcadas con q=i en mesas.py."""
import os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from mejoras3d import FORMAS

COLOCACION = {
    'mesa_trabajo': [('tornillo_banco', 0.40, (9.5, 14, 1.5)), ('juego_herramientas', 0.50, (4, 4, 4)), ('lampara_trabajo', 0.55, (0.5, 14, 9))],
    'banco_carpintero': [('guarda_sierra', 0.50, (10.2, 14, 3.5)), ('extractor_aserrin', 0.50, (22, 4, 5)), ('sierra_electrica', 0.45, (21, 14, 8))],
    'fragua': [('crisol', 0.38, (5, 13, 5)), ('fuelle', 0.50, (-8, 4, 4)), ('campana', 0.75, (2, 17, 1.5))],
    'soldadura': [('soldadora_inversora', 0.45, (8.5, 4, 4)), ('extractor_humo', 0.50, (4, 20, 4)), ('mesa_sujecion', 0.40, (1.5, 13, 8.5))],
    'taller_mecanico': [('gato_hidraulico', 0.45, (2, 4, 3)), ('compresor', 0.50, (11, 4, 4)), ('extintor', 0.60, (24.8, 18, 5))],
    'cocina': [('campana_cocina', 0.60, (3.2, 21, 3.2)), ('extintor_cocina', 0.40, (12.2, 15, 10.5)), ('olla_expres', 0.40, (1.6, 15.3, 8.6))],
    'costura': [('juego_agujas', 0.30, (9.5, 13, 10.5)), ('carrete_grande', 0.30, (12, 13, 1.5)), ('maquina_coser', 0.60, (2.2, 13, 3))],
    'medicina': [('autoclave', 0.38, (1.2, 13, 3)), ('lampara_quirurgica', 0.45, (0.5, 13, 9.5)), ('bascula_precision', 0.30, (9.8, 13, 8.5))],
    'banco_electronica': [('lupa_luz', 0.45, (1, 13, 10.3)), ('multimetro', 0.30, (9.6, 13, 2)), ('extractor_humo_elec', 0.45, (3, 19, 3))],
    'banco_municion': [('pared_antiexplosion', 0.90, (0.8, 0, 9.6)), ('bascula_polvora', 0.38, (9.2, 13, 8.5)), ('prensa_progresiva', 0.45, (1.6, 13, 3.6))],
}


# Versiones alternativas de un espacio: (mesa, espacio) -> (id, escala, desplazamiento). Se ven con m<i>=2.
ALTERNATIVAS = {
    ('soldadura', 0): ('equipo_oxiacetileno', 0.42, (9, 4, 4.5)),
    ('fragua', 1): ('quemador_gas', 0.50, (-8, 4, 4)),
}

# Soportes para lo que va colgado (que no flote): (mesa, espacio) -> cajas en píxeles de la mesa
SOPORTES = {
    ('soldadura', 1): [((7.5, 13, 10.6), (8.5, 23.5, 11.6), (60, 62, 66))],
    ('banco_electronica', 2): [((6, 13, 9.1), (7, 22, 10.1), (40, 40, 44))],
    ('cocina', 0): [((7.5, 15, 11.4), (8.5, 25, 12.4), (200, 200, 204))],
    ('fragua', 2): [((7, 27, 11.5), (9, 28, 13.2), (50, 46, 44)), ((4, 27, 11.5), (5, 28, 13.2), (50, 46, 44)),
                    ((11, 27, 11.5), (12, 28, 13.2), (50, 46, 44))],
}


def cajas(mesa, i, alternativa=False):
    """Cajas de la mejora i ya puestas en la mesa (o de su versión alternativa)."""
    mid, esc, (dx, dy, dz) = ALTERNATIVAS[(mesa, i)] if alternativa else COLOCACION[mesa][i]
    out = []
    for b in FORMAS[mid]():
        a = [b['a'][0] * esc + dx, b['a'][1] * esc + dy, b['a'][2] * esc + dz]
        c = [b['b'][0] * esc + dx, b['b'][1] * esc + dy, b['b'][2] * esc + dz]
        out.append({'a': [round(v, 3) for v in a], 'b': [round(v, 3) for v in c], 'c': b['c'], 'k': b['k'], 'm': i})
    for a, c, col in ([] if alternativa else SOPORTES.get((mesa, i), [])):
        out.append({'a': list(a), 'b': list(c), 'c': '#%02x%02x%02x' % col, 'k': 'base', 'm': i})
    return out

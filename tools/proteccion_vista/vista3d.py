"""Genera una página HTML 3D (three.js r147 desde jsdelivr) con el equipo de protección; se gira con el mouse.
Uso: python3 vista3d.py salida.html"""
import sys, json, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import proteccion as P

def caja_json(fr, to, color, rot=None, caras=None, alpha=255, etiqueta=None, tex=None):
    return [{'a': [round(v, 2) for v in fr], 'b': [round(v, 2) for v in to], 'c': '#%02x%02x%02x' % tuple(color), 'o': alpha / 255}]

P.caja = caja_json
datos = {'jugador': P.jugador(), 'paneles': [{'t': t, 'p': f()} for t, f in P.PANELES]}
salida = sys.argv[1]
html = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'vista3d_plantilla.html'), encoding='utf-8').read()
html = html.replace('/*DATOS*/', json.dumps(datos, separators=(',', ':')))
open(salida, 'w', encoding='utf-8').write(html); print(salida, len(html))

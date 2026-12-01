"""Exporta las piezas de refuerzo como cuadros (quads) en coordenadas del modelo de cada auto de Vehicle Restored,
para dibujarlas en el juego encima del auto. Correr en la carpeta con assets/ de Vehicle Restored.
Salida: refuerzos_autos.json  {auto: {pieza: [[x0,y0,z0, ..., x3,y3,z3, nx,ny,nz, rgb], ...]}}"""
import sys, json
sys.path.insert(0, '.')
from autos import *

# nombre del modelo, centro, costados (x0,x1,y0,y1,z0,z1), frente (x0,x1,y0,zf), con ventanas
AUTOS = {
    'smart_car': ('smart_car_body', (8, 12, 8), (-2.05, 18.05, 3, 12, 0, 15), (-1, 17, 2, 26.7), True),
    'off_roader': ('off_roader_body', (8, 12, 8), (-4.05, 20.05, 4, 12, -8, 14), (-4.5, 20.5, 2, 32), True),
    'mini_bus': ('mini_bus_body', (8, 12, 8), (-4.1, 20.1, 2, 11, -2.5, 16.5), (-4, 20, 0.5, 32.5), True),
    'sports_car': ('sports_car/body', (8, 8, 8), (-2.05, 18.05, 2, 8, -8, 18), (-2, 18, 0.5, 27.2), False),
}
NIV = {1: 'madera', 2: 'laminas', 3: 'reforzada'}
PIEZAS = {  # id: (lugar, nivel)
    'ventanas_madera': ('ventanas', 1), 'costados_madera': ('costados', 1), 'defensa_vigas': ('defensa', 1), 'estacas': ('extra', 1),
    'ventanas_lamina': ('ventanas', 2), 'costados_lamina': ('costados', 2), 'defensa_lamina': ('defensa', 2), 'varillas_oxidadas': ('extra', 2),
    'reja_ventanas': ('ventanas', 3), 'placas_acero': ('costados', 3), 'defensa_tubo': ('defensa', 3), 'puas_acero': ('extra', 3),
    'pala_v': ('defensa', 4),
}


def piezas_de(auto):
    nombre, centro, pa, (x0, x1, y0, zf), con_v = AUTOS[auto]
    _, ventanas = modelo(nombre, (128, 128, 128), centro)
    out = {}
    for pid, (lugar, n) in PIEZAS.items():
        if pid == 'pala_v':
            if auto != 'mini_bus': continue
            out[pid] = pala(x0, x1, y0 + 0.5, y0 + 11, zf, adelante=13, con_puas=True)
            continue
        nv = NIV[n]
        if lugar == 'ventanas':
            if not con_v: continue
            q = []
            for vq, vn in ventanas: q += ventana(nv, vq, vn)
            out[pid] = q
        elif lugar == 'costados': out[pid] = costados(nv, *pa)
        elif lugar == 'defensa': out[pid] = defensa3(nv, x0, x1, y0, zf, False)
        else: out[pid] = puas3(nv, x0, x1, y0, zf, False)
    return out


def plano(caras):
    res = []
    for c in caras:
        q, n, col = c[0], c[1], c[2]
        fila = [round(v, 3) for p in q for v in p] + [round(v, 3) for v in n] + [(col[0] << 16) | (col[1] << 8) | col[2]]
        res.append(fila)
    return res


if __name__ == '__main__':
    todo = {}
    for a in AUTOS:
        ps = piezas_de(a)
        todo[a] = {k: plano(v) for k, v in ps.items()}
        print(a, {k: len(v) for k, v in todo[a].items()})
    s = json.dumps(todo, separators=(',', ':'))
    open(sys.argv[1] if len(sys.argv) > 1 else 'refuerzos_autos.json', 'w').write(s)
    print(len(s) // 1024, 'KB')

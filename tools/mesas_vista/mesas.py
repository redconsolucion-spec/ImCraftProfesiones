"""Mesas de trabajo propias (parte 2 de riesgos): cajas en píxeles (16 = 1 bloque), frente hacia -z.
Cada caja: (desde, hasta, color, capa) con capa 'base', 'sucio' (manchas, se ven con >= 50 % de suciedad),
'roto' (se ven con >= 90 %) o 'luz' (brilla).
Uso: python3 mesas.py salida.html  (genera la vista 3D con la plantilla)"""
import json, os, sys

def B(a, b, c, capa='base', q=None):
    """q: índice de la mejora que reemplaza esta pieza (se quita al instalarla)."""
    d = {'a': [round(v, 2) for v in a], 'b': [round(v, 2) for v in b], 'c': '#%02x%02x%02x' % c, 'k': capa}
    if q is not None: d['q'] = q
    return d


def Q(cajas, q):
    for c in cajas: c['q'] = q
    return cajas

ROBLE, ROBLE_O, PINO = (176, 132, 80), (120, 86, 50), (196, 160, 104)
ACERO, ACERO_O, NEGRO = (150, 154, 160), (88, 92, 98), (36, 38, 42)
ROJO, BLANCO, AMARILLO = (176, 44, 40), (232, 234, 236), (222, 180, 40)
HOLLIN, GRASA, OXIDO = (40, 36, 32), (58, 48, 30), (140, 76, 36)

def patas(x0, x1, z0, z1, y1, c, g=1.6):
    out = []
    for x in (x0, x1 - g):
        for z in (z0, z1 - g):
            out.append(B((x, 0, z), (x + g, y1, z + g), c))
    return out

def mesa(x0, x1, z0, z1, alto, c, cp, grosor=1.6):
    return patas(x0 + 0.5, x1 - 0.5, z0 + 0.5, z1 - 0.5, alto - grosor, cp) + [B((x0, alto - grosor, z0), (x1, alto, z1), c)]

def manchas(x0, x1, y, z0, z1, c, n=4, seed=1):
    import random
    r = random.Random(seed); out = []
    for _ in range(n):
        w, d = r.uniform(1.5, 4), r.uniform(1.5, 4)
        x, z = r.uniform(x0, x1 - w), r.uniform(z0, z1 - d)
        out.append(B((x, y, z), (x + w, y + 0.12, z + d), c, 'sucio'))
    return out

def mesa_trabajo():
    m = mesa(0, 16, 1, 15, 14, ROBLE, ROBLE_O)
    m += [B((1, 3, 2), (15, 4, 14), ROBLE_O)]                       # repisa de abajo
    m += Q([B((11, 14, 2), (15, 17, 6), ACERO_O), B((11.5, 17, 3), (14.5, 18, 5), ACERO)], 0)  # tornillo de banco (lo cambia la mejora)
    m += [B((2, 14, 9), (9, 14.4, 10.2), ACERO), B((8, 14, 9), (10, 14.8, 10.2), NEGRO)]  # serrucho
    m += [B((3, 14, 4), (8, 14.8, 5), ROBLE_O), B((7, 14, 3.4), (8.6, 15.6, 5.6), ACERO_O)]  # martillo
    m += [B((11, 14, 9), (13, 15, 11), (140, 140, 140))]           # cajita de clavos
    m += manchas(0, 16, 14, 1, 15, GRASA, 5, 1) + [B((5, 14, 11.5), (9, 14.15, 14), (30, 20, 12), 'roto'),
                                                    B((0.5, 0, 0.5), (2.1, 6, 2.1), (60, 40, 20), 'roto')]
    return m

def carpintero():
    m = mesa(0, 32, 1, 15, 14, PINO, ROBLE_O)
    m += [B((1, 3, 2), (31, 4, 14), ROBLE_O)]
    m += [B((14, 14, 4), (15, 20, 12), ACERO, ), B((13.5, 14, 6.5), (15.5, 15, 9.5), NEGRO)]  # sierra circular (disco)
    m += [B((14.2, 20, 7), (14.8, 21, 9), ACERO)]
    m += [B((26, 14, 2), (31, 17, 6), ACERO_O), B((27, 17, 3), (30, 18, 5), ACERO)]   # tornillo
    for i in range(4): m += [B((2, 14 + i * 1.2, 4), (11, 15 + i * 1.2, 12), PINO if i % 2 else ROBLE)]  # tablas
    m += [B((20, 14, 9), (25, 14.6, 10), ACERO), B((24, 14, 8.6), (26, 15, 10.4), ROBLE_O)]  # cepillo
    m += manchas(0, 32, 14, 1, 15, (150, 120, 80), 7, 2) + [B((16, 14, 11), (24, 14.2, 14), (110, 80, 50), 'sucio')]
    m += [B((14, 20, 4), (15, 20.6, 6), (200, 60, 40), 'roto')]
    return m

def fragua():
    LAD, LAD_O, BRASA = (150, 70, 52), (110, 52, 40), (255, 150, 40)
    m = [B((0, 0, 1), (16, 12, 15), LAD), B((1, 12, 2), (15, 13, 14), LAD_O)]
    m += [B((3, 12, 4), (13, 13.2, 12), HOLLIN), B((4, 13.2, 5), (12, 13.8, 11), BRASA, 'luz')]  # brasas
    m += [B((4, 13, 13), (12, 30, 15), LAD_O), B((5, 26, 5), (11, 30, 13), LAD_O)]         # campana y chimenea
    m += [B((5, 4, 0), (11, 8, 1), NEGRO), B((6, 5, 0.2), (10, 7, 0.4), BRASA, 'luz')]      # boca del horno
    m += Q([B((-5, 6, 5), (0, 9, 11), (120, 80, 50)), B((-7, 7, 7), (-5, 8, 9), ROBLE_O)], 1)     # fuelle de mano
    # yunque
    m += [B((18, 0, 4), (28, 3, 12), NEGRO), B((20, 3, 6), (26, 7, 10), ACERO_O), B((17, 7, 5), (29, 11, 11), ACERO_O)]
    m += [B((29, 8, 7), (32, 10, 9), ACERO_O)]                                               # cuerno
    m += [B((19, 11, 7), (25, 11.4, 8), ACERO), B((23, 11, 9), (27, 11.6, 10), ROBLE_O)]     # tenazas
    m += [B((0.5, 12, 1), (15.5, 12.2, 3), HOLLIN, 'sucio'), B((0, 0, 0.8), (16, 3, 1), HOLLIN, 'sucio')]
    m += manchas(17, 29, 11, 5, 11, (90, 60, 40), 4, 3)
    m += [B((2, 6, 0.7), (4, 11, 1), (30, 26, 22), 'roto'), B((12, 1, 0.7), (14, 7, 1), (30, 26, 22), 'roto')]
    return m

def soldadura():
    m = mesa(0, 16, 1, 15, 13, ACERO, ACERO_O, 1.2)
    m += [B((1, 3, 2), (15, 4, 14), ACERO_O)]
    m += Q([B((8.5, 4, 4), (14.5, 11.5, 12), (40, 90, 160)), B((9.5, 8.5, 3.6), (13.5, 10.5, 4), NEGRO), B((10, 5, 3.6), (13, 7, 4), AMARILLO)], 0)  # máquina en la repisa
    m += [B((14.5, 9, 7), (15.3, 13, 8), NEGRO), B((10, 13, 10), (15.3, 13.6, 11), NEGRO), B((8, 13, 9.4), (10, 14.5, 11.6), ACERO_O)]  # cable y pinza
    m += [B((2, 13, 3), (10, 13.4, 8), (120, 124, 130)), B((3, 13.4, 5), (9, 13.8, 6), (190, 190, 196))]  # placa con cordón
    m += [B((11, 13, 3), (14, 15, 5), ACERO_O)]                            # prensa
    m += manchas(0, 16, 13, 1, 15, HOLLIN, 6, 4) + [B((2, 13.4, 3), (10, 13.5, 8), OXIDO, 'sucio')]
    m += [B((14.6, 11, 7.2), (15.4, 11.6, 7.8), (255, 220, 120), 'roto')]
    return m

def taller():
    m = mesa(0, 20, 1, 15, 14, ACERO_O, NEGRO, 1.4)
    m += [B((1, 3, 2), (19, 4, 14), NEGRO)]
    m += [B((4, 14, 4), (13, 19, 11), (70, 74, 80)), B((5, 19, 5), (12, 21, 10), (90, 94, 100))]  # motor
    for i in range(4): m += [B((5 + i * 2, 21, 7), (6.2 + i * 2, 22, 8), NEGRO)]
    m += [B((14, 14, 9), (18, 20, 12), ROJO), B((15, 20, 10), (17, 21, 11), ROJO)]            # bidón
    # caja de herramientas roja
    m += [B((22, 0, 2), (32, 18, 14), ROJO)]
    for i in range(5): m += [B((22.8, 2 + i * 3.2, 1.6), (31.2, 4.4 + i * 3.2, 2), (150, 36, 32)),
                             B((25, 3 + i * 3.2, 1.3), (29, 3.6 + i * 3.2, 1.6), ACERO)]
    m += [B((0, 14, 1), (20, 14.15, 15), (40, 32, 20), 'sucio')] + manchas(0, 20, 0, -3, 15, GRASA, 5, 5)
    m += [B((14.5, 14, 8), (17.5, 14.2, 9), (30, 25, 15), 'sucio'), B((7, 19, 4.6), (10, 20, 4.8), (240, 120, 40), 'roto')]
    return m

def cocina():
    m = [B((0, 0, 1), (16, 14, 15), BLANCO), B((0, 14, 1), (16, 15, 15), (60, 62, 66))]
    m += [B((1, 3, 0.6), (15, 11, 1), NEGRO), B((2, 4, 0.5), (14, 10, 0.6), (70, 70, 70))]    # horno
    m += [B((3, 11.6, 0.6), (13, 12.2, 0.9), ACERO)]                                          # jaladera
    for x, z in ((2, 3), (9, 3), (2, 9), (9, 9)):
        m += [B((x, 15, z), (x + 5, 15.3, z + 5), NEGRO)]                                    # parrillas
    m += Q([B((2.5, 15.3, 9.5), (6.5, 19, 13.5), ACERO_O)], 2) + [B((9.5, 15.3, 3.5), (14, 16, 8), NEGRO)]  # olla y sartén
    m += [B((14, 15.6, 5.5), (17.5, 16, 6.2), ROBLE_O)]                                       # mango
    for i in range(4): m += [B((3 + i * 3, 12.5, 0.4), (4.5 + i * 3, 13.5, 0.6), NEGRO)]      # perillas
    m += manchas(0, 16, 15, 1, 15, (110, 80, 30), 6, 6) + [B((1, 3, 0.45), (8, 6, 0.5), GRASA, 'sucio')]
    m += [B((9.5, 16, 3.5), (14, 16.3, 8), (230, 120, 30), 'roto')]
    return m

def costura():
    m = mesa(0, 16, 1, 15, 13, ROBLE, ROBLE_O)
    m += Q([B((3, 13, 4), (12, 15, 10), BLANCO), B((3, 15, 6), (5, 20, 9), BLANCO), B((3, 20, 6), (12, 22, 9), BLANCO)], 2)  # máquina
    m += Q([B((10, 17, 6.5), (11, 20, 8.5), ACERO), B((12, 19, 6.5), (13.5, 21.5, 8.5), NEGRO)], 2)  # aguja y volante
    m += [B((1, 13, 11), (9, 15, 14), (60, 110, 170))]                                         # rollo de tela
    m += [B((11, 13, 11.5), (14, 13.4, 12.2), ACERO), B((13, 13, 12), (15, 13.4, 14), ROJO)]   # tijeras
    m += Q([B((13, 13, 2), (15, 14.5, 4), (200, 60, 120))], 1)                                        # carrete
    m += manchas(0, 16, 13, 1, 15, (170, 170, 175), 6, 7)
    m += Q([B((10.2, 15, 7), (10.8, 16.6, 7.4), (120, 120, 120), 'roto')], 2)
    return m

def medicina():
    m = [B((0, 0, 2), (16, 12, 14), BLANCO), B((0, 12, 2), (16, 13, 14), (200, 205, 210))]
    m += [B((6, 4, 1.6), (10, 8, 2), ROJO), B((7.2, 2.8, 1.6), (8.8, 9.2, 2), ROJO)]         # cruz
    m += Q([B((2, 13, 4), (6, 13.5, 9), ACERO)], 0)                                                  # charola
    for i, c in enumerate([(90, 160, 90), (170, 110, 60), (80, 120, 190)]):
        m += [B((9 + i * 2.2, 13, 5), (10.6 + i * 2.2, 17, 6.6), c), B((9.2 + i * 2.2, 17, 5.2), (10.4 + i * 2.2, 17.6, 6.4), BLANCO)]
    m += Q([B((3, 13.5, 5), (5, 13.8, 6), BLANCO)], 0) + Q([B((10, 13, 9), (14, 14, 12), BLANCO)], 2)          # vendas
    m += manchas(0, 16, 13, 2, 14, (130, 20, 20), 5, 8)
    m += [B((9, 13, 8), (12, 13.1, 10), (120, 140, 40), 'roto')]
    return m

def electronica():
    m = mesa(0, 16, 1, 15, 13, (110, 110, 105), NEGRO, 1.2)
    m += [B((2, 13, 4), (9, 13.4, 10), (40, 120, 60))]                                         # tarjeta
    for x, z in ((3, 5), (5, 7), (7, 5), (4, 8.5)): m += [B((x, 13.4, z), (x + 1.2, 14, z + 1.2), NEGRO)]
    m += [B((10, 13, 9), (15, 18, 14), (60, 64, 70)), B((10.5, 14, 8.6), (14.5, 17.5, 9), (60, 200, 120), 'luz')]  # osciloscopio
    m += Q([B((10, 13, 3), (13, 14, 6), AMARILLO), B((10.5, 14, 3.5), (12.5, 14.2, 4.5), (180, 220, 190))], 1)  # multímetro
    m += [B((2, 13, 11), (7, 13.6, 11.8), ROJO), B((6.8, 13, 11.1), (8.8, 13.4, 11.6), ACERO)]   # cautín
    m += manchas(0, 16, 13, 1, 15, (150, 140, 90), 5, 9)
    m += [B((4, 13.4, 5.5), (6, 15, 7.5), (60, 60, 60), 'roto'), B((4.5, 15, 6), (5.5, 16.5, 7), (200, 200, 200), 'roto')]
    return m

def municion():
    VERDE = (80, 96, 60)
    m = mesa(0, 16, 1, 15, 13, ROBLE_O, ACERO_O, 2)
    m += [B((1, 3, 2), (15, 4, 14), ACERO_O)]
    m += Q([B((3, 13, 5), (7, 14, 9), ACERO_O), B((4, 14, 6), (6, 22, 8), ACERO), B((3.5, 21, 5.5), (6.5, 23, 8.5), ACERO_O)], 2)  # prensa
    m += Q([B((6, 20, 6.6), (11, 21, 7.4), ACERO)], 2)                                               # palanca
    m += [B((9, 13, 3), (15, 17, 7), VERDE), B((9, 17, 3), (15, 17.6, 7), (60, 74, 44))]        # caja de munición
    m += Q([B((9, 13, 9), (12, 17, 12), ROJO), B((12.5, 13, 9.5), (15, 16, 12), NEGRO)], 1)            # pólvora
    m += [B((1, 13, 11), (7, 13.6, 14), AMARILLO)]                                               # casquillos
    m += [B((5, 6, 0.6), (11, 11, 1), AMARILLO), B((7.5, 7, 0.5), (8.5, 10, 0.6), NEGRO)]        # letrero de peligro
    m += manchas(0, 16, 13, 1, 15, (70, 60, 50), 6, 10)
    m += Q([B((12.5, 16, 9.5), (15, 16.4, 12), (255, 160, 40), 'roto')], 1)
    return m

MESAS = [
    ('Mesa de trabajo', 'Lo básico: palos, antorchas, cofres, puertas', mesa_trabajo),
    ('Banco de carpintero', 'Muebles, cercas, escaleras, letreros (2 bloques)', carpintero),
    ('Fragua y yunque', 'Hierro, acero, diamante y netherita (2 bloques)', fragua),
    ('Soldadura', 'Piezas de vehículos, rejas y refuerzos', soldadura),
    ('Taller mecánico', 'Motores, llantas y gasolina (2 bloques)', taller),
    ('Cocina', 'Comida elaborada', cocina),
    ('Costura', 'Ropa, mochilas y equipo de tela', costura),
    ('Medicina', 'Vendas y medicinas', medicina),
    ('Banco de electrónica', 'Redstone y circuitos', electronica),
    ('Banco de munición', 'Explosivos y munición', municion),
]

if __name__ == '__main__':
    from mejoras_en_mesa import COLOCACION, cajas
    sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
    from mejoras import MEJORAS
    ids = ['mesa_trabajo', 'banco_carpintero', 'fragua', 'soldadura', 'taller_mecanico', 'cocina', 'costura', 'medicina',
           'banco_electronica', 'banco_municion']
    datos = []
    for (t, d, f), mid in zip(MESAS, ids):
        noms = [n for _, n, _ in MEJORAS[t if t in MEJORAS else list(MEJORAS)[ids.index(mid)]]]
        datos.append({'t': t, 'd': d, 'p': f(), 'mej': [{'t': noms[j], 'p': cajas(mid, j)} for j in range(3)]})
    plantilla = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'plantilla.html'), encoding='utf-8').read()
    out = sys.argv[1] if len(sys.argv) > 1 else 'mesas.html'
    open(out, 'w', encoding='utf-8').write(plantilla.replace('/*DATOS*/', json.dumps(datos, separators=(',', ':'))))
    print(out, sum(len(x['p']) for x in datos), 'cajas')

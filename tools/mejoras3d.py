"""Mejoras de las mesas en 3D: cajas en píxeles (cubo 0..16), frente hacia -z.
Sirven para el modelo del objeto (ícono 3D en el inventario) y, después, para verlas puestas en la mesa.
Uso:
  python3 tools/mejoras3d.py vista salida.html   -> vista 3D (plantilla de tools/mesas_vista)
  python3 tools/mejoras3d.py modelos             -> models/item/mejora_<id>.json + textures/item/mejoras/paleta.png
"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mejoras import MEJORAS

A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'imcraftprof')


def B(a, b, c, k='base'):
    return {'a': [round(v, 2) for v in a], 'b': [round(v, 2) for v in b], 'c': '#%02x%02x%02x' % c, 'k': k}


FE, FE_O, FE_C = (170, 174, 180), (96, 100, 106), (215, 218, 222)
MAD, MAD_O = (176, 132, 80), (110, 76, 42)
ROJO, ROJO_O, AMAR, NAR = (200, 40, 36), (140, 26, 24), (240, 200, 50), (240, 130, 40)
AZUL, VERDE, BLANCO, NEGRO = (60, 110, 200), (70, 160, 80), (238, 238, 234), (40, 40, 44)


def oscuro(c, f=0.7):
    return tuple(int(v * f) for v in c)


def claro(c, f=1.25):
    return tuple(min(255, int(v * f)) for v in c)


def tornillos(pts, z, col=FE_C):
    """Cabecitas de tornillo en la cara de enfrente (z = frente)."""
    return [B((x - 0.35, y - 0.35, z - 0.25), (x + 0.35, y + 0.35, z), col) for x, y in pts]


def rejilla(x0, x1, y0, y1, z, n, col=NEGRO):
    """Ranuras de ventilación horizontales en una cara de enfrente."""
    out, paso = [], (y1 - y0) / n
    for i in range(n):
        y = y0 + i * paso
        out.append(B((x0, y, z - 0.2), (x1, y + paso * 0.45, z), col))
    return out


def perilla(x, y, z, col=NEGRO, marca=BLANCO):
    return [B((x - 0.8, y - 0.8, z - 0.6), (x + 0.8, y + 0.8, z), col), B((x - 0.15, y + 0.1, z - 0.7), (x + 0.15, y + 0.7, z - 0.6), marca)]


def caja_con_bordes(a, b, col, borde=None):
    """Caja con bisel: orillas de arriba y abajo un poco más oscuras."""
    borde = borde or oscuro(col, 0.78)
    x0, y0, z0 = a; x1, y1, z1 = b
    return [B(a, b, col), B((x0 - 0.15, y1 - 0.6, z0 - 0.15), (x1 + 0.15, y1, z1 + 0.15), borde),
            B((x0 - 0.15, y0, z0 - 0.15), (x1 + 0.15, y0 + 0.6, z1 + 0.15), borde)]


def extintor(col=ROJO):
    return [B((5, 0, 6), (11, 0.6, 10), oscuro(col)), B((5, 0.6, 6), (11, 10, 10), col), B((5.5, 10, 6.5), (10.5, 11, 9.5), oscuro(col, 0.85)),
            B((5.6, 3.5, 5.8), (10.4, 7.5, 6), BLANCO), B((6.2, 4.2, 5.7), (9.8, 4.8, 5.8), ROJO), B((6.2, 5.6, 5.7), (8.8, 6.0, 5.8), NEGRO),
            B((6.2, 6.6, 5.7), (9.2, 7.0, 5.8), NEGRO),
            B((7, 11, 7), (9, 12.5, 9), FE_C), B((7.5, 12.5, 7.5), (8.5, 13, 8.5), (60, 200, 80)),       # válvula y manómetro
            B((6, 13, 7.5), (11, 13.6, 8.5), NEGRO), B((5.5, 12.4, 7.6), (6.2, 13.2, 8.4), NEGRO),     # palanca
            B((10.5, 8, 7.5), (11.5, 12.5, 8.5), NEGRO), B((10.8, 1, 7.6), (11.4, 8, 8.4), NEGRO),     # manguera
            B((10.2, 0.6, 7.2), (12.2, 1.4, 8.8), NEGRO)]                                              # boquilla


def extractor(col=FE, tubo=FE_O):
    m = [B((2, 5.4, 2), (14, 6, 14), oscuro(col, 0.6))]                                                 # boca
    m += caja_con_bordes((2, 6, 2), (14, 8, 14), col)
    m += [B((3.5, 8, 3.5), (12.5, 10, 12.5), claro(col, 1.08)), B((5, 10, 5), (11, 11.5, 11), col)]
    m += [B((6, 11.5, 6), (10, 16, 10), tubo), B((5.6, 13, 5.6), (10.4, 13.6, 10.4), oscuro(tubo))]     # tubo con abrazadera
    m += rejilla(3, 13, 6.2, 7.8, 2, 3, oscuro(col, 0.55))
    m += [B((11.5, 6.4, 1.6), (13, 7.6, 2), (60, 220, 90), 'luz')]                                     # foquito de encendido
    m += tornillos([(3, 7), (13, 7)], 2)
    return m


def lampara(foco=AMAR):
    return [B((4, 0, 5), (10, 0.8, 11), NEGRO), B((4.5, 0.8, 5.5), (9.5, 1.3, 10.5), oscuro(NEGRO, 1.5)),
            B((6.6, 1.3, 7.6), (7.4, 7.5, 8.4), FE_O), B((6.3, 7.3, 7.3), (7.7, 8.7, 8.7), NEGRO),            # articulación
            B((7.4, 7.6, 7.6), (11.5, 8.4, 8.4), FE_O), B((11, 7.2, 7.2), (12, 8.8, 8.8), NEGRO),
            B((10, 5.5, 5.5), (15, 9.5, 10.5), FE_O), B((10.5, 9.5, 6.5), (14.5, 10.2, 9.5), oscuro(FE_O)),   # pantalla
            B((10.6, 5.3, 6), (14.4, 5.5, 10), foco, 'luz'), B((6, 1.3, 9.6), (8, 2.2, 10.4), ROJO)]          # foco y apagador


def bascula(plato=FE):
    m = caja_con_bordes((2, 0, 3), (14, 3, 13), FE_C)
    m += [B((4, 0.9, 2.8), (10, 2.4, 3), (40, 60, 50)), B((4.4, 1.2, 2.7), (9.6, 2.1, 2.8), (120, 230, 150), 'luz')]
    m += [B((10.8, 1.1, 2.7), (11.8, 2.1, 3), ROJO), B((12.3, 1.1, 2.7), (13.3, 2.1, 3), (60, 160, 80))]   # botones
    m += [B((7, 3, 7), (9, 3.5, 9), NEGRO), B((3, 3.5, 4), (13, 4.2, 12), plato), B((3.3, 4.2, 4.3), (12.7, 4.4, 11.7), claro(plato, 1.1))]
    m += [B((2.2, -0.01, 3.2), (3.2, 0.4, 4.2), NEGRO), B((12.8, -0.01, 3.2), (13.8, 0.4, 4.2), NEGRO)]
    return m


def tornillo_banco():
    m = [B((2, 0, 4), (14, 1.2, 12), FE_O), B((2.5, 1.2, 4.5), (13.5, 2, 11.5), oscuro(FE_O, 0.85))]   # base giratoria
    m += tornillos([(3, 0.6), (13, 0.6)], 4)
    m += [B((2, 2, 6), (6, 8, 10), FE_O), B((10, 2, 6), (14, 8, 10), FE_O)]                            # quijadas
    m += [B((5.6, 6, 6.2), (6, 9, 9.8), (60, 60, 64)), B((10, 6, 6.2), (10.4, 9, 9.8), (60, 60, 64))]  # placas estriadas
    for y in (6.5, 7.3, 8.1):
        m += [B((5.55, y, 6.2), (5.6, y + 0.3, 9.8), FE_C), B((10.4, y, 6.2), (10.45, y + 0.3, 9.8), FE_C)]
    m += [B((1, 4.5, 7.5), (15, 5.5, 8.5), FE_C), B((0, 2.8, 7.6), (1, 7.2, 8.4), NEGRO),              # husillo y maneral
          B((-0.6, 2.4, 7.3), (0.4, 3.2, 8.7), NEGRO), B((-0.6, 6.8, 7.3), (0.4, 7.6, 8.7), NEGRO)]
    m += [B((6.2, 7, 7), (9.8, 8, 9), MAD), B((6.2, 8, 7), (7.5, 8.6, 9), oscuro(MAD))]                 # pieza de madera sujeta
    return m


def juego_herramientas():
    m = caja_con_bordes((1, 0, 4), (15, 7, 12), ROJO, ROJO_O)
    m += [B((1, 3.4, 3.8), (15, 3.7, 4), ROJO_O)]                                                      # línea de la tapa
    m += [B((6, 3.8, 3.7), (10, 5.2, 4), FE_C), B((7.5, 4.1, 3.6), (8.5, 4.9, 3.7), NEGRO)]            # broche
    m += [B((4.5, 7, 7.5), (5.5, 9.5, 8.5), NEGRO), B((10.5, 7, 7.5), (11.5, 9.5, 8.5), NEGRO), B((4.5, 9.5, 7.5), (11.5, 10.5, 8.5), NEGRO)]
    m += [B((1.5, 0.5, 3.8), (2.5, 2.5, 4), FE_C), B((13.5, 0.5, 3.8), (14.5, 2.5, 4), FE_C)]          # esquineros
    m += [B((2, 7, 5), (6, 7.5, 6), FE_C), B((9, 7, 10), (14, 7.4, 11), MAD)]                         # llave y desarmador encima
    return m


def guarda_sierra():
    m = [B((2, 0, 4), (14, 1.5, 12), FE_O), B((3, 1.5, 5), (13, 2, 11), oscuro(FE_O, 0.85))]
    m += [B((7.7, 2, 3), (8.3, 10, 13), FE_C)]
    for z in (3.5, 5.5, 7.5, 9.5, 11.5):
        m.append(B((7.6, 9.6, z), (8.4, 10.4, z + 0.8), FE))                                            # dientes
    m += [B((6.5, 9, 2.5), (9.5, 12, 13.5), AMAR), B((6.5, 12, 4), (9.5, 12.5, 12), oscuro(AMAR, 0.85)),
          B((6.5, 6, 2), (9.5, 9.5, 3), AMAR), B((6.5, 2, 12.5), (9.5, 9, 13.5), AMAR)]
    m += [B((6.3, 9.5, 2.3), (6.5, 11.5, 13.6), (40, 40, 40)), B((9.5, 9.5, 2.3), (9.7, 11.5, 13.6), (40, 40, 40))]  # franjas
    m += tornillos([(8, 10.5)], 2.5, NEGRO) + [B((6.8, 7, 1.7), (9.2, 8.2, 2), ROJO)]                    # letrero
    return m


def sierra_electrica():
    m = caja_con_bordes((1, 3, 5), (10, 10, 11), AZUL)
    m += rejilla(2, 6, 4, 9, 4.8, 4, oscuro(AZUL, 0.5))
    m += [B((2, 0, 6), (6, 3, 10), NEGRO), B((2.5, 0.5, 5.8), (5.5, 2.5, 6), (70, 70, 74))]           # mango con gatillo
    m += [B((3.5, 1.8, 5.6), (4.5, 2.6, 5.8), ROJO)]
    m += [B((9.6, 1, 7.7), (10.4, 13, 8.3), FE_C), B((9.5, 6.2, 7.2), (10.5, 7.8, 8.8), NEGRO)]          # disco y eje
    for y in (1.5, 4, 9.5, 12):
        m.append(B((9.5, y, 7.6), (10.5, y + 0.6, 8.4), FE))
    m += [B((8.5, 8.5, 6), (11.5, 13.5, 10), (60, 60, 66)), B((7, 10, 5), (9, 11, 11), NEGRO)]          # guarda y mango de arriba
    return m


def crisol():
    m = [B((3, 0, 3), (13, 1, 13), (90, 90, 96)), B((2.6, 1, 2.6), (13.4, 9, 13.4), (120, 120, 128)),
         B((2.2, 9, 2.2), (13.8, 10, 13.8), (140, 140, 148))]
    m += [B((2.4, 3, 2.4), (13.6, 3.5, 13.6), (90, 90, 96)), B((2.4, 6, 2.4), (13.6, 6.5, 13.6), (90, 90, 96))]   # aros
    m += [B((3.5, 9.4, 3.5), (12.5, 9.9, 12.5), NAR, 'luz'), B((5, 9.9, 5), (8, 10.2, 7), (255, 220, 120), 'luz')]
    m += [B((1, 7.5, 7.2), (2.6, 8.5, 8.8), FE_O), B((13.4, 7.5, 7.2), (15, 8.5, 8.8), FE_O)]           # asas
    m += [B((7.2, 9, 1.6), (8.8, 9.8, 2.2), (140, 140, 148))]                                            # pico
    return m


def fuelle():
    m = [B((1, 2, 4), (9, 3, 12), MAD_O), B((1, 7, 4), (9, 8, 12), MAD_O)]
    for i, y in enumerate((3, 4, 5, 6)):
        inset = 0.5 if i % 2 == 0 else 0
        m.append(B((1.5 + inset, y, 4.5 + inset), (8.5 - inset, y + 1, 11.5 - inset), (150, 90, 60) if i % 2 else (125, 72, 48)))
    m += tornillos([(2, 7.5), (8, 7.5), (2, 2.5), (8, 2.5)], 4, FE_O)
    m += [B((9, 4.2, 7), (14, 5.8, 9), FE_O), B((14, 4.5, 7.3), (15.5, 5.5, 8.7), oscuro(FE_O))]         # tobera
    m += [B((-1, 7.4, 7.2), (1, 8, 8.8), MAD), B((-1, 2, 7.2), (1, 2.6, 8.8), MAD), B((-1.5, 2, 7.2), (-1, 8, 8.8), MAD)]  # manijas
    return m


def soldadora_inversora():
    m = caja_con_bordes((2, 0.8, 4), (14, 9, 12), AZUL)
    m += [B((2.5, 0, 4.5), (4, 0.8, 6), NEGRO), B((12, 0, 4.5), (13.5, 0.8, 6), NEGRO),
          B((2.5, 0, 10), (4, 0.8, 11.5), NEGRO), B((12, 0, 10), (13.5, 0.8, 11.5), NEGRO)]             # patitas
    m += [B((3, 4.5, 3.8), (9, 8.2, 4), (30, 40, 55)), B((3.5, 5, 3.7), (8.5, 7.6, 3.8), (120, 255, 160), 'luz')]
    m += [B((4, 6, 3.6), (5.5, 7, 3.7), (30, 80, 40)), B((6, 6, 3.6), (7.5, 7, 3.7), (30, 80, 40))]      # números
    m += perilla(11, 6.5, 4) + perilla(11, 3, 4, (60, 60, 60))
    m += [B((3.2, 1.6, 3.6), (4.8, 3.2, 4), NEGRO), B((5.6, 1.6, 3.6), (7.2, 3.2, 4), ROJO)]             # conectores
    m += rejilla(9, 13, 1.5, 8.5, 12.2, 6, oscuro(AZUL, 0.5))                                             # ventilación atrás
    m += [B((4, 9, 7.5), (12, 10, 8.5), NEGRO), B((4, 9, 7.5), (5, 11, 8.5), NEGRO), B((11, 9, 7.5), (12, 11, 8.5), NEGRO),
          B((4, 10.4, 7.5), (12, 11, 8.5), NEGRO)]                                                      # asa
    return m


def mesa_sujecion():
    m = caja_con_bordes((1, 6, 2), (15, 8, 14), FE_O)
    for x in (3, 6, 9, 12):
        m.append(B((x, 7.9, 2), (x + 0.6, 8.05, 14), NEGRO))                                            # ranuras en T
    for x, z in ((2, 3), (13, 3), (2, 12), (13, 12)):
        m.append(B((x, 0, z), (x + 1, 6, z + 1), NEGRO))
    m += [B((2, 2, 3), (14, 2.6, 4), NEGRO), B((2, 2, 12), (14, 2.6, 13), NEGRO)]                       # travesaños
    m += [B((6, 8, 6), (10, 13, 10), FE_C), B((4, 12, 7), (12, 13, 9), FE_C), B((7.5, 13, 7.5), (8.5, 15, 8.5), NEGRO),
          B((6.5, 15, 7.5), (9.5, 15.6, 8.5), ROJO)]                                                    # prensa con perilla
    m += [B((2, 8, 9), (5, 8.6, 13), (120, 124, 130))]                                                  # placa a soldar
    return m


def gato_hidraulico():
    m = caja_con_bordes((1, 0.5, 4), (15, 3, 12), ROJO, ROJO_O)
    m += [B((1.5, 0, 4.5), (3, 0.5, 6), NEGRO), B((13, 0, 4.5), (14.5, 0.5, 6), NEGRO),
          B((1.5, 0, 10), (3, 0.5, 11.5), NEGRO), B((13, 0, 10), (14.5, 0.5, 11.5), NEGRO)]             # ruedas
    m += [B((5, 3, 6), (9, 9.5, 10), FE_C), B((4.6, 6, 5.6), (9.4, 6.6, 10.4), FE_O),
          B((4, 9.5, 5), (10, 10.5, 11), FE_O), B((4.5, 10.5, 5.5), (9.5, 10.8, 10.5), NEGRO)]          # pistón y copa
    m += [B((10, 2.4, 7.5), (16, 3, 8.5), NEGRO), B((15.4, 2.2, 7.3), (16.2, 3.2, 8.7), NEGRO)]        # palanca
    m += [B((10.5, 1.2, 3.8), (13.5, 2.4, 4), BLANCO), B((11, 1.5, 3.7), (13, 2, 3.8), ROJO)]           # etiqueta
    return m


def compresor():
    m = [B((1, 2, 4), (13, 9, 12), ROJO), B((0.8, 3, 3.8), (13.2, 3.4, 12.2), ROJO_O), B((0.8, 7.6, 3.8), (13.2, 8, 12.2), ROJO_O)]
    m += [B((0.5, 2.5, 5), (1, 8.5, 11), ROJO_O), B((13, 2.5, 5), (13.5, 8.5, 11), ROJO_O)]              # tapas del tanque
    m += [B((2, 0, 3), (5, 2, 5), NEGRO), B((9, 0, 3), (12, 2, 5), NEGRO), B((2.5, 0, 11), (4.5, 2, 13), NEGRO)]  # ruedas y pata
    m += [B((3, 9, 5), (9, 12, 11), (60, 60, 66))] + rejilla(3.5, 8.5, 9.4, 11.6, 4.8, 4, NEGRO)          # motor
    m += [B((9, 9, 6), (13, 13, 10), FE_C), B((10, 10, 5.8), (12, 12, 6), BLANCO), B((10.9, 11, 5.7), (11.1, 11.8, 5.8), ROJO)]
    m += [B((13, 10.5, 7.5), (15, 11.3, 8.3), FE_O), B((14.5, 4, 7.5), (15.3, 11.3, 8.3), (40, 40, 44))]   # manguera
    return m


def olla_expres():
    m = [B((3, 0, 3), (13, 0.5, 13), FE_O), B((2.8, 0.5, 2.8), (13.2, 8, 13.2), FE_C), B((2.6, 4, 2.6), (13.4, 4.4, 13.4), FE)]
    m += [B((2, 8, 2), (14, 9, 14), FE_O), B((3, 9, 3), (13, 9.6, 13), FE)]                               # tapa
    m += [B((7, 9.6, 7), (9, 11.5, 9), NEGRO), B((7.6, 11.5, 7.6), (8.4, 12.5, 8.4), NEGRO)]              # válvula
    m += [B((7.7, 12.5, 7.7), (8.3, 15, 8.3), (230, 230, 230), 'luz'), B((7.2, 14, 7.2), (8.8, 14.6, 8.8), (240, 240, 240), 'luz')]
    m += [B((13, 7.5, 7), (16, 8.5, 9), NEGRO), B((0, 7.5, 7), (3, 8.5, 9), NEGRO)]                       # mangos
    m += [B((9.5, 9.6, 4), (11, 10.3, 5.5), (220, 60, 50))]                                              # seguro rojo
    return m


def juego_agujas():
    m = caja_con_bordes((2, 0, 4), (14, 4, 12), ROJO, ROJO_O)
    m += [B((2.5, 4, 4.5), (13.5, 4.4, 11.5), (230, 210, 200))]                                          # alfiletero
    for i, x in enumerate((4, 6.5, 9, 11.5)):
        h = 11 + (i % 2) * 1.5
        m += [B((x, 4, 7.6), (x + 0.5, h, 8.1), FE_C), B((x - 0.1, h - 1, 7.5), (x + 0.6, h - 0.6, 8.2), NEGRO)]   # agujas con ojo
    m += [B((4, 4.4, 5), (5, 5.4, 6), (60, 120, 200)), B((10, 4.4, 9.5), (11, 5.4, 10.5), AMAR)]        # alfileres de colores
    return m


def carrete_grande():
    m = [B((3, 0, 3), (13, 1.5, 13), MAD), B((3, 12.5, 3), (13, 14, 13), MAD)]
    m += [B((3.5, 0.2, 2.8), (12.5, 1.3, 3), oscuro(MAD)), B((3.5, 12.7, 2.8), (12.5, 13.8, 3), oscuro(MAD))]
    m += [B((5, 1.5, 5), (11, 12.5, 11), AZUL)]
    for y in range(2, 12, 2):
        m.append(B((4.9, y, 4.9), (11.1, y + 0.5, 11.1), oscuro(AZUL, 0.75)))                          # vueltas de hilo
    m += [B((7, 14, 7), (9, 14.5, 9), oscuro(MAD)), B((10.5, 6, 4.6), (11, 9, 5), AZUL)]                 # hilo suelto
    return m


def maquina_coser():
    m = [B((1, 0, 4), (15, 1.5, 12), MAD_O), B((1.3, 1.5, 4.3), (14.7, 2, 11.7), MAD)]
    m += caja_con_bordes((2, 2, 5), (5, 11, 11), BLANCO, (200, 200, 196))
    m += caja_con_bordes((2, 9, 5), (13, 12, 11), BLANCO, (200, 200, 196))
    m += [B((10.5, 4.5, 7.6), (11.5, 9, 8.4), FE_O), B((10.8, 2.8, 7.8), (11.2, 4.5, 8.2), FE_C),       # barra y aguja
          B((9.5, 2, 6.5), (12.5, 2.3, 9.5), FE)]                                                       # placa
    m += [B((13, 8, 6), (15, 13, 10), NEGRO), B((14.9, 10, 7.5), (15.6, 11, 8.5), FE_C)]                # volante
    m += [B((6, 12, 7.5), (7, 14, 8.5), FE_C), B((5.5, 14, 7), (7.5, 15, 9), ROJO)]                      # carrete arriba
    m += [B((3, 10, 4.8), (9, 10.8, 5), (200, 160, 60))]                                                 # franja dorada
    return m


def autoclave():
    m = caja_con_bordes((1, 0.6, 2), (15, 11, 14), FE_C)
    m += [B((1.5, 0, 2.5), (3, 0.6, 4), NEGRO), B((13, 0, 2.5), (14.5, 0.6, 4), NEGRO)]
    m += [B((3.5, 1.8, 1.6), (12.5, 9.8, 2), FE), B((4, 2.3, 1.5), (12, 9.3, 1.6), FE_O)]                 # puerta
    m += [B((6, 4, 1.4), (10, 7.5, 1.5), (120, 200, 230)), B((6.3, 6.5, 1.35), (7.3, 7.2, 1.4), BLANCO)]  # ventanita
    m += [B((11, 5, 1.2), (12.4, 6.4, 1.5), NEGRO), B((12.4, 5.4, 1.2), (14, 6, 1.5), NEGRO)]             # manija
    m += [B((12.2, 8.4, 1.6), (14, 10.2, 2), (40, 40, 44)), B((12.5, 8.8, 1.5), (13.7, 9.8, 1.6), (255, 80, 60), 'luz')]
    m += rejilla(2, 14, 11, 11, 14, 1) + [B((5, 11, 5), (11, 11.4, 11), FE_O)]
    return m


def lupa_luz():
    m = [B((4, 0, 5), (10, 0.8, 11), NEGRO), B((5, 0.8, 6), (9, 1.4, 10), (60, 60, 64)),
         B((6.6, 1.4, 7.6), (7.4, 6, 8.4), FE_O), B((6.3, 5.8, 7.3), (7.7, 7.2, 8.7), NEGRO), B((6.6, 7, 7.6), (7.4, 9, 8.4), FE_O)]
    m += [B((3, 9, 7), (13, 10, 9), NEGRO), B((3, 13, 7), (13, 14, 9), NEGRO), B((3, 10, 7), (4, 13, 9), NEGRO),
          B((12, 10, 7), (13, 13, 9), NEGRO)]                                                          # aro
    m += [B((4, 10, 7.6), (12, 13, 8.4), (190, 225, 240), 'luz')]                                       # lente con luz
    m += [B((4, 13.6, 6.8), (12, 14.2, 7), (255, 250, 220), 'luz'), B((8, 1.4, 9.6), (9, 2, 10.4), ROJO)]
    return m


def multimetro():
    m = [B((3, 0, 6), (13, 14, 9), AMAR), B((3.6, 0.6, 5.8), (12.4, 13.4, 6), NEGRO)]                    # funda y frente
    m += [B((4.6, 9, 5.7), (11.4, 12.4, 5.8), (40, 60, 50)), B((5, 9.4, 5.6), (11, 12, 5.7), (180, 230, 190), 'luz')]
    m += [B((5.6, 10.2, 5.55), (6.6, 11.2, 5.6), (30, 60, 40)), B((7.2, 10.2, 5.55), (8.2, 11.2, 5.6), (30, 60, 40)),
          B((8.8, 10.2, 5.55), (9.8, 11.2, 5.6), (30, 60, 40))]                                        # dígitos
    m += [B((6, 4, 5.5), (10, 8, 5.8), (70, 70, 74)), B((7.7, 6, 5.3), (8.3, 7.8, 5.5), BLANCO)]          # selector
    m += [B((4.5, 1.2, 5.6), (5.5, 2.2, 5.8), ROJO), B((7.5, 1.2, 5.6), (8.5, 2.2, 5.8), NEGRO), B((10.5, 1.2, 5.6), (11.5, 2.2, 5.8), NEGRO)]
    m += [B((1, 0, 7), (3, 0.8, 8), ROJO), B((13, 0, 7), (15, 0.8, 8), NEGRO), B((0.5, 0, 7.2), (1, 0.6, 7.8), FE_C),
          B((15, 0, 7.2), (15.5, 0.6, 7.8), FE_C)]                                                      # puntas
    return m


def pared_antiexplosion():
    VERD = (110, 120, 90)
    m = caja_con_bordes((1, 0, 6), (15, 15, 9), VERD)
    m += [B((1, 7, 5.8), (15, 8, 6), oscuro(VERD)), B((7.5, 0, 5.8), (8.5, 15, 6), oscuro(VERD))]        # refuerzos en cruz
    m += tornillos([(2, 1), (2, 14), (14, 1), (14, 14), (2, 7.5), (14, 7.5), (8, 1), (8, 14)], 5.8, FE_C)
    m += [B((3, 10, 5.6), (6.5, 13, 5.8), AMAR), B((4.4, 10.8, 5.5), (5.1, 12.4, 5.6), NEGRO)]            # letrero de peligro
    m += [B((9.5, 2, 5.6), (13.5, 5, 5.8), (90, 95, 75))] + rejilla(9.8, 13.2, 2.3, 4.7, 5.6, 3, oscuro(VERD, 0.6))
    m += [B((0, 0, 5), (1.5, 1, 10), FE_O), B((14.5, 0, 5), (16, 1, 10), FE_O)]                           # patas
    return m


def prensa_progresiva():
    m = caja_con_bordes((2, 0, 3), (14, 2, 13), FE_O)
    m += [B((6, 2, 6), (10, 14, 10), FE), B((5.6, 13.6, 5.6), (10.4, 14.4, 10.4), FE_O)]                  # columna
    m += [B((3, 6, 4), (13, 9, 12), FE_O), B((3.3, 9, 4.3), (12.7, 9.4, 11.7), FE)]                       # torreta
    for x in (4, 6, 8, 10, 12):
        m += [B((x - 0.5, 5, 4.5), (x + 0.5, 6, 5.5), NEGRO), B((x - 0.5, 9.4, 4.5), (x + 0.5, 10.3, 5.5), AMAR)]   # dados y casquillos
    m += [B((10, 13, 7.5), (16, 14, 8.5), NEGRO), B((15.4, 12.6, 7.3), (16.4, 14.4, 8.7), ROJO)]           # palanca con bola
    m += [B((2.5, 2, 3.5), (5.5, 4.5, 6.5), (180, 180, 186)), B((3, 4.5, 4), (5, 5, 6), ROJO)]             # tolva de pólvora
    return m


def tanque(x, z, col, alto=13):
    return [B((x, 0, z), (x + 4, alto, z + 4), col), B((x + 0.5, alto, z + 0.5), (x + 3.5, alto + 1, z + 3.5), oscuro(col)),
            B((x + 1.3, alto + 1, z + 1.3), (x + 2.7, alto + 2.5, z + 2.7), FE_O), B((x + 0.8, alto + 2.5, z + 1.6), (x + 3.2, alto + 3, z + 2.4), NEGRO),
            B((x - 0.1, 4, z - 0.1), (x + 4.1, 4.6, z + 4.1), oscuro(col, 0.8))]


def equipo_oxiacetileno():
    m = [B((1, 0, 3), (13, 1, 13), FE_O), B((1, 1, 12), (13, 9, 13), FE_O)]                 # carrito
    m += tanque(2, 5, (60, 130, 70)) + tanque(8, 5, (170, 40, 36))
    m += [B((0, 0, 4), (1, 2, 6), NEGRO), B((0, 0, 10), (1, 2, 12), NEGRO)]                 # ruedas
    m += [B((4, 15.5, 6.6), (12, 16, 7.4), NEGRO), B((12, 13, 6.6), (12.6, 16, 7.4), NEGRO),
          B((12.6, 13, 6.4), (15, 13.6, 7.6), FE_C), B((15, 13.1, 6.7), (15.6, 13.5, 7.3), AMAR, 'luz')]   # mangueras y soplete
    return m


def quemador_gas():
    m = tanque(1, 6, (220, 220, 220), 11)
    m += [B((5, 10.5, 7.6), (10, 11, 8.4), NEGRO), B((9.6, 2, 7.6), (10.4, 11, 8.4), NEGRO)]        # manguera
    m += caja_con_bordes((8, 0, 5), (15, 3, 11), FE_O)
    m += [B((9, 3, 6), (14, 3.3, 10), NEGRO)] + [B((9.5 + i * 1.2, 3.3, 7.5), (10.1 + i * 1.2, 4.4, 8.5), (90, 150, 255), 'luz') for i in range(4)]
    m += perilla(11.5, 1.5, 5)
    return m


FORMAS = {
    'tornillo_banco': tornillo_banco, 'juego_herramientas': juego_herramientas, 'lampara_trabajo': lampara,
    'guarda_sierra': guarda_sierra, 'extractor_aserrin': lambda: extractor((200, 180, 120)), 'sierra_electrica': sierra_electrica,
    'crisol': crisol, 'fuelle': fuelle, 'campana': lambda: extractor((70, 64, 60), (50, 46, 44)),
    'soldadora_inversora': soldadora_inversora, 'equipo_oxiacetileno': equipo_oxiacetileno, 'quemador_gas': quemador_gas, 'extractor_humo': extractor, 'mesa_sujecion': mesa_sujecion,
    'gato_hidraulico': gato_hidraulico, 'compresor': compresor, 'extintor': extintor,
    'campana_cocina': lambda: extractor(BLANCO, FE_C), 'extintor_cocina': extintor, 'olla_expres': olla_expres,
    'juego_agujas': juego_agujas, 'carrete_grande': carrete_grande, 'maquina_coser': maquina_coser,
    'autoclave': autoclave, 'lampara_quirurgica': lambda: lampara((200, 240, 255)), 'bascula_precision': bascula,
    'lupa_luz': lupa_luz, 'multimetro': multimetro, 'extractor_humo_elec': lambda: extractor((60, 120, 80), (40, 90, 60)),
    'pared_antiexplosion': pared_antiexplosion, 'bascula_polvora': lambda: bascula((120, 120, 110)),
    'prensa_progresiva': prensa_progresiva,
}


def hexrgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def modelos():
    from PIL import Image
    colores = {}
    for f in FORMAS.values():
        for b in f(): colores.setdefault(hexrgb(b['c']), len(colores))
    pal = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for c, n in colores.items(): pal.putpixel((n % 16, n // 16), (*c, 255))
    d = os.path.join(A, 'textures', 'item', 'mejoras'); os.makedirs(d, exist_ok=True)
    pal.save(os.path.join(d, 'paleta.png'))
    tex = 'imcraftprof:item/mejoras/paleta'
    for mid, f in FORMAS.items():
        elems = []
        for b in f():
            n = colores[hexrgb(b['c'])]
            u, v = n % 16, n // 16
            cara = {'uv': [u + 0.25, v + 0.25, u + 0.75, v + 0.75], 'texture': '#p'}
            if b['k'] == 'luz': cara['forge_data'] = {'block_light': 15, 'sky_light': 15}
            to = [max(b['b'][k], b['a'][k] + 0.01) for k in range(3)]
            elems.append({'from': b['a'], 'to': to, 'faces': {x: dict(cara) for x in ('north', 'south', 'east', 'west', 'up', 'down')}})
        m = {'textures': {'p': tex, 'particle': tex}, 'elements': elems, 'display': {
            'gui': {'rotation': [25, 200, 0], 'translation': [0, 0, 0], 'scale': [0.7, 0.7, 0.7]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.35, 0.35, 0.35]},
            'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [0.6, 0.6, 0.6]},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
            'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]}}}
        with open(os.path.join(A, 'models', 'item', 'mejora_' + mid + '.json'), 'w', encoding='utf-8') as fh:
            json.dump(m, fh, indent=1)
    print(len(FORMAS), 'modelos,', len(colores), 'colores')


def vista(salida):
    datos = []
    for mesa, mej in MEJORAS.items():
        for mid, nom, efe in mej:
            datos.append({'t': f'{mesa}: {nom}', 'd': efe, 'p': FORMAS[mid]()})
    plantilla = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'mesas_vista', 'plantilla.html'), encoding='utf-8').read()
    plantilla = plantilla.replace('Mesas de trabajo en 3D', 'Mejoras de las mesas en 3D').replace('<h1>Mesas de trabajo</h1>', '<h1>Mejoras</h1>')
    plantilla = plantilla.replace('cam.position.set(-40,44,-74)', 'cam.position.set(-20,22,-36)').replace('ctl.target.set(0,11,0)', 'ctl.target.set(0,6,0)')
    # sin control de suciedad
    plantilla = plantilla.replace('<label id="suc">', '<label id="suc" style="display:none">')
    plantilla = plantilla.replace('grupo.position.set(-Math.round((mn[0]+mx[0])/32)*16,0,-8);', 'grupo.position.set(-(mn[0]+mx[0])/2,0,-(mn[2]+mx[2])/2);')
    plantilla = plantilla.replace('new THREE.GridHelper(96,6,', 'new THREE.GridHelper(48,3,')
    plantilla = plantilla.replace('<br><span id="estado"></span>', '<span id="estado" style="display:none"></span>')
    plantilla = plantilla.replace('cada cuadro del piso = 1 bloque', 'cada cuadro del piso = 1 bloque (las mejoras van encima o al lado de la mesa)')
    open(salida, 'w', encoding='utf-8').write(plantilla.replace('/*DATOS*/', json.dumps(datos, separators=(',', ':'))))
    print(salida)


if __name__ == '__main__':
    if sys.argv[1] == 'vista': vista(sys.argv[2])
    else: modelos()

"""Lotes 2, 3 y 4 de gráficos (5.11) en 3D realista con relieve (núcleo: tools/real3d_core.py).
Lote 2: objetos de comida (latas y frascos por grupo de comida y estado, abrelatas, báscula, brújula de sal, roca molida,
        composta, comida echada a perder, revista y librito de conservas).
Lote 3: bloques (roca salina pobre/media/rica, secadero, ahumador apagado/prendido, compostera por nivel).
Lote 4: mejoras de las demás mesas en estilo realista y su versión rota; ícono de peso de «Mi personaje».
Uso:
  python3 tools/lotes234_3d.py vista salida.html
"""
import math, os, random, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image, ImageDraw
from real3d_core import caja as C, girar, vista_html

GRUPOS = ['carne', 'pescado', 'guiso', 'fruta', 'verdura', 'pan', 'otro']
N_GRUPO = {'carne': 'carne', 'pescado': 'pescado', 'guiso': 'guiso', 'fruta': 'fruta', 'verdura': 'verdura', 'pan': 'pan y dulce', 'otro': 'otro'}
Z45 = ('z', -45, (8, 8, 8))


def redondo_y(cx, cz, r, y0, y1, m, ancho=0.52):
    """Cilindro de pie sin giros: cuadrado con esquinas recortadas y dos franjas en cruz (ancho = media franja / r)."""
    k, a = r * 0.8, r * ancho
    return [C((cx - k, y0, cz - k), (cx + k, y1, cz + k), m), C((cx - r, y0, cz - a), (cx + r, y1, cz + a), m),
            C((cx - a, y0, cz - r), (cx + a, y1, cz + r), m)]


def tono(mat, f):
    """El mismo material más oscuro (f < 1) o más claro."""
    import real3d_core
    base, tipo, var = real3d_core.MATERIALES[mat] if isinstance(mat, str) else mat
    return (tuple(max(0, min(255, int(v * f))) for v in base), tipo, var)


OXIDO_CAFE = ((98, 60, 36), 'piedra', 0.18)


# ================================================================== LOTE 2: latas
def pictograma(g, z, y0=3.0):
    """Dibujo del grupo en una ventanita blanca, en relieve, sobre la etiqueta (z = cara de enfrente o de atrás)."""
    fr = z > 8
    z0, z1 = (z, z + 0.06) if fr else (z - 0.06, z)          # ventana
    p0, p1 = (z + 0.06, z + 0.16) if fr else (z - 0.16, z - 0.06)   # dibujo, encima de la ventana
    c = [C((6.0, y0 - 0.3, z0), (10.0, y0 + 3.3, z1), 'blanco')]
    def p(x0, ya, x1, yb, m): return C((x0, ya, p0), (x1, yb, p1), m)
    y = y0
    if g == 'carne':      # pierna asada con su hueso
        asada, dorada, hueso = ((150, 74, 38), 'liso', 0.06), ((196, 112, 56), 'liso', 0.05), ((246, 242, 232), 'liso', 0.02)
        c += [p(6.3, y + 0.9, 8.5, y + 3.0, asada), p(6.6, y + 0.5, 8.2, y + 3.2, asada), p(6.7, y + 2.1, 7.6, y + 2.8, dorada),
              p(8.5, y + 1.5, 9.4, y + 2.1, hueso), p(9.2, y + 1.0, 9.8, y + 1.6, hueso), p(9.2, y + 2.0, 9.8, y + 2.6, hueso)]
    elif g == 'pescado':  # pez gris azulado con cola y ojo
        c += [p(6.3, y + 0.7, 8.9, y + 2.3, ((70, 100, 140), 'liso', 0.05)), p(8.9, y + 0.3, 9.8, y + 2.7, ((70, 100, 140), 'liso', 0.05)),
              p(6.6, y + 1.5, 7.0, y + 1.9, 'negro'), p(7.4, y + 0.9, 8.6, y + 1.1, ((150, 180, 210), 'liso', 0.03))]
    elif g == 'guiso':    # plato con caldo y vapor
        c += [p(6.2, y, 9.8, y + 1.0, ((110, 70, 40), 'liso', 0.05)), p(6.6, y + 1.0, 9.4, y + 1.5, ((200, 110, 40), 'liso', 0.05)),
              p(7.0, y + 1.8, 7.3, y + 3.0, ((170, 170, 170), 'liso', 0.02)), p(8.6, y + 1.8, 8.9, y + 3.0, ((170, 170, 170), 'liso', 0.02))]
    elif g == 'fruta':    # durazno con hoja
        c += [p(6.6, y + 0.2, 9.4, y + 2.4, ((232, 130, 50), 'liso', 0.05)), p(6.9, y + 2.4, 9.1, y + 2.7, ((232, 130, 50), 'liso', 0.05)),
              p(8.2, y + 2.6, 9.4, y + 3.1, ((60, 140, 60), 'liso', 0.05)), p(7.0, y + 1.6, 7.5, y + 2.1, ((250, 190, 130), 'liso', 0.02))]
    elif g == 'verdura':  # zanahoria
        c += [p(7.6, y, 8.4, y + 0.8, ((230, 120, 30), 'liso', 0.05)), p(7.2, y + 0.8, 8.8, y + 2.3, ((230, 120, 30), 'liso', 0.05)),
              p(7.0, y + 2.3, 7.6, y + 3.1, ((50, 140, 50), 'liso', 0.05)), p(8.0, y + 2.3, 8.6, y + 3.2, ((50, 140, 50), 'liso', 0.05))]
    elif g == 'pan':      # pan con cortes
        c += [p(6.3, y + 0.3, 9.7, y + 2.0, ((180, 110, 50), 'liso', 0.05)), p(6.7, y + 2.0, 9.3, y + 2.6, ((180, 110, 50), 'liso', 0.05)),
              p(7.2, y + 1.8, 7.5, y + 2.5, ((240, 210, 150), 'liso', 0.02)), p(8.4, y + 1.8, 8.7, y + 2.5, ((240, 210, 150), 'liso', 0.02))]
    else:
        c += [p(6.6, y + 1.0, 9.4, y + 1.4, ((150, 150, 150), 'liso', 0.02)), p(6.6, y + 1.8, 9.0, y + 2.2, ((150, 150, 150), 'liso', 0.02))]
    return c


def lata(g=None, estado='buena', vacia=False, abierta=False):
    """Lata de pie, con el dibujo al frente y atrás. estado: buena, abollada, abombada, oxidada."""
    met, met_o = ('hojalata', 'hojalata_oscura')
    if estado == 'oxidada': met, met_o = tono(OXIDO_CAFE, 1.35), OXIDO_CAFE
    c = redondo_y(8, 8, 3.2, 0.5, 8.5, 'hojalata', 0.66)
    c += redondo_y(8, 8, 3.4, 0.0, 0.5, met_o, 0.66) + redondo_y(8, 8, 3.4, 8.5, 9.0, met_o, 0.66)   # rebordes
    for y in (2.0, 7.0):
        c += redondo_y(8, 8, 3.28, y, y + 0.25, met_o, 0.66)                                          # nervios
    if g and not vacia:
        et = 'et_' + g
        if estado == 'oxidada': et = (_mezcla(et, (120, 86, 60), 0.45), 'liso', 0.10)
        c += redondo_y(8, 8, 3.25, 2.3, 6.9, et, 0.66)
        for z in (11.25, 4.75):
            c += pictograma(g, z, 3.0)
    if abierta:
        c = [x for x in c if not (x['a'][1] >= 8.5)]
        c += redondo_y(8, 8, 2.9, 8.4, 8.5, 'negro', 0.66)
        c += [C((5.5, 8.5, 4.8), (10.5, 8.7, 9.0), 'hojalata', ('x', -45, (8, 8.5, 4.8)))]              # tapa doblada hacia arriba
    elif vacia:
        c = [x for x in c if not (x['a'][1] >= 8.5)] + redondo_y(8, 8, 2.9, 8.4, 8.5, 'negro', 0.66)
    else:
        c += redondo_y(8, 8, 2.9, 9.0, 9.1, met, 0.66)                                                 # tapa
    if estado == 'abollada':
        # zona hundida bien oscura (arriba a la derecha, frente y atrás) con brillo en la orilla de arriba
        for z, d in ((11.25, 1), (4.75, -1)):
            zz = (z, z + 0.05) if d > 0 else (z - 0.05, z)
            c += [C((8.6, 5.4, zz[0]), (10.1, 8.4, zz[1]), ((70, 72, 76), 'metal', 0.06)),
                  C((8.9, 6.0, zz[0] + 0.01 * d), (9.8, 7.8, zz[1] + 0.01 * d), ((40, 40, 44), 'metal', 0.05)),
                  C((8.6, 8.4, zz[0]), (10.1, 8.6, zz[1]), ((235, 238, 240), 'metal', 0.02))]
        c += [C((11.15, 5.4, 6.6), (11.25, 8.4, 9.4), ((70, 72, 76), 'metal', 0.06)), C((4.75, 3.0, 6.8), (4.85, 5.6, 9.0), ((70, 72, 76), 'metal', 0.06))]
    elif estado == 'abombada':
        c += redondo_y(8, 8, 2.4, 9.1, 9.7, 'hojalata') + redondo_y(8, 8, 1.4, 9.7, 10.1, 'hojalata')
        c += [C((8.0, -0.6, 6.6), (9.4, 0.0, 9.4), 'hojalata')]
    elif estado == 'oxidada':
        r = random.Random(7)
        for z, d in ((11.25, 1), (4.75, -1)):
            for _ in range(7):
                x = 5.0 + r.random() * 5; y = r.random() * 8.0; w = 0.9 + r.random() * 1.6; h = 0.8 + r.random() * 1.6
                zz = (z, z + 0.07) if d > 0 else (z - 0.07, z)
                c.append(C((x, y, zz[0]), (min(11, x + w), min(9, y + h), zz[1]), OXIDO_CAFE if r.random() < 0.6 else tono(OXIDO_CAFE, 0.75)))
        for _ in range(5):
            x = 5.6 + r.random() * 4; z = 5.6 + r.random() * 4
            c.append(C((x, 9.1, z), (x + 1.2, 9.18, z + 1.0), OXIDO_CAFE))
    return c


def _mezcla(mat, col, t):
    import real3d_core
    base = real3d_core.MATERIALES[mat][0]
    return tuple(int(base[i] * (1 - t) + col[i] * t) for i in range(3))


# ================================================================== LOTE 2: frascos
def frasco(g=None, botado=False):
    c = []
    if g:   # lo de adentro (se ve por el vidrio)
        mat = 'c_' + g
        c += redondo_y(8, 8, 2.75, 0.6, 7.6, mat)
        r = random.Random(g)
        for _ in range(6):     # trozos
            x = 5.6 + r.random() * 4.2; y = 1 + r.random() * 5.6
            c.append(C((x, y, 10.6), (x + 0.8, y + 0.8, 10.85), mat))
    c += redondo_y(8, 8, 3.1, 0.0, 8.4, 'vidrio') + redondo_y(8, 8, 2.6, 8.4, 9.2, 'vidrio')               # cuerpo y cuello
    if botado:
        c += [C((5.2, 9.4, 5.2), (10.8, 10.2, 10.8), 'tapa', ('x', -22.5, (8, 9.6, 5.2)))]               # tapa botada (chueca)
        c += redondo_y(8, 8, 2.0, 9.2, 9.6, 'vidrio')
    else:
        c += redondo_y(8, 8, 2.8, 9.2, 10.2, 'tapa') + redondo_y(8, 8, 2.9, 9.3, 9.5, 'hojalata_oscura')
    return c


def abrelatas():
    c = [C((7.2, -2, 7.4), (8.8, 7, 8.6), 'hierro'), C((7.0, -2.6, 7.2), (9.0, -2.0, 8.8), 'hierro')]       # mango
    c += [C((7.0, 7, 7.2), (9.0, 9.4, 8.8), 'hierro'), C((6.2, 9.4, 7.4), (9.8, 10.2, 8.6), 'hierro'),
          C((9.8, 9.0, 7.3), (11.6, 11.2, 8.7), 'hierro_filo'), C((10.4, 11.2, 7.6), (11.0, 12.0, 8.4), 'hierro_filo')]   # cabeza y cuchilla
    c += [C((6.6, 7.6, 7.0), (7.0, 9.0, 9.0), 'laton')]                                                     # rueda dentada
    return girar(c, Z45)


def bascula():
    c = [C((2, 0, 2), (14, 1.6, 14), 'plastico'), C((2.4, 1.6, 6.6), (13.6, 1.7, 13.6), 'hule')]
    c += [C((5.6, 1.6, 2.6), (10.4, 1.75, 5.8), 'negro'), C((6.0, 1.75, 3.0), (10.0, 1.8, 5.4), 'blanco'),
          C((7.9, 1.8, 3.4), (8.2, 1.85, 5.2), 'rojo')]                                                     # carátula y aguja
    c += [C((2.2, -0.2, 2.2), (3.2, 0, 3.2), 'hule'), C((12.8, -0.2, 2.2), (13.8, 0, 3.2), 'hule'),
          C((2.2, -0.2, 12.8), (3.2, 0, 13.8), 'hule'), C((12.8, -0.2, 12.8), (13.8, 0, 13.8), 'hule')]
    return c


def brujula_sal():
    c = redondo_y(8, 8, 5.0, 0, 1.6, 'laton') + redondo_y(8, 8, 4.4, 1.6, 1.7, 'blanco')
    c += [C((7.7, 1.7, 4.4), (8.3, 1.9, 8.0), 'rojo'), C((7.7, 1.7, 8.0), (8.3, 1.9, 11.6), 'hierro'),
          C((7.6, 1.9, 7.6), (8.4, 2.1, 8.4), 'laton')]
    c += [C((7.2, 1.7, 3.6), (8.8, 2.6, 4.6), 'sal'), C((7.5, 2.6, 3.8), (8.5, 3.1, 4.4), 'sal')]           # cristal de sal (norte)
    c += [C((7.2, 0.6, 2.6), (8.8, 1.4, 3.1), 'laton')]                                                     # argolla
    c += redondo_y(8, 8, 4.4, 1.9, 2.0, 'vidrio')
    return c


def monton(mat, mats2=(), n=40, semilla=1, r=5.0, alto=3.0):
    rr = random.Random(semilla)
    c = []
    for i in range(n):
        a = rr.random() * 6.283; d = rr.random() ** 0.7 * r
        x, z = 8 + math.cos(a) * d, 8 + math.sin(a) * d
        hmax = alto * (1 - d / r) + 0.4
        s = 0.7 + rr.random() * 0.9
        m = mats2[i % len(mats2)] if mats2 and rr.random() < 0.3 else mat
        c.append(C((x - s / 2, 0, z - s / 2), (x + s / 2, max(0.4, hmax * (0.6 + rr.random() * 0.4)), z + s / 2), m))
    return c


def echada_a_perder():
    c = monton('podrido', ('moho', 'moho_blanco'), 26, 3, 4.6, 2.6)
    c += [C((6, 2.0, 6), (7.4, 2.6, 7.4), 'moho_blanco'), C((8.6, 1.8, 8.2), (9.6, 2.3, 9.4), 'moho')]
    return c


def portada(tipo):
    """Portada pintada (16×20 px de dibujo) para la revista o el librito de conservas."""
    im = Image.new('RGBA', (40, 56), (196, 60, 46, 255) if tipo == 'revista' else (232, 220, 190, 255))
    d = ImageDraw.Draw(im)
    if tipo == 'revista':
        d.rectangle((0, 0, 39, 11), fill=(250, 246, 236, 255))
        for x in range(3, 37, 5): d.rectangle((x, 3, x + 3, 8), fill=(196, 60, 46, 255))       # «título»
        d.rectangle((9, 18, 30, 49), fill=(214, 236, 240, 255), outline=(60, 70, 74, 255))      # frasco
        d.rectangle((12, 25, 27, 46), fill=(232, 120, 40, 255))
        d.rectangle((11, 14, 28, 18), fill=(182, 150, 70, 255))
        d.rectangle((3, 51, 36, 53), fill=(250, 246, 236, 255))
    else:
        d.rectangle((0, 0, 39, 9), fill=(40, 90, 60, 255))
        d.rectangle((4, 2, 15, 7), fill=(250, 246, 236, 255))                                   # «DIY»
        d.rectangle((11, 16, 28, 44), fill=(214, 236, 240, 255), outline=(60, 70, 74, 255))
        d.rectangle((13, 26, 26, 42), fill=(82, 150, 60, 255)); d.rectangle((13, 12, 26, 16), fill=(182, 150, 70, 255))
        for y in (48, 51): d.line((5, y, 34, y), fill=(120, 110, 90, 255))
    return im


def revista(tipo='revista'):
    img = portada(tipo)
    w, h = (10, 14) if tipo == 'revista' else (8, 11)
    x0, y0 = 8 - w / 2, 8 - h / 2
    c = [C((x0, y0, 7.6), (x0 + w, y0 + h, 8.4), 'papel'), C((x0, y0, 8.4), (x0 + w, y0 + h, 8.5), ('img', img), caras=['south']),
         C((x0, y0, 7.5), (x0 + w, y0 + h, 7.6), 'papel', caras=['north'])]
    c += [C((x0 - 0.1, y0, 7.5), (x0 + 0.3, y0 + h, 8.5), 'et_carne' if tipo == 'revista' else 'cuero')]      # lomo
    return c


# ================================================================== LOTE 3: bloques
def tex_roca(nivel):
    """Textura 16×16 de la roca salina: piedra con vetas y cristales de sal (más en la rica), con relieve sombreado."""
    r = random.Random(10 + nivel)
    im = Image.new('RGBA', (16, 16)); px = im.load()
    for y in range(16):
        for x in range(16):
            v = 118 + r.randint(-14, 14)
            px[x, y] = (v + 4, v, v - 2, 255)
    n = (6, 14, 26)[nivel]
    for _ in range(n):   # cristales: centro claro, orilla de arriba clara, de abajo oscura
        x, y = r.randrange(1, 15), r.randrange(1, 15)
        base = (236, 214, 214) if nivel == 2 and r.random() < 0.5 else (232, 228, 224)
        px[x, y] = (*base, 255)
        if r.random() < 0.6: px[min(15, x + 1), y] = (*[int(v * 0.92) for v in base], 255)
        px[x, max(0, y - 1)] = (*[min(255, int(v * 1.05)) for v in base], 255) if nivel > 0 and r.random() < 0.5 else px[x, max(0, y - 1)]
        if y < 15: px[x, y + 1] = (78, 74, 72, 255)
    if nivel >= 1:   # veta diagonal
        for i in range(16):
            x, y = i, int(4 + i * 0.5 + (2 if nivel == 2 else 0)) % 16
            px[x, y] = (214, 206, 204, 255)
    return im


def cubo(img):
    return [C((0, 0, 0), (16, 16, 16), ('img', img))]


def secadero():
    c = []
    for x, z in ((0.5, 0.5), (14, 0.5), (0.5, 14), (14, 14)):
        c.append(C((x, 0, z), (x + 1.5, 8, z + 1.5), 'madera'))                                     # patas
    c += [C((0.5, 6.6, 0.5), (15.5, 8, 2), 'madera'), C((0.5, 6.6, 14), (15.5, 8, 15.5), 'madera'),
          C((0.5, 6.6, 2), (2, 8, 14), 'madera'), C((14, 6.6, 2), (15.5, 8, 14), 'madera')]
    for i in range(5):                                                                              # palos de la rejilla
        x = 3 + i * 2.5
        c.append(C((x, 7.6, 2), (x + 0.6, 8.2, 14), 'madera_clara'))
    for j in range(4):                                                                              # hilos
        z = 3.6 + j * 2.9
        c.append(C((2, 8.0, z), (14, 8.15, z + 0.2), 'cuerda'))
    c += [C((1.2, 2, 1.2), (14.8, 2.6, 1.8), 'madera'), C((1.2, 2, 14.2), (14.8, 2.6, 14.8), 'madera')]   # travesaños
    return c


def ahumador(prendido):
    c = []
    # fogón de piedra con boca al frente (norte, el lado que se ve)
    c += [C((1, 0, 12.5), (15, 4, 15), 'piedra'), C((1, 0, 3.5), (3.5, 4, 12.5), 'piedra'), C((12.5, 0, 3.5), (15, 4, 12.5), 'piedra'),
          C((1, 0, 1), (5.5, 4, 3.5), 'piedra'), C((10.5, 0, 1), (15, 4, 3.5), 'piedra'), C((5.5, 2.8, 1), (10.5, 4, 3.5), 'piedra'),
          C((3.5, 0, 3.5), (12.5, 0.6, 12.5), 'hollin')]
    for x in (6.2, 7.6, 9.0):
        c.append(C((x, 0.6, 2.0), (x + 0.4, 2.8, 2.4), 'hierro'))                                    # barrotes de la boca
    c += [C((4.5, 0.6, 5), (11.5, 1.6, 6.2), 'madera'), C((4.5, 0.6, 7.5), (11.5, 1.6, 8.7), 'madera_oscura')]   # leña
    if prendido:
        c += [C((5, 1.6, 3.6), (11, 2.0, 10), 'brasa'), C((6, 2.0, 3.8), (7.4, 2.8, 5.2), 'llama'), C((8.4, 2.0, 4.2), (9.6, 2.6, 5.4), 'llama'),
              C((5.6, 0.6, 2.4), (10.4, 1.0, 3.6), 'brasa')]
    # barril encima
    for i, (x0, x1) in enumerate(((2, 4.4), (4.4, 6.8), (6.8, 9.2), (9.2, 11.6), (11.6, 14))):
        m = 'madera_oscura' if i % 2 else 'madera'
        c += [C((x0, 4, 2), (x1, 14.5, 2.6), m), C((x0, 4, 13.4), (x1, 14.5, 14), m)]
        c += [C((2, 4, x0), (2.6, 14.5, x1), m), C((13.4, 4, x0), (14, 14.5, x1), m)]
    for y in (5.5, 12.5):
        c += [C((1.8, y, 1.8), (14.2, y + 0.8, 2.1), 'fierro_negro'), C((1.8, y, 13.9), (14.2, y + 0.8, 14.2), 'fierro_negro'),
              C((1.8, y, 2.1), (2.1, y + 0.8, 13.9), 'fierro_negro'), C((13.9, y, 2.1), (14.2, y + 0.8, 13.9), 'fierro_negro')]
    c += [C((2.6, 14.0, 2.6), (13.4, 14.6, 13.4), 'madera'), C((6.6, 14.6, 6.6), (9.4, 15.6, 9.4), 'hierro'),
          C((7.0, 15.6, 7.0), (9.0, 18.0, 9.0), 'fierro_negro')]                                    # tapa y chimenea
    for x in (5.0, 8.0, 11.0):
        c.append(C((x, 9.0, 1.9), (x + 0.4, 12.0, 2.0), 'hierro'))                                  # rejilla de colgar (se asoma)
    if prendido:
        c += [C((7.2, 18.0, 7.2), (8.8, 18.1, 8.8), 'hollin')]
    return c


def compostera(nivel):
    c = []
    for x, z in ((0.5, 0.5), (13.5, 0.5), (0.5, 13.5), (13.5, 13.5)):
        c.append(C((x, 0, z), (x + 2, 16, z + 2), 'madera_oscura'))                                 # postes
    for y0 in (1, 6, 11):                                                                           # 2 tablas por lado, con aire
        for y in (y0, y0 + 2.4):
            c += [C((2.5, y, 0.8), (13.5, y + 2.0, 1.8), 'madera'), C((2.5, y, 14.2), (13.5, y + 2.0, 15.2), 'madera'),
                  C((0.8, y, 2.5), (1.8, y + 2.0, 13.5), 'madera'), C((14.2, y, 2.5), (15.2, y + 2.0, 13.5), 'madera')]
            for z in (0.7, 15.2):
                c += [C((1.0, y + 0.7, z), (1.6, y + 1.3, z + 0.1), 'clavo'), C((14.4, y + 0.7, z), (15.0, y + 1.3, z + 0.1), 'clavo')]
    c.append(C((1.8, 0, 1.8), (14.2, 1, 14.2), 'tierra'))
    if nivel > 0:
        h = 1 + nivel * 1.6
        mat = 'composta' if nivel == 8 else 'tierra'
        c.append(C((1.8, 1, 1.8), (14.2, h, 14.2), mat))
        rr = random.Random(nivel)
        for _ in range(5 if nivel < 8 else 2):
            x, z = 2.5 + rr.random() * 9, 2.5 + rr.random() * 9
            c.append(C((x, h, z), (x + 2.2, h + 0.3, z + 0.5), 'paja' if rr.random() < 0.6 else 'podrido'))
    return c


# ================================================================== LOTE 4: mejoras de las mesas y su versión rota
def _a_material(rgb):
    r, g, b = rgb
    if abs(r - g) < 14 and abs(g - b) < 16:      # grises: metal
        return (rgb, 'metal', 0.05)
    if r > g > b and r - b > 50 and r < 200 and g < 150:   # cafés: madera
        return (rgb, 'veta', 0.09)
    return (rgb, 'metal', 0.04)                  # pintura


def mejora(mid, rota=False):
    import mejoras3d
    rr = random.Random(mid)
    c = []
    for b in mejoras3d.FORMAS[mid]():
        rgb = mejoras3d.hexrgb(b['c'])
        if rota:
            gris = sum(rgb) / 3
            rgb = tuple(int((v * 0.55 + gris * 0.25 + (140, 82, 46)[i] * 0.2) * 0.85) for i, v in enumerate(rgb))
        c.append(C(b['a'], b['b'], _a_material(rgb)))
    if rota:   # grietas, óxido y hollín sobre la cara de arriba de las cajas más grandes
        grandes = sorted(c, key=lambda b: -(b['b'][0] - b['a'][0]) * (b['b'][2] - b['a'][2]))[:4]
        for b in grandes:
            (x0, y0, z0), (x1, y1, z1) = b['a'], b['b']
            if x1 - x0 < 1.2 or z1 - z0 < 1.2: continue
            x = x0 + rr.random() * (x1 - x0 - 0.4)
            c.append(C((x, y1, z0 + 0.2), (min(x1, x + 0.3), y1 + 0.06, z1 - 0.2), 'grieta'))
            w = min(1.6, x1 - x0 - 0.2); d = min(1.4, z1 - z0 - 0.2)
            xx = x0 + rr.random() * (x1 - x0 - w); zz = z0 + rr.random() * (z1 - z0 - d)
            c.append(C((xx, y1, zz), (xx + w, y1 + 0.05, zz + d), 'oxido' if rr.random() < 0.6 else 'hollin'))
    return c


def icono_peso():
    """Ícono 16×16 de peso para «Mi personaje»: pesa (kettlebell) con relieve."""
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.ellipse((2, 5, 13, 15), fill=(58, 60, 66, 255))
    d.ellipse((3, 6, 11, 13), fill=(80, 84, 92, 255))
    d.ellipse((4, 7, 7, 10), fill=(130, 136, 146, 255))                    # brillo
    d.arc((4, 0, 11, 8), 180, 360, fill=(58, 60, 66, 255), width=2)        # asa
    d.line((4, 4, 4, 6), fill=(58, 60, 66, 255), width=2); d.line((11, 4, 11, 6), fill=(58, 60, 66, 255), width=2)
    d.rectangle((6, 10, 9, 12), fill=(220, 200, 80, 255))                   # placa «kg»
    return im


# ================================================================== vistas
D_PISO = {'gui': {'rotation': [30, 200, 0], 'translation': [0, 1, 0], 'scale': [0.85, 0.85, 0.85]}}
D_MONTON = {'gui': {'rotation': [30, 200, 0], 'translation': [0, 2, 0], 'scale': [1.25, 1.25, 1.25]}}
D_PIE = {'gui': {'rotation': [20, 200, 0], 'translation': [0, -1, 0], 'scale': [1.15, 1.15, 1.15]}}
D_DIAG = {'gui': {'rotation': [8, -20, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}}
D_PLANO = {'gui': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1.1, 1.1, 1.1]}}
D_BLOQUE = {'gui': {'rotation': [30, 225, 0], 'translation': [0, -1, 0], 'scale': [0.6, 0.6, 0.6]}}


def grupos():
    import mejoras, mejoras3d
    g = []
    latas = [(f'lata_llena_{x}', f'Lata de {N_GRUPO[x]}', lata(x), D_PIE) for x in GRUPOS]
    latas += [(f'lata_llena_{x}_{e}', f'Lata de {N_GRUPO[x]} ({e})', lata(x, e), D_PIE) for e in ('abollada', 'abombada', 'oxidada')
              for x in ('carne', 'fruta')]
    latas += [('lata_vacia', 'Lata vacía (para llenar)', lata(vacia=True), D_PIE), ('lata_abierta', 'Lata abierta (para refundir)', lata(abierta=True), D_PIE)]
    g.append(('Latas', latas))
    fr = [('frasco', 'Frasco vacío', frasco(), D_PIE)] + [(f'frasco_lleno_{x}', f'Frasco de {N_GRUPO[x]}', frasco(x), D_PIE) for x in GRUPOS]
    fr += [('frasco_lleno_fruta_botado', 'Frasco de fruta (tapa botada)', frasco('fruta', True), D_PIE)]
    g.append(('Frascos', fr))
    g.append(('Objetos de comida', [
        ('abrelatas', 'Abrelatas', abrelatas(), D_DIAG), ('bascula', 'Báscula', bascula(), D_PISO),
        ('brujula_sal', 'Brújula de sal', brujula_sal(), D_PISO),
        ('roca_salina_molida', 'Roca salina molida', monton('sal_rosa', ('sal',), 38, 5, 4.6, 2.6), D_MONTON),
        ('composta', 'Composta', monton('composta', ('paja', 'tierra'), 40, 9, 5, 3), D_MONTON),
        ('comida_echada_a_perder', 'Comida echada a perder', echada_a_perder(), D_MONTON),
        ('revista_conservas', 'Revista «Conservas caseras»', revista('revista'), D_PLANO),
        ('diy_conservas', 'Librito «Hágalo usted mismo: Conservas»', revista('librito'), D_PLANO)]))
    g.append(('Bloques', [
        ('roca_salina_pobre', 'Roca salina pobre', cubo(tex_roca(0)), D_BLOQUE), ('roca_salina_media', 'Roca salina', cubo(tex_roca(1)), D_BLOQUE),
        ('roca_salina_rica', 'Roca salina rica', cubo(tex_roca(2)), D_BLOQUE), ('secadero', 'Secadero', secadero(), D_BLOQUE),
        ('ahumador', 'Ahumador (apagado)', ahumador(False), D_BLOQUE), ('ahumador_prendido', 'Ahumador (prendido)', ahumador(True), D_BLOQUE),
        ('compostera_0', 'Compostera vacía', compostera(0), D_BLOQUE), ('compostera_4', 'Compostera a la mitad', compostera(4), D_BLOQUE),
        ('compostera_8', 'Compostera lista (composta)', compostera(8), D_BLOQUE)]))
    nombres = {mid: (mesa, nom) for mesa, lst in mejoras.MEJORAS.items() for mid, nom, _ in lst} if hasattr(mejoras, 'MEJORAS') else {}
    mj, rotas = [], []
    for mid in mejoras3d.FORMAS:
        n = nombres.get(mid, (None, {'equipo_oxiacetileno': 'Equipo de oxiacetileno', 'quemador_gas': 'Quemador de gas'}.get(mid, mid)))[1]
        mj.append((f'mejora_{mid}', n, mejora(mid), D_PISO))
        rotas.append((f'mejora_{mid}_rota', f'{n} (rota)', mejora(mid, True), D_PISO))
    g.append(('Mejoras de las mesas', mj))
    g.append(('Mejoras rotas', rotas))
    g.append(('Ícono de peso', [('icono_peso', 'Peso (Mi personaje), 16×16', [C((0, 0, 7.9), (16, 16, 8.1), ('img', icono_peso()), caras=['south'])],
                                 D_PLANO)]))
    return g


if __name__ == '__main__':
    sal = sys.argv[2] if len(sys.argv) > 2 else 'lotes234.html'
    print(vista_html(grupos(), sal, 'Lotes 2, 3 y 4 en 3D',
                     'Vista previa: nada está en el mod todavía. Toca el nombre de un grupo para ver su galería.'), 'piezas ->', sal)

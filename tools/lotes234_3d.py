"""Lotes 2, 3 y 4 de gráficos (5.11) en 3D realista con relieve (núcleo: tools/real3d_core.py).
Lote 2: objetos de comida (latas y frascos por grupo de comida y estado, abrelatas, báscula, brújula de sal, roca molida,
        composta, comida echada a perder, revista y librito de conservas).
Lote 3: bloques (roca salina pobre/media/rica, secadero, ahumador apagado/prendido, compostera por nivel).
Lote 4: mejoras de las demás mesas en estilo realista y su versión rota; ícono de peso de «Mi personaje».
Uso:
  python3 tools/lotes234_3d.py vista salida.html
  python3 tools/lotes234_3d.py modelos   -> escribe todo al mod (correr DESPUÉS de enlatar_recursos, compostera_recursos y mejoras3d)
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
# ---------------------------------------------------------------- etiqueta pintada (como lata comercial)
COLOR_ET = {'carne': (178, 38, 34), 'pescado': (40, 92, 168), 'guiso': (206, 108, 34), 'fruta': (224, 176, 30),
            'verdura': (52, 132, 58), 'pan': (150, 96, 52), 'otro': (120, 124, 130)}
TITULO = {'carne': 'CARNE', 'pescado': 'PESCADO', 'guiso': 'GUISO', 'fruta': 'FRUTA', 'verdura': 'VERDURA', 'pan': 'PAN', 'otro': 'CONSERVA'}
ET_W, ET_H = 56, 64


def _osc(c, f): return tuple(max(0, min(255, int(v * f))) for v in c)


def _icono(d, g, x, y, cual):
    """Dibujos de 20×20 en pixel art: cual 0 = de dónde viene, 1 = la comida."""
    R = d.rectangle; E = d.ellipse
    if g == 'carne' and cual == 0:     # vaca
        R((x + 3, y + 4, x + 16, y + 17), fill=(246, 246, 240)); R((x + 1, y + 3, x + 3, y + 5), fill=(240, 230, 200)); R((x + 16, y + 3, x + 18, y + 5), fill=(240, 230, 200))
        R((x + 3, y + 4, x + 7, y + 8), fill=(30, 30, 30)); R((x + 12, y + 9, x + 16, y + 12), fill=(30, 30, 30))
        R((x + 6, y + 9, x + 7, y + 10), fill=(20, 20, 20)); R((x + 12, y + 6, x + 13, y + 7), fill=(20, 20, 20))
        R((x + 5, y + 13, x + 14, y + 18), fill=(242, 160, 170)); R((x + 7, y + 15, x + 8, y + 16), fill=(120, 60, 60)); R((x + 11, y + 15, x + 12, y + 16), fill=(120, 60, 60))
    elif g == 'carne':                 # bistec
        E((x + 1, y + 3, x + 19, y + 17), fill=(250, 236, 220)); E((x + 2, y + 4, x + 18, y + 16), fill=(200, 50, 44))
        R((x + 5, y + 7, x + 9, y + 8), fill=(230, 110, 100)); R((x + 10, y + 11, x + 14, y + 12), fill=(230, 110, 100))
        E((x + 12, y + 6, x + 15, y + 9), fill=(250, 240, 230))
    elif g == 'pescado' and cual == 0:
        E((x + 1, y + 6, x + 14, y + 15), fill=(150, 176, 200)); d.polygon([(x + 13, y + 10), (x + 19, y + 5), (x + 19, y + 16)], fill=(150, 176, 200))
        R((x + 4, y + 8, x + 5, y + 9), fill=(20, 20, 30)); R((x + 6, y + 12, x + 11, y + 12), fill=(110, 130, 160))
    elif g == 'pescado':               # olas y lata de sardinas
        for k in range(3): d.arc((x + k * 6, y + 12, x + k * 6 + 7, y + 18), 180, 360, fill=(220, 236, 250))
        R((x + 3, y + 3, x + 17, y + 10), fill=(200, 206, 214)); R((x + 5, y + 5, x + 15, y + 8), fill=(160, 176, 196))
    elif g == 'guiso' and cual == 0:   # olla
        R((x + 3, y + 8, x + 16, y + 18), fill=(60, 60, 66)); R((x + 1, y + 8, x + 18, y + 9), fill=(90, 90, 96))
        for k in (6, 10, 14): R((x + k, y + 2, x + k, y + 6), fill=(240, 240, 240))
    elif g == 'guiso':                 # plato con caldo
        E((x + 1, y + 7, x + 19, y + 17), fill=(250, 246, 236)); E((x + 4, y + 9, x + 16, y + 15), fill=(150, 80, 40))
        R((x + 7, y + 10, x + 8, y + 11), fill=(230, 140, 40)); R((x + 11, y + 12, x + 12, y + 13), fill=(80, 150, 60))
    elif g == 'fruta' and cual == 0:   # durazno
        E((x + 2, y + 4, x + 17, y + 19), fill=(240, 140, 60)); E((x + 4, y + 6, x + 9, y + 11), fill=(252, 196, 140))
        d.polygon([(x + 10, y + 4), (x + 16, y + 1), (x + 13, y + 6)], fill=(60, 140, 60))
    elif g == 'fruta':                 # cerezas
        E((x + 2, y + 10, x + 9, y + 17), fill=(196, 30, 40)); E((x + 10, y + 11, x + 17, y + 18), fill=(196, 30, 40))
        d.line((x + 6, y + 10, x + 11, y + 2), fill=(60, 120, 50)); d.line((x + 13, y + 11, x + 11, y + 2), fill=(60, 120, 50))
    elif g == 'verdura' and cual == 0: # zanahoria
        d.polygon([(x + 4, y + 6), (x + 12, y + 6), (x + 8, y + 19)], fill=(240, 130, 30))
        R((x + 5, y + 1, x + 6, y + 6), fill=(60, 150, 60)); R((x + 8, y + 0, x + 9, y + 6), fill=(60, 150, 60)); R((x + 11, y + 2, x + 12, y + 6), fill=(60, 150, 60))
    elif g == 'verdura':               # chícharos
        E((x + 1, y + 6, x + 19, y + 14), fill=(70, 150, 60))
        for k in (4, 9, 14): E((x + k - 2, y + 8, x + k + 2, y + 12), fill=(150, 210, 90))
    elif g == 'pan' and cual == 0:     # pan
        E((x + 1, y + 6, x + 19, y + 18), fill=(200, 130, 60)); R((x + 1, y + 12, x + 19, y + 18), fill=(200, 130, 60))
        for k in (5, 10, 15): d.line((x + k, y + 8, x + k - 2, y + 12), fill=(250, 220, 160))
    elif g == 'pan':                   # mermelada
        R((x + 4, y + 6, x + 15, y + 18), fill=(150, 30, 60)); R((x + 3, y + 3, x + 16, y + 6), fill=(250, 246, 236))
        R((x + 6, y + 9, x + 8, y + 15), fill=(200, 80, 110))
    else:                              # frasco genérico
        R((x + 5, y + 4, x + 14, y + 18), fill=(210, 226, 232)); R((x + 6, y + 9, x + 13, y + 17), fill=(170, 150, 110))
        R((x + 4, y + 2, x + 15, y + 4), fill=(182, 150, 70))


def etiqueta(g, estado='buena', lado=False):
    """Etiqueta 56×64 (frente o costado), con el estado pintado encima: abollada (hundida oscura) u oxidada (café)."""
    from PIL import ImageFont
    col = COLOR_ET[g]
    im = Image.new('RGBA', (ET_W, ET_H), (*col, 255)); d = ImageDraw.Draw(im); d.fontmode = '1'
    d.rectangle((0, 0, ET_W, 19), fill=(*_osc(col, 0.8), 255))
    for xx in range(0, ET_W, 8): d.rectangle((xx, 24, xx + 3, 46), fill=(*_osc(col, 1.12), 255))     # franjas del centro
    d.rectangle((0, 20, ET_W, 22), fill=(246, 242, 232, 255)); d.rectangle((0, 47, ET_W, 49), fill=(246, 242, 232, 255))
    if not lado:
        f9, f7 = ImageFont.load_default(9), ImageFont.load_default(7)
        t = TITULO[g]; bb = d.textbbox((0, 0), t, font=f9); tw = bb[2] - bb[0]
        d.text(((ET_W - tw) // 2 - bb[0], 5 - bb[1] + 2), t, font=f9, fill=(250, 214, 90, 255))
        if tw < 36:
            for sx in (4, ET_W - 7): d.rectangle((sx, 8, sx + 2, 10), fill=(250, 214, 90, 255))       # estrellitas
        _icono(d, g, 6, 25, 0); _icono(d, g, 30, 25, 1)
        for t2, y in (('CONSERVA', 51), ('454 g', 57)):
            tmp = Image.new('RGBA', (90, 14), (0, 0, 0, 0)); dt = ImageDraw.Draw(tmp); dt.fontmode = '1'
            dt.text((2, 2), t2, font=f7, fill=(246, 242, 232, 255))
            tmp = tmp.crop(tmp.getbbox()); tw2, th2 = tmp.size
            if tw2 > ET_W - 6: tmp = tmp.resize((ET_W - 6, th2), Image.NEAREST); tw2 = ET_W - 6   # se angosta si no cabe
            im.alpha_composite(tmp, ((ET_W - tw2) // 2, y))
    else:
        d.rectangle((0, 52, ET_W, 54), fill=(*_osc(col, 0.8), 255))
    px = im.load()
    r = random.Random(f'{g}{estado}{lado}')
    if estado == 'oxidada':
        for y in range(ET_H):
            for x in range(ET_W):
                p_ = px[x, y]; px[x, y] = (int(p_[0] * 0.7 + 120 * 0.3), int(p_[1] * 0.7 + 90 * 0.3), int(p_[2] * 0.7 + 66 * 0.3), 255)
        for _ in range(9):
            cx, cy, rad = r.randrange(ET_W), r.randrange(ET_H), r.randint(3, 8)
            for y in range(max(0, cy - rad), min(ET_H, cy + rad)):
                for x in range(max(0, cx - rad), min(ET_W, cx + rad)):
                    if (x - cx) ** 2 + (y - cy) ** 2 < rad * rad * (0.6 + r.random() * 0.5):
                        px[x, y] = (98 + r.randint(-12, 12), 60 + r.randint(-8, 8), 36, 255)
    if estado == 'abollada' and not lado:
        cx, cy, rad = 40, 14, 13
        for y in range(ET_H):
            for x in range(ET_W):
                dd = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
                if dd < rad:
                    p_ = px[x, y]; f = 0.42 + 0.35 * (dd / rad)
                    if y < cy and abs(dd - rad + 1.5) < 1.2: f = 1.3     # brillo en la orilla de arriba
                    px[x, y] = (*_osc(p_[:3], f), 255)
    return im


def lata(g=None, estado='buena', vacia=False, abierta=False):
    """Lata acanalada con etiqueta pintada que la envuelve (frente y atrás con dibujos, costados con franjas)."""
    R_, cx, cz = 3.5, 8, 8
    k = R_ * 0.8
    def cil(r, y0, y1, m, **kw):     # dos cajas en cruz: frente ancho y costado ancho
        kk = r * 0.8
        return [C((cx - kk, y0, cz - r), (cx + kk, y1, cz + r), m, **kw), C((cx - r, y0, cz - kk), (cx + r, y1, cz + kk), m, **kw)]
    met, met_o = 'hojalata', 'hojalata_oscura'
    if estado == 'oxidada': met_o = OXIDO_CAFE
    c = cil(R_, 0.4, 9.6, met)
    c += cil(R_ + 0.2, 0.0, 0.4, met_o) + cil(R_ + 0.2, 9.6, 10.0, met_o)                         # rebordes
    for y in (0.9, 1.3, 8.5, 8.9):
        c += cil(R_ + 0.07, y, y + 0.2, met_o)                                                     # acanaladuras
    if g and not vacia:
        fr = ('img', etiqueta(g, estado)); ld = ('img', etiqueta(g, estado, True))
        kk = (R_ + 0.05) * 0.8
        c += [C((cx - kk, 1.8, cz - R_ - 0.05), (cx + kk, 8.2, cz + R_ + 0.05), 'et_' + g, res=10, caras=['south', 'north'],
                mats={'south': fr, 'north': fr}),
              C((cx - R_ - 0.05, 1.8, cz - kk), (cx + R_ + 0.05, 8.2, cz + kk), 'et_' + g, res=5,
                mats={'east': ld, 'west': ld, 'north': ld, 'south': ld})]
    if abierta:
        c = [x for x in c if not (x['a'][1] >= 9.6)]
        c += cil(R_ - 0.3, 9.5, 9.6, 'negro')
        c += [C((5.0, 9.6, 4.6), (11.0, 9.8, 9.4), 'hojalata', ('x', -45, (8, 9.6, 4.6)))]          # tapa doblada hacia arriba
    elif vacia:
        c = [x for x in c if not (x['a'][1] >= 9.6)] + cil(R_ - 0.3, 9.5, 9.6, 'negro')
    else:
        c += cil(R_ - 0.4, 10.0, 10.1, met) + cil(R_ - 0.9, 10.1, 10.15, met_o)                    # tapa con su aro
    if estado == 'abombada':
        c += cil(2.6, 10.15, 10.7, met) + cil(1.6, 10.7, 11.1, met) + [C((7.0, -0.6, 7.0), (9.0, 0.0, 9.0), met)]
    elif estado == 'abollada':
        c += [C((10.9, 6.0, 6.4), (11.05, 9.4, 9.6), ((70, 72, 76), 'metal', 0.06))]               # golpe también en el costado
    elif estado == 'oxidada':
        rr = random.Random(7)
        for _ in range(6):
            x = 5.2 + rr.random() * 4.5; z = 5.2 + rr.random() * 4.5
            c.append(C((x, 10.1, z), (x + 1.3, 10.18, z + 1.1), OXIDO_CAFE))
        for z, d in ((cz + R_ + 0.1, 1), (cz - R_ - 0.1, -1)):
            for y0 in (0.3, 8.4):
                x = 5.0 + rr.random() * 4
                zz = (z - 0.05, z + 0.02) if d > 0 else (z - 0.02, z + 0.05)
                c.append(C((x, y0, zz[0]), (x + 1.8, y0 + 1.2, zz[1]), OXIDO_CAFE))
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


if __name__ == '__main__' and not (len(sys.argv) > 1 and sys.argv[1] == 'modelos'):
    sal = sys.argv[2] if len(sys.argv) > 2 else 'lotes234.html'
    print(vista_html(grupos(), sal, 'Lotes 2, 3 y 4 en 3D',
                     'Vista previa: nada está en el mod todavía. Toca el nombre de un grupo para ver su galería.'), 'piezas ->', sal)


# ================================================================== al mod
def _disp(gui, mano=0.5, piso=0.5):
    return {
        'gui': gui,
        'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [piso] * 3},
        'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [0.8] * 3},
        'thirdperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 1], 'scale': [mano] * 3},
        'thirdperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 1], 'scale': [mano] * 3},
        'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [mano] * 3},
        'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [mano] * 3}}


def modelos():
    import json
    from real3d_core import escribir_modelo, A
    from componentes3d import d_diag
    from molino3d import D_MEJORA, D_BLOQUE_ITEM
    T = 'comida3d'
    PIE = _disp(D_PIE['gui'], 0.55); PISO = _disp(D_PISO['gui'], 0.45); MONTON = _disp(D_MONTON['gui'], 0.45)
    revista_d = json.load(open(os.path.join(A, 'models', 'item', 'revista_conservas.json'), encoding='utf-8'))['display']
    n = 0
    def w(nombre, cajas, disp, **kw):
        nonlocal n; escribir_modelo(nombre, cajas, disp, T, **kw); n += 1
    def overrides(nombre, lista):
        p = os.path.join(A, 'models', 'item', nombre + '.json')
        m = json.load(open(p, encoding='utf-8')); m['overrides'] = lista
        json.dump(m, open(p, 'w', encoding='utf-8'), indent=1)
    # latas: grupo × estado (propiedades imcraftprof:grupo_lata 0-6 e imcraftprof:estado_lata 0-3)
    ESTADOS = ['buena', 'abollada', 'abombada', 'oxidada']
    ov = []
    for gi, g in enumerate(GRUPOS):
        for ei, e in enumerate(ESTADOS):
            w(f'lata_llena_{g}_{e}', lata(g, e), PIE)
            if gi or ei: ov.append({'predicate': {'imcraftprof:grupo_lata': gi, 'imcraftprof:estado_lata': ei}, 'model': f'imcraftprof:item/lata_llena_{g}_{e}'})
    w('lata_llena', lata('carne', 'buena'), PIE); overrides('lata_llena', ov)
    ov = []
    for gi, g in enumerate(GRUPOS):
        w(f'frasco_lleno_{g}', frasco(g), PIE, translucido=True)
        w(f'frasco_lleno_{g}_botado', frasco(g, True), PIE, translucido=True)
        if gi: ov.append({'predicate': {'imcraftprof:grupo_lata': gi}, 'model': f'imcraftprof:item/frasco_lleno_{g}'})
        ov.append({'predicate': {'imcraftprof:grupo_lata': gi, 'imcraftprof:estado_lata': 2}, 'model': f'imcraftprof:item/frasco_lleno_{g}_botado'})
    w('frasco_lleno', frasco('carne'), PIE, translucido=True); overrides('frasco_lleno', ov)
    w('frasco', frasco(), PIE, translucido=True)
    w('lata_vacia', lata(vacia=True), PIE); w('lata_abierta', lata(abierta=True), PIE)
    w('abrelatas', abrelatas(), d_diag(1.0)); w('bascula', bascula(), PISO); w('brujula_sal', brujula_sal(), PISO)
    w('roca_salina_molida', monton('sal_rosa', ('sal',), 38, 5, 4.6, 2.6), MONTON)
    w('composta', monton('composta', ('paja', 'tierra'), 40, 9, 5, 3), MONTON)
    w('comida_echada_a_perder', echada_a_perder(), MONTON)
    for nom, tipo in (('revista_conservas', 'revista'), ('diy_conservas', 'librito')):
        w(nom, revista(tipo), revista_d)
        p = os.path.join(A, 'models', 'item', nom + '.json'); m = json.load(open(p)); m['gui_light'] = 'front'; json.dump(m, open(p, 'w'), indent=1)
    # bloques
    for i, nv in enumerate(('pobre', 'media', 'rica')):
        d = os.path.join(A, 'textures', 'block'); os.makedirs(d, exist_ok=True)
        tex_roca(i).save(os.path.join(d, f'roca_salina_{nv}.png'))
        json.dump({'parent': 'minecraft:block/cube_all', 'textures': {'all': f'imcraftprof:block/roca_salina_{nv}'}},
                  open(os.path.join(A, 'models', 'block', f'roca_salina_{nv}.json'), 'w'), indent=1)
    escribir_modelo('secadero', secadero(), D_BLOQUE_ITEM, 'bloques3d', 'block')
    escribir_modelo('ahumador', ahumador(False), D_BLOQUE_ITEM, 'bloques3d', 'block')
    escribir_modelo('ahumador_prendido', ahumador(True), D_BLOQUE_ITEM, 'bloques3d', 'block')
    json.dump({'variants': {'prendido=false': {'model': 'imcraftprof:block/ahumador'}, 'prendido=true': {'model': 'imcraftprof:block/ahumador_prendido'}}},
              open(os.path.join(A, 'blockstates', 'ahumador.json'), 'w'), indent=1)
    base = compostera(0)
    escribir_modelo('compostera', base, D_BLOQUE_ITEM, 'bloques3d', 'block')
    partes = [{'apply': {'model': 'imcraftprof:block/compostera'}}]
    for nv in range(1, 9):
        escribir_modelo(f'compostera_nivel_{nv}', compostera(nv)[len(base):], None, 'bloques3d', 'block')
        partes.append({'when': {'nivel': str(nv)}, 'apply': {'model': f'imcraftprof:block/compostera_nivel_{nv}'}})
    json.dump({'multipart': partes}, open(os.path.join(A, 'blockstates', 'compostera.json'), 'w'), indent=1)
    json.dump({'parent': 'imcraftprof:block/compostera'}, open(os.path.join(A, 'models', 'item', 'compostera.json'), 'w'), indent=1)
    # mejoras de las mesas (las del molino las escribe molino3d.py) y su versión rota
    import mejoras3d
    for mid in mejoras3d.FORMAS:
        escribir_modelo(f'mejora_{mid}_rota', mejora(mid, True), D_MEJORA, 'mejoras3d')
        escribir_modelo(f'mejora_{mid}', mejora(mid), D_MEJORA, 'mejoras3d')
        overrides(f'mejora_{mid}', [{'predicate': {'imcraftprof:rota': 1}, 'model': f'imcraftprof:item/mejora_{mid}_rota'}])
        n += 2
    # ícono de peso (16×16, pantalla «Mi personaje»)
    d = os.path.join(A, 'textures', 'gui'); os.makedirs(d, exist_ok=True)
    icono_peso().save(os.path.join(d, 'peso.png'))
    print(n, 'modelos de objeto, bloques: rocas, secadero, ahumador (2), compostera (1 + 8 niveles); ícono de peso')


if __name__ == '__main__' and len(sys.argv) > 1 and sys.argv[1] == 'modelos':
    modelos()

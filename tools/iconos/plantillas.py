"""Texturas 32x32 con pictograma: libros de habilidad (con número romano), revistas, libritos DIY y casetes VHS.
Uso: python3 tools/iconos/plantillas.py [--solo-hoja]"""
import os, sys, colorsys
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
import glifos

AQUI = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.join(AQUI, '..', '..', 'src', 'main', 'resources', 'assets', 'imcraftprof', 'textures', 'item')
K = (25, 25, 28, 255)
LET = {'D': ["11.", "1.1", "1.1", "1.1", "11."], 'I': ["1", "1", "1", "1", "1"], 'Y': ["1.1", "1.1", ".1.", ".1.", ".1."],
       'V': ["1.1", "1.1", "1.1", ".1.", ".1."]}
ROMANO = {1: 'I', 2: 'II', 3: 'III', 4: 'IV', 5: 'V'}


def tono(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)


def texto(im, s, x, y, col, borde=None):
    """Letras de 3x5 (romanos y DIY). Devuelve el ancho."""
    px = im.load()
    cx = x
    for ch in s:
        m = LET[ch]
        if borde:
            for j, f in enumerate(m):
                for i, v in enumerate(f):
                    if v == '1':
                        for dx in (-1, 0, 1):
                            for dy in (-1, 0, 1):
                                xx, yy = cx + i + dx, y + j + dy
                                if 0 <= xx < 32 and 0 <= yy < 32 and px[xx, yy][:3] != col[:3]: px[xx, yy] = borde
        for j, f in enumerate(m):
            for i, v in enumerate(f):
                if v == '1': px[cx + i, y + j] = col
        cx += len(m[0]) + 1
    return cx - x - 1


def ancho(s):
    return sum(len(LET[c][0]) + 1 for c in s) - 1


def libro(color, glifo, vol):
    im = Image.new('RGBA', (32, 32), (0, 0, 0, 0)); g = ImageDraw.Draw(im)
    g.rectangle((8, 3, 27, 29), fill=(235, 228, 205, 255), outline=K)            # hojas
    for y in range(6, 28, 3): g.line((24, y, 26, y), fill=(200, 192, 170, 255))
    g.rectangle((4, 2, 24, 28), fill=color, outline=K)                            # pasta
    g.rectangle((5, 3, 7, 27), fill=tono(color, 0.65))                           # lomo
    g.line((8, 3, 8, 27), fill=tono(color, 1.25))
    g.rectangle((9, 5, 22, 18), fill=(240, 232, 205, 255), outline=tono(color, 0.5))   # recuadro
    glifos.pegar(im, glifo, 10, 6)
    r = ROMANO[vol]
    texto(im, r, 16 - ancho(r) // 2, 21, (250, 210, 70, 255), K)
    return im


def revista(color, glifo):
    im = Image.new('RGBA', (32, 32), (0, 0, 0, 0)); g = ImageDraw.Draw(im)
    g.rectangle((7, 2, 27, 30), fill=(225, 225, 225, 255), outline=K)             # contraportada
    g.rectangle((5, 1, 25, 29), fill=(250, 250, 248, 255), outline=K)
    g.rectangle((6, 2, 24, 7), fill=color)                                        # cabezal
    g.line((8, 4, 22, 4), fill=(255, 255, 255, 255)); g.line((8, 6, 17, 6), fill=(255, 255, 255, 255))
    g.rectangle((7, 9, 23, 24), fill=tono(color, 1.0)[:3] + (90,))
    claro = tuple(int(v + (255 - v) * 0.7) for v in color[:3]) + (255,)
    g.rectangle((7, 9, 23, 24), fill=claro)
    glifos.pegar(im, glifo, 9, 11)
    g.line((7, 26, 21, 26), fill=(120, 120, 120, 255)); g.line((7, 28, 16, 28), fill=(170, 170, 170, 255))
    return im


def diy(color, glifo):
    im = Image.new('RGBA', (32, 32), (0, 0, 0, 0)); g = ImageDraw.Draw(im)
    g.rectangle((6, 3, 26, 29), fill=(238, 226, 190, 255), outline=K)            # papel
    g.rectangle((7, 4, 9, 28), fill=color)                                        # lomo del color del tema
    for y in (8, 23): g.rectangle((8, y, 9, y + 1), fill=(150, 150, 155, 255))    # grapas
    texto(im, 'DIY', 13, 5, (30, 30, 30, 255))
    g.line((21, 7, 24, 7), fill=tono(color, 1.0))
    glifos.pegar(im, glifo, 11, 13)
    return im


def vhs(color, glifo):
    im = Image.new('RGBA', (32, 32), (0, 0, 0, 0)); g = ImageDraw.Draw(im)
    g.rectangle((1, 5, 30, 27), fill=(38, 38, 42, 255), outline=K)
    g.rectangle((4, 6, 27, 21), fill=(245, 245, 240, 255), outline=K)            # etiqueta
    g.rectangle((5, 7, 8, 20), fill=color)
    glifos.pegar(im, glifo, 12, 8)
    for x in (7, 20):                                                            # carretes
        g.ellipse((x, 22, x + 4, 26), fill=(80, 80, 86, 255), outline=K)
        g.point((x + 2, 24), fill=(200, 200, 200, 255))
    g.rectangle((13, 22, 18, 26), fill=(60, 60, 66, 255))
    return im


COL_TEMA = {'huerto': (90, 160, 60), 'carbon': (70, 70, 74), 'carpinteria': (160, 110, 60), 'costura': (200, 90, 150),
            'pesca_caza': (60, 130, 170), 'cocina': (230, 140, 40), 'cocina_elaborada': (235, 185, 60), 'albanileria': (180, 85, 60),
            'herreria': (120, 120, 132), 'herreria_avanzada': (60, 190, 195), 'mecanica': (200, 60, 50), 'quimica': (140, 195, 50),
            'electronica': (225, 195, 40), 'medicina': (210, 40, 40), 'explosivos': (170, 30, 30), 'armas': (95, 105, 60),
            'caza': (120, 90, 50), 'refuerzos_1': (150, 110, 70), 'refuerzos_2': (110, 116, 126)}
COL_HAB = {'combate': (150, 35, 35), 'punteria': (45, 55, 45), 'mineria': (90, 90, 100), 'tala': (110, 75, 40), 'agricultura': (60, 140, 50),
           'pesca': (40, 120, 140), 'cocina': (200, 110, 30), 'primeros_auxilios': (200, 200, 200), 'atletismo': (50, 100, 200),
           'costura': (190, 90, 140), 'herreria': (110, 110, 122), 'mecanica': (190, 55, 45), 'carpinteria': (150, 100, 55),
           'albanileria': (170, 80, 55), 'electronica': (215, 185, 40), 'quimica': (120, 175, 45)}
CAT_TEMA = {l.split('|')[0]: l.split('|')[2] for l in open(os.path.join(AQUI, '..', 'categorias.txt')).read().split('\n') if l}


def todos():
    out = {}
    for h, gl in glifos.HABILIDAD.items():
        for v in range(1, 6): out[f'libro_{h}_{v}'] = libro(COL_HAB[h] + (255,), gl, v)
    import re
    src = open(os.path.join(AQUI, '..', '..', 'src', 'main', 'java', 'com', 'imcraft', 'profesiones', 'data', 'Magazines.java')).read()
    for r in re.findall(r'new Magazine\("([a-z_0-9]+)"', src):
        if r in glifos.REVISTA: out[f'revista_{r}'] = revista(COL_TEMA[r] + (255,), glifos.REVISTA[r])
    for t, gl in glifos.TEMA.items(): out[f'vhs_{t}'] = vhs(COL_TEMA[t] + (255,), gl)
    for c, gl in glifos.CATEGORIA.items(): out[f'diy_{c}'] = diy(COL_TEMA[CAT_TEMA[c]] + (255,), gl)
    return out


if __name__ == '__main__':
    ims = todos()
    if '--solo-hoja' not in sys.argv:
        import json
        MOD = os.path.join(TEX, '..', '..', 'models', 'item')
        for k, im in ims.items():
            im.save(os.path.join(TEX, k + '.png'))
            json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': 'imcraftprof:item/' + k}},
                      open(os.path.join(MOD, k + '.json'), 'w'), indent=1)
    print(len(ims))

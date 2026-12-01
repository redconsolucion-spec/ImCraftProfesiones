"""Libros, revistas, libritos DIY y casetes VHS en 3D: textura (32x32) + modelo de objeto con cajas.
Vista previa: python3 tools/iconos/modelos3d.py --vista salida.png   ·   Escribir al mod: python3 tools/iconos/modelos3d.py --escribir"""
import os, sys, json, re
from PIL import Image, ImageDraw
AQUI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, AQUI)
import glifos
from plantillas import texto, ancho, ROMANO, COL_TEMA, COL_HAB, CAT_TEMA, tono

RES = os.path.join(AQUI, '..', '..', 'src', 'main', 'resources', 'assets', 'imcraftprof')
K = (25, 25, 28, 255)
CREMA = (238, 230, 205, 255)
DISPLAY = {
    'gui': {'rotation': [15, 25, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
    'head': {'rotation': [0, 180, 0], 'translation': [0, 13, 7], 'scale': [1, 1, 1]},
    'thirdperson_righthand': {'rotation': [10, -30, 0], 'translation': [0, 2, 1], 'scale': [0.5, 0.5, 0.5]},
    'thirdperson_lefthand': {'rotation': [10, 30, 0], 'translation': [0, 2, 1], 'scale': [0.5, 0.5, 0.5]},
    'firstperson_righthand': {'rotation': [0, -20, 5], 'translation': [1, 3, 0], 'scale': [0.6, 0.6, 0.6]},
    'firstperson_lefthand': {'rotation': [0, 20, -5], 'translation': [1, 3, 0], 'scale': [0.6, 0.6, 0.6]},
}


def caja(fr, to, caras):
    return {'from': fr, 'to': to, 'faces': {k: {'uv': v[0], 'texture': '#t', **({'rotation': v[1]} if len(v) > 1 else {})}
                                             for k, v in caras.items()}}


# ------------------------------------------------------------------ libro
def tex_libro(color, glifo, vol):
    im = Image.new('RGBA', (32, 32), color); g = ImageDraw.Draw(im)
    oscuro, claro = tono(color, 0.6), tono(color, 1.3)
    g.rectangle((0, 0, 19, 27), outline=oscuro)                       # portada (0..20 x 0..28)
    g.rectangle((3, 3, 16, 16), fill=CREMA, outline=oscuro)
    glifos.pegar(im, glifo, 4, 4)
    r = ROMANO[vol]
    texto(im, r, 10 - ancho(r) // 2, 20, (250, 210, 70, 255), K)
    g.rectangle((20, 0, 23, 27), fill=oscuro)                         # lomo
    for y in (2, 25): g.line((20, y, 23, y), fill=(220, 180, 60, 255))
    g.rectangle((24, 0, 31, 27), fill=CREMA)                          # hojas (canto)
    for x in range(25, 32, 2): g.line((x, 0, x, 27), fill=(205, 196, 170, 255))
    g.rectangle((0, 28, 19, 31), fill=CREMA)                          # hojas arriba/abajo
    for y in (29, 31): g.line((0, y, 19, y), fill=(205, 196, 170, 255))
    g.rectangle((20, 28, 31, 31), fill=color)                         # contraportada lisa
    return im


def mod_libro():
    return [caja([3, 1, 6], [13, 15, 10], {'south': ([0, 0, 10, 14],), 'north': ([10, 14, 16, 16],), 'west': ([10, 0, 12, 14],),
                                             'east': ([12, 0, 16, 14],), 'up': ([0, 14, 10, 16],), 'down': ([0, 14, 10, 16],)})]


# ------------------------------------------------------------------ revista
def tex_revista(color, glifo):
    im = Image.new('RGBA', (32, 32), (250, 250, 248, 255)); g = ImageDraw.Draw(im)
    g.rectangle((0, 0, 19, 27), fill=(250, 250, 248, 255), outline=(180, 180, 180, 255))
    g.rectangle((0, 0, 19, 5), fill=color)
    g.line((2, 2, 15, 2), fill=(255, 255, 255, 255)); g.line((2, 4, 10, 4), fill=(255, 255, 255, 255))
    claro = tuple(int(v + (255 - v) * 0.7) for v in color[:3]) + (255,)
    g.rectangle((1, 7, 18, 22), fill=claro)
    glifos.pegar(im, glifo, 4, 9)
    g.line((2, 24, 15, 24), fill=(120, 120, 120, 255)); g.line((2, 26, 10, 26), fill=(170, 170, 170, 255))
    g.rectangle((20, 0, 31, 31), fill=(230, 230, 228, 255))           # cantos
    for x in range(20, 32, 2): g.line((x, 0, x, 31), fill=(205, 205, 205, 255))
    g.rectangle((0, 28, 19, 31), fill=color)                          # contraportada
    return im


def mod_revista():
    return [caja([3, 1, 7.5], [13, 15, 8.5], {'south': ([0, 0, 10, 14],), 'north': ([0, 14, 10, 16],), 'west': ([10, 0, 11, 14],),
                                                'east': ([11, 0, 12, 14],), 'up': ([10, 0, 15, 1],), 'down': ([10, 0, 15, 1],)})]


# ------------------------------------------------------------------ librito DIY
def tex_diy(color, glifo):
    im = Image.new('RGBA', (32, 32), (238, 226, 190, 255)); g = ImageDraw.Draw(im)
    g.rectangle((0, 0, 17, 25), fill=(238, 226, 190, 255), outline=(170, 155, 120, 255))   # portada 18x26
    g.rectangle((0, 0, 2, 25), fill=color)
    for y in (5, 19): g.rectangle((1, y, 2, y + 1), fill=(160, 160, 165, 255))
    texto(im, 'DIY', 6, 2, (30, 30, 30, 255))
    g.line((14, 4, 16, 4), fill=color)
    glifos.pegar(im, glifo, 4, 10)
    g.rectangle((18, 0, 31, 31), fill=(232, 222, 192, 255))
    for x in range(18, 32, 2): g.line((x, 0, x, 31), fill=(210, 198, 165, 255))
    g.rectangle((0, 26, 17, 31), fill=color)
    return im


def mod_diy():
    return [caja([3.5, 1.5, 7.6], [12.5, 14.5, 8.4], {'south': ([0, 0, 9, 13],), 'north': ([0, 13, 9, 16],), 'west': ([0, 0, 1, 13],),
                                                       'east': ([9, 0, 10, 13],), 'up': ([9, 0, 14, 1],), 'down': ([9, 0, 14, 1],)})]


# ------------------------------------------------------------------ VHS
def tex_vhs(color, glifo):
    negro, gris = (38, 38, 42, 255), (60, 60, 66, 255)
    im = Image.new('RGBA', (32, 32), negro); g = ImageDraw.Draw(im)
    g.rectangle((2, 1, 25, 12), fill=(245, 245, 240, 255), outline=K)            # etiqueta (frente 0..28 x 0..16)
    g.rectangle((3, 2, 6, 11), fill=color)
    glifos.pegar(im, glifo, 10, 1)
    for x in (6, 19):
        g.ellipse((x, 12, x + 3, 15), fill=(80, 80, 86, 255)); g.point((x + 1, 13), fill=(200, 200, 200, 255))
    g.rectangle((0, 16, 31, 31), fill=negro)                                      # lados
    for x in range(1, 32, 4): g.line((x, 17, x, 30), fill=gris)
    return im


def mod_vhs():
    return [caja([1, 4, 6.75], [15, 12, 9.25], {'south': ([0, 0, 14, 8],), 'north': ([0, 8, 14, 16],), 'west': ([0, 8, 1.25, 16],),
                                                  'east': ([2, 8, 3.25, 16],), 'up': ([0, 8, 14, 9.25],), 'down': ([0, 8, 14, 9.25],)})]


# ------------------------------------------------------------------ todos
def todos():
    out = {}
    for h, gl in glifos.HABILIDAD.items():
        for v in range(1, 6): out[f'libro_{h}_{v}'] = (tex_libro(COL_HAB[h] + (255,), gl, v), mod_libro())
    src = open(os.path.join(AQUI, '..', '..', 'src', 'main', 'java', 'com', 'imcraft', 'profesiones', 'data', 'Magazines.java')).read()
    for r in re.findall(r'new Magazine\("([a-z_0-9]+)"', src):
        if r in glifos.REVISTA: out[f'revista_{r}'] = (tex_revista(COL_TEMA[r] + (255,), glifos.REVISTA[r]), mod_revista())
    for t, gl in glifos.TEMA.items(): out[f'vhs_{t}'] = (tex_vhs(COL_TEMA[t] + (255,), gl), mod_vhs())
    for c, gl in glifos.CATEGORIA.items(): out[f'diy_{c}'] = (tex_diy(COL_TEMA[CAT_TEMA[c]] + (255,), gl), mod_diy())
    return out


def render(tex, elementos, tam=160):
    sys.path.insert(0, os.path.join(AQUI, '..', 'autos_vista'))
    from autos import caja as cj, dibujar
    caras = []
    for e in elementos:
        info = {k: (v['uv'], v.get('rotation', 0)) for k, v in e['faces'].items()}
        caras += cj(e['from'], e['to'], (128, 128, 128), None, set(e['faces'].keys()), 255, tex=(tex, info))
    im = dibujar(caras, 25, pitch=15, esc=tam / 18, W=tam, H=tam, titulo='')
    return im


if __name__ == '__main__':
    todo = todos()
    if '--escribir' in sys.argv:
        for k, (tex, els) in todo.items():
            tex.save(os.path.join(RES, 'textures', 'item', k + '.png'))
            json.dump({'textures': {'t': 'imcraftprof:item/' + k, 'particle': 'imcraftprof:item/' + k}, 'elements': els,
                       'display': DISPLAY, 'gui_light': 'front'}, open(os.path.join(RES, 'models', 'item', k + '.json'), 'w'), indent=1)
        print('escritos', len(todo))
    if '--vista' in sys.argv:
        sal = sys.argv[sys.argv.index('--vista') + 1]
        from PIL import ImageFont
        font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 12)
        fb = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 18)
        grupos = [('Libros (volumen I a V)', [k for k in todo if k.startswith('libro_') and (k.endswith('_1') or k.startswith('libro_mecanica')
                                                                                                or k.startswith('libro_primeros'))]),
                  ('Revistas', [k for k in todo if k.startswith('revista_')]),
                  ('Videos VHS', [k for k in todo if k.startswith('vhs_')]),
                  ('Libritos DIY', [k for k in todo if k.startswith('diy_')])]
        hojas = []
        for tit, ks in grupos:
            cols = 9; T = 120
            rows = (len(ks) + cols - 1) // cols
            h = Image.new('RGB', (cols * T + 10, 34 + rows * (T + 18)), (232, 236, 240)); d = ImageDraw.Draw(h)
            d.text((10, 6), f'{tit} ({len(ks)})', fill=(30, 30, 30), font=fb)
            for i, k in enumerate(ks):
                im = render(*todo[k], tam=T)
                x = 5 + (i % cols) * T; y = 34 + (i // cols) * (T + 18)
                h.paste(im.resize((T, T)), (x, y))
                n = k.split('_', 1)[1].replace('_', ' ')
                d.text((x + T // 2, y + T + 2), n[:20], fill=(30, 30, 30), font=font, anchor='ma')
            hojas.append(h)
        W = max(h.width for h in hojas); H = sum(h.height for h in hojas)
        out = Image.new('RGB', (W, H), (232, 236, 240)); y = 0
        for h in hojas: out.paste(h, (0, y)); y += h.height
        out.save(sal); print(out.size)

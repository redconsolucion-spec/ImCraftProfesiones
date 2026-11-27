"""Muebles 3D propios de ImCraft: taquillas, cajas militares y de munición, anaquel metálico, cajas de cartón y
estantería de libros.

Cada mueble se define aquí una sola vez (cubos en coordenadas de modelo de bloque: x 0..16 oeste→este,
y 0..32 hacia arriba, z 0..16 norte→sur; el FRENTE es el lado norte) y de ahí salen:
  - textura (atlas de 64×64 con mosaicos de 16×16 pintados aquí mismo),
  - modelos JSON de bloque (uno por estado: vacío/algo/lleno, cantidad, mitad de abajo/arriba),
  - blockstates (girados según "facing"),
  - para los animados (puertas/tapas): modelo GeckoLib (.geo.json) y animaciones "abrir"/"cerrar",
  - imágenes de presentación (render isométrico propio) con: python3 tools/muebles3d.py --imagenes DIR

Uso: python3 tools/muebles3d.py            (escribe los recursos en src/main/resources/assets/imcraftprof)
"""
import json
import math
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "..", "src", "main", "resources", "assets", "imcraftprof")
NS = "imcraftprof"
FACES = ("north", "south", "east", "west", "up", "down")
ROT_Y = {"north": 0, "east": 90, "south": 180, "west": 270}

# Sentido de giro de las animaciones en GeckoLib (si una puerta abre hacia adentro, cambiar el signo aquí).
GECKO_SIGN_Y = -1
GECKO_SIGN_X = -1


# ============================================================================================== texturas

def noise(img, amt=7, seed=0):
    rnd = random.Random(seed)
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            d = rnd.randint(-amt, amt)
            px[x, y] = (max(0, min(255, r + d)), max(0, min(255, g + d)), max(0, min(255, b + d)), a)
    return img


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (255,)


def t_metal(c):
    def f(d, im):
        d.rectangle([0, 0, 15, 15], fill=c)
        d.rectangle([0, 0, 15, 15], outline=shade(c, 0.8))
        for x in (5, 10):
            d.point([(x, 2), (x, 13)], fill=shade(c, 0.7))
    return f


def t_door(c, vents=True):
    def f(d, im):
        d.rectangle([0, 0, 15, 15], fill=c)
        d.rectangle([0, 0, 15, 15], outline=shade(c, 0.7))
        d.rectangle([1, 1, 14, 14], outline=shade(c, 1.12))
        if vents:
            for y in (2, 4, 6):
                d.line([4, y, 11, y], fill=shade(c, 0.55))
                d.line([4, y + 1, 11, y + 1], fill=shade(c, 1.15))
            for y in (11, 13):
                d.line([4, y, 11, y], fill=shade(c, 0.55))
        d.rectangle([7, 8, 8, 9], fill=shade(c, 0.6))
    return f


def t_solid(c, edge=0.8):
    def f(d, im):
        d.rectangle([0, 0, 15, 15], fill=c)
        if edge:
            d.rectangle([0, 0, 15, 15], outline=shade(c, edge))
    return f


def t_planks(c, stencil=None):
    def f(d, im):
        d.rectangle([0, 0, 15, 15], fill=c)
        for y in (3, 7, 11, 15):
            d.line([0, y, 15, y], fill=shade(c, 0.7))
        d.rectangle([0, 0, 15, 15], outline=shade(c, 0.6))
        if stencil:
            col = stencil
            # letras de plantilla simples (tres bloques y una franja)
            for x0 in (3, 7, 11):
                d.rectangle([x0, 5, x0 + 2, 9], outline=col)
            d.line([3, 11, 13, 11], fill=col)
    return f


def t_cardboard(c, tape=True, top=False):
    def f(d, im):
        d.rectangle([0, 0, 15, 15], fill=c)
        d.rectangle([0, 0, 15, 15], outline=shade(c, 0.75))
        if tape:
            if top:
                d.rectangle([6, 0, 9, 15], fill=(196, 170, 120, 255))
            else:
                d.rectangle([6, 0, 9, 3], fill=(196, 170, 120, 255))
        if not top:
            d.line([2, 10, 6, 10], fill=shade(c, 0.6))
            d.line([2, 12, 9, 12], fill=shade(c, 0.6))
    return f


def t_books(seed):
    def f(d, im):
        rnd = random.Random(seed)
        d.rectangle([0, 0, 15, 15], fill=(40, 28, 18, 255))
        x = 0
        cols = [(150, 40, 35), (40, 70, 140), (50, 110, 60), (170, 130, 40), (110, 60, 120), (200, 190, 170),
                (90, 50, 30), (30, 30, 35)]
        while x < 16:
            w = rnd.choice((1, 2, 2, 3))
            h = rnd.randint(11, 16)
            c = cols[rnd.randrange(len(cols))] + (255,)
            d.rectangle([x, 16 - h, min(15, x + w - 1), 15], fill=c)
            d.line([x, 16 - h + 2, min(15, x + w - 1), 16 - h + 2], fill=shade(c, 1.3))
            x += w
    return f


def t_jerry(c):
    def f(d, im):
        d.rectangle([0, 0, 15, 15], fill=c)
        d.rectangle([0, 0, 15, 15], outline=shade(c, 0.7))
        d.line([2, 2, 13, 13], fill=shade(c, 0.75))
        d.line([13, 2, 2, 13], fill=shade(c, 0.75))
    return f


def t_perforated(c):
    def f(d, im):
        d.rectangle([0, 0, 15, 15], fill=c)
        for y in range(2, 15, 3):
            for x in range(2, 15, 3):
                d.point((x, y), fill=shade(c, 0.55))
    return f


def atlas(name, tiles, seed=1):
    """tiles: lista de (material, pintor). Devuelve {material: (col, fila)} y guarda el png."""
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    pos = {}
    for i, (mat, painter) in enumerate(tiles):
        c, r = i % 4, i // 4
        tile = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        painter(ImageDraw.Draw(tile), tile)
        noise(tile, 5, seed + i)
        im.paste(tile, (c * 16, r * 16))
        pos[mat] = (c, r)
    os.makedirs(os.path.join(ASSETS, "textures", "block"), exist_ok=True)
    im.save(os.path.join(ASSETS, "textures", "block", name + ".png"))
    return im, pos


# ============================================================================================== cubos

def C(fr, to, mat, bone=None, faces=None):
    """Cubo: mat = material para todas las caras; faces = {cara: material} para cambiar algunas."""
    f = {k: mat for k in FACES}
    if faces:
        f.update(faces)
    return {"from": list(fr), "to": list(to), "faces": f, "bone": bone}


class Mueble:
    def __init__(self, name, tex, cubes, bones=None, anim=None):
        self.name, self.tex, self.cubes = name, tex, cubes
        self.bones = bones or {}         # nombre -> pivote (coords de modelo)
        self.anim = anim or {}           # nombre -> rotación abierta [x, y, z] (grados, convención de modelo)


def json_model(cubes, tex, pos, yoff=0, display=None):
    els = []
    for cb in cubes:
        fr = [cb["from"][0], cb["from"][1] - yoff, cb["from"][2]]
        to = [cb["to"][0], cb["to"][1] - yoff, cb["to"][2]]
        faces = {}
        for f, mat in cb["faces"].items():
            if mat is None:
                continue
            c, r = pos[mat]
            faces[f] = {"uv": [c * 4, r * 4, c * 4 + 4, r * 4 + 4], "texture": "#t"}
        els.append({"from": fr, "to": to, "faces": faces})
    m = {"parent": "block/block", "textures": {"t": f"{NS}:block/{tex}", "particle": f"{NS}:block/{tex}"}, "elements": els}
    if display:
        m["display"] = display
    return m


def split_halves(cubes):
    """Parte los cubos de un mueble de 2 de alto en la mitad de abajo (y<16) y la de arriba (y>=16)."""
    lo, hi = [], []
    for cb in cubes:
        y0, y1 = cb["from"][1], cb["to"][1]
        if y1 <= 16:
            lo.append(cb)
        elif y0 >= 16:
            hi.append(cb)
        else:
            a = dict(cb, to=[cb["to"][0], 16, cb["to"][2]], faces=dict(cb["faces"], up=None))
            b = dict(cb, **{"from": [cb["from"][0], 16, cb["from"][2]]}, faces=dict(cb["faces"], down=None))
            lo.append(a)
            hi.append(b)
    return lo, hi


def geo_model(m, pos):
    bones = {"raiz": {"name": "raiz", "pivot": [0, 0, 0], "cubes": []}}
    for b, pv in m.bones.items():
        bones[b] = {"name": b, "parent": "raiz", "pivot": [8 - pv[0], pv[1], pv[2] - 8], "cubes": []}
    swap = {"east": "west", "west": "east"}
    for cb in m.cubes:
        fr, to = cb["from"], cb["to"]
        uv = {}
        for f, mat in cb["faces"].items():
            if mat is None:
                continue
            c, r = pos[mat]
            uv[swap.get(f, f)] = {"uv": [c * 16, r * 16], "uv_size": [16, 16]}
        cube = {"origin": [8 - to[0], fr[1], fr[2] - 8], "size": [to[0] - fr[0], to[1] - fr[1], to[2] - fr[2]], "uv": uv}
        bones[cb["bone"] or "raiz"]["cubes"].append(cube)
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": f"geometry.{NS}.{m.name}", "texture_width": 64, "texture_height": 64,
                        "visible_bounds_width": 3, "visible_bounds_height": 3, "visible_bounds_offset": [0, 1.5, 0]},
        "bones": list(bones.values())}]}


def geo_anim(m):
    def rot(r, k):
        return [GECKO_SIGN_X * r[0] * k, GECKO_SIGN_Y * r[1] * k, r[2] * k]
    ab, ce = {}, {}
    for b, r in m.anim.items():
        ab[b] = {"rotation": {"0.0": rot(r, 0), "0.35": rot(r, 1)}}
        ce[b] = {"rotation": {"0.0": rot(r, 1), "0.3": rot(r, 0)}}
    return {"format_version": "1.8.0", "animations": {
        "abrir": {"loop": "hold_on_last_frame", "animation_length": 0.35, "bones": ab},
        "cerrar": {"loop": "hold_on_last_frame", "animation_length": 0.3, "bones": ce}}}


def write(path, obj):
    path = os.path.join(ASSETS, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w"), indent=1)


def variants(states):
    """states: lista de (dict de propiedades sin facing, modelo). Devuelve el blockstate con los 4 giros."""
    out = {}
    for props, model in states:
        for f, r in ROT_Y.items():
            key = ",".join(f"{k}={v}" for k, v in sorted(dict(props, facing=f).items()))
            v = {"model": model}
            if r:
                v["y"] = r
            out[key] = v
    return {"variants": out}


ITEM_DISPLAY = {"gui": {"rotation": [30, 225, 0], "scale": [0.42, 0.42, 0.42], "translation": [0, -2.5, 0]},
                "ground": {"scale": [0.25, 0.25, 0.25]}, "fixed": {"scale": [0.4, 0.4, 0.4]},
                "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.3, 0.3, 0.3]},
                "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.3, 0.3, 0.3]}}

# ============================================================================================== muebles

OLIVO = (78, 86, 42, 255)
GRIS = (150, 154, 160, 255)
INTERIOR = (28, 28, 30, 255)
ACERO = (175, 178, 182, 255)
MADERA_OLIVO = (92, 98, 52, 255)
CARTON = (176, 132, 82, 255)


def taquilla(name, body):
    tiles = [("lado", t_metal(body)), ("puerta", t_door(body)), ("interior", t_solid(INTERIOR, 0)),
             ("manija", t_solid(ACERO)), ("techo", t_metal(shade(body, 0.9))), ("repisa", t_perforated(ACERO))]
    im, pos = atlas(name, tiles, seed=len(name))
    cubes = [
        C((1, 0, 14), (15, 31, 15), "lado", faces={"north": "interior"}),
        C((1, 0, 2), (2, 31, 14), "lado", faces={"east": "interior"}),
        C((14, 0, 2), (15, 31, 14), "lado", faces={"west": "interior"}),
        C((1, 30, 2), (15, 31, 14), "techo", faces={"down": "interior"}),
        C((1, 0, 2), (15, 1, 14), "lado", faces={"up": "interior"}),
        C((2, 22, 3), (14, 22.5, 14), "repisa"),
        C((2, 27, 8), (14, 27.5, 8.5), "manija"),
        C((1, 0, 1), (15, 31, 2), "lado", bone="puerta", faces={"north": "puerta", "south": "interior"}),
        C((12, 13, 0.4), (13, 18, 1), "manija", bone="puerta"),
    ]
    return Mueble(name, name, cubes, bones={"puerta": (1, 0, 1.5)}, anim={"puerta": (0, 100, 0)}), im, pos


def caja_militar():
    name = "caja_militar"
    tiles = [("madera", t_planks(MADERA_OLIVO)), ("frente", t_planks(MADERA_OLIVO, stencil=(225, 220, 190, 255))),
             ("tapa", t_planks(shade(MADERA_OLIVO, 1.06))), ("interior", t_solid((52, 40, 26, 255), 0)),
             ("herraje", t_solid((70, 70, 72, 255)))]
    im, pos = atlas(name, tiles, 3)
    cubes = [
        C((1, 0, 2), (15, 9, 14), "madera", faces={"north": "frente", "up": "interior"}),
        C((3, 0, 1.8), (4, 9, 14.2), "herraje"),
        C((12, 0, 1.8), (13, 9, 14.2), "herraje"),
        C((0.6, 3, 7), (1, 5, 9), "herraje"), C((15, 3, 7), (15.4, 5, 9), "herraje"),
        C((1, 9, 2), (15, 11.5, 14), "madera", bone="tapa", faces={"up": "tapa", "down": "interior"}),
        C((7, 7.5, 1.5), (9, 10.5, 2), "herraje", bone="tapa"),
    ]
    return Mueble(name, name, cubes, bones={"tapa": (8, 9, 14)}, anim={"tapa": (100, 0, 0)}), im, pos


def caja_municion():
    name = "caja_municion"
    tiles = [("metal", t_metal(OLIVO)), ("frente", t_planks(OLIVO, stencil=(230, 200, 60, 255))),
             ("tapa", t_metal(shade(OLIVO, 1.08))), ("interior", t_solid(INTERIOR, 0)), ("asa", t_solid((60, 60, 62, 255)))]
    im, pos = atlas(name, tiles, 5)
    cubes = [
        C((4, 0, 5), (12, 5, 11), "metal", faces={"north": "frente", "up": "interior"}),
        C((4, 5, 5), (12, 6, 11), "tapa", bone="tapa", faces={"down": "interior"}),
        C((6, 6, 7.6), (10, 6.8, 8.4), "asa", bone="tapa"),
        C((7.4, 3.5, 4.6), (8.6, 6, 5), "asa", bone="tapa"),
    ]
    return Mueble(name, name, cubes, bones={"tapa": (8, 5, 11)}, anim={"tapa": (100, 0, 0)}), im, pos


def anaquel_cubes(carga):
    cubes = []
    for x in (1, 14):
        for z in (2, 13):
            cubes.append(C((x, 0, z), (x + 1, 32, z + 1), "poste"))
    for y in (1, 10.5, 20.5, 30):
        cubes.append(C((1, y, 2), (15, y + 1, 14), "repisa"))
    levels = [2, 11.5, 21.5]
    if carga == "vacio":
        return cubes
    full = carga == "lleno"
    items = []
    for li, y in enumerate(levels):
        slots = [2, 7, 11] if full else ([2] if li == 0 else ([8] if li == 2 else []))
        for k, x in enumerate(slots):
            kind = (li + k) % 3
            if kind == 0:
                items.append(C((x, y, 4), (x + 4, y + 5, 12), "carton", faces={"up": "carton_tapa"}))
            elif kind == 1:
                items.append(C((x, y, 5), (x + 3, y + 6, 10), "bidon", faces={"up": "bidon_tapa"}))
                items.append(C((x + 1, y + 6, 6), (x + 2, y + 7, 7), "bidon_tapa"))
            else:
                items.append(C((x, y, 4), (x + 3, y + 4, 8), "lata"))
                items.append(C((x, y, 9), (x + 3, y + 4, 13), "carton", faces={"up": "carton_tapa"}))
    return cubes + items


def anaquel():
    name = "anaquel_metalico"
    tiles = [("poste", t_metal((96, 100, 106, 255))), ("repisa", t_perforated((130, 134, 140, 255))),
             ("carton", t_cardboard(CARTON)), ("carton_tapa", t_cardboard(CARTON, top=True)),
             ("bidon", t_jerry((170, 40, 32, 255))), ("bidon_tapa", t_solid((60, 60, 60, 255))),
             ("lata", t_metal((70, 110, 160, 255)))]
    im, pos = atlas(name, tiles, 7)
    return name, im, pos


def carton_cubes(n, carga):
    boxes = [((2, 0, 2), (14, 6, 14)), ((3, 6, 3), (13, 11, 13)), ((4, 11, 4), (12, 15, 12))][:n]
    cubes = []
    for i, (fr, to) in enumerate(boxes):
        top = i == n - 1
        if top and carga == "vacio":
            # la de arriba abierta y vacía: sin tapa y con las solapas hacia afuera
            cubes.append(C(fr, to, "carton", faces={"up": "carton_dentro"}))
            x0, y1, z0 = fr[0], to[1], fr[2]
            x1, z1 = to[0], to[2]
            cubes.append(C((x0, y1 - 0.5, z0 - 3), (x1, y1, z0), "carton_solapa"))
            cubes.append(C((x0, y1 - 0.5, z1), (x1, y1, z1 + 3), "carton_solapa"))
        else:
            cubes.append(C(fr, to, "carton", faces={"up": "carton_tapa"}))
    return cubes


def carton():
    name = "cajas_carton"
    tiles = [("carton", t_cardboard(CARTON)), ("carton_tapa", t_cardboard(CARTON, top=True)),
             ("carton_dentro", t_solid((92, 66, 40, 255), 0.7)), ("carton_solapa", t_cardboard(shade(CARTON, 1.05), tape=False, top=True))]
    im, pos = atlas(name, tiles, 9)
    return name, im, pos


def estanteria_cubes(carga):
    cubes = [
        C((0, 0, 15), (16, 16, 16), "madera", faces={"north": "fondo"}),
        C((0, 0, 2), (1, 16, 15), "madera"), C((15, 0, 2), (16, 16, 15), "madera"),
        C((0, 15, 2), (16, 16, 15), "madera_top", faces={"down": "madera"}),
        C((0, 0, 2), (16, 1, 15), "madera"),
        C((1, 7.5, 2), (15, 8.5, 15), "madera"),
    ]
    if carga == "vacio":
        return cubes
    rows = [(1, 7.5), (8.5, 15)]
    for i, (y0, y1) in enumerate(rows):
        if carga == "lleno":
            xs = [(1, 8), (8, 15)]
        else:
            xs = [(1, 7)] if i == 0 else [(9, 13)]
        for k, (x0, x1) in enumerate(xs):
            cubes.append(C((x0, y0, 5), (x1, y1 - 0.6, 15), "lomos", faces={"north": "libros" if (i + k) % 2 == 0 else "libros2"}))
    return cubes


def estanteria():
    name = "estanteria_libros"
    tiles = [("madera", t_planks((112, 78, 44, 255))), ("fondo", t_solid((48, 34, 22, 255), 0)),
             ("madera_top", t_planks((124, 88, 50, 255))), ("libros", t_books(11)), ("libros2", t_books(29)),
             ("lomos", t_solid((120, 100, 80, 255)))]
    im, pos = atlas(name, tiles, 13)
    return name, im, pos


# ============================================================================================== escribir todo

ANIMADOS = []    # (Mueble, im, pos)
ESTATICOS = {}   # nombre -> (im, pos)


def build():
    for m, im, pos in (taquilla("taquilla_militar", OLIVO), taquilla("taquilla_personal", GRIS), caja_militar(), caja_municion()):
        ANIMADOS.append((m, im, pos))
        write(f"geo/block/{m.name}.geo.json", geo_model(m, pos))
        write(f"animations/block/{m.name}.animation.json", geo_anim(m))
        write(f"models/block/{m.name}.json", json_model(m.cubes, m.tex, pos, display=ITEM_DISPLAY))
        write(f"models/block/{m.name}_particula.json", {"textures": {"particle": f"{NS}:block/{m.tex}"}})
        write(f"models/item/{m.name}.json", {"parent": f"{NS}:block/{m.name}"})
        tall = m.name.startswith("taquilla")
        st = []
        for op in ("false", "true"):
            for half in (("lower", "upper") if tall else (None,)):
                p = {"open": op}
                if half:
                    p["half"] = half
                st.append((p, f"{NS}:block/{m.name}_particula"))
        write(f"blockstates/{m.name}.json", variants(st))

    name, im, pos = anaquel()
    ESTATICOS[name] = (im, pos)
    st = []
    for carga in ("vacio", "algo", "lleno"):
        cubes = anaquel_cubes(carga)
        lo, hi = split_halves(cubes)
        write(f"models/block/{name}_{carga}_abajo.json", json_model(lo, name, pos))
        write(f"models/block/{name}_{carga}_arriba.json", json_model(hi, name, pos, yoff=16))
        st.append(({"carga": carga, "half": "lower"}, f"{NS}:block/{name}_{carga}_abajo"))
        st.append(({"carga": carga, "half": "upper"}, f"{NS}:block/{name}_{carga}_arriba"))
    write(f"models/block/{name}_item.json", json_model(anaquel_cubes("lleno"), name, pos, display=ITEM_DISPLAY))
    write(f"models/item/{name}.json", {"parent": f"{NS}:block/{name}_item"})
    write(f"blockstates/{name}.json", variants(st))

    name, im, pos = carton()
    ESTATICOS[name] = (im, pos)
    st = []
    for n in (1, 2, 3):
        for carga in ("vacio", "algo", "lleno"):
            vis = "vacio" if carga == "vacio" else "lleno"
            write(f"models/block/{name}_{n}_{vis}.json", json_model(carton_cubes(n, vis), name, pos))
            st.append(({"cantidad": str(n), "carga": carga}, f"{NS}:block/{name}_{n}_{vis}"))
    write(f"models/item/{name}.json", {"parent": f"{NS}:block/{name}_2_lleno"})
    write(f"blockstates/{name}.json", variants(st))

    name, im, pos = estanteria()
    ESTATICOS[name] = (im, pos)
    st = []
    for carga in ("vacio", "algo", "lleno"):
        write(f"models/block/{name}_{carga}.json", json_model(estanteria_cubes(carga), name, pos))
        st.append(({"carga": carga}, f"{NS}:block/{name}_{carga}"))
    write(f"models/item/{name}.json", {"parent": f"{NS}:block/{name}_lleno"})
    write(f"blockstates/{name}.json", variants(st))


# ============================================================================================== imágenes

def rot_point(p, pivot, r):
    """Gira p alrededor de pivot (grados x, y, z; convención de modelo)."""
    x, y, z = p[0] - pivot[0], p[1] - pivot[1], p[2] - pivot[2]
    ax, ay, az = (math.radians(v) for v in r)
    # X
    y, z = y * math.cos(ax) - z * math.sin(ax), y * math.sin(ax) + z * math.cos(ax)
    # Y
    x, z = x * math.cos(ay) + z * math.sin(ay), -x * math.sin(ay) + z * math.cos(ay)
    return (x + pivot[0], y + pivot[1], z + pivot[2])


FACE_CORNERS = {  # esquinas en orden (arriba-izq, arriba-der, abajo-der, abajo-izq) de la textura vista de frente
    "north": lambda a, b: [(b[0], b[1], a[2]), (a[0], b[1], a[2]), (a[0], a[1], a[2]), (b[0], a[1], a[2])],
    "south": lambda a, b: [(a[0], b[1], b[2]), (b[0], b[1], b[2]), (b[0], a[1], b[2]), (a[0], a[1], b[2])],
    "west": lambda a, b: [(a[0], b[1], a[2]), (a[0], b[1], b[2]), (a[0], a[1], b[2]), (a[0], a[1], a[2])],
    "east": lambda a, b: [(b[0], b[1], b[2]), (b[0], b[1], a[2]), (b[0], a[1], a[2]), (b[0], a[1], b[2])],
    "up": lambda a, b: [(a[0], b[1], a[2]), (b[0], b[1], a[2]), (b[0], b[1], b[2]), (a[0], b[1], b[2])],
    "down": lambda a, b: [(a[0], a[1], b[2]), (b[0], a[1], b[2]), (b[0], a[1], a[2]), (a[0], a[1], a[2])],
}
LIGHT = {"up": 1.0, "north": 0.8, "south": 0.8, "west": 0.62, "east": 0.62, "down": 0.5}
NORMAL = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}


def render(items, scale=14, size=None, yaw=225, pitch=30):
    """items: lista de (cubos, atlas_img, posiciones, desplazamiento (x,y,z) en bloques, bones, anim_abierta)."""
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))

    def proj(p):
        x, y, z = p
        x, z = x - 8, z - 8
        rx = x * cy - z * sy
        rz = x * sy + z * cy
        ry = y * cp - rz * sp
        depth = y * sp + rz * cp
        return (rx * scale, -ry * scale, depth)

    view = None
    polys = []
    for cubes, img, pos, off, bones, anim in items:
        tiles = {m: img.crop((c * 16, r * 16, c * 16 + 16, r * 16 + 16)) for m, (c, r) in pos.items()}
        for cb in cubes:
            a = [cb["from"][i] + off[i] * 16 for i in range(3)]
            b = [cb["to"][i] + off[i] * 16 for i in range(3)]
            bone = cb.get("bone")
            for f, mat in cb["faces"].items():
                if mat is None:
                    continue
                pts = FACE_CORNERS[f](a, b)
                n = NORMAL[f]
                if bone and anim and bone in anim:
                    pv = [bones[bone][i] + off[i] * 16 for i in range(3)]
                    pts = [rot_point(p, pv, anim[bone]) for p in pts]
                    n = rot_point(n, (0, 0, 0), anim[bone])
                pp = [proj(p) for p in pts]
                # cara visible si su normal apunta hacia la cámara
                nx, ny, nz = n
                rx = nx * cy - nz * sy
                rz = nx * sy + nz * cy
                facing = ny * sp + rz * cp
                if facing <= 0.001:
                    continue
                d = sum(p[2] for p in pp) / 4
                polys.append((d, pp, tiles[mat], LIGHT[f]))
    xs = [p[0] for _, pp, _, _ in polys for p in pp]
    ys = [p[1] for _, pp, _, _ in polys for p in pp]
    pad = 10
    W = int(max(xs) - min(xs)) + 2 * pad
    H = int(max(ys) - min(ys)) + 2 * pad
    ox, oy = -min(xs) + pad, -min(ys) + pad
    import numpy as np
    out = np.zeros((H, W, 4), dtype=np.uint8)
    zbuf = np.full((H, W), -1e9)
    YY, XX = np.mgrid[0:H, 0:W]
    for d, pp, tile, light in sorted(polys, key=lambda t: t[0]):
        (x0, y0, _), (x1, y1, _), _, (x3, y3, _) = pp
        x0, y0, x1, y1, x3, y3 = x0 + ox, y0 + oy, x1 + ox, y1 + oy, x3 + ox, y3 + oy
        ux, uy = (x1 - x0) / 16, (y1 - y0) / 16
        vx, vy = (x3 - x0) / 16, (y3 - y0) / 16
        det = ux * vy - uy * vx
        if abs(det) < 1e-6:
            continue
        # salida (X, Y) -> textura (s, t): [X - x0, Y - y0] = s*u + t*v
        ia, ib, ic, id_ = vy / det, -vx / det, -uy / det, ux / det
        coeffs = (ia, ib, -(ia * x0 + ib * y0), ic, id_, -(ic * x0 + id_ * y0))
        t = tile.convert("RGBA")
        lit = Image.eval(t.convert("RGB"), lambda v: int(v * light)).convert("RGBA")
        lit.putalpha(t.getchannel("A"))
        warped = np.array(lit.transform((W, H), Image.AFFINE, coeffs, resample=Image.NEAREST))
        mask = Image.new("L", (W, H), 0)
        ImageDraw.Draw(mask).polygon([(p[0] + ox, p[1] + oy) for p in pp], fill=255)
        m = (np.array(mask) > 0) & (warped[:, :, 3] > 0)
        # profundidad por píxel (plano de la cara)
        z0, z1, z3 = pp[0][2], pp[1][2], pp[3][2]
        sx = ia * (XX - x0) + ib * (YY - y0)
        ty = ic * (XX - x0) + id_ * (YY - y0)
        depth = z0 + (z1 - z0) * sx / 16 + (z3 - z0) * ty / 16
        win = m & (depth >= zbuf - 1e-3)
        out[win] = warped[win]
        zbuf[win] = depth[win]
    return Image.fromarray(out, "RGBA")


def card(title, img, w=260, h=300):
    c = Image.new("RGB", (w, h), (238, 236, 230))
    d = ImageDraw.Draw(c)
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 15)
    img = img.copy()
    img.thumbnail((w - 20, h - 50))
    c.paste(img, ((w - img.width) // 2, 40 + (h - 50 - img.height) // 2), img)
    d.text((10, 10), title, font=font, fill=(40, 40, 40))
    return c


def sheet(cards, cols, title, out):
    w, h = cards[0].width, cards[0].height
    rows = (len(cards) + cols - 1) // cols
    S = Image.new("RGB", (cols * (w + 10) + 10, rows * (h + 10) + 60), (250, 249, 246))
    d = ImageDraw.Draw(S)
    d.text((14, 16), title, font=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 22), fill=(30, 30, 30))
    for i, c in enumerate(cards):
        S.paste(c, (10 + (i % cols) * (w + 10), 60 + (i // cols) * (h + 10)))
    S.save(out)
    return out


def imagenes(outdir):
    os.makedirs(outdir, exist_ok=True)
    files = []
    cards = []
    for m, im, pos in ANIMADOS:
        title = {"taquilla_militar": "Taquilla militar", "taquilla_personal": "Taquilla de personal",
                 "caja_militar": "Caja militar", "caja_municion": "Caja de munición"}[m.name]
        cards.append(card(title + ": cerrada", render([(m.cubes, im, pos, (0, 0, 0), m.bones, None)])))
        cards.append(card(title + ": abierta", render([(m.cubes, im, pos, (0, 0, 0), m.bones, m.anim)])))
    files.append(sheet(cards, 4, "Muebles animados (las puertas y tapas se abren al usarlos)", os.path.join(outdir, "1_animados.png")))
    cards = []
    im, pos = ESTATICOS["anaquel_metalico"]
    for carga, t in (("vacio", "vacío"), ("algo", "con algo"), ("lleno", "lleno")):
        cards.append(card(f"Anaquel: {t}", render([(anaquel_cubes(carga), im, pos, (0, 0, 0), {}, None)])))
    im, pos = ESTATICOS["estanteria_libros"]
    for carga, t in (("vacio", "vacía"), ("algo", "con algo"), ("lleno", "llena")):
        cards.append(card(f"Estantería: {t}", render([(estanteria_cubes(carga), im, pos, (0, 0, 0), {}, None)], scale=16)))
    im, pos = ESTATICOS["cajas_carton"]
    for n in (1, 2, 3):
        cards.append(card(f"Cartón: {n} llena{'s' if n > 1 else ''}", render([(carton_cubes(n, 'lleno'), im, pos, (0, 0, 0), {}, None)], scale=16)))
    cards.append(card("Cartón: saqueada", render([(carton_cubes(2, 'vacio'), im, pos, (0, 0, 0), {}, None)], scale=16)))
    files.append(sheet(cards, 4, "Cambian según lo que tienen adentro", os.path.join(outdir, "2_estados.png")))
    # escena: armería e intendencia
    A = {m.name: (m, im, pos) for m, im, pos in ANIMADOS}
    items = []
    mil = A["taquilla_militar"]
    for i in range(4):
        items.append((mil[0].cubes, mil[1], mil[2], (i, 0, 0), mil[0].bones, mil[0].anim if i == 1 else None))
    cm = A["caja_militar"]
    am = A["caja_municion"]
    for i, (x, z) in enumerate(((0, 2), (1, 2), (0, 3))):
        items.append((cm[0].cubes, cm[1], cm[2], (x, 0, z), cm[0].bones, cm[0].anim if i == 1 else None))
    items.append((cm[0].cubes, cm[1], cm[2], (0, 0.72, 2), cm[0].bones, None))
    items.append((am[0].cubes, am[1], am[2], (1, 0.72, 3), am[0].bones, am[0].anim))
    im, pos = ESTATICOS["anaquel_metalico"]
    for i, c in enumerate(("lleno", "algo", "lleno")):
        items.append((anaquel_cubes(c), im, pos, (4, 0, i + 1), {}, None))
    im, pos = ESTATICOS["cajas_carton"]
    items.append((carton_cubes(3, "lleno"), im, pos, (3, 0, 3), {}, None))
    items.append((carton_cubes(1, "vacio"), im, pos, (2, 0, 3), {}, None))
    scene = render(items, scale=12)
    bg = Image.new("RGB", (scene.width + 40, scene.height + 70), (232, 230, 224))
    ImageDraw.Draw(bg).text((16, 14), "Ejemplo: armería / intendencia", font=ImageFont.truetype(
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 22), fill=(30, 30, 30))
    bg.paste(scene, (20, 55), scene)
    p = os.path.join(outdir, "3_escena.png")
    bg.save(p)
    files.append(p)
    # escena 2: vestidor (taquillas de personal) y biblioteca
    items = []
    per = A["taquilla_personal"]
    for i in range(4):
        items.append((per[0].cubes, per[1], per[2], (i, 0, 0), per[0].bones, per[0].anim if i == 2 else None))
    im, pos = ESTATICOS["estanteria_libros"]
    for i, c in enumerate(("lleno", "algo", "lleno", "vacio")):
        items.append((estanteria_cubes(c), im, pos, (i, 0, 3), {}, None))
        items.append((estanteria_cubes("lleno" if i != 3 else "algo"), im, pos, (i, 1, 3), {}, None))
    scene = render(items, scale=12)
    bg = Image.new("RGB", (scene.width + 40, scene.height + 70), (232, 230, 224))
    ImageDraw.Draw(bg).text((16, 14), "Ejemplo: vestidor y biblioteca", font=ImageFont.truetype(
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 22), fill=(30, 30, 30))
    bg.paste(scene, (20, 55), scene)
    p = os.path.join(outdir, "4_vestidor_biblioteca.png")
    bg.save(p)
    files.append(p)
    return files


if __name__ == "__main__":
    build()
    if "--imagenes" in sys.argv:
        print("\n".join(imagenes(sys.argv[sys.argv.index("--imagenes") + 1])))
    else:
        print("recursos escritos")

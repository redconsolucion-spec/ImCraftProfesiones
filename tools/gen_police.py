"""Estación de policía para Lost Cities (1 chunk, sótano + 2 pisos + azotea).

Genera:
  data/imcraftprof/lostcities/parts/policia_*.json
  data/imcraftprof/lostcities/buildings/policia.json
y vistas previas (planos por piso + isométrica).

Convención de partes de Lost Cities: slices[y][z] = cadena de 16 letras (x).
x: 0 = oeste .. 15 = este; z: 0 = norte .. 15 = sur. Pisos normales: 6 capas (capa 0 = piso).
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

OUT = "/home/claude/imcraftprofesiones/src/main/resources/data/imcraftprof/lostcities"
PREV = "/home/claude/previews"

# ------------------------------------------------------------------ paleta (solo bloques vanilla)
PALETTE = {
    "#": "minecraft:smooth_quartz",                 # relleno / escombro
    "Q": "minecraft:smooth_quartz",                 # muros
    "q": "minecraft:quartz_pillar",                 # esquinas
    "B": "minecraft:blue_concrete",                 # franja azul
    "b": "minecraft:light_blue_concrete",           # detalle
    "G": "minecraft:light_gray_stained_glass",      # ventanas
    "F": "minecraft:polished_andesite",             # piso de oficinas
    "f": "minecraft:white_concrete",                # piso de recepción
    "k": "minecraft:blue_terracotta",               # piso de recepción (ajedrez)
    "c": "minecraft:gray_concrete",                 # piso de celdas / sótano
    "S": "minecraft:sea_lantern",                   # luces de techo
    "T": "minecraft:smooth_quartz_slab[type=top]",  # mostrador / escritorios
    "t": "minecraft:dark_oak_slab[type=top]",       # mesas
    "I": "minecraft:iron_bars[north=true,south=true]",  # barrotes de celda (pared a lo largo de z)
    "i": "minecraft:iron_bars[east=true,west=true]",    # barrotes (pared a lo largo de x)
    "1": "minecraft:dark_oak_door[facing=south,half=lower,hinge=left]",
    "2": "minecraft:dark_oak_door[facing=south,half=upper,hinge=left]",
    "3": "minecraft:dark_oak_door[facing=south,half=lower,hinge=right]",
    "4": "minecraft:dark_oak_door[facing=south,half=upper,hinge=right]",
    "5": "minecraft:iron_door[facing=east,half=lower,hinge=left]",
    "6": "minecraft:iron_door[facing=east,half=upper,hinge=left]",
    "7": "minecraft:dark_oak_door[facing=west,half=lower,hinge=left]",
    "8": "minecraft:dark_oak_door[facing=west,half=upper,hinge=left]",
    "n": "minecraft:quartz_stairs[facing=north,half=bottom]",   # escalera que sube hacia el norte
    "h": "minecraft:dark_oak_stairs[facing=south,half=bottom]", # silla mirando al norte
    "H": "minecraft:dark_oak_stairs[facing=north,half=bottom]", # silla mirando al sur
    "j": "minecraft:dark_oak_stairs[facing=east,half=bottom]",  # banca contra muro este
    "y": "minecraft:white_bed[facing=west,part=head]",
    "Y": "minecraft:white_bed[facing=west,part=foot]",
    "u": "minecraft:cauldron",                                   # excusado de celda
    "C": "minecraft:chest[facing=south]",                        # cofre con botín de policía
    "A": "minecraft:chest[facing=north]",                        # cofre de armería
    "K": "minecraft:barrel[facing=up]",                          # archivero / locker
    "R": "minecraft:barrel[facing=up]",                          # barril de armería
    "a": "minecraft:anvil[facing=north]",
    "X": "minecraft:crafting_table",
    "s": "minecraft:smoker[facing=south]",
    "P": "minecraft:potted_fern",
    "o": "minecraft:oak_fence",
    "L": "minecraft:bookshelf",
    "l": "minecraft:lantern[hanging=false]",
    "r": "minecraft:lightning_rod[facing=up]",
    "m": "minecraft:iron_block",                                 # aire acondicionado en azotea
    "v": "minecraft:stone_button[face=wall,facing=east]",
    " ": "minecraft:air",
}
LOOT = {"C": "imcraftprof:policia_cofre", "A": "imcraftprof:policia_armeria",
        "K": "imcraftprof:policia_locker", "R": "imcraftprof:policia_armeria"}

N = 16


class Part:
    def __init__(self, height):
        self.g = [[[" "] * N for _ in range(N)] for _ in range(height)]
        self.h = height

    def set(self, x, y, z, c):
        if 0 <= x < N and 0 <= z < N and 0 <= y < self.h:
            self.g[y][z][x] = c

    def fill(self, x0, y0, z0, x1, y1, z1, c):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                for x in range(min(x0, x1), max(x0, x1) + 1):
                    self.set(x, y, z, c)

    def slices(self):
        return [["".join(row) for row in layer] for layer in self.g]


# ------------------------------------------------------------------ piezas comunes

def shell(p, windows=True, stripe_y=4, door_north=False, door_south=False):
    """Muros exteriores de quartzo con esquinas, franja azul y ventanas."""
    for y in range(1, 6):
        for i in range(N):
            for (x, z) in ((i, 0), (i, 15), (0, i), (15, i)):
                p.set(x, y, z, "Q")
        for (x, z) in ((0, 0), (15, 0), (0, 15), (15, 15)):
            p.set(x, y, z, "q")
    # franja azul y zócalo
    for i in range(1, 15):
        for (x, z) in ((i, 0), (i, 15), (0, i), (15, i)):
            p.set(x, stripe_y, z, "B")
            p.set(x, 5, z, "b")
    if windows:
        for a in (2, 3, 5, 6, 9, 10, 12, 13):
            for y in (2, 3):
                for (x, z) in ((a, 0), (a, 15), (0, a), (15, a)):
                    p.set(x, y, z, "G")
    if door_north:
        door(p, 7, 0, "north")
    if door_south:
        door(p, 7, 15, "south")


def door(p, x, z, side):
    """Entrada doble con marco azul y luz encima."""
    p.set(x, 1, z, "1")
    p.set(x, 2, z, "2")
    p.set(x + 1, 1, z, "3")
    p.set(x + 1, 2, z, "4")
    for y in (1, 2, 3):
        p.set(x - 1, y, z, "B")
        p.set(x + 2, y, z, "B")
    p.set(x, 3, z, "B")
    p.set(x + 1, 3, z, "B")
    p.set(x, 4, z, "S")
    p.set(x + 1, 4, z, "S")


def floor(p, c="F"):
    p.fill(0, 0, 0, 15, 0, 15, c)


def ceiling_lights(p):
    """Luces empotradas en el piso de arriba (se ponen en la capa 0 de cada parte)."""
    for (x, z) in ((4, 4), (11, 4), (4, 11), (11, 11)):
        p.set(x, 0, z, "S")


# ------------------------------------------------------------------ sótano: armería y evidencias

def cellar():
    p = Part(6)
    floor(p, "c")
    p.fill(0, 1, 0, 15, 5, 15, "Q")        # muros macizos (bajo tierra)
    p.fill(1, 1, 1, 14, 4, 14, " ")         # cuarto
    p.fill(1, 5, 1, 14, 5, 14, "#")         # techo
    # escalera que sube hacia el norte (x 1..2), entrada por el sur (z 7)
    for k in range(5):
        for x in (1, 2):
            p.set(x, 1 + k, 6 - k, "n")
            for yy in range(2 + k, 5):
                pass
    for x in (1, 2):
        p.fill(x, 5, 2, x, 5, 6, " ")       # hueco del techo sobre la escalera
    # pared que separa la armería (este) del pasillo
    p.fill(7, 1, 1, 7, 4, 14, "Q")
    p.set(7, 1, 10, "5")
    p.set(7, 2, 10, "6")
    p.set(6, 2, 9, "v")
    # armería: cofres, barriles, yunque, mesa de trabajo, barrotes
    for z in (2, 4, 6):
        p.set(14, 1, z, "A")
        p.set(14, 2, z, "R")
    for z in (3, 5):
        p.set(14, 1, z, "R")
    p.set(10, 1, 14, "a")
    p.set(11, 1, 14, "X")
    p.set(12, 1, 14, "R")
    p.fill(8, 1, 8, 13, 3, 8, "i")          # jaula de evidencias
    p.set(12, 1, 8, " ")
    p.set(12, 2, 8, " ")
    p.set(9, 1, 2, "C")
    p.set(10, 1, 2, "C")
    # cuarto de archivo (oeste)
    for z in (10, 11, 12, 13):
        p.set(1, 1, z, "K")
        p.set(1, 2, z, "L")
    for (x, z) in ((4, 4), (10, 5), (4, 11), (10, 11)):
        p.set(x, 4, z, "S")
    return p


# ------------------------------------------------------------------ planta baja: recepción y celdas

def ground():
    p = Part(6)
    floor(p, "F")
    for z in range(1, 7):                    # recepción en ajedrez
        for x in range(1, 15):
            p.set(x, 0, z, "f" if (x + z) % 2 == 0 else "k")
    shell(p, door_north=True, door_south=True)
    # hueco y llegada de la escalera del sótano
    for x in (1, 2):
        p.fill(x, 0, 2, x, 0, 6, " ")
        p.set(x, 0, 1, "n")
    p.fill(3, 1, 2, 3, 1, 6, "o")
    # mostrador de recepción
    p.fill(5, 1, 4, 11, 1, 4, "T")
    p.set(11, 1, 4, " ")
    for x in (6, 8, 10):
        p.set(x, 1, 5, "h")
    p.set(7, 2, 4, "l")
    # bancas de espera contra el muro este y plantas
    for z in (2, 3, 4):
        p.set(14, 1, z, "j")
    p.set(14, 1, 1, "P")
    p.set(4, 1, 1, "P")
    # muro interior z=7 con puerta
    p.fill(1, 1, 7, 14, 5, 7, "Q")
    p.fill(1, 4, 7, 14, 4, 7, "B")
    p.set(9, 1, 7, "1")
    p.set(9, 2, 7, "2")
    # celdas (oeste)
    p.fill(5, 1, 8, 5, 4, 14, "I")
    p.fill(1, 1, 11, 5, 4, 11, "Q")
    for (zb, zh) in ((9, 9), (13, 13)):
        p.set(1, 1, zb, "y")
        p.set(2, 1, zb, "Y")
    p.set(4, 1, 8, "u")
    p.set(4, 1, 14, "u")
    # oficinas (este)
    for z in (9, 11):
        p.set(8, 1, z, "T")
        p.set(9, 1, z, "T")
        p.set(8, 1, z + 1, "H")
    p.set(11, 1, 14, "K")
    p.set(10, 1, 14, "K")
    p.set(9, 1, 14, "C")
    # escalera al primer piso (x 13..14), sube hacia el norte desde z 13
    for k in range(5):
        for x in (13, 14):
            p.set(x, 1 + k, 13 - k, "n")
    p.fill(12, 1, 8, 12, 4, 13, "Q")
    p.set(12, 1, 14, " ")
    ceiling_lights(p)
    return p


# ------------------------------------------------------------------ primer piso: oficinas, capitán, comedor

def upper():
    p = Part(6)
    floor(p, "F")
    shell(p)
    # llegada de la escalera
    for x in (13, 14):
        p.fill(x, 0, 9, x, 0, 13, " ")
        p.set(x, 0, 8, "n")
    p.fill(12, 1, 9, 12, 1, 13, "o")
    p.fill(13, 1, 14, 14, 1, 14, "o")
    # oficina del capitán (noroeste) con muro y puerta
    p.fill(6, 1, 1, 6, 4, 6, "Q")
    p.fill(1, 1, 6, 6, 4, 6, "Q")
    p.set(4, 1, 6, "1")
    p.set(4, 2, 6, "2")
    p.fill(2, 1, 3, 4, 1, 3, "t")
    p.set(3, 1, 2, "H")
    p.set(1, 1, 1, "L")
    p.set(1, 2, 1, "L")
    p.set(5, 1, 1, "C")
    p.set(1, 1, 5, "P")
    # oficina abierta (noreste): filas de escritorios
    for z in (2, 4):
        for x in (8, 9, 11):
            p.set(x, 1, z, "T")
        for x in (8, 11):
            p.set(x, 1, z + 1, "H")
    p.set(14, 1, 1, "K")
    p.set(14, 1, 2, "K")
    p.set(14, 1, 3, "K")
    # comedor / cuarto de descanso (suroeste)
    p.fill(1, 1, 9, 9, 4, 9, "Q")
    p.fill(9, 1, 9, 9, 4, 14, "Q")
    p.set(9, 1, 12, "7")
    p.set(9, 2, 12, "8")
    p.fill(3, 1, 12, 5, 1, 12, "t")
    p.set(3, 1, 11, "h")
    p.set(5, 1, 11, "h")
    p.set(3, 1, 13, "H")
    p.set(5, 1, 13, "H")
    p.set(1, 1, 10, "s")
    p.set(1, 1, 11, "K")
    p.set(1, 1, 14, "u")
    # lockers (este del pasillo)
    for z in (10, 11):
        p.set(10, 1, z, "K")
        p.set(10, 2, z, "K")
    ceiling_lights(p)
    return p


# ------------------------------------------------------------------ azotea

def roof():
    p = Part(3)
    floor(p, "Q")
    for i in range(N):
        for (x, z) in ((i, 0), (i, 15), (0, i), (15, i)):
            p.set(x, 1, z, "B")
    for (x, z) in ((0, 0), (15, 0), (0, 15), (15, 15)):
        p.set(x, 1, z, "q")
        p.set(x, 2, z, "S")
    p.fill(3, 1, 3, 4, 1, 4, "m")
    p.fill(10, 1, 11, 11, 1, 12, "m")
    p.set(12, 1, 3, "r")
    p.set(12, 2, 3, "r")
    return p


# ------------------------------------------------------------------ salida

def palette_json():
    out = []
    for ch, block in PALETTE.items():
        e = {"char": ch, "block": block}
        if ch in LOOT:
            e["loot"] = LOOT[ch]
        out.append(e)
    return out


def write_part(name, p):
    os.makedirs(f"{OUT}/parts", exist_ok=True)
    with open(f"{OUT}/parts/{name}.json", "w") as f:
        json.dump({"xsize": 16, "zsize": 16, "slices": p.slices(),
                   "meta": [{"key": "dontconnect", "boolean": True}]}, f, indent=1)


def build():
    parts = {"policia_sotano": cellar(), "policia_planta_baja": ground(),
             "policia_primer_piso": upper(), "policia_azotea": roof()}
    for name, p in parts.items():
        write_part(name, p)
    building = {
        "filler": "#",
        "rubble": "#",
        "allowDoors": False,
        "allowFillers": False,
        "overrideFloors": True,
        "minfloors": 2, "maxfloors": 2,
        "mincellars": 1, "maxcellars": 1,
        "preferslonely": 0.5,
        "palette": {"palette": palette_json()},
        "parts": [
            {"part": "imcraftprof:policia_sotano", "cellar": True},
            {"part": "imcraftprof:policia_planta_baja", "ground": True},
            {"part": "imcraftprof:policia_primer_piso", "top": False, "ground": False, "cellar": False},
            {"part": "imcraftprof:policia_azotea", "top": True},
        ],
    }
    os.makedirs(f"{OUT}/buildings", exist_ok=True)
    with open(f"{OUT}/buildings/policia.json", "w") as f:
        json.dump(building, f, indent=1)
    used = set()
    for p in parts.values():
        for layer in p.g:
            for row in layer:
                used.update(row)
    missing = used - set(PALETTE)
    assert not missing, f"letras sin bloque: {missing}"
    return parts


# ------------------------------------------------------------------ vistas previas

COLORS = {
    "minecraft:smooth_quartz": (236, 230, 222), "minecraft:quartz_pillar": (226, 220, 210),
    "minecraft:blue_concrete": (45, 47, 143), "minecraft:light_blue_concrete": (36, 137, 199),
    "minecraft:light_gray_stained_glass": (150, 170, 185), "minecraft:polished_andesite": (132, 135, 133),
    "minecraft:white_concrete": (207, 213, 214), "minecraft:blue_terracotta": (74, 60, 91),
    "minecraft:gray_concrete": (54, 57, 61), "minecraft:sea_lantern": (172, 199, 190),
    "minecraft:smooth_quartz_slab": (236, 230, 222), "minecraft:dark_oak_slab": (66, 43, 20),
    "minecraft:iron_bars": (110, 110, 110), "minecraft:dark_oak_door": (76, 51, 25),
    "minecraft:iron_door": (190, 190, 190), "minecraft:quartz_stairs": (230, 224, 215),
    "minecraft:dark_oak_stairs": (66, 43, 20), "minecraft:white_bed": (230, 230, 230),
    "minecraft:cauldron": (70, 70, 72), "minecraft:chest": (160, 110, 40), "minecraft:barrel": (120, 86, 50),
    "minecraft:anvil": (68, 68, 68), "minecraft:crafting_table": (130, 95, 60), "minecraft:smoker": (90, 85, 80),
    "minecraft:potted_fern": (70, 120, 60), "minecraft:oak_fence": (160, 130, 80), "minecraft:bookshelf": (120, 90, 50),
    "minecraft:lantern": (220, 170, 80), "minecraft:lightning_rod": (200, 120, 80), "minecraft:iron_block": (215, 215, 215),
    "minecraft:stone_button": (125, 125, 125),
}
LEGEND = [("Q", "Muro de cuarzo"), ("B", "Franja azul"), ("G", "Ventana"), ("1", "Puerta"), ("5", "Puerta de hierro"),
          ("n", "Escalera"), ("T", "Mostrador/escritorio"), ("t", "Mesa"), ("h", "Silla"), ("I", "Barrotes"),
          ("y", "Cama"), ("u", "Excusado"), ("C", "Cofre (botín)"), ("A", "Armería (botín)"), ("K", "Locker (botín)"),
          ("L", "Librero"), ("a", "Yunque"), ("s", "Ahumador"), ("P", "Planta"), ("S", "Luz"), ("o", "Barandal")]


def color(ch):
    if ch == " ":
        return None
    b = PALETTE[ch].split("[")[0]
    return COLORS.get(b, (200, 0, 200))


def plan(p, title, y=1):
    """Plano visto desde arriba de la capa y (con el piso de la capa 0 de fondo)."""
    S = 26
    img = Image.new("RGB", (N * S + 2, N * S + 34), (34, 36, 42))
    d = ImageDraw.Draw(img)
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 15)
    small = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 11)
    d.text((6, 6), title, font=font, fill=(235, 235, 235))
    for z in range(N):
        for x in range(N):
            ch = p.g[y][z][x]
            base = color(p.g[0][z][x]) or (20, 20, 24)
            c = color(ch)
            x0, y0 = 1 + x * S, 30 + z * S
            d.rectangle([x0, y0, x0 + S - 2, y0 + S - 2], fill=tuple(int(v * 0.55) for v in base))
            if c:
                inset = 0 if ch in "QqBGbI" else 4
                d.rectangle([x0 + inset, y0 + inset, x0 + S - 2 - inset, y0 + S - 2 - inset], fill=c)
                if ch not in "QqBGbI" and ch != " ":
                    tw = d.textlength(ch, font=small)
                    lum = sum(c) / 3
                    d.text((x0 + (S - tw) / 2 - 1, y0 + 5), ch, font=small,
                           fill=(20, 20, 20) if lum > 140 else (240, 240, 240))
    return img


def iso(stack):
    """Vista isométrica del edificio completo (lista de partes de abajo hacia arriba)."""
    layers = []
    for p in stack:
        layers.extend(p.g)
    H = len(layers)
    s = 12
    W, Ht = 2 * N * s + 40, N * s + H * s + 60
    img = Image.new("RGB", (W, Ht), (34, 36, 42))
    d = ImageDraw.Draw(img)
    ox, oy = W // 2, 30 + H * s

    def pt(x, y, z):
        return ox + (x - z) * s, oy + (x + z) * s / 2 - y * s

    for y in range(H):
        for z in range(N):
            for x in range(N):
                ch = layers[y][z][x]
                c = color(ch)
                if not c:
                    continue
                top = y + 1 >= H or layers[y + 1][z][x] == " "
                south = z + 1 >= N or layers[y][z + 1][x] == " "
                east = x + 1 >= N or layers[y][z][x + 1] == " "
                if top:
                    d.polygon([pt(x, y + 1, z), pt(x + 1, y + 1, z), pt(x + 1, y + 1, z + 1), pt(x, y + 1, z + 1)],
                              fill=c)
                if south:
                    d.polygon([pt(x, y, z + 1), pt(x + 1, y, z + 1), pt(x + 1, y + 1, z + 1), pt(x, y + 1, z + 1)],
                              fill=tuple(int(v * 0.78) for v in c))
                if east:
                    d.polygon([pt(x + 1, y, z), pt(x + 1, y, z + 1), pt(x + 1, y + 1, z + 1), pt(x + 1, y + 1, z)],
                              fill=tuple(int(v * 0.62) for v in c))
    return img


def sheet(parts):
    os.makedirs(PREV, exist_ok=True)
    stack = [parts["policia_planta_baja"], parts["policia_primer_piso"], parts["policia_azotea"]]
    iso_img = iso(stack)
    plans = [plan(parts["policia_sotano"], "Sótano: armería y evidencias"),
             plan(parts["policia_planta_baja"], "Planta baja: recepción y celdas"),
             plan(parts["policia_primer_piso"], "Primer piso: oficinas y comedor")]
    pw = plans[0].width
    legend_h = 140
    W = iso_img.width + 3 * pw + 40
    H = max(iso_img.height, plans[0].height + legend_h) + 20
    out = Image.new("RGB", (W, H), (34, 36, 42))
    out.paste(iso_img, (10, 10))
    for i, im in enumerate(plans):
        out.paste(im, (iso_img.width + 20 + i * (pw + 5), 10))
    d = ImageDraw.Draw(out)
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 13)
    lx, ly = iso_img.width + 20, plans[0].height + 25
    for i, (ch, txt) in enumerate(LEGEND):
        cx = lx + (i % 5) * 200
        cy = ly + (i // 5) * 24
        d.rectangle([cx, cy, cx + 16, cy + 16], fill=color(ch))
        d.text((cx + 22, cy), f"{ch}  {txt}", font=font, fill=(220, 220, 220))
    out.save(f"{PREV}/policia.png")


if __name__ == "__main__":
    parts = build()
    sheet(parts)
    print("ok")

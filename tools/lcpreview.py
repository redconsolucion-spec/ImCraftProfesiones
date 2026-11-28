"""Vistas previas (isométrica + planos por piso) de los edificios generados por lcgen."""
import hashlib
import os
import sys

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import lcgen  # noqa: E402
from lcgen import parse, FH  # noqa: E402

PREV = os.environ.get("PREVIEW_OUT", "/home/claude/previews/edificios")
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
BOLD = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"

BASE = {
    "white": (225, 228, 228), "orange": (224, 97, 1), "magenta": (169, 48, 159), "light_blue": (36, 137, 199),
    "yellow": (241, 175, 21), "lime": (94, 169, 24), "pink": (214, 101, 143), "gray": (55, 58, 62),
    "light_gray": (125, 125, 115), "cyan": (21, 119, 136), "purple": (100, 32, 156), "blue": (45, 47, 143),
    "brown": (96, 60, 32), "green": (73, 91, 36), "red": (142, 33, 33), "black": (8, 10, 15),
}
WOOD = {"oak": (162, 131, 79), "spruce": (115, 85, 49), "birch": (196, 179, 123), "dark_oak": (66, 43, 20),
        "jungle": (160, 115, 81), "acacia": (168, 90, 50), "mangrove": (117, 54, 48), "cherry": (226, 178, 172),
        "crimson": (101, 48, 70), "warped": (43, 104, 99)}
NAMED = {
    "smooth_quartz": (236, 230, 222), "quartz_pillar": (228, 222, 212), "bricks": (150, 74, 58), "stone_bricks": (122, 121, 122),
    "polished_andesite": (132, 135, 133), "smooth_stone": (158, 158, 158), "sea_lantern": (190, 220, 210),
    "glass": (200, 225, 235), "bookshelf": (117, 94, 60), "iron_bars": (110, 110, 110), "ladder": (150, 120, 70),
    "chest": (160, 110, 40), "smooth_sandstone": (223, 214, 170), "cut_sandstone": (217, 206, 159),
    "polished_diorite": (192, 193, 194), "chiseled_stone_bricks": (119, 118, 119), "gravel": (131, 127, 126),
    "coarse_dirt": (119, 85, 59), "dirt_path": (148, 122, 65), "hay_block": (166, 136, 38), "bell": (250, 210, 60),
    "pearlescent_froglight": (230, 200, 220), "smooth_quartz_slab": (236, 230, 222), "red_nether_bricks": (69, 7, 9),
    "stripped_birch_log": (196, 176, 118), "spruce_log": (58, 37, 16), "dark_oak_log": (60, 46, 26),
    "teja": (196, 104, 58), "teja_escalera": (196, 104, 58), "teja_losa": (196, 104, 58),
    "lamina_galvanizada": (165, 170, 175), "lamina_galvanizada_escalera": (165, 170, 175), "lamina_galvanizada_losa": (165, 170, 175),
    "lamina_oxidada": (140, 82, 48), "lamina_oxidada_escalera": (140, 82, 48), "lamina_oxidada_losa": (140, 82, 48),
    "lamina_roja": (150, 40, 35), "lamina_roja_escalera": (150, 40, 35), "lamina_roja_losa": (150, 40, 35),
    "lamina_verde": (60, 100, 55), "lamina_verde_escalera": (60, 100, 55), "lamina_verde_losa": (60, 100, 55),
    "mud_bricks": (137, 104, 79), "mud_brick_stairs": (137, 104, 79), "packed_mud": (142, 106, 79),
    "potted_red_tulip": (200, 50, 40), "potted_poppy": (200, 40, 40), "potted_azure_bluet": (200, 200, 230),
    "computer": (60, 60, 60), "television": (30, 30, 30), "workbench": (90, 90, 90),
}


def color(state):
    if state is None:
        return None
    name = parse(state)[0].split(":")[1]
    if name in NAMED:
        return NAMED[name]
    if name.endswith("_bed"):
        return (230, 230, 240)
    for k in sorted(BASE, key=len, reverse=True):
        if name.startswith(k + "_"):
            c = BASE[k]
            if "terracotta" in name:
                c = tuple(int(v * 0.75 + 40) for v in c)
            if "glass" in name:
                c = tuple(int(v * 0.6 + 90) for v in c)
            return c
    for k in sorted(WOOD, key=len, reverse=True):
        if name.startswith(k + "_"):
            return WOOD[k]
    if name.startswith("light_"):
        return (215, 215, 215)
    h = hashlib.md5(name.encode()).digest()
    return (80 + h[0] % 150, 80 + h[1] % 150, 80 + h[2] % 150)


FURN_LABEL = [("_bed", "cama"), ("_chair", "s"), ("_table", "m"), ("_desk", "D"), ("storage_cabinet", "E"), ("_sofa", "S"),
              ("chest", "C"), ("_crate", "B"), ("_toilet", "w"), ("_basin", "l"), ("_stove", "k"), ("_fridge", "f"),
              ("television", "T"), ("_drawer", "M"), ("bookshelf", "L"), ("ladder", "H"), ("_stairs", "^"), ("_door", "|"),
              ("iron_bars", "#"), ("computer", "pc"), ("workbench", "X"), ("generator", "G")]


def label(state):
    n = parse(state)[0]
    for k, l in FURN_LABEL:
        if k in n:
            return l
    return ""


def plan_img(g, W, D, y, floor_y, title, S=None):
    S = S or (22 if W <= 16 else 14)
    img = Image.new("RGB", (W * S + 2, D * S + 30), (34, 36, 42))
    d = ImageDraw.Draw(img)
    font = ImageFont.truetype(BOLD, 13)
    small = ImageFont.truetype(FONT, 9 if S < 20 else 10)
    d.text((4, 6), title, font=font, fill=(235, 235, 235))
    for z in range(D):
        for x in range(W):
            x0, y0 = 1 + x * S, 28 + z * S
            base = color(g.get(x, floor_y, z)) or (20, 20, 24)
            d.rectangle([x0, y0, x0 + S - 2, y0 + S - 2], fill=tuple(int(v * 0.5) for v in base))
            s = g.get(x, y, z) or g.get(x, y + 1, z)
            if s:
                c = color(s)
                lab = label(s)
                inset = 0 if not lab else 2
                d.rectangle([x0 + inset, y0 + inset, x0 + S - 2 - inset, y0 + S - 2 - inset], fill=c)
                if lab and S >= 14:
                    lum = sum(c) / 3
                    d.text((x0 + 2, y0 + 1), lab, font=small, fill=(15, 15, 15) if lum > 130 else (240, 240, 240))
    return img


def iso_img(g, W, D, ymin, ymax, s=None):
    s = s or (10 if max(W, D) <= 16 else 6)
    H = ymax - ymin + 1
    Wd, Ht = (W + D) * s + 40, (W + D) * s // 2 + H * s + 60
    img = Image.new("RGB", (Wd, Ht), (34, 36, 42))
    d = ImageDraw.Draw(img)
    ox, oy = D * s + 20, 30 + H * s

    def pt(x, y, z):
        return ox + (x - z) * s, oy + (x + z) * s / 2 - (y - ymin) * s

    for y in range(ymin, ymax + 1):
        for z in range(D):
            for x in range(W):
                c = color(g.get(x, y, z))
                if not c:
                    continue
                top = g.get(x, y + 1, z) is None
                south = g.get(x, y, z + 1) is None or z + 1 >= D
                east = g.get(x + 1, y, z) is None or x + 1 >= W
                if top:
                    d.polygon([pt(x, y + 1, z), pt(x + 1, y + 1, z), pt(x + 1, y + 1, z + 1), pt(x, y + 1, z + 1)], fill=c)
                if south:
                    d.polygon([pt(x, y, z + 1), pt(x + 1, y, z + 1), pt(x + 1, y + 1, z + 1), pt(x, y + 1, z + 1)],
                              fill=tuple(int(v * 0.78) for v in c))
                if east:
                    d.polygon([pt(x + 1, y, z), pt(x + 1, y, z + 1), pt(x + 1, y + 1, z + 1), pt(x + 1, y + 1, z)],
                              fill=tuple(int(v * 0.62) for v in c))
    return img


def sheet(bd, g):
    s = bd.s
    if g.W != s.FW:
        g = lcgen.frame(s, g)
    W, D = s.FW, s.FD
    ys = [p[1] for p in g.b]
    iso = iso_img(g, W, D, min(ys), max(ys))
    plans = []
    for lv in bd.levels:
        name = {-1: "Sótano"}.get(lv.idx, "Planta baja" if lv.idx == 0 else f"Piso {lv.idx}")
        plans.append(plan_img(g, W, D, lv.b, max(lv.floor_ys), f"{name}: {lv.fl.title.split(':')[-1].strip()}"))
    per = 3 if W <= 16 else 2
    pw, ph = plans[0].width, plans[0].height
    rows = (len(plans) + per - 1) // per
    head = 44
    Wt = max(iso.width + 20 + per * (pw + 8), 600)
    Ht = max(iso.height, rows * (ph + 8)) + head + 10
    out = Image.new("RGB", (Wt, Ht), (34, 36, 42))
    dr = ImageDraw.Draw(out)
    dr.text((10, 8), f"{s.plan.title}  ({s.plan.cw}×{s.plan.ch} chunks, {len(s.stories)} pisos)", font=ImageFont.truetype(BOLD, 18),
            fill=(240, 240, 240))
    out.paste(iso, (10, head))
    for i, im in enumerate(plans):
        out.paste(im, (iso.width + 20 + (i % per) * (pw + 8), head + (i // per) * (ph + 8)))
    os.makedirs(PREV, exist_ok=True)
    out.save(f"{PREV}/{s.key}.png")
    return f"{PREV}/{s.key}.png"


if __name__ == "__main__":
    import edificios
    only = sys.argv[1:]
    for sp in edificios.specs():
        if only and sp.key not in only:
            continue
        if hasattr(sp, "generate"):
            b, g, _ = sp.generate()
        else:
            b = lcgen.Builder(sp)
            g = b.build()
        print(sheet(b, g))

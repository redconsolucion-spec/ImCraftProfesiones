"""Vista desde arriba (bloque más alto por columna) con sombreado por altura."""
import sys, hashlib, glob
from PIL import Image, ImageDraw
from redeco import load, nm
BASE = {"grass_block": (95, 160, 70), "dirt_path": (150, 125, 80), "water": (60, 110, 220), "leaves": (50, 120, 45), "jungle_leaves": (40, 110, 40),
        "cherry_leaves": (230, 160, 200), "andesite": (140, 140, 140), "diorite": (200, 200, 200), "smooth_stone": (165, 165, 165), "stone_brick": (120, 120, 120),
        "quartz": (235, 230, 225), "copper": (80, 160, 140), "wool": None, "sand": (220, 205, 150), "concrete": None, "terracotta": None, "bench": (100, 70, 40),
        "lamp": (255, 230, 120), "lantern": (255, 220, 120), "flower": (230, 90, 90), "poppy": (220, 40, 40), "dandelion": (240, 220, 40), "moss": (90, 140, 50),
        "planks": (150, 110, 70), "log": (90, 65, 40), "fence": (60, 45, 30), "malla": (170, 170, 170), "bars": (90, 90, 90), "glass": (190, 220, 240)}
COLW = {"white": (235, 235, 235), "red": (190, 40, 40), "green": (40, 140, 50), "light_gray": (170, 170, 170), "cyan": (40, 130, 140), "gray": (90, 90, 90),
        "black": (30, 30, 30), "blue": (50, 70, 180), "yellow": (230, 200, 40), "orange": (230, 120, 30), "brown": (110, 70, 40)}
def color(st):
    n = nm(st).split(":")[1]
    for c, v in COLW.items():
        if n.startswith(c + "_") and any(k in n for k in ("wool", "concrete", "terracotta", "glass", "carpet")): return v
    for k, v in BASE.items():
        if k in n and v: return v
    h = hashlib.md5(n.encode()).digest(); return (h[0], h[1], h[2])
def top(S, k=8):
    b = S["blocks"]; W, H, L = [int(v) for v in S["f"]["size"]]
    img = Image.new("RGB", (W * k, L * k), (255, 255, 255)); d = ImageDraw.Draw(img)
    for x in range(W):
        for z in range(L):
            for y in range(H - 1, -1, -1):
                st = b.get((x, y, z))
                if st and not nm(st).endswith("air"):
                    r, g, bb = color(st); f = min(1.25, .75 + y * .05)
                    d.rectangle([x * k, z * k, x * k + k - 1, z * k + k - 1], fill=(min(255, int(r * f)), min(255, int(g * f)), min(255, int(bb * f))))
                    break
    return img
paths = sys.argv[2:]; ims = [top(load(p)) for p in paths]
Wt = sum(i.width + 10 for i in ims); Ht = max(i.height for i in ims)
out = Image.new("RGB", (Wt, Ht), (255, 255, 255)); x = 0
for i in ims: out.paste(i, (x, 0)); x += i.width + 10
out.save(sys.argv[1]); print(out.size)

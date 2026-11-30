"""Alzados (frente y lado) con sombreado por profundidad."""
import sys, hashlib
from PIL import Image, ImageDraw
from redeco import load, nm
from exterior import is_air
COL = {"concrete": None}
def color(st):
    n = nm(st).split(":")[1]
    base = {"white": (235, 235, 230), "orange": (215, 120, 50), "light_gray": (160, 160, 155), "green": (70, 120, 60),
            "sandstone": (220, 205, 150), "quartz": (240, 238, 232), "glass": (150, 200, 230), "brick": (160, 80, 60),
            "teja": (170, 70, 50), "spruce": (110, 80, 50), "dark_oak": (70, 45, 25), "andesite": (135, 135, 135),
            "stone": (125, 125, 125), "black": (30, 30, 30), "terracotta": (180, 100, 70), "nether": (60, 30, 35),
            "grass": (90, 150, 60), "lantern": (255, 230, 150), "iron": (180, 180, 180)}
    for k, v in base.items():
        if k in n: return v
    h = hashlib.md5(n.encode()).digest(); return (h[0], h[1], h[2])
def elev(S, view):
    b = S["blocks"]; W, H, L = S["size"]; k = 12
    cols = W if view in "NS" else L
    img = Image.new("RGB", (cols * k, H * k), (200, 225, 245)); d = ImageDraw.Draw(img)
    depth = L if view in "NS" else W
    for c in range(cols):
        for y in range(H):
            for t in range(depth):
                if view == "N": p = (c, y, t)
                elif view == "E": p = (W - 1 - t, y, c)
                elif view == "W": p = (t, y, L - 1 - c)
                st = b.get(p)
                if st and not is_air(st):
                    r, g, bb = color(st); f = max(0.45, 1 - 0.12 * t)
                    xx = c * k; yy = (H - 1 - y) * k
                    d.rectangle([xx, yy, xx + k - 1, yy + k - 1], fill=(int(r * f), int(g * f), int(bb * f)))
                    n = nm(st)
                    if "stairs" in n or "slab" in n or "trapdoor" in n or "fence" in n:
                        d.rectangle([xx, yy, xx + k - 1, yy + k - 1], outline=(40, 40, 40))
                    break
    return img
if __name__ == "__main__":
    names = sys.argv[1:]
    ims = []
    for n in names:
        S = load(f"out/{n}.nbt")
        a, e = elev(S, "N"), elev(S, "E")
        im = Image.new("RGB", (a.width + e.width + 20, max(a.height, e.height)), (255, 255, 255))
        im.paste(a, (0, im.height - a.height)); im.paste(e, (a.width + 20, im.height - e.height)); ims.append(im)
    Wt = max(i.width for i in ims); Ht = sum(i.height + 20 for i in ims)
    out = Image.new("RGB", (Wt, Ht), (255, 255, 255)); y = 0
    for i in ims: out.paste(i, (0, y)); y += i.height + 20
    out.save("alzados.png"); print(out.size)
    
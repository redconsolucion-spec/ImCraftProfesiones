"""Genera la ropa 3D (GeckoLib) de ImCraft: modelos .geo.json + texturas limpia/sucia/rota,
y hojas de vista previa.

Uso: python3 gen_3d.py [--preview]
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(__file__))
from g3d_core import (Cube, fbm, geo_json, hsh, hx, mix, mul, pack, paint_texture, render, vnoise)

ASSETS = "/home/claude/imcraftprofesiones/src/main/resources/assets/imcraftprof"
GEO = f"{ASSETS}/geo/outfit"
TEX = f"{ASSETS}/textures/outfit"
ANIM = f"{ASSETS}/animations"
PREV = "/home/claude/previews"

# ------------------------------------------------------------------ partes estándar
HEAD = ((-4, 24, -4), (8, 8, 8))
BODY = ((-4, 12, -2), (8, 12, 4))
R_ARM = ((-8, 12, -2), (4, 12, 4))
L_ARM = ((4, 12, -2), (4, 12, 4))
R_LEG = ((-3.9, 0, -2), (4, 12, 4))
L_LEG = ((-0.1, 0, -2), (4, 12, 4))
LIMBS = (("armorRightArm", R_ARM, -1), ("armorLeftArm", L_ARM, 1))
LEGS = (("armorRightLeg", R_LEG, -1), ("armorLeftLeg", L_LEG, 1))
BOOTS = (("armorRightBoot", R_LEG, -1), ("armorLeftBoot", L_LEG, 1))


def at(part, dy=None, h=None, dz=None, d=None):
    """Recorta una parte estándar: dy = nuevo y de origen, h = alto, etc."""
    (x, y, z), (w, hh, dd) = part
    return (x, y if dy is None else dy, z if dz is None else dz), (w, hh if h is None else h, dd if d is None else d)


# ------------------------------------------------------------------ telas

def weave(c, kind, t, seed=0):
    n = hsh(t.x, t.y, t.z, seed)
    if kind == "denim":
        k = (t.col + t.row) % 3
        f = (1.05, 1.0, 0.93)[k] * (0.97 + 0.06 * n) * (0.94 + 0.12 * vnoise(t.x * 0.7, t.y * 0.25, t.z * 0.7, seed + 3))
    elif kind == "knit":
        f = (0.92 if t.col % 2 else 1.04) * (0.97 + 0.06 * n)
    elif kind == "fleece":
        f = 0.93 + 0.1 * vnoise(t.x * 0.8, t.y * 0.8, t.z * 0.8, seed) + 0.04 * n
    elif kind == "canvas":
        f = (1.02 if (t.col + t.row) % 2 else 0.97) * (0.96 + 0.08 * n)
    elif kind == "leather":
        f = 0.9 + 0.14 * vnoise(t.x * 1.3, t.y * 1.3, t.z * 1.3, seed) + 0.04 * n
    elif kind == "plastic":
        f = 0.97 + 0.03 * n
    elif kind == "rubber":
        f = 0.95 + 0.05 * n
    else:  # cotton
        f = 0.95 + 0.08 * n
    return mul(c, f)


def folds(t, ys, strength=0.86):
    """Pliegues: oscurece filas cerca de ciertas alturas, con un poco de irregularidad."""
    if not t.side:
        return 1.0
    for yf in ys:
        if abs(t.y - yf) < 0.5 and hsh(t.x, t.z, yf, 5) > 0.25:
            return strength
        if abs(t.y - (yf + 1)) < 0.5 and hsh(t.x, t.z, yf, 6) > 0.6:
            return 1.06
    return 1.0


def stitch(c, light=1.25):
    return mul(c, light)


WHITE = hx("#f2f2f2")
BLACK = hx("#141414")
GOLD = hx("#d8a830")
SILVER = hx("#c9ccd2")


# ================================================================== SUDADERA (civil)

def outfit_civil():
    cap = hx("#b0382f")
    hoodie = hx("#5d6d84")
    rib = mul(hoodie, 0.82)
    denim = hx("#355486")
    shoe = hx("#ececec")
    sole = hx("#8d8d8d")
    accent = hx("#2f62b0")
    cubes = []

    # ---- gorra
    def crown(t):
        c = weave(cap, "cotton", t, 1)
        if t.face == "top" and (abs(t.x) < 0.6 or abs(t.z) < 0.6):
            c = mul(c, 0.82)
        if t.face == "top" and abs(t.x) > 2.9 and abs(t.z) > 2.9:
            c = mul(c, 0.9)
        if t.face == "front" and abs(t.x) < 1.1 and 29.4 < t.y < 31.0:
            c = WHITE if not (abs(t.x) < 0.6 and t.y < 30) else mul(WHITE, 0.85)
        if t.face == "back" and t.y < 29 and abs(t.x) < 1.6:
            c = mul(cap, 0.55)
        if t.face == "back" and 29 < t.y < 30 and abs(t.x) < 1.6:
            c = hx("#d0d0d0") if abs(t.x) < 0.6 else mul(cap, 0.7)
        return c

    def brim(t):
        c = weave(mul(cap, 0.9), "cotton", t, 2)
        if t.face == "bottom":
            return hx("#3c4a3c")
        if t.face == "top" and t.row in (t.fh - 1,):
            c = mul(c, 1.1)
        if t.face == "top" and t.row == 0:
            c = mul(c, 0.85)
        return c

    cubes.append(Cube("armorHead", (-4, 28, -4), (8, 4, 8), 0.38, crown, tag="hard"))
    cubes.append(Cube("armorHead", (-4, 28, -7), (8, 1, 3), -0.18, brim, tag="hard", ao=False))
    cubes.append(Cube("armorHead", (-0.5, 32, -0.5), (1, 1, 1), -0.15, lambda t: mul(cap, 0.85), tag="hard", ao=False))

    # ---- sudadera
    def torso(t):
        c = weave(hoodie, "fleece", t, 3)
        c = mul(c, folds(t, (16.5, 20.5), 0.9))
        if t.face == "front":
            if abs(abs(t.x) - 1.5) < 0.5 and 18.5 < t.y < 24:  # cordones
                c = hx("#e6e6e6") if t.y > 19 else hx("#9a9a9a")
            if t.y > 23 and abs(t.x) < 2.6:
                c = mul(hoodie, 0.7)
            if abs(t.x) < 0.6 and 21 < t.y < 23:
                c = mul(c, 0.9)
        if t.face in ("left", "right") and t.col == t.fw // 2:
            c = mul(c, 0.92)
        return c

    def pocket(t):
        c = weave(mul(hoodie, 0.96), "fleece", t, 4)
        if t.face in ("left", "right"):
            return mul(hoodie, 0.45)
        if t.face == "front" and (t.col in (0, t.fw - 1)):
            c = mul(c, 0.88)
        if t.face == "front" and t.row == 0:
            c = mul(c, 1.08)
        return c

    def waist(t):
        return weave(rib, "knit", t, 5)

    def hood(t):
        c = weave(mul(hoodie, 0.95), "fleece", t, 6)
        if t.face == "top":
            return mul(hoodie, 0.55) if 1 < t.z < 3.4 and abs(t.x) < 2.6 else mul(c, 1.05)
        if t.face == "front":
            return mul(hoodie, 0.6)
        c = mul(c, folds(t, (22.5,), 0.85))
        return c

    cubes.append(Cube("armorBody", *BODY, 0.4, torso))
    cubes.append(Cube("armorBody", (-3, 13, -3), (6, 4, 1), -0.1, pocket, tag="trim"))
    cubes.append(Cube("armorBody", (-4, 12, -2), (8, 1, 4), 0.47, waist, tag="trim"))
    cubes.append(Cube("armorBody", (-3.5, 21, 1), (7, 4, 3), 0.2, hood, tag="trim"))

    def sleeve(t):
        c = weave(hoodie, "fleece", t, 7)
        c = mul(c, folds(t, (17.5, 14.5), 0.86))
        if t.outer and abs(t.y - 23) < 0.5:
            c = mul(c, 0.9)
        return c

    for bone, part, side in LIMBS:
        cubes.append(Cube(bone, *part, 0.35, sleeve, side=side))
        cubes.append(Cube(bone, *at(part, dy=12, h=1), 0.42, waist, tag="trim", side=side))

    # ---- jeans
    def jeans(t):
        c = weave(denim, "denim", t, 8)
        rx, ry, rz = t.rel()
        if t.face == "front" and 5 < t.y < 8:
            c = mix(c, hx("#7f9cc4"), 0.25 * (1 - abs(t.y - 6.5) / 1.5))
        c = mul(c, folds(t, (6.0, 2.5), 0.86))
        if t.outer and t.col == t.fw // 2 and t.row % 2 == 0:
            c = mix(c, hx("#c48a3c"), 0.45)
        if t.face == "back" and 8 < t.y < 11 and 0.2 < (t.col + 0.5) / t.fw < 0.85:
            edge = t.y > 10.4 or t.y < 8.6 or t.col in (1, t.fw - 1)
            c = mix(c, hx("#c48a3c"), 0.5) if edge and (t.col + t.row) % 2 == 0 else mul(c, 0.93)
        if t.face == "front" and t.y > 9 and t.outer is False:
            # bolsillo delantero (curva hacia afuera)
            outward = (t.col + 0.5) / t.fw
            if t.cube.side > 0:
                outward = 1 - outward
            if outward < 0.45 and (t.y - 9) > (outward * 6):
                c = mul(c, 0.82)
        if t.face == "front" and t.y > 6 and t.inner is False:
            inner_edge = (t.col == t.fw - 1) if t.cube.side < 0 else (t.col == 0)
            if inner_edge and t.cube.side < 0:
                c = mul(c, 0.85)
        if t.y > 11 and t.side:
            c = mul(c, 0.86) if t.col % 2 == 0 else c
        return c

    def hem(t):
        return mul(weave(mix(denim, hx("#8fa8cc"), 0.3), "denim", t, 9), 1.0)

    for bone, part, side in LEGS:
        cubes.append(Cube(bone, *part, 0.3, jeans, side=side))
        cubes.append(Cube(bone, *at(part, dy=3, h=1), 0.42, hem, tag="trim", side=side))

    # ---- tenis
    def sneaker(t):
        c = weave(shoe, "canvas", t, 10)
        if t.y < 0.5:
            return weave(sole, "rubber", t, 11)
        if t.y < 1.0 and t.side:
            return weave(mul(shoe, 0.9), "rubber", t, 12)
        if t.outer and 1 < t.y < 2.4:
            c = accent if (t.col + int(t.y)) % 3 != 0 else mul(accent, 0.8)
        if t.face == "top" or (t.face == "front" and t.y > 1.5):
            mid = abs((t.x - (t.cube.ox + t.cube.w / 2)))
            if mid < 1.1:
                c = hx("#bdbdbd") if (t.row + t.col) % 2 == 0 else hx("#f8f8f8")
        if t.face == "back" and t.y > 1.5:
            c = mul(accent, 0.9)
        return c

    def toe(t):
        if t.y < 0.5:
            return weave(sole, "rubber", t, 13)
        c = weave(mul(shoe, 0.97), "rubber", t, 14)
        if t.face == "top":
            c = mul(c, 1.02)
        return c

    for bone, part, side in BOOTS:
        (x, _, _), _ = part
        cubes.append(Cube(bone, (x, 0, -2), (4, 3, 4), 0.45, sneaker, tag="hard", side=side))
        cubes.append(Cube(bone, (x, 0, -3), (4, 2, 1), 0.45, toe, tag="hard", side=side))
    return cubes


# ================================================================== POLICÍA

def outfit_policia():
    navy = hx("#30467a")
    navy_d = hx("#1a2440")
    pants = hx("#232c4a")
    leather = hx("#161616")
    cubes = []

    # ---- gorra de plato
    def band(t):
        c = weave(BLACK, "plastic", t, 20)
        if t.side and t.row == 0:
            c = mul(GOLD, 0.85)
        return c

    def crown(t):
        c = weave(navy, "cotton", t, 21)
        if t.face == "top":
            r = math.hypot(t.x, t.z)
            c = mul(c, 1.06 - 0.03 * r)
        if t.side and t.row == t.fh - 1:
            c = mul(c, 0.8)
        return c

    def visor(t):
        c = weave(hx("#0c0c0c"), "plastic", t, 22)
        if t.face == "top":
            c = mul(hx("#3a3a3a"), 1.0) if t.row == t.fh - 1 or (t.col + t.row) % 5 == 0 else c
        return c

    def badge(t):
        c = weave(GOLD, "plastic", t, 23)
        if t.face == "front":
            c = mul(GOLD, 1.18) if (t.col + t.row) % 2 == 0 else mul(GOLD, 0.9)
        return c

    cubes.append(Cube("armorHead", (-4, 28, -4), (8, 2, 8), 0.4, band, tag="hard"))
    cubes.append(Cube("armorHead", (-5, 30, -5), (10, 2, 10), 0.1, crown, tag="hard"))
    cubes.append(Cube("armorHead", (-4, 28, -7), (8, 1, 3), -0.2, visor, tag="hard", ao=False))
    cubes.append(Cube("armorHead", (-1, 28, -5), (2, 2, 1), -0.3, badge, tag="hard", ao=False))

    # ---- camisa
    def shirt(t):
        c = weave(navy, "cotton", t, 24)
        c = mul(c, folds(t, (15.5, 19.5), 0.88))
        if t.face == "front":
            if abs(t.x) < 0.5:
                c = mul(navy, 0.82)
                if int(t.y) % 3 == 0:
                    c = hx("#9aa6c8")
            for px in (-2.5, 2.5):
                if abs(t.x - px) < 1.6 and 18 < t.y < 21.6:
                    if t.y > 20.6:
                        c = mul(navy, 0.78)
                    elif abs(t.x - px) > 1.1:
                        c = mul(navy, 0.85)
                    if abs(t.x - px) < 0.5 and abs(t.y - 20.5) < 0.5:
                        c = hx("#9aa6c8")
            if -3.6 < t.x < -1.4 and 16 < t.y < 17:
                c = hx("#d8d8d8") if (t.col % 2 == 0) else hx("#b8b8b8")
            if 12 < t.y < 13:
                c = mul(navy, 0.7)
        if t.face == "back" and 20 < t.y < 22:
            c = mul(c, 0.92)
        return c

    def collar(t):
        c = weave(mul(navy, 0.9), "cotton", t, 25)
        if t.face == "front" and abs(t.x) < 1.1:
            return None
        if t.face == "top":
            return mul(navy, 0.6)
        return c

    def shirt_badge(t):
        c = weave(GOLD, "plastic", t, 26)
        if t.face == "front":
            c = mul(GOLD, 1.2) if t.row == 0 or t.col == 0 else mul(GOLD, 0.95)
        return c

    def radio(t):
        c = weave(hx("#1c1c1c"), "plastic", t, 27)
        if t.face == "front" and t.row == 0:
            c = hx("#444444")
        return c

    cubes.append(Cube("armorBody", *BODY, 0.35, shirt))
    cubes.append(Cube("armorBody", (-4, 23, -2), (8, 1, 4), 0.55, collar, tag="trim"))
    cubes.append(Cube("armorBody", (1, 18, -3), (2, 2, 1), -0.25, shirt_badge, tag="hard", ao=False))
    cubes.append(Cube("armorBody", (-3.5, 20, -3), (1, 2, 1), -0.1, radio, tag="hard", ao=False))

    def sleeve(t):
        c = weave(navy, "cotton", t, 28)
        c = mul(c, folds(t, (17.5,), 0.86))
        if t.outer and 19.5 < t.y < 22.5 and abs(t.z) < 1.6:
            # parche de hombro
            if abs(t.z) > 1.1 or t.y > 22 or t.y < 20:
                c = mul(GOLD, 0.8)
            else:
                c = hx("#2e5fb0") if t.y > 21 else hx("#d8d8d8")
        if t.y < 13:
            c = mul(navy, 0.75)
        return c

    def epaulet(t):
        c = weave(mul(navy, 0.85), "cotton", t, 29)
        if t.face == "top" and abs(t.z) < 0.6 and t.col in (1, 2):
            c = hx("#9aa6c8")
        return c

    for bone, part, side in LIMBS:
        cubes.append(Cube(bone, *part, 0.35, sleeve, side=side))
        (x, _, _), _ = part
        cubes.append(Cube(bone, (x, 23, -2), (4, 1, 4), 0.48, epaulet, tag="trim", side=side))

    # ---- pantalón con cinturón táctico
    def trousers(t):
        c = weave(pants, "cotton", t, 30)
        c = mul(c, folds(t, (6.0, 3.0), 0.84))
        if t.outer and t.col == t.fw // 2:
            c = mul(pants, 1.25)
        if t.face == "front" and abs(t.y - 6) < 1.5:
            c = mul(c, 1.04)
        return c

    def belt(t):
        c = weave(leather, "leather", t, 31)
        if t.side and t.row == 0:
            c = mul(c, 1.3)
        if t.face == "front" and abs(t.x) < 1.0:
            c = SILVER if not abs(t.x) < 0.3 else mul(SILVER, 0.7)
        if t.side and (int(t.x * 2 + t.z * 2) % 7 == 0):
            c = mul(c, 0.8)
        return c

    def holster(t):
        c = weave(leather, "leather", t, 32)
        if t.side and t.row in (1,):
            c = SILVER if t.col == t.fw // 2 else c
        return c

    def grip(t):
        return weave(hx("#2b2b2b"), "plastic", t, 33)

    def pouch(t):
        c = weave(leather, "leather", t, 34)
        if t.face == "back" and t.row == 0:
            c = mul(c, 1.3)
        return c

    for bone, part, side in LEGS:
        cubes.append(Cube(bone, *part, 0.3, trousers, side=side))
        cubes.append(Cube(bone, *at(part, dy=11, h=1), 0.55, belt, tag="trim", side=side))
    cubes.append(Cube("armorRightLeg", (-5, 7, -1), (1, 4, 2), 0.0, holster, tag="hard", side=-1))
    cubes.append(Cube("armorRightLeg", (-5, 10, -1), (1, 2, 1), -0.1, grip, tag="hard", side=-1, ao=False))
    cubes.append(Cube("armorLeftLeg", (1, 9, 2), (2, 2, 1), 0.0, pouch, tag="hard", side=1))

    # ---- botas
    def boot(t):
        c = weave(leather, "leather", t, 35)
        if t.y < 0.6:
            return weave(hx("#070707"), "rubber", t, 36)
        if t.face == "front" and t.y > 1.5 and abs(t.x - (t.cube.ox + 2)) < 1.1:
            c = hx("#2a2a2a") if t.row % 2 == 0 else c
        if t.side and t.row == 0:
            c = mul(c, 1.2)
        if t.face in ("front", "top") and hsh(t.x, t.y, t.z, 37) > 0.8:
            c = mul(c, 1.6)
        return c

    def boot_toe(t):
        if t.y < 0.6:
            return weave(hx("#070707"), "rubber", t, 38)
        c = weave(leather, "leather", t, 39)
        if t.face == "top" and hsh(t.x, t.y, t.z, 40) > 0.6:
            c = mul(c, 1.8)
        return c

    for bone, part, side in BOOTS:
        (x, _, _), _ = part
        cubes.append(Cube(bone, (x, 0, -2), (4, 4, 4), 0.45, boot, tag="hard", side=side))
        cubes.append(Cube(bone, (x, 0, -3), (4, 2, 1), 0.45, boot_toe, tag="hard", side=side))
    return cubes


# ================================================================== BOMBERO

def outfit_bombero():
    red = hx("#a81f1c")
    tan = hx("#b8984f")
    tan_d = hx("#8f7438")
    yellow = hx("#d9e140")
    cubes = []

    def trim(c, t, y0):
        """Franja reflejante triple: amarillo / plata / amarillo a partir de y0."""
        if y0 <= t.y < y0 + 1 or y0 + 2 <= t.y < y0 + 3:
            return weave(yellow, "plastic", t, 50)
        if y0 + 1 <= t.y < y0 + 2:
            return mul(SILVER, 1.05 if t.col % 2 else 0.95)
        return c

    # ---- casco
    def dome(t):
        c = weave(red, "plastic", t, 51)
        rx, ry, rz = t.rel()
        if t.face == "top":
            c = mul(c, 1.12)
            if abs(t.x) > 1.5 and abs(t.x) < 2.5:
                c = mul(c, 0.86)
        elif t.side:
            c = mul(c, 0.82 + 0.3 * ry)
            if t.face == "front" and ry > 0.55 and hsh(t.x, t.y, 52) > 0.55:
                c = mul(c, 1.25)
        return c

    def comb(t):
        return mul(weave(red, "plastic", t, 53), 0.9 if t.side else 1.1)

    def brim(t):
        c = weave(mul(red, 0.9), "plastic", t, 54)
        if t.face == "bottom":
            return mul(red, 0.45)
        if t.face == "top" and (t.row == 0 or t.col in (0, t.fw - 1)):
            c = mul(c, 0.75)
        return c

    def shield(t):
        c = weave(hx("#1a1a1a"), "leather", t, 55)
        if t.face == "front":
            if 0 < t.col < t.fw - 1 and 0 < t.row < t.fh - 1:
                c = mul(GOLD, 1.1) if t.row == 1 else hx("#c8c8c8")
                if t.col == 1 and t.row == 2:
                    c = hx("#a81f1c")
        return c

    cubes.append(Cube("armorHead", (-4, 28, -4), (8, 5, 8), 0.6, dome, tag="hard"))
    cubes.append(Cube("armorHead", (-0.5, 33, -4), (1, 1, 8), 0.1, comb, tag="hard", ao=False))
    cubes.append(Cube("armorHead", (-5, 28, -6), (10, 1, 13), -0.15, brim, tag="hard", ao=False))
    cubes.append(Cube("armorHead", (-1.5, 28, -6), (3, 4, 2), -0.15, shield, tag="hard", ao=False))

    # ---- chaquetón
    def coat(t):
        c = weave(tan, "canvas", t, 56)
        c = mul(c, folds(t, (16.5, 21.5), 0.88))
        if t.face == "front" and abs(t.x) < 0.7:
            c = mul(tan, 0.78)
            if int(t.y) % 3 == 1:
                c = hx("#2a2a2a")
        if t.face == "front" and abs(abs(t.x) - 2.5) < 0.5 and t.y > 13.5:
            c = weave(hx("#1e1e1e"), "leather", t, 57)  # tirantes del equipo
        c = trim(c, t, 19)
        return c

    def skirt(t):
        c = weave(tan, "canvas", t, 58)
        if t.face == "front" and abs(t.x) < 0.7:
            c = mul(tan, 0.78)
        c = trim(c, t, 9)
        return c

    def collar(t):
        c = weave(tan_d, "canvas", t, 59)
        if t.face == "top":
            return mul(tan_d, 0.6)
        if t.face == "front" and abs(t.x) < 0.7:
            return None
        return c

    def tank(t):
        c = weave(hx("#d6d6d6"), "plastic", t, 60)
        rx, ry, rz = t.rel()
        if t.side:
            c = mul(c, 0.8 + 0.3 * math.sin(rx * math.pi if t.face in ("front", "back") else rz * math.pi))
        if 0.15 < ry < 0.3 or 0.7 < ry < 0.82:
            c = weave(hx("#e0b81c"), "plastic", t, 61)
        if ry > 0.9 or t.face == "top":
            c = mul(hx("#3a3a3a"), 1.0)
        return c

    def valve(t):
        return weave(hx("#202020"), "plastic", t, 62)

    cubes.append(Cube("armorBody", *BODY, 0.6, coat))
    cubes.append(Cube("armorBody", (-4, 9, -2), (8, 3, 4), 0.72, skirt))
    cubes.append(Cube("armorBody", (-4, 23, -2), (8, 2, 4), 0.78, collar, tag="trim"))
    cubes.append(Cube("armorBody", (-2, 13, 2), (4, 9, 2), 0.15, tank, tag="hard"))
    cubes.append(Cube("armorBody", (-0.5, 22, 2.5), (1, 1, 1), 0.0, valve, tag="hard", ao=False))

    def sleeve(t):
        c = weave(tan, "canvas", t, 63)
        c = mul(c, folds(t, (17.5,), 0.86))
        c = trim(c, t, 14)
        return c

    def wristlet(t):
        return weave(hx("#1c1c1c"), "knit", t, 64)

    for bone, part, side in LIMBS:
        cubes.append(Cube(bone, *part, 0.6, sleeve, side=side))
        cubes.append(Cube(bone, *at(part, dy=12, h=1), 0.66, wristlet, tag="trim", side=side))

    # ---- pantalón
    def trousers(t):
        c = weave(tan, "canvas", t, 65)
        c = mul(c, folds(t, (9.0, 3.0), 0.86))
        c = trim(c, t, 7)
        return c

    for bone, part, side in LEGS:
        cubes.append(Cube(bone, *part, 0.5, trousers, side=side))

    # ---- botas de hule
    def boot(t):
        c = weave(hx("#161616"), "rubber", t, 67)
        if t.y < 0.6:
            return weave(hx("#3a2a1a"), "rubber", t, 68)
        if 4 <= t.y < 5:
            c = weave(yellow, "plastic", t, 69)
        if t.side and t.row == 0:
            c = mul(c, 1.25)
        if t.face == "front" and hsh(t.x, t.y, 70) > 0.82:
            c = mul(c, 1.7)
        return c

    def boot_toe(t):
        if t.y < 0.6:
            return weave(hx("#3a2a1a"), "rubber", t, 71)
        c = weave(hx("#161616"), "rubber", t, 72)
        if t.face == "top":
            c = mul(c, 1.5)
        return c

    for bone, part, side in BOOTS:
        (x, _, _), _ = part
        cubes.append(Cube(bone, (x, 0, -2), (4, 6, 4), 0.68, boot, tag="hard", side=side))
        cubes.append(Cube(bone, (x, 0, -3), (4, 2, 1), 0.68, boot_toe, tag="hard", side=side))
    return cubes


OUTFITS = {
    "civil": ("Sudadera", outfit_civil),
    "policia": ("Policía", outfit_policia),
    "bombero": ("Bombero", outfit_bombero),
}

# ------------------------------------------------------------------ desgaste

DIRT = hx("#4b3f2d")
MUD = hx("#33291d")
BLOOD = hx("#4e0b0b")
BLOOD2 = hx("#7a1712")


def wear(level):
    def post(t, c):
        if level == 0:
            return c
        low = max(0.0, 1.0 - t.y / 26.0)
        n = fbm(t.x * 0.42, t.y * 0.42, t.z * 0.42, 101)
        base = 0.56 if level == 1 else 0.48
        amt = (n - base + low * 0.25) * 2.2
        c = mix(c, DIRT, min(0.5 if level == 1 else 0.62, max(0.0, amt)))
        c = mul(c, 0.97 if level == 1 else 0.93)
        if low > 0.45 and hsh(t.x, t.y, t.z, 102) > (0.9 if level == 1 else 0.8):
            c = mix(c, MUD, 0.7)
        if level == 2:
            b = fbm(t.x * 0.55 + 3.3, t.y * 0.55, t.z * 0.55, 202)
            if b > 0.64 and t.face != "bottom" and t.y > 6:
                c = mix(c, BLOOD if b > 0.69 else BLOOD2, 0.85 if b > 0.69 else 0.5)
            if t.cube.tag == "fabric" and t.side:
                hole = fbm(t.x * 0.8 + 9.1, t.y * 0.8, t.z * 0.8, 303)
                if hole > 0.68:
                    return None
                if hole > 0.64:
                    c = mul(c, 0.55)
                if t.row == t.fh - 1 and hsh(t.x, t.y, t.z, 304) > 0.5:
                    return None
        return c
    return post


VARIANTS = (("", 0), ("_sucio", 1), ("_roto", 2))


# ------------------------------------------------------------------ jugador base para vistas previas

SKIN = hx("#c69a76")
HAIR = hx("#3b2a1e")


def base_player():
    def head(t):
        if t.face == "top":
            return HAIR
        if t.face in ("back",) and t.y > 25:
            return HAIR
        if t.face in ("left", "right") and t.y > 29:
            return HAIR
        if t.face == "front":
            if t.y > 31:
                return HAIR
            if abs(t.y - 28.5) < 0.5 and abs(abs(t.x) - 2) < 1:
                return hx("#ffffff") if abs(t.x) > 2 else hx("#3355aa")
            if abs(t.y - 26.5) < 0.5 and abs(t.x) < 1.1:
                return hx("#8a5a4a")
        return SKIN

    def body(t):
        return hx("#d9d9d9") if t.y > 13 else hx("#4a4a4a")

    def arm(t):
        return SKIN

    def leg(t):
        return hx("#3c3c46") if t.y > 2 else hx("#2a2a2a")

    cs = [Cube("", *HEAD, 0, head, ao=False), Cube("", *BODY, 0, body, ao=False)]
    cs += [Cube("", *R_ARM, 0, arm, ao=False), Cube("", *L_ARM, 0, arm, ao=False)]
    cs += [Cube("", *R_LEG, 0, leg, ao=False), Cube("", *L_LEG, 0, leg, ao=False)]
    for c in cs:
        c.u, c.v = 0, 0
    return [(c, None) for c in cs]


def old_armor(outfit_id):
    """Ropa actual (plana) con la geometría de armadura vanilla, para comparar."""
    base = f"{ASSETS}/textures/models/armor/{outfit_id}"
    l1 = Image.open(base + "_layer_1.png").convert("RGBA")
    l2 = Image.open(base + "_layer_2.png").convert("RGBA")
    items = []

    def add(part, infl, uv, tex, mirror=False):
        c = Cube("", *part, infl, None, mirror=mirror)
        c.u, c.v = uv
        items.append((c, tex))

    add(HEAD, 1.0, (0, 0), l1)
    add(BODY, 1.01, (16, 16), l1)
    add(R_ARM, 1.0, (40, 16), l1)
    add(L_ARM, 1.0, (40, 16), l1, mirror=True)
    add(BODY, 0.5, (16, 16), l2)
    add(R_LEG, 0.5, (0, 16), l2)
    add(L_LEG, 0.5, (0, 16), l2, mirror=True)
    add(R_LEG, 1.0, (0, 16), l1)
    add(L_LEG, 1.0, (0, 16), l1, mirror=True)
    return items


# ------------------------------------------------------------------ principal

def build(outfit_id):
    name, fn = OUTFITS[outfit_id]
    cubes = fn()
    w, h = pack(cubes, 128)
    tex = {}
    for suffix, level in VARIANTS:
        img = paint_texture(cubes, w, h, wear(level))
        tex[suffix] = img
        img.save(f"{TEX}/{outfit_id}{suffix}.png")
    with open(f"{GEO}/{outfit_id}.geo.json", "w") as f:
        json.dump(geo_json(outfit_id, cubes, w, h), f, indent=1)
    print(f"{outfit_id}: {len(cubes)} cubos, textura {w}x{h}")
    return cubes, tex


def label(img, text, size=26):
    d = ImageDraw.Draw(img)
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", size)
    tw = d.textlength(text, font=font)
    d.text(((img.width - tw) / 2, 8), text, font=font, fill=(235, 235, 235, 255))


def sheet(outfit_id, cubes, tex):
    name = OUTFITS[outfit_id][0]
    views = []
    base = base_player()
    old = old_armor(outfit_id)
    for title, items in (("Antes (plano)", base + old),):
        im = render(items, 210 - 180 + 0, size=(420, 700), scale=17, center_y=16)
        views.append((title, im))
    for suffix, title in (("", "Nueva - limpia"), ("_sucio", "Sucia"), ("_roto", "Rota")):
        items = base + [(c, tex[suffix]) for c in cubes]
        views.append((title, render(items, 30, size=(420, 700), scale=17, center_y=16)))
    items = base + [(c, tex[""]) for c in cubes]
    views.append(("Nueva - espalda", render(items, 180 + 35, size=(420, 700), scale=17, center_y=16)))

    W = 420 * len(views)
    out = Image.new("RGBA", (W, 790), (34, 36, 42, 255))
    label(out, f"ImCraft - {name}", 30)
    for i, (title, im) in enumerate(views):
        panel = Image.new("RGBA", (420, 740), (46, 49, 56, 255))
        panel.alpha_composite(im, (0, 40))
        label(panel, title, 22)
        out.alpha_composite(panel, (i * 420, 50))
    out.convert("RGB").save(f"{PREV}/{outfit_id}.png")


PIECE_NAMES = ("cabeza", "torso", "piernas", "pies")
PIECE_BONES = (("armorHead",), ("armorBody", "armorRightArm", "armorLeftArm"),
               ("armorRightLeg", "armorLeftLeg"), ("armorRightBoot", "armorLeftBoot"))
PIECE_VIEW = ((30, -22, 29), (25, -10, 18), (25, -8, 6), (40, -25, 2))
ITEM_TEX = f"{ASSETS}/textures/item"
ITEM_MODEL = f"{ASSETS}/models/item"


def to_icon(img, box=15):
    from PIL import ImageEnhance
    bb = img.getbbox()
    img = img.crop(bb)
    w, h = img.size
    f = box / max(w, h)
    nw, nh = max(1, round(w * f)), max(1, round(h * f))
    small = img.resize((nw, nh), Image.BOX)
    rgb = ImageEnhance.Contrast(small.convert("RGB")).enhance(1.15)
    rgb = ImageEnhance.Color(rgb).enhance(1.15)
    a = small.getchannel("A").point(lambda v: 255 if v >= 100 else 0)
    small = rgb.convert("RGBA")
    small.putalpha(a)
    icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    icon.alpha_composite(small, ((16 - nw) // 2, (16 - nh) // 2 + (1 if nh < 15 else 0)))
    px = icon.load()
    out = icon.copy()
    po = out.load()
    for y in range(16):
        for x in range(16):
            if px[x, y][3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < 16 and 0 <= ny < 16 and px[nx, ny][3]:
                    c = px[nx, ny]
                    po[x, y] = (int(c[0] * 0.3), int(c[1] * 0.3), int(c[2] * 0.3), 255)
                    break
    return out


def icons(oid, cubes, tex):
    for i, name in enumerate(PIECE_NAMES):
        part = [c for c in cubes if c.bone in PIECE_BONES[i]]
        yaw, pitch, cy = PIECE_VIEW[i]
        item = f"ropa_{oid}_{name}"
        for suffix, _ in VARIANTS:
            im = render([(c, tex[suffix]) for c in part], yaw, pitch, scale=9, size=(300, 300), center_y=cy)
            to_icon(im).save(f"{ITEM_TEX}/{item}{suffix}.png")
        for suffix in ("_sucio", "_roto"):
            with open(f"{ITEM_MODEL}/{item}{suffix}.json", "w") as f:
                json.dump({"parent": "minecraft:item/generated",
                           "textures": {"layer0": f"imcraftprof:item/{item}{suffix}"}}, f, indent=2)
        with open(f"{ITEM_MODEL}/{item}.json", "w") as f:
            json.dump({"parent": "minecraft:item/generated",
                       "textures": {"layer0": f"imcraftprof:item/{item}"},
                       "overrides": [
                           {"predicate": {"imcraftprof:estado": 0.5}, "model": f"imcraftprof:item/{item}_sucio"},
                           {"predicate": {"imcraftprof:estado": 1.0}, "model": f"imcraftprof:item/{item}_roto"},
                       ]}, f, indent=2)


def icon_sheet(built):
    rows = []
    for oid, (cubes, tex) in built.items():
        row = Image.new("RGBA", (16 * 4 * 3 + 2 * 12, 16), (0, 0, 0, 0))
        x = 0
        for suffix, _ in VARIANTS:
            for name in PIECE_NAMES:
                row.alpha_composite(Image.open(f"{ITEM_TEX}/ropa_{oid}_{name}{suffix}.png"), (x, 0))
                x += 16
            x += 8
        rows.append((OUTFITS[oid][0], row))
    S = 4
    W = 200 + rows[0][1].width * S
    out = Image.new("RGBA", (W, 60 + len(rows) * (16 * S + 10)), (139, 139, 139, 255))
    d = ImageDraw.Draw(out)
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 20)
    for j, t in enumerate(("Limpia", "Sucia", "Rota")):
        d.text((200 + j * (64 + 8) * S + 80, 18), t, font=font, fill=(30, 30, 30))
    for i, (name, row) in enumerate(rows):
        y = 60 + i * (16 * S + 10)
        d.text((12, y + 20), name, font=font, fill=(30, 30, 30))
        out.alpha_composite(row.resize((row.width * S, 16 * S), Image.NEAREST), (200, y))
    out.convert("RGB").save(f"{PREV}/iconos.png")


def grid(built):
    """Hoja compacta: por conjunto, frente limpio, espalda y roto."""
    base = base_player()
    cols = 4
    ids = list(built)
    pw, ph = 3 * 230, 470
    rows = (len(ids) + cols - 1) // cols
    out = Image.new("RGBA", (cols * pw, rows * ph), (34, 36, 42, 255))
    for i, oid in enumerate(ids):
        cubes, tex = built[oid]
        panel = Image.new("RGBA", (pw, ph), (46, 49, 56, 255) if (i + i // cols) % 2 == 0 else (40, 43, 50, 255))
        for j, (yaw, suf) in enumerate(((30, ""), (215, ""), (30, "_roto"))):
            im = render(base + [(c, tex[suf]) for c in cubes], yaw, size=(230, 420), scale=10, center_y=16)
            panel.alpha_composite(im, (j * 230, 44))
        label(panel, OUTFITS[oid][0], 24)
        out.alpha_composite(panel, ((i % cols) * pw, (i // cols) * ph))
    out.convert("RGB").save(f"{PREV}/todos.png")


def main():
    for d in (GEO, TEX, ANIM, PREV):
        os.makedirs(d, exist_ok=True)
    with open(f"{ANIM}/outfit.animation.json", "w") as f:
        json.dump({"format_version": "1.8.0", "animations": {}}, f)
    from outfits2 import OUTFITS2
    OUTFITS.update(OUTFITS2)
    only = [a for a in sys.argv[1:] if not a.startswith("--")]
    built = {}
    for oid in OUTFITS:
        if only and oid not in only:
            continue
        cubes, tex = build(oid)
        built[oid] = (cubes, tex)
        if "--icons" in sys.argv:
            icons(oid, cubes, tex)
        if "--preview" in sys.argv:
            sheet(oid, cubes, tex)
    if "--grid" in sys.argv:
        grid(built)
    if "--icons" in sys.argv:
        icon_sheet(built)


if __name__ == "__main__":
    main()

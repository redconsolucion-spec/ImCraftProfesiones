"""Los 13 conjuntos restantes, armados con piezas reutilizables."""
import math

from g3d_core import Cube, hsh, hx, mix, mul, vnoise
from gen_3d import (BODY, BOOTS, GOLD, HEAD, L_ARM, LEGS, LIMBS, R_ARM, SILVER, WHITE, BLACK, at, folds,
                    weave)

X = "X"  # marca de transparente para los "extra"


def F(color, kind="cotton", seed=0, fold_ys=(), extra=None, strength=0.87):
    """Pintor de tela: color + tejido + pliegues + detalles opcionales extra(t, c) -> color | X."""
    def p(t):
        c = weave(color, kind, t, seed)
        if fold_ys:
            c = mul(c, folds(t, fold_ys, strength))
        if extra:
            r = extra(t, c)
            if r is X:
                return None
            if r is not None:
                c = r
        return c
    return p


def center_x(t):
    return t.x - (t.cube.ox + t.cube.w / 2)


# ------------------------------------------------------------------ cabeza

def cap(color, brim=None, logo=None, seed=0, front_panel=None):
    brim = brim or mul(color, 0.9)

    def crown(t, c):
        if t.face == "top" and (abs(t.x) < 0.6 or abs(t.z) < 0.6):
            return mul(c, 0.82)
        if front_panel and t.face == "front":
            c = weave(front_panel, "cotton", t, seed + 9)
        if logo and t.face == "front" and abs(t.x) < 1.1 and 29.4 < t.y < 31.0:
            return logo
        if t.face == "back" and t.y < 29 and abs(t.x) < 1.6:
            return mul(color, 0.5)
        return c

    def brim_p(t, c):
        if t.face == "bottom":
            return mul(brim, 0.55)
        if t.face == "top" and t.row == 0:
            return mul(c, 0.85)
        return c

    return [Cube("armorHead", (-4, 28, -4), (8, 4, 8), 0.38, F(color, "cotton", seed, extra=crown), tag="hard"),
            Cube("armorHead", (-4, 28, -7), (8, 1, 3), -0.18, F(brim, "cotton", seed + 1, extra=brim_p), tag="hard", ao=False),
            Cube("armorHead", (-0.5, 32, -0.5), (1, 1, 1), -0.15, F(mul(color, 0.85)), tag="hard", ao=False)]


def beanie(color, cuff=None, pom=None, stripe=None, seed=0):
    cuff = cuff or mul(color, 0.85)

    def body(t, c):
        if stripe and 29.5 < t.y < 30.5:
            return weave(stripe, "knit", t, seed + 3)
        if t.face == "top" and (abs(t.x) + abs(t.z)) < 1.6:
            return mul(c, 0.85)
        return c

    cs = [Cube("armorHead", (-4, 27, -4), (8, 5, 8), 0.42, F(color, "knit", seed, extra=body), tag="hard"),
          Cube("armorHead", (-4, 27, -4), (8, 2, 8), 0.58, F(cuff, "knit", seed + 1), tag="hard")]
    if pom:
        cs.append(Cube("armorHead", (-1, 32, -1), (2, 2, 2), 0.3, F(pom, "fleece", seed + 2), tag="hard", ao=False))
    return cs


def brim_hat(crown_col, band_col, brim=12, crown_h=4, kind="cotton", seed=0, brim_col=None, pinch=False):
    brim_col = brim_col or crown_col

    def crown(t, c):
        if 29 <= t.y < 30 and t.side:
            return weave(band_col, "cotton", t, seed + 4)
        if pinch and t.face == "top" and abs(t.x) < 0.6:
            return mul(c, 0.7)
        if pinch and t.face == "front" and t.y > 31 and abs(t.x) < 1.6:
            return mul(c, 0.82)
        return c

    def brim_p(t, c):
        if t.face == "bottom":
            return mul(c, 0.7)
        r = max(abs(t.x), abs(t.z))
        if t.face == "top" and r > brim / 2 - 1:
            return mul(c, 0.88)
        return c

    h = brim // 2
    return [Cube("armorHead", (-4, 29, -4), (8, crown_h, 8), 0.4, F(crown_col, kind, seed, extra=crown), tag="hard"),
            Cube("armorHead", (-h, 29, -h), (brim, 1, brim), -0.3, F(brim_col, kind, seed + 1, extra=brim_p), tag="hard", ao=False)]


def straw(t, base):
    """Tejido de paja: rombos claros y oscuros."""
    k = (t.col + 2 * t.row) % 4
    return mul(base, (1.08, 0.97, 1.02, 0.9)[k] * (0.95 + 0.1 * hsh(t.x, t.y, t.z, 77)))


# ------------------------------------------------------------------ cuerpo

def torso(painter, inflate=0.38, extra_cubes=()):
    return [Cube("armorBody", *BODY, inflate, painter)] + list(extra_cubes)


def sleeves(painter, inflate=0.35, short=False, cuff=None, cuff_inflate=None):
    cs = []
    for bone, part, side in LIMBS:
        if short:
            cs.append(Cube(bone, *at(part, dy=18, h=6), inflate, painter, side=side))
        else:
            cs.append(Cube(bone, *part, inflate, painter, side=side))
            if cuff:
                cs.append(Cube(bone, *at(part, dy=12, h=1), cuff_inflate or inflate + 0.08, cuff, tag="trim", side=side))
    return cs


def pants(painter, inflate=0.3, shorts=False, belt=None, belt_inflate=None):
    cs = []
    for bone, part, side in LEGS:
        if shorts:
            cs.append(Cube(bone, *at(part, dy=6, h=6), inflate, painter, side=side))
        else:
            cs.append(Cube(bone, *part, inflate, painter, side=side))
        if belt:
            cs.append(Cube(bone, *at(part, dy=11, h=1), belt_inflate or inflate + 0.2, belt, tag="trim", side=side))
    return cs


def footwear(main, toe, h=3, inflate=0.45, toe_len=1):
    cs = []
    for bone, part, side in BOOTS:
        (x, _, _), _ = part
        cs.append(Cube(bone, (x, 0, -2), (4, h, 4), inflate, main, tag="hard", side=side))
        if toe_len:
            cs.append(Cube(bone, (x, 0, -2 - toe_len), (4, 2, toe_len), inflate, toe, tag="hard", side=side))
    return cs


def shoe_painter(upper, sole, laces=None, accent=None, kind="leather", seed=0, sole_h=0.6, shine=False, top_band=None):
    def p(t):
        if t.y < sole_h:
            return weave(sole, "rubber", t, seed)
        c = weave(upper, kind, t, seed + 1)
        if top_band and t.side and t.row <= 0:
            c = weave(top_band, "fleece", t, seed + 4)
        if laces and (t.face == "top" or (t.face == "front" and t.y > 1.4)) and abs(center_x(t)) < 1.1:
            c = laces if (t.row + t.col) % 2 == 0 else mul(c, 0.9)
        if accent and t.outer and 1 < t.y < 2.4:
            c = accent
        if shine and t.face in ("front", "top") and hsh(t.x, t.y, t.z, seed + 2) > 0.78:
            c = mul(c, 1.7)
        return c
    return p


def toe_painter(upper, sole, kind="leather", seed=0, cap_col=None, shine=False):
    def p(t):
        if t.y < 0.6:
            return weave(sole, "rubber", t, seed)
        c = weave(cap_col or upper, kind, t, seed + 1)
        if shine and t.face == "top" and hsh(t.x, t.y, t.z, seed + 3) > 0.6:
            c = mul(c, 1.7)
        return c
    return p


def plaid(t, a, b, line=None):
    line = line or mul(b, 0.6)
    cx, ry = t.col // 2, t.row // 2
    c = a if (cx + ry) % 2 == 0 else mix(a, b, 0.55)
    if t.col % 4 == 0 or t.row % 4 == 0:
        c = mix(c, line, 0.6)
    if t.col % 4 == 0 and t.row % 4 == 0:
        c = mul(line, 0.8)
    return mul(c, 0.95 + 0.08 * hsh(t.x, t.y, t.z, 88))


# ================================================================== conjuntos

def outfit_casual():
    blue, tee, denim = hx("#2f62b0"), hx("#efefef"), hx("#7a9ccb")
    red = hx("#c83a3a")

    def tee_x(t, c):
        if t.face == "front" and 16.5 < t.y < 21 and abs(t.x) < 2.6:
            if (abs(t.x) < 1.6 and 17.5 < t.y < 20) or t.y > 20 or t.y < 17.5:
                return red if (t.col + t.row) % 3 else mul(red, 0.8)
        if t.face == "front" and t.y > 23 and abs(t.x) < 1.6:
            return mul(tee, 0.82)
        return c

    def jeans_x(t, c):
        if t.face == "front" and 4.5 < t.y < 7.5:
            return mix(c, hx("#c4d4ea"), 0.3)
        if t.outer and t.col == t.fw // 2 and t.row % 2 == 0:
            return mix(c, hx("#c48a3c"), 0.45)
        if t.face == "front" and t.y > 3 and 5.5 < t.y < 6.5 and hsh(t.x, t.z, 4) > 0.6 and t.cube.side < 0:
            return X if False else mul(c, 1.3)
        return None

    cs = cap(blue, logo=WHITE, seed=100)
    cs += torso(F(tee, "cotton", 101, (16.5, 20.5), tee_x), 0.32)
    cs += sleeves(F(tee, "cotton", 102, (21.5,)), 0.34, short=True)
    cs += pants(F(denim, "denim", 103, (6.0, 2.5), jeans_x), 0.3)
    cs += footwear(shoe_painter(WHITE, hx("#c8c8c8"), laces=hx("#bbbbbb"), accent=red, kind="canvas", seed=104),
                   toe_painter(WHITE, hx("#c8c8c8"), "rubber", 105))
    return cs


def outfit_oficinista():
    hat, band, shirt, tie = hx("#4a4a52"), hx("#1a1a1a"), hx("#cfe0f2"), hx("#8a1f2a")
    trousers, shoe = hx("#4f525a"), hx("#3a2414")

    def shirt_x(t, c):
        if t.face == "front":
            if abs(t.x) < 0.5 and int(t.y) % 3 == 0:
                return WHITE
            if -3.5 < t.x < -1.5 and 18.5 < t.y < 20.5:
                return mul(c, 0.9) if t.y < 20 else mul(c, 0.82)
            if abs(t.x + 2) < 0.5 and 19.5 < t.y < 21.5:
                return hx("#1c3c8c")
        return None

    def tie_p(t):
        c = weave(tie, "cotton", t, 111)
        if (t.row + t.col) % 4 == 0:
            c = mul(c, 1.25)
        if t.y > 22:
            c = mul(c, 0.85)
        return c

    def collar_p(t):
        if t.face == "front" and abs(t.x) < 1.1:
            return None
        if t.face == "top":
            return mul(WHITE, 0.8)
        return weave(WHITE, "cotton", t, 112)

    def trousers_x(t, c):
        if t.face == "front" and abs(center_x(t)) < 0.6:
            return mul(c, 1.12)  # raya planchada
        return None

    def belt_p(t):
        c = weave(hx("#2a1a10"), "leather", t, 113)
        if t.face == "front" and abs(t.x) < 1.0:
            return GOLD
        return c

    cs = brim_hat(hat, band, brim=11, crown_h=4, kind="cotton", seed=110, pinch=True)
    cs += torso(F(shirt, "cotton", 114, (16.5, 20.5), shirt_x), 0.32,
                [Cube("armorBody", (-0.5, 14, -3), (1, 9, 1), -0.12, tie_p, tag="trim", ao=False),
                 Cube("armorBody", (-1, 22, -3), (2, 1, 1), -0.1, tie_p, tag="trim", ao=False),
                 Cube("armorBody", (-4, 23, -2), (8, 1, 4), 0.5, collar_p, tag="trim")])
    cs += sleeves(F(shirt, "cotton", 115, (17.5,)), 0.32, cuff=F(WHITE, "cotton", 116), cuff_inflate=0.4)
    cs += pants(F(trousers, "cotton", 117, (6.0,), trousers_x), 0.3, belt=belt_p, belt_inflate=0.42)
    cs += footwear(shoe_painter(shoe, hx("#140a04"), laces=hx("#1a0e06"), kind="leather", seed=118, shine=True),
                   toe_painter(shoe, hx("#140a04"), seed=119, shine=True), h=2)
    return cs


def outfit_deportivo():
    red, white = hx("#c0282a"), hx("#f4f4f4")

    def band_p(t):
        c = weave(white, "knit", t, 120)
        if t.side and t.row == 1 and t.fh >= 3:
            c = red
        return c

    def jacket_x(t, c):
        if t.face == "front" and abs(t.x) < 0.5:
            return SILVER if t.row % 2 else mul(SILVER, 0.75)
        if t.face == "front" and abs(t.x + 2.5) < 0.5 and abs(t.y - 20.5) < 0.5:
            return white
        if t.side and t.row == t.fh - 1:
            return mul(red, 0.7)
        return None

    def sleeve_x(t, c):
        if t.outer and t.col in (1, 2) and t.col != 1 or (t.outer and t.col == 1):
            return white if t.col != 2 else c
        if t.outer and t.col == 3:
            return white
        if t.y < 13:
            return mul(red, 0.72)
        return None

    def track_x(t, c):
        if t.outer and t.col in (1, 3):
            return white
        if t.y < 1.5 and t.side:
            return mul(red, 0.7)
        return None

    def collar_p(t):
        if t.face == "front" and abs(t.x) < 0.6:
            return SILVER
        if t.face == "top":
            return mul(red, 0.55)
        return weave(red, "cotton", t, 124)

    cs = [Cube("armorHead", (-4, 28, -4), (8, 2, 8), 0.45, band_p, tag="hard")]
    cs += torso(F(red, "cotton", 121, (16.5, 20.5), jacket_x), 0.4,
                [Cube("armorBody", (-4, 23, -2), (8, 2, 4), 0.55, collar_p, tag="trim")])
    cs += sleeves(F(red, "cotton", 122, (17.5,), sleeve_x), 0.38)
    cs += pants(F(red, "cotton", 123, (6.0,), track_x), 0.32)
    cs += footwear(shoe_painter(white, hx("#555555"), laces=hx("#cccccc"), accent=red, kind="canvas", seed=125),
                   toe_painter(white, hx("#555555"), "rubber", 126))
    return cs


def outfit_motociclista():
    black, visor = hx("#1a1a1a"), hx("#2c3e55")
    leather, denim = hx("#232323"), hx("#2c3c58")

    def helmet_p(t):
        c = weave(black, "plastic", t, 130)
        if t.side and t.y > 29:
            c = mul(c, 1.25)
        if t.face == "top":
            c = mul(c, 1.35)
            if abs(t.x) < 0.6:
                c = hx("#b02020")
        if t.side and abs(t.y - 27.5) < 0.5 and t.face != "front":
            c = hx("#b02020")
        if t.face == "front" and 25.5 < t.y < 29.5:
            return None  # hueco del visor (lo tapa la mica)
        return c

    def visor_p(t):
        c = weave(visor, "plastic", t, 131)
        if t.face == "front" and (t.col + t.row) % 5 == 0:
            c = mul(c, 1.8)
        if t.face == "front" and t.row == 0:
            c = mul(c, 1.4)
        return c

    def jacket_x(t, c):
        if t.face == "front":
            d = t.x - (t.y - 18) * 0.35
            if abs(d - 0.5) < 0.5:
                return SILVER if t.row % 2 else mul(SILVER, 0.7)
            if 12 <= t.y < 13 and abs(t.x - 2.5) < 0.6:
                return SILVER
        if t.face in ("front", "back") and hsh(t.x, t.y, t.z, 132) > 0.85:
            return mul(c, 1.5)
        return None

    def collar_p(t):
        if t.face == "front" and abs(t.x) < 1.1:
            return None
        return weave(leather, "leather", t, 133)

    def pad_p(t):
        c = weave(mul(leather, 1.1), "leather", t, 134)
        if t.face == "top" and t.row % 2 == 0:
            c = mul(c, 0.75)
        return c

    def jeans_x(t, c):
        if t.face == "front" and 5 < t.y < 7.5:
            return mix(c, hx("#7c8aa8"), 0.35)
        if t.outer and t.col == t.fw // 2 and t.row % 2 == 0:
            return mix(c, hx("#a0a0a0"), 0.4)
        return None

    def boot_p(t):
        f = shoe_painter(leather, hx("#060606"), kind="leather", seed=136, shine=True)(t)
        if t.side and abs(t.y - 3.5) < 0.5 and t.outer:
            return SILVER
        if t.side and abs(t.y - 4.5) < 0.5:
            return mul(leather, 0.7)
        return f

    cs = [Cube("armorHead", *HEAD, 0.9, helmet_p, tag="hard"),
          Cube("armorHead", (-3.5, 26, -5), (7, 3, 1), 0.0, visor_p, tag="hard", ao=False)]
    cs += torso(F(leather, "leather", 137, (16.5, 20.5), jacket_x), 0.45,
                [Cube("armorBody", (-4, 23, -2), (8, 1, 4), 0.62, collar_p, tag="trim")])
    cs += sleeves(F(leather, "leather", 138, (17.5, 14.5)), 0.42)
    for bone, part, side in LIMBS:
        (x, _, _), _ = part
        cs.append(Cube(bone, (x, 21, -2), (4, 3, 4), 0.55, pad_p, tag="trim", side=side))
    cs += pants(F(denim, "denim", 139, (6.0, 2.5), jeans_x), 0.3)
    cs += footwear(boot_p, toe_painter(leather, hx("#060606"), seed=140, shine=True), h=5, inflate=0.48)
    return cs


def outfit_invierno():
    blue, white, fur = hx("#2f5fa8"), hx("#f0f0f0"), hx("#e6dcc4")
    pants_c, boot = hx("#3c3f46"), hx("#5a4632")

    def quilt(t, c):
        if t.side and int(t.y) % 3 == 0:
            return mul(c, 0.78)
        if t.side and int(t.y) % 3 == 1:
            return mul(c, 1.1)
        if t.face == "front" and abs(t.x) < 0.5:
            return SILVER if t.row % 2 else mul(SILVER, 0.7)
        return None

    def fur_p(t):
        return mul(weave(fur, "fleece", t, 150), 0.9 + 0.2 * hsh(t.x, t.y, t.z, 151))

    def thermal_x(t, c):
        if t.side and t.y > 4 and int(t.y) % 4 == 0:
            return mul(c, 0.9)
        return None

    cs = beanie(blue, cuff=mul(blue, 0.8), pom=white, stripe=white, seed=152)
    cs += torso(F(blue, "fleece", 153, (), quilt), 0.75,
                [Cube("armorBody", (-4, 9, -2), (8, 3, 4), 0.85, F(blue, "fleece", 154, (), quilt)),
                 Cube("armorBody", (-4, 22, -2), (8, 3, 4), 0.95, fur_p, tag="trim"),
                 Cube("armorBody", (-3.5, 20, 1), (7, 4, 3), 0.6, fur_p, tag="trim")])
    cs += sleeves(F(blue, "fleece", 155, (), quilt), 0.7, cuff=fur_p, cuff_inflate=0.82)
    cs += pants(F(pants_c, "knit", 156, (6.0,), thermal_x), 0.35)
    cs += footwear(shoe_painter(boot, hx("#2a2018"), laces=hx("#c8a860"), kind="leather", seed=157, top_band=fur),
                   toe_painter(boot, hx("#2a2018"), seed=158), h=5, inflate=0.6)
    for bone, part, side in BOOTS:
        (x, _, _), _ = part
        cs.append(Cube(bone, (x, 4, -2), (4, 2, 4), 0.85, fur_p, tag="trim", side=side))
    return cs


def outfit_hawaiano():
    teal, pink, yellow, leaf = hx("#2aa7b8"), hx("#f06a8a"), hx("#f6d04a"), hx("#2f8a4a")
    khaki, strap = hx("#c8b48a"), hx("#8a5a2a")

    def floral(t, c):
        cx, cy = math.floor((t.col + (t.row // 3) * 2) / 3), t.row // 3
        r = hsh(cx, cy, t.face == "front", ord(t.face[0]))
        lx, ly = (t.col + (t.row // 3) * 2) % 3, t.row % 3
        if r > 0.5:
            if lx == 1 and ly == 1:
                return yellow
            if (lx == 1) != (ly == 1):
                return pink if r > 0.75 else WHITE
        elif r > 0.32 and lx == ly:
            return leaf
        if t.face == "front" and abs(t.x) < 0.5:
            return mul(teal, 0.8)
        if t.face == "front" and t.y > 22 and abs(t.x) < 1.6:
            return X  # cuello abierto
        return None

    def collar_p(t):
        if t.face == "front" and abs(t.x) < 2.1:
            return None
        return weave(teal, "cotton", t, 160)

    def shorts_x(t, c):
        if t.side and t.row == t.fh - 1:
            return mul(c, 0.8)
        if t.outer and 8 < t.y < 10.5:
            return mul(c, 0.88)
        return None

    def sandal_sole(t):
        c = weave(hx("#5a3a1a"), "rubber", t, 161)
        return mul(c, 1.25) if t.face == "top" else c

    def sandal_straps(t):
        cx = center_x(t)
        if t.face == "front" and t.y < 1.5:
            return weave(strap, "leather", t, 162)
        if t.face == "top" and abs(cx) < 0.6:
            return weave(strap, "leather", t, 163)
        if t.side and t.face != "back" and 0.5 < t.y < 1.5 and t.face != "front" and t.z < -0.5:
            return weave(strap, "leather", t, 164)
        return None

    def straw_hat(t):
        return straw(t, hx("#e8d79c"))

    cs = brim_hat(hx("#e8d79c"), hx("#e05a3a"), brim=14, crown_h=3, kind="canvas", seed=165)
    for c in cs:
        old = c.paint

        def wrap(t, old=old):
            r = old(t)
            if r is None:
                return None
            if 29 <= t.y < 30 and t.side and t.cube.h > 1:
                return r
            return straw(t, r)
        c.paint = wrap
    cs += torso(F(teal, "cotton", 166, (16.5,), floral), 0.34,
                [Cube("armorBody", (-4, 23, -2), (8, 1, 4), 0.5, collar_p, tag="trim")])
    cs += sleeves(F(teal, "cotton", 167, (21.5,), floral), 0.36, short=True)
    cs += pants(F(khaki, "canvas", 168, (9.0,), shorts_x), 0.32, shorts=True)
    cs += [Cube(bone, (part[0][0], 0, -2.5), (4, 1, 5), -0.2, sandal_sole, tag="hard", side=side, ao=False)
           for bone, part, side in BOOTS]
    cs += [Cube(bone, (part[0][0], 0, -2), (4, 2, 4), 0.2, sandal_straps, tag="hard", side=side, ao=False)
           for bone, part, side in BOOTS]
    return cs


def outfit_lenador():
    red, black, denim, boot = hx("#a8282a"), hx("#1c1c1c"), hx("#3d5a8a"), hx("#6b4423")

    def flannel(t, c):
        r = plaid(t, red, black)
        if t.face == "front" and abs(t.x) < 0.5 and int(t.y) % 3 == 0:
            return hx("#d8d0c0")
        if t.face == "front" and t.y > 23 and abs(t.x) < 1.6:
            return mul(red, 0.6)
        return mul(r, folds(t, (16.5, 20.5)))

    def sleeve_x(t, c):
        if t.y < 15:
            return mul(plaid(t, mul(red, 0.85), black), 1.0) if t.y > 14 else mul(red, 0.75)
        return mul(plaid(t, red, black), folds(t, (17.5,)))

    def cuff_p(t):
        return mul(weave(red, "cotton", t, 171), 0.8)

    def jeans_x(t, c):
        if t.face == "front" and 5 < t.y < 7.5:
            return mix(c, hx("#8fa8cc"), 0.3)
        if t.outer and t.col == t.fw // 2 and t.row % 2 == 0:
            return mix(c, hx("#c48a3c"), 0.45)
        return None

    def belt_p(t):
        c = weave(hx("#4a2e16"), "leather", t, 172)
        if t.face == "front" and abs(t.x) < 1.0:
            return SILVER
        return c

    cs = beanie(hx("#8c1f1f"), cuff=hx("#6e1818"), seed=173)
    cs += torso(F(red, "cotton", 174, (), flannel), 0.36)
    cs += sleeves(F(red, "cotton", 175, (), sleeve_x), 0.35)
    for bone, part, side in LIMBS:
        cs.append(Cube(bone, *at(part, dy=14, h=1), 0.48, cuff_p, tag="trim", side=side))
    cs += pants(F(denim, "denim", 176, (6.0, 2.5), jeans_x), 0.3, belt=belt_p, belt_inflate=0.45)
    cs += footwear(shoe_painter(boot, hx("#2a1a0c"), laces=hx("#d8c090"), kind="leather", seed=177),
                   toe_painter(boot, hx("#2a1a0c"), seed=178, cap_col=mul(boot, 0.8)), h=5, inflate=0.48)
    return cs


def outfit_chef():
    white, black = hx("#f4f4f4"), hx("#1c1c1c")

    def puff_p(t):
        c = weave(white, "cotton", t, 180)
        if t.side and t.col % 2 == 0:
            c = mul(c, 0.9)
        if t.face == "top":
            c = mul(c, 1.0 - 0.02 * (abs(t.x) + abs(t.z)))
        return c

    def coat_x(t, c):
        if t.face == "front":
            for bx in (-0.5, 2.5):
                if abs(t.x - bx) < 0.5 and int(t.y) % 3 == 1 and 13 < t.y < 23:
                    return black
            if abs(t.x + 1.5) < 0.5 and t.y > 12.5:
                return mul(c, 0.86)
        return None

    def collar_p(t):
        if t.face == "top":
            return mul(white, 0.75)
        return weave(white, "cotton", t, 181)

    def check(t, c):
        k = ((t.col // 1) + (t.row // 1)) % 2
        d = (t.col + 2 * t.row) % 4
        c = mix(white, black, 0.85 if (k == 0 and d < 2) else 0.1)
        return c

    def clog(t):
        c = weave(black, "rubber", t, 182)
        if t.y < 0.6:
            return weave(hx("#3a3a3a"), "rubber", t, 183)
        if t.face == "top":
            c = mul(c, 1.4)
        return c

    cs = [Cube("armorHead", (-4, 28, -4), (8, 2, 8), 0.4, F(white, "cotton", 184), tag="hard"),
          Cube("armorHead", (-5, 30, -5), (10, 5, 10), 0.0, puff_p, tag="hard")]
    cs += torso(F(white, "cotton", 185, (16.5, 20.5), coat_x), 0.4,
                [Cube("armorBody", (-4, 23, -2), (8, 1, 4), 0.55, collar_p, tag="trim")])
    cs += sleeves(F(white, "cotton", 186, (17.5,)), 0.38, cuff=F(mul(white, 0.92), "cotton", 187), cuff_inflate=0.46)
    cs += pants(F(white, "cotton", 188, (6.0,), check), 0.3)
    cs += footwear(clog, clog, h=2, inflate=0.5)
    return cs


def outfit_granjero():
    shirt, denim, boot = hx("#8fb4d8"), hx("#3e5f8e"), hx("#2f6a2f")

    def shirt_x(t, c):
        if t.face == "front" and abs(t.x) < 0.5 and int(t.y) % 3 == 0:
            return WHITE
        if t.face == "front" and t.y > 23 and abs(t.x) < 1.6:
            return mul(shirt, 0.7)
        if t.face == "front" and abs(abs(t.x) - 2.5) < 0.5 and t.y > 12:
            return weave(denim, "denim", t, 190)  # tirantes del overol
        if t.face == "back" and abs(abs(t.x) - 1.5 - (24 - t.y) * 0.08) < 0.6 and t.y > 12:
            return weave(denim, "denim", t, 191)
        if t.face == "front" and abs(abs(t.x) - 2.5) < 0.5 and abs(t.y - 19.5) < 0.5:
            return SILVER
        return None

    def sleeve_x(t, c):
        if t.y < 15:
            return mul(shirt, 0.86) if t.y > 14 else None
        return None

    def overall_x(t, c):
        if t.face == "front" and t.y > 9.5 and 0.15 < (t.col + 0.5) / t.fw < 0.85 and t.y < 11.5:
            return mul(c, 0.85) if t.row % 3 == 0 else c
        if t.outer and t.col == t.fw // 2 and t.row % 2 == 0:
            return mix(c, hx("#d8a040"), 0.5)
        if t.face == "front" and 5 < t.y < 7.5:
            return mul(c, 1.1)
        return None

    def bib_p(t):
        return weave(denim, "denim", t, 192)

    def straw_p(t):
        return None

    cs = brim_hat(hx("#d8bb5e"), hx("#7a4a20"), brim=13, crown_h=3, kind="canvas", seed=193)
    for c in cs:
        old = c.paint

        def wrap(t, old=old):
            r = old(t)
            if r is None:
                return None
            if 29 <= t.y < 30 and t.side and t.cube.h > 1:
                return r
            return straw(t, r)
        c.paint = wrap
    cs += torso(F(shirt, "cotton", 194, (16.5, 20.5), shirt_x), 0.34)
    cs += sleeves(F(shirt, "cotton", 195, (17.5,), sleeve_x), 0.34)
    cs += pants(F(denim, "denim", 196, (6.0, 2.5), overall_x), 0.32,
                belt=F(denim, "denim", 197), belt_inflate=0.45)
    cs += footwear(shoe_painter(boot, hx("#1e461e"), kind="rubber", seed=198, top_band=mul(boot, 1.3)),
                   toe_painter(boot, hx("#1e461e"), "rubber", 199), h=6, inflate=0.55)
    return cs


def outfit_obrero():
    yellow, orange, grey = hx("#f0c418"), hx("#ee7a1a"), hx("#8a8a8a")
    lime, khaki, boot = hx("#e6f07a"), hx("#7a6040"), hx("#6a4a28")

    def dome(t):
        c = weave(yellow, "plastic", t, 200)
        if t.face == "top":
            c = mul(c, 1.1)
        elif t.side:
            c = mul(c, 0.85 + 0.2 * (t.y - 28) / 4)
        return c

    def brim_p(t):
        c = weave(mul(yellow, 0.95), "plastic", t, 201)
        return mul(c, 0.6) if t.face == "bottom" else c

    def ridge(t):
        return mul(weave(yellow, "plastic", t, 202), 1.08)

    def vest_x(t, c):
        if 14 <= t.y < 15 or 18 <= t.y < 19:
            return SILVER if t.col % 2 else lime
        if t.face in ("front", "back") and abs(abs(t.x) - 2.5) < 0.5 and t.y > 19:
            return SILVER if t.row % 2 else lime
        if t.face == "front" and abs(t.x) < 0.5:
            return mul(orange, 0.75)
        if t.face == "front" and t.y > 22 and abs(t.x) < 1.6:
            return X
        return None

    def cargo(t):
        c = weave(mul(khaki, 0.95), "canvas", t, 203)
        if t.side and t.row == 0:
            c = mul(c, 0.8)
        return c

    def tool(t):
        c = weave(hx("#4a3420"), "leather", t, 204)
        if t.face == "top":
            return hx("#3a3a3a")
        return c

    cs = [Cube("armorHead", (-4, 28, -4), (8, 4, 8), 0.5, dome, tag="hard"),
          Cube("armorHead", (-5, 28, -7), (10, 1, 12), -0.2, brim_p, tag="hard", ao=False),
          Cube("armorHead", (-0.5, 32, -4), (1, 1, 8), 0.05, ridge, tag="hard", ao=False)]
    cs += torso(F(grey, "cotton", 205, (16.5,)), 0.32,
                [Cube("armorBody", (-4, 12, -2), (8, 11, 4), 0.55, F(orange, "canvas", 206, (), vest_x))])
    cs += sleeves(F(grey, "cotton", 207, (21.5,)), 0.34, short=True)
    cs += pants(F(khaki, "canvas", 208, (6.0, 2.5)), 0.32, belt=F(hx("#2a1a10"), "leather", 209), belt_inflate=0.45)
    for bone, part, side in LEGS:
        x = part[0][0] - 0.5 if side < 0 else part[0][0] + 3.5
        cs.append(Cube(bone, (x, 5, -1.5), (1, 3, 3), 0.0, cargo, tag="hard", side=side))
    cs.append(Cube("armorLeftLeg", (4, 8, -1), (1, 3, 2), 0.0, tool, tag="hard", side=1))
    cs += footwear(shoe_painter(boot, hx("#2a1a0c"), laces=hx("#c8a060"), kind="leather", seed=210),
                   toe_painter(boot, hx("#2a1a0c"), seed=211, cap_col=hx("#9a9aa0")), h=4, inflate=0.48)
    return cs


def outfit_mecanico():
    navy, blue = hx("#22406e"), hx("#2c4a7a")
    grease = hx("#1a1a1a")

    def stains(t, c):
        if vnoise(t.x * 0.6, t.y * 0.6, t.z * 0.6, 220) > 0.72:
            return mix(c, grease, 0.55)
        return None

    def top_x(t, c):
        s = stains(t, c)
        if s:
            c = s
        if t.face == "front":
            if abs(t.x) < 0.5:
                return SILVER if t.row % 2 else mul(SILVER, 0.7)
            if -3.6 < t.x < -1.4 and 19.5 < t.y < 21:
                return WHITE if not (abs(t.x + 2.5) < 0.6 and t.y < 20.5) else hx("#c02a2a")
            if 1.5 < t.x < 3.5 and 17 < t.y < 20:
                return mul(c, 0.85)
        return c

    def sleeve_x(t, c):
        s = stains(t, c)
        if t.y < 15:
            return mul(blue, 0.85) if t.y > 14 else X
        return s

    def pants_x(t, c):
        s = stains(t, c)
        if s:
            c = s
        if t.face == "front" and 5 < t.y < 7.5:
            return mul(c, 0.82)
        return c

    def wrench(t):
        return weave(SILVER, "plastic", t, 221)

    def rag(t):
        c = weave(hx("#b02a2a"), "cotton", t, 222)
        return mul(c, 0.8) if t.row % 2 else c

    cs = cap(navy, logo=hx("#e0e0e0"), seed=223)
    cs += torso(F(blue, "cotton", 224, (16.5, 20.5), top_x), 0.36,
                [Cube("armorBody", (2, 19, -3), (1, 3, 1), -0.2, wrench, tag="hard", ao=False)])
    cs += sleeves(F(blue, "cotton", 225, (17.5,), sleeve_x), 0.35)
    for bone, part, side in LIMBS:
        cs.append(Cube(bone, *at(part, dy=14, h=1), 0.48, F(mul(blue, 0.9), "cotton", 226), tag="trim", side=side))
    cs += pants(F(blue, "cotton", 227, (6.0, 2.5), pants_x), 0.32, belt=F(mul(blue, 0.85), "cotton", 228), belt_inflate=0.45)
    cs.append(Cube("armorRightLeg", (-3, 6, 2), (2, 4, 1), -0.1, rag, tag="trim", side=-1))
    cs += footwear(shoe_painter(grease, hx("#060606"), laces=hx("#3a3a3a"), kind="leather", seed=229),
                   toe_painter(grease, hx("#060606"), seed=230), h=4, inflate=0.46)
    return cs


def outfit_medico():
    teal, white = hx("#5aa8a0"), hx("#f6f6f6")

    def surg(t):
        c = weave(hx("#6fbcb4"), "cotton", t, 240)
        if t.face == "back" and t.y < 28.5 and abs(t.x) < 1.6:
            return mul(c, 0.75)
        if (t.col + t.row) % 7 == 0:
            c = mul(c, 1.12)
        return c

    def coat_x(t, c):
        if t.face == "front" and abs(t.x) < 1.5:
            if t.y > 21 or abs(t.x) < 0.5:
                return weave(teal, "cotton", t, 241) if abs(t.x) < 1 or t.y > 21 else None
        if t.face == "front" and abs(t.x - 1.5) < 0.5 and int(t.y) % 4 == 1:
            return hx("#cccccc")
        if t.face == "front" and -3.6 < t.x < -1.4 and 17 < t.y < 20:
            if abs(t.x + 3) < 0.5 and t.y > 19:
                return hx("#2a5ab0")
            if abs(t.x + 2) < 0.5 and t.y > 19:
                return hx("#c02a2a")
            return mul(c, 0.9) if t.y > 19.5 else None
        if t.face == "front" and 21 < t.y < 24 and abs(abs(t.x) - 1.8 + (t.y - 21) * 0.0) < 0.5:
            return hx("#3a3a3a")  # estetoscopio
        return None

    def skirt_x(t, c):
        if t.face == "front" and abs(t.x) < 0.5:
            return mul(c, 0.86)
        if t.face == "front" and abs(t.x + 2.5) < 1.1 and 9 < t.y < 11.5:
            return mul(c, 0.9) if t.y < 11 else mul(c, 0.8)
        return None

    def scope(t):
        c = weave(SILVER, "plastic", t, 242)
        return c

    def clog(t):
        c = weave(white, "rubber", t, 243)
        if t.y < 0.6:
            return weave(hx("#aaaaaa"), "rubber", t, 244)
        if t.face == "top" and (t.col + t.row) % 3 == 0:
            return hx("#bdbdbd")
        return c

    cs = [Cube("armorHead", (-4, 27, -4), (8, 5, 8), 0.4, surg, tag="hard")]
    cs += torso(F(white, "cotton", 245, (16.5, 20.5), coat_x), 0.42,
                [Cube("armorBody", (-4, 8, -2), (8, 4, 4), 0.6, F(white, "cotton", 246, (10.5,), skirt_x)),
                 Cube("armorBody", (1, 18, -3), (1, 2, 1), -0.15, scope, tag="hard", ao=False),
                 Cube("armorBody", (-4, 23, -2), (8, 1, 4), 0.58,
                      F(white, "cotton", 247, (), lambda t, c: X if t.face == "front" and abs(t.x) < 2.1 else None),
                      tag="trim")])
    cs += sleeves(F(white, "cotton", 248, (17.5,)), 0.4)
    cs += pants(F(teal, "cotton", 249, (6.0, 2.5)), 0.3)
    cs += footwear(clog, clog, h=2, inflate=0.5)
    return cs


def outfit_guardia():
    grey, black = hx("#7f858d"), hx("#1a1a1a")

    def shirt_x(t, c):
        if t.face == "front":
            if abs(t.x) < 0.5:
                return mul(grey, 0.85) if int(t.y) % 3 else hx("#d8d8d8")
            if -3.6 < t.x < -1.4 and 19.5 < t.y < 21:
                return black if t.y > 20 else hx("#d8d8d8")
            if 1.4 < t.x < 3.6 and 17.5 < t.y < 21:
                return mul(c, 0.86) if t.y > 20.5 else None
        if t.face == "back" and 19 < t.y < 21.5 and abs(t.x) < 3.1:
            return black if t.y > 20 else hx("#d8d8d8")
        return None

    def badge(t):
        c = weave(SILVER, "plastic", t, 250)
        return mul(c, 1.2) if t.face == "front" and t.row == 0 else c

    def epaulet(t):
        c = weave(black, "cotton", t, 251)
        if t.face == "top" and abs(t.z) < 0.6 and t.col in (1, 2):
            return SILVER
        return c

    def sleeve_x(t, c):
        if t.outer and 19.5 < t.y < 22.5 and abs(t.z) < 1.6:
            return black if (abs(t.z) > 1.1 or t.y > 22 or t.y < 20) else hx("#d8d8d8")
        return None

    def belt_p(t):
        c = weave(black, "leather", t, 252)
        if t.face == "front" and abs(t.x) < 1.0:
            return SILVER
        return c

    def radio(t):
        c = weave(hx("#1c1c1c"), "plastic", t, 253)
        if t.face == "top":
            return hx("#3a3a3a")
        return c

    cs = cap(black, logo=hx("#d8d8d8"), seed=254)
    cs += torso(F(grey, "cotton", 255, (16.5, 20.5), shirt_x), 0.35,
                [Cube("armorBody", (2, 18, -3), (2, 2, 1), -0.25, badge, tag="hard", ao=False),
                 Cube("armorBody", (-4, 23, -2), (8, 1, 4), 0.52,
                      F(mul(grey, 0.9), "cotton", 256, (), lambda t, c: X if t.face == "front" and abs(t.x) < 1.1 else None),
                      tag="trim")])
    cs += sleeves(F(grey, "cotton", 257, (17.5,), sleeve_x), 0.35)
    for bone, part, side in LIMBS:
        (x, _, _), _ = part
        cs.append(Cube(bone, (x, 23, -2), (4, 1, 4), 0.48, epaulet, tag="trim", side=side))
    cs += pants(F(black, "cotton", 258, (6.0, 2.5)), 0.3, belt=belt_p, belt_inflate=0.5)
    cs.append(Cube("armorLeftLeg", (4, 8, -1), (1, 3, 2), 0.0, radio, tag="hard", side=1))
    cs += footwear(shoe_painter(black, hx("#050505"), kind="leather", seed=259, shine=True),
                   toe_painter(black, hx("#050505"), seed=260, shine=True), h=4, inflate=0.45)
    return cs


OUTFITS2 = {
    "casual": ("Casual", outfit_casual),
    "oficinista": ("Oficinista", outfit_oficinista),
    "deportivo": ("Deportivo", outfit_deportivo),
    "motociclista": ("Motociclista", outfit_motociclista),
    "invierno": ("Invierno", outfit_invierno),
    "hawaiano": ("Hawaiano", outfit_hawaiano),
    "lenador": ("Leñador", outfit_lenador),
    "chef": ("Chef", outfit_chef),
    "granjero": ("Granjero", outfit_granjero),
    "obrero": ("Obrero", outfit_obrero),
    "mecanico": ("Mecánico", outfit_mecanico),
    "medico": ("Médico", outfit_medico),
    "guardia": ("Guardia", outfit_guardia),
}

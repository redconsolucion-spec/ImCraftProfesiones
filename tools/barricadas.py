"""Barricadas del cerco y láminas para techos: texturas (dibujadas aquí), modelos, estados, botín, recetas,
etiquetas y nombres.

Uso:  python3 tools/barricadas.py            -> escribe todo en src/main/resources
      python3 tools/barricadas.py --imagen X -> además, una lámina de muestra de las texturas en X.png
"""
import json
import os
import random
import sys

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
A = os.path.join(ROOT, "assets", "imcraftprof")
D = os.path.join(ROOT, "data", "imcraftprof")
NS = "imcraftprof"

LAMINAS = {  # color base, color de la cresta
    "galvanizada": ((168, 174, 178), (205, 210, 214)),
    "oxidada": ((140, 78, 44), (176, 104, 58)),
    "roja": ((150, 40, 36), (186, 58, 50)),
    "verde": ((58, 102, 62), (78, 132, 82)),
    "azul": ((44, 74, 128), (62, 98, 160)),
}


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=1, ensure_ascii=False)


def tex(name, img):
    p = os.path.join(A, "textures", "block", name + ".png")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)
    return img


def jitter(rgb, r, k=10):
    return tuple(max(0, min(255, c + r.randint(-k, k))) for c in rgb) + (255,)


# ---------------------------------------------------------------------- texturas
def t_costales():
    r = random.Random(1)
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    base = (176, 152, 108)
    for y in range(16):
        for x in range(16):
            weave = 8 if (x + y) % 2 == 0 else -4
            px[x, y] = jitter(tuple(c + weave for c in base), r, 6)
    d = ImageDraw.Draw(im)
    # dos filas de costales, juntas desfasadas
    for y0, off in ((0, 0), (8, 4)):
        d.line([(0, y0 + 7), (15, y0 + 7)], fill=(112, 94, 62, 255))
        for x in range(off, 16 + off, 8):
            d.line([(x % 16, y0), (x % 16, y0 + 6)], fill=(122, 102, 68, 255))
        for x in range(16):
            px[x, y0] = jitter((196, 172, 126), r, 5)          # brillo arriba del costal
    return im


def t_concertina():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    wire = (150, 154, 158, 255)
    dark = (96, 100, 104, 255)
    for x0 in (-6, 0, 6, 12):
        d.ellipse([x0, 2, x0 + 9, 15], outline=wire)
    for x in range(1, 16, 3):                                    # púas
        im.putpixel((x, 2), dark)
        im.putpixel((x, 15), dark)
    return im


def t_acero(seed=2, base=(78, 80, 82)):
    r = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            c = jitter(base, r, 7)
            if r.random() < 0.06:
                c = (120, 70, 40, 255)                           # óxido
            px[x, y] = c
    return im


def t_verde_militar(seed=3):
    r = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = jitter((86, 98, 60), r, 5)
    for x in range(16):
        px[x, 0] = (104, 116, 74, 255)
        px[x, 15] = (66, 76, 46, 255)
    return im


def t_tablero():
    im = t_verde_militar(4)
    px = im.load()
    for y in range(3, 13):
        for x in range(16):
            if ((x + y) // 3) % 2 == 0 and x < 12:
                px[x, y] = (226, 228, 222, 255)                  # franjas reflejantes
            elif x >= 12 and (x - 12) <= (y - 3) // 2:
                px[x, y] = (222, 112, 36, 255)                   # triángulo naranja
    return im


def t_malla(puas=False):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    wire = (176, 182, 186, 255)
    for y in range(16):
        for x in range(16):
            if (x + y) % 4 == 0 or (x - y) % 4 == 0:
                im.putpixel((x, y), wire)
    if puas:
        for y in (0, 3):
            for x in range(16):
                im.putpixel((x, y), (110, 114, 118, 255))
            for x in range(1, 16, 4):
                im.putpixel((x, y + 1), (80, 84, 88, 255))
                im.putpixel((x, max(0, y - 1)), (80, 84, 88, 255))
    return im


def t_poste():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(7, 9):
            im.putpixel((x, y), (130, 134, 138, 255))
    return im


def t_porton(top):
    im = t_malla()
    frame = (120, 124, 128, 255)
    for i in range(16):
        im.putpixel((0, i), frame)
        im.putpixel((15, i), frame)
        im.putpixel((1, i), frame)
    for x in range(16):
        im.putpixel((x, 0 if top else 15), frame)
        if not top:
            im.putpixel((x, 0), frame)
    return im


def t_lamina(color):
    base, ridge = LAMINAS[color]
    r = random.Random(hash(color) & 0xffff)
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            k = x % 4
            c = ridge if k == 1 else (tuple(v - 22 for v in base) if k == 3 else base)
            if color == "oxidada" and r.random() < 0.12:
                c = (112, 58, 30)
            if color == "galvanizada" and r.random() < 0.03:
                c = (140, 96, 64)                                # algo de óxido
            px[x, y] = jitter(c, r, 4)
    return im


def t_teja():
    """Teja de barro: hileras de tejas curvas con sombra abajo, naranja con variaciones."""
    r = random.Random(7331)
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    base = (196, 104, 58)
    for y in range(16):
        row = y // 4
        for x in range(16):
            k = (x + (2 if row % 2 else 0)) % 4
            c = base
            if k == 0:
                c = tuple(v - 30 for v in base)          # junta entre tejas
            elif k == 2:
                c = tuple(min(255, v + 18) for v in base)  # lomo de la teja
            if y % 4 == 3:
                c = tuple(v - 45 for v in c)              # sombra de la hilera
            if r.random() < 0.08:
                c = (170, 82, 45)
            px[x, y] = jitter(c, r, 5)
    return im


def item_icon(name, img):
    p = os.path.join(A, "textures", "item", name + ".png")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


# ---------------------------------------------------------------------- modelos
def model(name, obj):
    w(os.path.join(A, "models", "block", name + ".json"), obj)


def item_model(name, parent=None, layer=None):
    if layer:
        w(os.path.join(A, "models", "item", name + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": layer}})
    else:
        w(os.path.join(A, "models", "item", name + ".json"), {"parent": parent or f"{NS}:block/{name}"})


def state(name, obj):
    w(os.path.join(A, "blockstates", name + ".json"), obj)


def facing_variants(m):
    return {"variants": {f"facing={d}": ({"model": m} if r == 0 else {"model": m, "y": r})
                         for d, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}


def el(fr, to, faces, rot=None, tex="#t"):
    e = {"from": fr, "to": to, "faces": {f: {"texture": tex} for f in faces}}
    if isinstance(faces, dict):
        e["faces"] = faces
    if rot:
        e["rotation"] = rot
    return e


ALL = ["north", "south", "east", "west", "up", "down"]


def slab_assets(name, full_model, t):
    model(name, {"parent": "minecraft:block/slab", "textures": {"bottom": t, "top": t, "side": t}})
    model(name + "_top", {"parent": "minecraft:block/slab_top", "textures": {"bottom": t, "top": t, "side": t}})
    state(name, {"variants": {"type=bottom": {"model": f"{NS}:block/{name}"},
                              "type=top": {"model": f"{NS}:block/{name}_top"},
                              "type=double": {"model": full_model}}})
    item_model(name)


def stairs_assets(name, t):
    for suf, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        model(name + suf, {"parent": f"minecraft:block/{parent}", "textures": {"bottom": t, "top": t, "side": t}})
    v = {}
    rot = {"east": 0, "south": 90, "west": 180, "north": 270}
    for facing in ("east", "north", "south", "west"):
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                m = name + ("" if shape == "straight" else ("_inner" if shape.startswith("inner") else "_outer"))
                y = rot[facing]
                if shape in ("inner_left", "outer_left"):
                    y = (y + 270) % 360
                x = 0
                if half == "top":
                    x = 180
                    if shape in ("inner_left", "outer_left"):
                        y = (y + 90) % 360
                    elif shape in ("inner_right", "outer_right"):
                        y = (y + 90) % 360
                e = {"model": f"{NS}:block/{m}"}
                if x:
                    e["x"] = x
                if y:
                    e["y"] = y
                if x or y:
                    e["uvlock"] = True
                v[f"facing={facing},half={half},shape={shape}"] = e
    state(name, {"variants": v})
    item_model(name)


def bars_assets(name, t_bars, t_edge):
    tx = {"particle": t_bars, "bars": t_bars, "edge": t_edge}
    for part in ("post_ends", "post", "cap", "cap_alt", "side", "side_alt"):
        model(f"{name}_{part}", {"parent": f"minecraft:block/iron_bars_{part}", "textures": tx, "render_type": "minecraft:cutout"})
    m = lambda p: f"{NS}:block/{name}_{p}"
    state(name, {"multipart": [
        {"apply": {"model": m("post_ends")}},
        {"when": {"north": "false", "west": "false", "south": "false", "east": "false"}, "apply": {"model": m("post")}},
        {"when": {"north": "true", "west": "false", "south": "false", "east": "false"}, "apply": {"model": m("cap")}},
        {"when": {"north": "false", "west": "false", "south": "false", "east": "true"}, "apply": {"model": m("cap"), "y": 90}},
        {"when": {"north": "false", "west": "false", "south": "true", "east": "false"}, "apply": {"model": m("cap_alt")}},
        {"when": {"north": "false", "west": "true", "south": "false", "east": "false"}, "apply": {"model": m("cap_alt"), "y": 90}},
        {"when": {"north": "true"}, "apply": {"model": m("side")}},
        {"when": {"east": "true"}, "apply": {"model": m("side"), "y": 90}},
        {"when": {"south": "true"}, "apply": {"model": m("side_alt")}},
        {"when": {"west": "true"}, "apply": {"model": m("side_alt"), "y": 90}},
    ]})
    item_model(name, layer=t_bars)


def door_assets(name, t_bottom, t_top):
    for half in ("bottom", "top"):
        for hinge in ("left", "right"):
            for op in ("", "_open"):
                model(f"{name}_{half}_{hinge}{op}", {"parent": f"minecraft:block/door_{half}_{hinge}{op}",
                                                      "textures": {"bottom": t_bottom, "top": t_top}, "render_type": "minecraft:cutout"})
    rot = {"east": 0, "south": 90, "west": 180, "north": 270}
    v = {}
    for facing in rot:
        for half, hm in (("lower", "bottom"), ("upper", "top")):
            for hinge in ("left", "right"):
                for op in ("false", "true"):
                    y = rot[facing]
                    if op == "true":
                        y = (y + (90 if hinge == "left" else 270)) % 360
                    m = f"{NS}:block/{name}_{hm}_{hinge}" + ("_open" if op == "true" else "")
                    e = {"model": m}
                    if y:
                        e["y"] = y
                    v[f"facing={facing},half={half},hinge={hinge},open={op}"] = e
    state(name, {"variants": v})
    item_model(name, layer=f"{NS}:item/{name}")


# ---------------------------------------------------------------------- botín, etiquetas, recetas
def loot_self(name, slab=False, door=False):
    entry = {"type": "minecraft:item", "name": f"{NS}:{name}"}
    if slab:
        entry["functions"] = [{"function": "minecraft:set_count", "count": 2, "add": False,
                               "conditions": [{"condition": "minecraft:block_state_property", "block": f"{NS}:{name}",
                                               "properties": {"type": "double"}}]},
                              {"function": "minecraft:explosion_decay"}]
    pool = {"rolls": 1, "entries": [entry], "conditions": [{"condition": "minecraft:survives_explosion"}]}
    if door:
        pool["conditions"].append({"condition": "minecraft:block_state_property", "block": f"{NS}:{name}",
                                   "properties": {"half": "lower"}})
    w(os.path.join(D, "loot_tables", "blocks", name + ".json"), {"type": "minecraft:block", "pools": [pool]})


def add_tag(tag, names):
    p = os.path.join(ROOT, "data", "minecraft", "tags", "blocks", *tag.split("/")) + ".json"
    cur = {"replace": False, "values": []}
    if os.path.exists(p):
        cur = json.load(open(p, encoding="utf-8"))
    for n in names:
        if f"{NS}:{n}" not in cur["values"]:
            cur["values"].append(f"{NS}:{n}")
    w(p, cur)


def shaped(name, pattern, key, count=1):
    w(os.path.join(D, "recipes", name + ".json"), {"type": "minecraft:crafting_shaped", "category": "building",
                                                   "pattern": pattern, "key": {k: {"item": v} for k, v in key.items()},
                                                   "result": {"item": f"{NS}:{name}", "count": count}})


def shapeless(name, items, count=1, out=None):
    w(os.path.join(D, "recipes", (out or name) + ".json"), {"type": "minecraft:crafting_shapeless", "category": "building",
                                                            "ingredients": [{"item": i} for i in items],
                                                            "result": {"item": f"{NS}:{name}", "count": count}})


def lang(names):
    for f, idx in (("es_mx", 0), ("es_es", 0), ("en_us", 1)):
        p = os.path.join(A, "lang", f + ".json")
        d = json.load(open(p, encoding="utf-8"))
        for k, v in names.items():
            d[f"block.{NS}.{k}"] = v[idx]
        w(p, d)


# ---------------------------------------------------------------------- todo
def main():
    T = {}
    T["costales"] = tex("costales", t_costales())
    T["concertina"] = tex("concertina", t_concertina())
    T["erizo_checo"] = tex("erizo_checo", t_acero())
    T["caballete_verde"] = tex("caballete_verde", t_verde_militar())
    T["caballete_tablero"] = tex("caballete_tablero", t_tablero())
    T["malla_ciclonica"] = tex("malla_ciclonica", t_malla())
    T["malla_puas"] = tex("malla_puas", t_malla(True))
    T["malla_poste"] = tex("malla_poste", t_poste())
    T["porton_malla_bottom"] = tex("porton_malla_bottom", t_porton(False))
    T["porton_malla_top"] = tex("porton_malla_top", t_porton(True))
    item_icon("porton_malla", t_porton(False))
    for c in LAMINAS:
        T["lamina_" + c] = tex("lamina_" + c, t_lamina(c))
    T["teja"] = tex("teja", t_teja())

    b = lambda n: f"{NS}:block/{n}"
    # costales
    model("costales", {"parent": "minecraft:block/cube_all", "textures": {"all": b("costales")}})
    state("costales", {"variants": {"": {"model": b("costales")}}})
    item_model("costales")
    slab_assets("costales_losa", b("costales"), b("costales"))
    # concertina: tres planos con el rollo (uno derecho y dos inclinados)
    model("concertina", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False,
                         "textures": {"t": b("concertina"), "particle": b("concertina")},
                         "elements": [
                             el([0, 0, 8], [16, 13, 8], {"north": {"texture": "#t", "uv": [0, 3, 16, 16]},
                                                         "south": {"texture": "#t", "uv": [0, 3, 16, 16]}}),
                             el([0, 0, 8], [16, 13, 8], {"north": {"texture": "#t", "uv": [0, 3, 16, 16]},
                                                         "south": {"texture": "#t", "uv": [0, 3, 16, 16]}},
                                rot={"origin": [8, 0, 8], "axis": "x", "angle": 22.5}),
                             el([0, 0, 8], [16, 13, 8], {"north": {"texture": "#t", "uv": [0, 3, 16, 16]},
                                                         "south": {"texture": "#t", "uv": [0, 3, 16, 16]}},
                                rot={"origin": [8, 0, 8], "axis": "x", "angle": -22.5}),
                             el([0, 12.5, 3], [16, 12.5, 13], {"up": {"texture": "#t", "uv": [0, 2, 16, 12]},
                                                               "down": {"texture": "#t", "uv": [0, 2, 16, 12]}}),
                         ]})
    state("concertina", facing_variants(b("concertina")))
    item_model("concertina")
    # erizo checo: tres vigas cruzadas
    beam = lambda fr, to, axis, ang: el(fr, to, ALL, rot={"origin": [8, 7, 8], "axis": axis, "angle": ang})
    model("erizo_checo", {"parent": "minecraft:block/block", "textures": {"t": b("erizo_checo"), "particle": b("erizo_checo")},
                          "elements": [
                              beam([-2, 6, 7], [18, 8.5, 9.5], "z", 45),
                              beam([-2, 6, 7], [18, 8.5, 9.5], "z", -45),
                              beam([7, 6, -2], [9.5, 8.5, 18], "x", 45),
                          ]})
    state("erizo_checo", facing_variants(b("erizo_checo")))
    item_model("erizo_checo")
    # caballete: patas en A, tablero con franjas y travesaño
    g, tb = "#g", "#p"
    leg = lambda x, ang: el([x, 0, 7], [x + 2, 16, 9], ALL, rot={"origin": [x + 1, 16, 8], "axis": "x", "angle": ang}, tex=g)
    model("caballete_militar", {"parent": "minecraft:block/block",
                                "textures": {"g": b("caballete_verde"), "p": b("caballete_tablero"), "particle": b("caballete_verde")},
                                "elements": [
                                    leg(1, 22.5), leg(1, -22.5), leg(13, 22.5), leg(13, -22.5),
                                    el([0, 11, 7], [16, 16, 9], {"north": {"texture": tb}, "south": {"texture": tb},
                                                                 "up": {"texture": g}, "down": {"texture": g},
                                                                 "east": {"texture": g}, "west": {"texture": g}}),
                                    el([2, 5, 7.25], [14, 7, 8.75], ALL, tex=g),
                                ]})
    state("caballete_militar", facing_variants(b("caballete_militar")))
    item_model("caballete_militar")
    # malla ciclónica
    bars_assets("malla_ciclonica", b("malla_ciclonica"), b("malla_poste"))
    bars_assets("malla_puas", b("malla_puas"), b("malla_poste"))
    door_assets("porton_malla", b("porton_malla_bottom"), b("porton_malla_top"))
    # lámina
    names = {
        "costales": ("Costales de arena", "Sandbags"),
        "costales_losa": ("Costales de arena (media altura)", "Sandbag slab"),
        "concertina": ("Rollo de alambre de púas", "Concertina wire"),
        "erizo_checo": ("Erizo checo", "Czech hedgehog"),
        "caballete_militar": ("Caballete militar", "Military barrier"),
        "malla_ciclonica": ("Malla ciclónica", "Chain-link fence"),
        "malla_puas": ("Malla ciclónica con púas", "Barbed chain-link fence"),
        "porton_malla": ("Portón de malla", "Chain-link gate"),
    }
    es = {"galvanizada": "galvanizada", "oxidada": "oxidada", "roja": "roja", "verde": "verde", "azul": "azul"}
    en = {"galvanizada": "Galvanized", "oxidada": "Rusty", "roja": "Red", "verde": "Green", "azul": "Blue"}
    metal = ["concertina", "erizo_checo", "malla_ciclonica", "malla_puas", "porton_malla"]
    for c in LAMINAS:
        n = "lamina_" + c
        model(n, {"parent": "minecraft:block/cube_all", "textures": {"all": b(n)}})
        state(n, {"variants": {"": {"model": b(n)}}})
        item_model(n)
        stairs_assets(n + "_escalera", b(n))
        slab_assets(n + "_losa", b(n), b(n))
        names[n] = (f"Lámina {es[c]}", f"{en[c]} sheet metal")
        names[n + "_escalera"] = (f"Techo de lámina {es[c]}", f"{en[c]} sheet metal roof")
        names[n + "_losa"] = (f"Lámina {es[c]} (losa)", f"{en[c]} sheet metal slab")
        metal += [n, n + "_escalera", n + "_losa"]
    model("teja", {"parent": "minecraft:block/cube_all", "textures": {"all": b("teja")}})
    state("teja", {"variants": {"": {"model": b("teja")}}})
    item_model("teja")
    stairs_assets("teja_escalera", b("teja"))
    slab_assets("teja_losa", b("teja"), b("teja"))
    names["teja"] = ("Teja de barro", "Clay roof tile")
    names["teja_escalera"] = ("Techo de teja", "Clay tile roof")
    names["teja_losa"] = ("Teja de barro (losa)", "Clay roof tile slab")
    metal += ["teja", "teja_escalera", "teja_losa"]           # se pica con pico
    lang(names)
    # botín
    for n in names:
        loot_self(n, slab=n.endswith("_losa"), door=n == "porton_malla")
    add_tag("mineable/pickaxe", metal)
    add_tag("mineable/shovel", ["costales", "costales_losa"])
    add_tag("mineable/axe", ["caballete_militar"])
    add_tag("slabs", [n for n in names if n.endswith("_losa")])
    add_tag("stairs", [n for n in names if n.endswith("_escalera")])
    # recetas
    shapeless("costales", ["imcraftprof:trapo", "imcraftprof:trapo", "minecraft:sand"], 2)
    shaped("costales_losa", ["CCC"], {"C": "imcraftprof:costales"}, 6)
    shaped("concertina", ["N N", "NIN", "N N"], {"N": "minecraft:iron_nugget", "I": "minecraft:iron_ingot"}, 3)
    shaped("erizo_checo", ["I I", " I ", "I I"], {"I": "minecraft:iron_ingot"}, 2)
    shaped("caballete_militar", ["PWP", "S S"], {"P": "minecraft:green_dye", "W": "minecraft:white_dye", "S": "minecraft:stick"}, 2)
    shaped("malla_ciclonica", ["NNN", "NNN"], {"N": "minecraft:iron_nugget"}, 8)
    shapeless("malla_puas", ["imcraftprof:malla_ciclonica", "minecraft:iron_nugget"], 1)
    shaped("porton_malla", ["MM", "MM", "MM"], {"M": "imcraftprof:malla_ciclonica"}, 1)
    shaped("lamina_galvanizada", ["NNN", "NNN"], {"N": "minecraft:iron_nugget"}, 3)
    dyes = {"oxidada": "minecraft:orange_dye", "roja": "minecraft:red_dye", "verde": "minecraft:green_dye", "azul": "minecraft:blue_dye"}
    for c, dye in dyes.items():
        shapeless("lamina_" + c, ["imcraftprof:lamina_galvanizada", dye], 1)
    shaped("teja", ["BB", "BB"], {"B": "minecraft:brick"}, 2)
    shaped("teja_escalera", ["L  ", "LL ", "LLL"], {"L": f"{NS}:teja"}, 4)
    shaped("teja_losa", ["LLL"], {"L": f"{NS}:teja"}, 6)
    for c in LAMINAS:
        n = "lamina_" + c
        shaped(n + "_escalera", ["L  ", "LL ", "LLL"], {"L": f"{NS}:{n}"}, 4)
        shaped(n + "_losa", ["LLL"], {"L": f"{NS}:{n}"}, 6)

    # versiones reforzadas del cerco: mismos modelos, sin botín ni receta
    import shutil
    for base, ref in (("costales", "costales_reforzados"), ("concertina", "concertina_reforzada"),
                      ("erizo_checo", "erizo_checo_reforzado"), ("caballete_militar", "caballete_militar_reforzado"),
                      ("malla_ciclonica", "malla_ciclonica_reforzada"), ("malla_puas", "malla_puas_reforzada")):
        shutil.copy(os.path.join(A, "blockstates", base + ".json"), os.path.join(A, "blockstates", ref + ".json"))
    state("tablon_reforzado", {"variants": {"": {"model": "minecraft:block/spruce_planks"}}})
    state("pilote_reforzado", {"variants": {"axis=y": {"model": "minecraft:block/spruce_log"},
                                            "axis=x": {"model": "minecraft:block/spruce_log_horizontal", "x": 90, "y": 90},
                                            "axis=z": {"model": "minecraft:block/spruce_log_horizontal", "x": 90}}})
    lang({"costales_reforzados": ("Costales del cerco", "Quarantine sandbags"),
          "concertina_reforzada": ("Alambre del cerco", "Quarantine wire"),
          "erizo_checo_reforzado": ("Erizo checo del cerco", "Quarantine hedgehog"),
          "caballete_militar_reforzado": ("Caballete del cerco", "Quarantine barrier"),
          "malla_ciclonica_reforzada": ("Malla del cerco", "Quarantine fence"),
          "malla_puas_reforzada": ("Malla con púas del cerco", "Quarantine barbed fence"),
          "tablon_reforzado": ("Tablón del cerco", "Quarantine plank"),
          "pilote_reforzado": ("Pilote del cerco", "Quarantine pile")})

    if "--imagen" in sys.argv:
        out = sys.argv[sys.argv.index("--imagen") + 1]
        keys = list(T)
        sheet = Image.new("RGBA", (len(keys) * 72, 72), (40, 40, 40, 255))
        for i, k in enumerate(keys):
            sheet.paste(T[k].resize((64, 64), Image.NEAREST), (i * 72 + 4, 4), T[k].resize((64, 64), Image.NEAREST))
        sheet.save(out)
    print("barricadas y láminas:", len(names), "bloques")


if __name__ == "__main__":
    main()
    import refuerzos3d   # refuerzos, chasis, mallas y diario en 3D (4.20.5): no dejar los 2D
    refuerzos3d.main()

"""Imágenes de las barricadas, láminas y tramos del cerco (usa el render de muebles3d)."""
import json
import math
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import muebles3d as M  # noqa: E402

A = os.path.join(HERE, "..", "src", "main", "resources", "assets", "imcraftprof")


def _rot(p, pivot, r):
    x, y, z = p[0] - pivot[0], p[1] - pivot[1], p[2] - pivot[2]
    ax, ay, az = (math.radians(v) for v in r)
    y, z = y * math.cos(ax) - z * math.sin(ax), y * math.sin(ax) + z * math.cos(ax)
    x, z = x * math.cos(ay) + z * math.sin(ay), -x * math.sin(ay) + z * math.cos(ay)
    x, y = x * math.cos(az) - y * math.sin(az), x * math.sin(az) + y * math.cos(az)
    return (x + pivot[0], y + pivot[1], z + pivot[2])


M.rot_point = _rot   # con giro en Z (erizo)

TEX = {}


def tex(name):
    if name not in TEX:
        TEX[name] = Image.open(os.path.join(A, "textures", "block", name + ".png")).convert("RGBA")
    return TEX[name]


def atlas(names):
    img = Image.new("RGBA", (16 * len(names), 16))
    pos = {}
    for i, n in enumerate(names):
        img.paste(tex(n), (16 * i, 0))
        pos[n] = (i, 0)
    return img, pos


def from_model(name, facing_rot=0):
    """Cubos de un modelo JSON propio (resuelve #texturas y giros de elementos)."""
    m = json.load(open(os.path.join(A, "models", "block", name + ".json")))
    texs = {k: v.split("/")[-1] for k, v in m["textures"].items()}
    cubes, bones, anim = [], {}, {}
    for i, e in enumerate(m["elements"]):
        faces = {f: texs[d["texture"][1:]] for f, d in e["faces"].items()}
        c = {"from": e["from"], "to": e["to"], "faces": faces}
        if "rotation" in e:
            b = f"e{i}"
            c["bone"] = b
            bones[b] = e["rotation"]["origin"]
            ang = e["rotation"]["angle"]
            anim[b] = {"x": (ang, 0, 0), "y": (0, ang, 0), "z": (0, 0, ang)}[e["rotation"]["axis"]]
        cubes.append(c)
    return cubes, bones, anim, sorted(set(texs.values()))


def cube(texname):
    return [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: texname for f in M.FACE_CORNERS}}]


def slab(texname, top=False):
    y0, y1 = (8, 16) if top else (0, 8)
    return [{"from": [0, y0, 0], "to": [16, y1, 16], "faces": {f: texname for f in M.FACE_CORNERS}}]


def stairs(texname):
    f = {k: texname for k in M.FACE_CORNERS}
    return [{"from": [0, 0, 0], "to": [16, 8, 16], "faces": dict(f)}, {"from": [8, 8, 0], "to": [16, 16, 16], "faces": dict(f)}]


def pane(texname, post="malla_poste"):
    return [{"from": [0, 0, 7.5], "to": [16, 16, 8.5], "faces": {"north": texname, "south": texname, "east": post, "west": post,
                                                                   "up": post, "down": post}}]


ALLTEX = ["costales", "concertina", "erizo_checo", "caballete_verde", "caballete_tablero", "malla_ciclonica", "malla_puas",
          "malla_poste", "porton_malla_bottom", "porton_malla_top", "lamina_galvanizada", "lamina_oxidada", "lamina_roja",
          "lamina_verde", "lamina_azul"]
IMG, POS = atlas(ALLTEX)


def item(cubes, off=(0, 0, 0), bones=None, anim=None):
    return (cubes, IMG, POS, off, bones or {}, anim)


def model_item(name, off=(0, 0, 0), turn=False):
    cubes, bones, anim, _ = from_model(name)
    if turn:   # girar 90° (para tramos a lo largo de z): se gira todo alrededor del centro
        cubes = [dict(c, bone=c.get("bone") or "giro") for c in cubes]
        bones = dict(bones, giro=[8, 8, 8])
        anim = {k: (v[0], v[1] + 90, v[2]) for k, v in anim.items()}
        anim["giro"] = (0, 90, 0)
    return item(cubes, off, bones, anim)


def main(out):
    os.makedirs(out, exist_ok=True)
    cards = []
    cards.append(M.card("Costales de arena", M.render([item(cube("costales")), item(cube("costales"), (1, 0, 0)),
                                                       item(cube("costales"), (0, 1, 0))], scale=12)))
    cards.append(M.card("Costales (media altura)", M.render([item(slab("costales")), item(slab("costales"), (1, 0, 0))], scale=14)))
    cards.append(M.card("Alambre de púas", M.render([model_item("concertina", (i, 0, 0)) for i in range(3)], scale=12)))
    cards.append(M.card("Erizo checo", M.render([model_item("erizo_checo")], scale=16)))
    cards.append(M.card("Caballete militar", M.render([model_item("caballete_militar")], scale=16)))
    cards.append(M.card("Malla ciclónica", M.render([item(pane("malla_ciclonica"), (i, y, 0)) for i in range(3) for y in range(2)]
                                                    , scale=12)))
    cards.append(M.card("Malla con púas", M.render([item(pane("malla_ciclonica"), (i, 0, 0)) for i in range(3)] +
                                                   [item(pane("malla_puas"), (i, 1, 0)) for i in range(3)], scale=12)))
    cards.append(M.card("Portón de malla", M.render([item(pane("porton_malla_bottom", "malla_poste")),
                                                     item(pane("porton_malla_top", "malla_poste"), (0, 1, 0))], scale=14)))
    M.sheet(cards, 4, "Barricadas (bloques 3D nuevos)", os.path.join(out, "1_barricadas.png"))

    cards = []
    for c, t in (("galvanizada", "galvanizada"), ("oxidada", "oxidada"), ("roja", "roja"), ("verde", "verde"), ("azul", "azul")):
        n = "lamina_" + c
        cards.append(M.card(f"Lámina {t}", M.render([item(cube(n)), item(stairs(n), (1, 0, 0)), item(slab(n), (2, 0, 0))], scale=11)))
    M.sheet(cards, 5, "Lámina: bloque, techo inclinado (escalera) y losa", os.path.join(out, "2_laminas.png"))

    # tramos del cerco (afuera = al frente de la imagen)
    a = []
    for i in range(8):
        a.append(item(pane("malla_ciclonica"), (i, 0, 0)))
        a.append(item(pane("malla_ciclonica"), (i, 1, 0)))
        a.append(item(pane("malla_puas"), (i, 2, 0)))
        if i % 5 == 2:
            a.append(model_item("erizo_checo", (i, 0, 3)))
        if i % 7:
            a.append(model_item("concertina", (i, 0, 5)))
    b = []
    for i in range(8):
        b.append(item(cube("costales"), (i, 0, 0)))
        b.append(item(cube("costales"), (i, 1, 0)))
        b.append(model_item("concertina", (i, 2, 0)))
        if i % 4 == 0:
            b.append(model_item("caballete_militar", (i, 0, 3)))
        if i % 7:
            b.append(model_item("concertina", (i, 0, 5)))
    cards = [M.card("Tramo A: malla con púas, erizos y alambre", M.render(a, scale=9), w=560, h=380),
             M.card("Tramo B: trinchera de costales, caballetes y alambre", M.render(b, scale=9), w=560, h=380)]
    M.sheet(cards, 2, "Cerco de cuarentena (se alternan cada 48 bloques; el frente da hacia afuera del mapa)",
            os.path.join(out, "3_cerco.png"))


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "/tmp/barricadas")

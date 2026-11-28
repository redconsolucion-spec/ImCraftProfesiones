"""Bloques de ambientación (3.4.0): decoración para casas especiales, túneles y el edificio de bandidos.

Cada bloque es un modelo de cajitas (como la concertina) con texturas de materiales dibujadas aquí.
Convención: el modelo mira al NORTE (frente en z=0); los de pared tienen la espalda en z=16.
Escribe texturas, modelos, estados, ítems, botín (se sueltan a sí mismos), etiquetas, nombres y
src/main/java/.../block/ambiente/AmbienteDatos.java (formas para las colisiones).

Uso:  python3 tools/ambiente.py              -> escribe todo
      python3 tools/ambiente.py --imagenes D  -> además, láminas de muestra en D
"""
import json
import os
import random
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
ROOT = os.path.join(HERE, "..", "src", "main", "resources")
A = os.path.join(ROOT, "assets", "imcraftprof")
D = os.path.join(ROOT, "data", "imcraftprof")
JAVA = os.path.join(HERE, "..", "src", "main", "java", "com", "imcraft", "profesiones", "block", "ambiente")
NS = "imcraftprof"


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=1, ensure_ascii=False)


# ====================================================================== materiales (texturas 16x16)

def _noise(base, seed, k=9, spots=None):
    r = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            c = base
            if spots and r.random() < spots[0]:
                c = spots[1]
            px[x, y] = tuple(max(0, min(255, v + r.randint(-k, k))) for v in c) + (255,)
    return im


def _stripes(a, b, seed, every=4, vertical=False, k=6):
    r = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            t = (x if vertical else y) % every == 0
            c = b if t else a
            px[x, y] = tuple(max(0, min(255, v + r.randint(-k, k))) for v in c) + (255,)
    return im


def _planks(base, seed):
    r = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            c = base
            if y % 4 == 3:
                c = tuple(v - 35 for v in base)
            elif (x + (y // 4) * 5) % 9 == 0:
                c = tuple(v - 18 for v in base)
            px[x, y] = tuple(max(0, min(255, v + r.randint(-7, 7))) for v in c) + (255,)
    return im


def _billete():
    im = _noise((96, 140, 92), 31, 6)
    px = im.load()
    for x in range(16):
        px[x, 0] = px[x, 15] = (70, 105, 70, 255)
    for y in range(5, 11):
        for x in range(6, 10):
            px[x, y] = (150, 180, 140, 255)
    return im


def _cinta():
    im = _noise((170, 130, 80), 41, 8)
    px = im.load()
    for x in range(16):
        for y in (3, 4, 11, 12):
            px[x, y] = (196, 160, 104, 255)
    return im


def _flor():
    r = random.Random(51)
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            c = (238, 140, 20) if r.random() < 0.7 else (250, 180, 40)
            if r.random() < 0.1:
                c = (90, 130, 40)
            px[x, y] = c + (255,)
    return im


def _fuego():
    r = random.Random(61)
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            t = y / 15
            c = (255, int(220 - 120 * t), int(60 - 50 * t))
            if r.random() < 0.15:
                c = (255, 240, 140)
            px[x, y] = c + (255,)
    return im


def _pelaje():
    r = random.Random(71)
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            c = (126, 88, 52) if (x + r.randint(0, 2)) % 3 else (98, 66, 38)
            px[x, y] = tuple(max(0, min(255, v + r.randint(-8, 8))) for v in c) + (255,)
    return im


def _pantalla():
    im = _noise((30, 34, 30), 81, 4)
    px = im.load()
    for y in range(4, 12):
        for x in range(3, 13):
            px[x, y] = (80, 170, 90, 255) if (x + y) % 5 else (140, 230, 140, 255)
    return im


def _medallas():
    im = _noise((40, 50, 90), 91, 5)
    px = im.load()
    for (x, y, c) in ((3, 4, (230, 190, 60)), (7, 4, (200, 200, 210)), (11, 4, (190, 120, 60)), (5, 9, (230, 190, 60)),
                      (9, 9, (200, 200, 210))):
        for dx in (0, 1):
            for dy in (0, 1):
                px[x + dx, y + dy] = c + (255,)
        px[x, y - 1] = px[x + 1, y - 1] = (160, 40, 40, 255)
    return im


def _alpha(im, a):
    px = im.load()
    for y in range(16):
        for x in range(16):
            r, g, b, _ = px[x, y]
            edge = x in (0, 15) or y in (0, 15)
            px[x, y] = (r, g, b, 170 if edge else a)
    return im


MATERIALS = {
    "amb_madera": lambda: _planks((150, 112, 70), 1),
    "amb_madera_oscura": lambda: _planks((84, 58, 34), 2),
    "amb_metal": lambda: _noise((150, 154, 158), 3, 8),
    "amb_metal_oscuro": lambda: _noise((62, 64, 68), 4, 6),
    "amb_tela_blanca": lambda: _noise((226, 224, 214), 5, 6),
    "amb_tela_azul": lambda: _noise((58, 78, 120), 6, 8),
    "amb_tela_gris": lambda: _noise((110, 108, 104), 7, 8),
    "amb_mezclilla": lambda: _stripes((62, 84, 128), (52, 70, 108), 8, 3, True),
    "amb_piel_muerta": lambda: _noise((128, 140, 112), 9, 10, (0.12, (96, 110, 84))),
    "amb_sangre": lambda: _noise((104, 14, 14), 10, 14, (0.2, (70, 6, 6))),
    "amb_plastico_negro": lambda: _noise((30, 30, 34), 11, 5, (0.05, (70, 70, 76))),
    "amb_carton": lambda: _noise((176, 138, 92), 12, 8),
    "amb_cinta": _cinta,
    "amb_billete": _billete,
    "amb_laton": lambda: _noise((196, 160, 70), 13, 10),
    "amb_vidrio": lambda: _alpha(_noise((190, 220, 226), 14, 6), 80),
    "amb_liquido_verde": lambda: _noise((90, 210, 90), 15, 18, (0.1, (170, 255, 150))),
    "amb_agua": lambda: _noise((120, 170, 220), 32, 8),
    "amb_oro": lambda: _noise((236, 196, 60), 16, 14, (0.1, (255, 238, 140))),
    "amb_flor": _flor,
    "amb_cera": lambda: _noise((238, 226, 196), 17, 5),
    "amb_vela_roja": lambda: _noise((170, 40, 40), 18, 10),
    "amb_hierba": lambda: _noise((92, 120, 52), 19, 14, (0.15, (60, 84, 34))),
    "amb_colchon": lambda: _stripes((214, 208, 190), (150, 160, 190), 20, 4, True),
    "amb_fuego": _fuego,
    "amb_papel": lambda: _noise((236, 234, 226), 21, 4),
    "amb_cuero": lambda: _noise((104, 66, 38), 22, 8),
    "amb_pelaje": _pelaje,
    "amb_hueso": lambda: _noise((226, 218, 190), 23, 6),
    "amb_concreto": lambda: _noise((150, 150, 146), 24, 10),
    "amb_tierra": lambda: _noise((110, 80, 54), 25, 12, (0.12, (90, 92, 92))),
    "amb_verde_militar": lambda: _noise((78, 90, 52), 26, 8),
    "amb_negro": lambda: _noise((24, 24, 26), 27, 4),
    "amb_pantalla": _pantalla,
    "amb_medallas": _medallas,
    "amb_rojo": lambda: _noise((176, 36, 36), 28, 8),
    "amb_blanco": lambda: _noise((240, 240, 238), 29, 3),
    "amb_basura": lambda: _noise((96, 90, 70), 30, 30, (0.25, (150, 140, 120))),
}


def write_textures():
    out = {}
    for name, fn in MATERIALS.items():
        im = fn()
        p = os.path.join(A, "textures", "block", name + ".png")
        os.makedirs(os.path.dirname(p), exist_ok=True)
        im.save(p)
        out[name] = im
    return out


# ====================================================================== modelos

def B(x0, y0, z0, x1, y1, z1, mat, rot=None, faces=None):
    e = {"from": [x0, y0, z0], "to": [x1, y1, z1], "mat": mat}
    if rot:
        e["rotation"] = rot
    if faces:
        e["faces"] = faces
    return e


def rot(axis, angle, origin=(8, 8, 8)):
    return {"origin": list(origin), "axis": axis, "angle": angle}


# Cada bloque: (clave, nombre, nombre en inglés, elementos, opciones)
#   opciones: solido (choca), luz, pared (se coloca contra la pared), alto (2 bloques de modelo)
BLOCKS = []


def blk(key, es, en, elements, solid=True, light=0, kind="suelo"):
    BLOCKS.append(dict(key=key, es=es, en=en, el=elements, solid=solid, light=light, kind=kind))


# ---------------------------------------------------------------- comunes
blk("tablones_clavados", "Tablones clavados", "Nailed boards", [
    B(0, 1, 14, 16, 5, 16, "amb_madera"), B(0, 6, 14, 16, 10, 16, "amb_madera_oscura"), B(0, 11, 14, 16, 15, 16, "amb_madera"),
    B(1, 0, 13, 15, 3, 14, "amb_madera", rot("z", 22.5)),
], kind="pared")
blk("cadaver_acostado", "Cadáver", "Corpse", [
    B(1, 0, 5, 5, 3, 11, "amb_piel_muerta"),            # cabeza
    B(5, 0, 3, 11, 3, 13, "amb_tela_azul"),             # torso
    B(5, 0, 1, 9, 2, 3, "amb_piel_muerta"), B(5, 0, 13, 9, 2, 15, "amb_piel_muerta"),   # brazos
    B(11, 0, 3, 16, 2.5, 7, "amb_mezclilla"), B(11, 0, 9, 16, 2.5, 13, "amb_mezclilla"),  # piernas
    B(0, 0, 2, 16, 0.2, 14, "amb_sangre"),
], solid=False)
blk("cadaver_sentado", "Cadáver sentado", "Sitting corpse", [
    B(5, 10, 10, 11, 16, 16, "amb_piel_muerta", rot("x", -22.5, (8, 10, 13))),  # cabeza caída
    B(4, 3, 11, 12, 11, 16, "amb_tela_gris"),          # torso contra la pared
    B(2, 4, 10, 4, 10, 14, "amb_piel_muerta"), B(12, 4, 10, 14, 10, 14, "amb_piel_muerta"),
    B(4, 0, 2, 7, 3, 12, "amb_mezclilla"), B(9, 0, 2, 12, 3, 12, "amb_mezclilla"),
    B(2, 0, 4, 14, 0.2, 16, "amb_sangre"),
], solid=False, kind="pared")
blk("cadaver_bolsa", "Cadáver en bolsa", "Body bag", [
    B(1, 0, 4, 15, 4, 12, "amb_plastico_negro"), B(2, 4, 5, 6, 5, 11, "amb_plastico_negro"), B(1, 3.5, 7.5, 15, 4.3, 8.5, "amb_metal"),
], solid=False)
blk("sangre", "Mancha de sangre", "Blood stain", [B(1, 0, 2, 14, 0.15, 13, "amb_sangre"), B(10, 0, 0, 16, 0.15, 5, "amb_sangre")],
    solid=False)
blk("basura", "Basura", "Trash", [
    B(1, 0, 1, 7, 3, 6, "amb_plastico_negro"), B(8, 0, 2, 14, 2, 9, "amb_basura"), B(3, 0, 8, 9, 1.5, 14, "amb_papel"),
    B(10, 0, 10, 13, 4, 13, "amb_carton"), B(5, 3, 2, 7, 5, 4, "amb_plastico_negro"),
], solid=False)
blk("escombro", "Escombro", "Rubble", [
    B(0, 0, 0, 16, 3, 16, "amb_concreto"), B(2, 3, 2, 9, 7, 8, "amb_concreto"), B(9, 3, 6, 14, 5, 13, "amb_concreto"),
    B(4, 3, 10, 7, 9, 11, "amb_metal_oscuro", rot("z", 22.5)), B(11, 5, 3, 12, 11, 4, "amb_metal_oscuro", rot("x", -22.5)),
])
blk("colchon_tirado", "Colchón tirado", "Floor mattress", [B(0, 0, 1, 16, 3, 15, "amb_colchon"), B(1, 3, 2, 6, 4, 14, "amb_tela_blanca")],
    solid=False)
blk("fogata_bote", "Fogata en bote", "Barrel fire", [
    B(3, 0, 3, 13, 11, 13, "amb_metal_oscuro"), B(4, 11, 4, 12, 15, 12, "amb_fuego"), B(6, 15, 6, 10, 16, 10, "amb_fuego"),
], light=13)

# ---------------------------------------------------------------- curandera / boticario
blk("frascos_hierbas", "Frascos con hierbas", "Herb jars", [
    B(0, 0, 10, 16, 1, 16, "amb_madera"), B(0, 8, 10, 16, 9, 16, "amb_madera"),
    B(1, 1, 11, 4, 6, 14, "amb_vidrio"), B(1.5, 1, 11.5, 3.5, 4, 13.5, "amb_hierba"),
    B(6, 1, 11, 9, 5, 14, "amb_vidrio"), B(6.5, 1, 11.5, 8.5, 3, 13.5, "amb_flor"),
    B(11, 1, 11, 15, 7, 15, "amb_vidrio"), B(11.5, 1, 11.5, 14.5, 5, 14.5, "amb_liquido_verde"),
    B(2, 9, 11, 6, 13, 15, "amb_vidrio"), B(2.5, 9, 11.5, 5.5, 11, 14.5, "amb_hierba"), B(9, 9, 11, 12, 14, 14, "amb_vidrio"),
], kind="pared")
blk("hierbas_colgando", "Hierbas colgando", "Hanging herbs", [
    B(7.5, 12, 7.5, 8.5, 16, 8.5, "amb_tela_gris"), B(5, 5, 5, 11, 12, 11, "amb_hierba", rot("y", 45)), B(6, 3, 6, 10, 5, 10, "amb_hierba"),
], solid=False, kind="techo")
blk("veladoras", "Veladoras", "Candle jars", [
    B(2, 0, 2, 5, 5, 5, "amb_vela_roja"), B(3, 5, 3, 4, 6, 4, "amb_fuego"),
    B(8, 0, 3, 11, 6, 6, "amb_cera"), B(9, 6, 4, 10, 7, 5, "amb_fuego"),
    B(4, 0, 9, 7, 4, 12, "amb_vela_roja"), B(5, 4, 10, 6, 5, 11, "amb_fuego"), B(10, 0, 10, 13, 5, 13, "amb_cera"),
    B(11, 5, 11, 12, 6, 12, "amb_fuego"),
], solid=False, light=10)
blk("altar_flores", "Altar con flores", "Flower altar", [
    B(0, 0, 4, 16, 10, 16, "amb_madera_oscura"), B(0, 10, 4, 16, 11, 16, "amb_tela_blanca"),
    B(1, 11, 11, 6, 15, 15, "amb_flor"), B(10, 11, 11, 15, 15, 15, "amb_flor"), B(6, 11, 13, 10, 16, 15, "amb_papel"),
    B(3, 11, 6, 5, 15, 8, "amb_cera"), B(11, 11, 6, 13, 15, 8, "amb_cera"), B(7, 11, 7, 9, 13, 9, "amb_vela_roja"),
], light=7, kind="pared")
blk("sahumerio", "Sahumerio", "Incense burner", [
    B(6, 0, 6, 10, 2, 10, "amb_hueso"), B(7, 2, 7, 9, 3, 9, "amb_hueso"), B(5, 3, 5, 11, 6, 11, "amb_hueso"),
    B(6, 6, 6, 10, 7, 10, "amb_fuego"),
], solid=False, light=6)
blk("frascos_medicina", "Frascos de medicina", "Medicine bottles", [
    B(1, 0, 2, 4, 6, 5, "amb_laton"), B(1.5, 6, 2.5, 3.5, 7, 4.5, "amb_blanco"),
    B(5, 0, 3, 8, 5, 6, "amb_vidrio"), B(5.5, 0, 3.5, 7.5, 3, 5.5, "amb_vela_roja"),
    B(10, 0, 2, 14, 7, 6, "amb_blanco"), B(11, 7, 3, 13, 8, 5, "amb_rojo"), B(3, 0, 9, 7, 4, 13, "amb_vidrio"),
    B(9, 0, 9, 12, 6, 12, "amb_laton"),
], solid=False)
blk("mortero", "Mortero", "Mortar and pestle", [
    B(4, 0, 4, 12, 2, 12, "amb_concreto"), B(3, 2, 3, 13, 6, 13, "amb_concreto"), B(5, 5, 5, 11, 6, 11, "amb_hierba"),
    B(9, 4, 7, 11, 13, 9, "amb_madera", rot("z", -22.5, (10, 4, 8))),
], solid=False)

# ---------------------------------------------------------------- narco
blk("paquetes", "Paquetes", "Taped bundles", [
    B(0, 0, 1, 7, 4, 7, "amb_cinta"), B(8, 0, 1, 15, 4, 7, "amb_cinta"), B(0, 0, 8, 7, 4, 14, "amb_cinta"),
    B(8, 0, 8, 15, 4, 14, "amb_cinta"), B(1, 4, 2, 8, 8, 8, "amb_cinta"), B(8, 4, 7, 15, 8, 13, "amb_cinta"),
    B(4, 8, 4, 11, 12, 10, "amb_cinta"),
])
blk("fajos_billetes", "Fajos de billetes", "Cash stacks", [
    B(1, 0, 2, 7, 2, 6, "amb_billete"), B(1, 2, 2, 7, 4, 6, "amb_billete"), B(9, 0, 2, 15, 2, 6, "amb_billete"),
    B(2, 0, 8, 8, 2, 12, "amb_billete"), B(2, 2, 8, 8, 4, 12, "amb_billete"), B(2, 4, 8, 8, 6, 12, "amb_billete"),
    B(10, 0, 9, 14, 2, 15, "amb_billete", rot("y", 22.5, (12, 1, 12))),
], solid=False)
blk("maletin_dinero", "Maletín con dinero", "Cash briefcase", [
    B(1, 0, 2, 15, 3, 12, "amb_negro"), B(2, 3, 3, 14, 4, 11, "amb_billete"), B(1, 3, 12, 15, 13, 14, "amb_negro"),
    B(6, 13, 12.5, 10, 14, 13.5, "amb_metal"),
], solid=False)
blk("bascula", "Báscula", "Scale", [
    B(3, 0, 3, 13, 3, 13, "amb_metal"), B(4, 3, 4, 12, 3.5, 12, "amb_metal_oscuro"), B(6, 1, 2.8, 10, 2.5, 3, "amb_pantalla"),
], solid=False)

# ---------------------------------------------------------------- francotirador
blk("rifle_bipode", "Rifle con bípode", "Bipod rifle", [
    B(7, 4, -2, 9, 6, 14, "amb_negro"),                       # cañón y cuerpo
    B(6.5, 3, 8, 9.5, 7, 15, "amb_verde_militar"),            # culata
    B(7, 6, 5, 9, 8.5, 10, "amb_metal_oscuro"),               # mira
    B(7.5, 2, 6.5, 8.5, 4, 7.5, "amb_negro"),                 # cargador
    B(5, 0, 1, 6, 5, 2, "amb_metal_oscuro", rot("z", -22.5, (5.5, 5, 1.5))),
    B(10, 0, 1, 11, 5, 2, "amb_metal_oscuro", rot("z", 22.5, (10.5, 5, 1.5))),
], solid=False)
blk("casquillos", "Casquillos", "Spent casings", [
    B(2, 0, 3, 3, 0.8, 5, "amb_laton"), B(6, 0, 2, 8, 0.8, 3, "amb_laton"), B(11, 0, 5, 12, 0.8, 7, "amb_laton"),
    B(4, 0, 9, 6, 0.8, 10, "amb_laton"), B(9, 0, 11, 10, 0.8, 13, "amb_laton"), B(13, 0, 12, 15, 0.8, 13, "amb_laton"),
], solid=False)
blk("binoculares", "Binoculares", "Binoculars", [
    B(4, 0, 5, 7, 3, 11, "amb_negro"), B(9, 0, 5, 12, 3, 11, "amb_negro"), B(7, 1, 7, 9, 2, 9, "amb_metal_oscuro"),
], solid=False)

# ---------------------------------------------------------------- prepper
blk("latas", "Latas apiladas", "Stacked cans", [
    B(x, y, z, x + 4, y + 5, z + 4, "amb_metal" if (x + z + y) % 3 else "amb_rojo")
    for (x, y, z) in ((1, 0, 1), (6, 0, 1), (11, 0, 1), (1, 0, 6), (6, 0, 6), (11, 0, 6), (3, 5, 2), (8, 5, 2), (5, 5, 7))
])
blk("garrafones", "Garrafones de agua", "Water jugs", [
    B(1, 0, 1, 7, 9, 7, "amb_vidrio"), B(1.5, 0, 1.5, 6.5, 7, 6.5, "amb_agua"), B(3, 9, 3, 5, 11, 5, "amb_tela_azul"),
    B(9, 0, 1, 15, 9, 7, "amb_vidrio"), B(9.5, 0, 1.5, 14.5, 8, 6.5, "amb_agua"), B(11, 9, 3, 13, 11, 5, "amb_tela_azul"),
    B(4, 0, 9, 10, 9, 15, "amb_vidrio"), B(4.5, 0, 9.5, 9.5, 5, 14.5, "amb_agua"), B(6, 9, 11, 8, 11, 13, "amb_tela_azul"),
])
blk("radio_onda_corta", "Radio de onda corta", "Shortwave radio", [
    B(1, 0, 3, 15, 8, 13, "amb_metal_oscuro"), B(2, 2, 2.8, 9, 7, 3, "amb_pantalla"), B(10, 3, 2.5, 12, 5, 3, "amb_metal"),
    B(12.5, 3, 2.5, 14, 5, 3, "amb_metal"), B(13, 8, 10, 14, 16, 11, "amb_metal"),
], solid=False)
blk("litera", "Litera", "Bunk bed", [
    B(0, 0, 0, 2, 32, 2, "amb_metal"), B(14, 0, 0, 16, 32, 2, "amb_metal"), B(0, 0, 14, 2, 32, 16, "amb_metal"),
    B(14, 0, 14, 16, 32, 16, "amb_metal"),
    B(0, 4, 0, 16, 8, 16, "amb_colchon"), B(0, 20, 0, 16, 24, 16, "amb_colchon"), B(1, 8, 12, 6, 9, 15, "amb_tela_blanca"),
    B(1, 24, 12, 6, 25, 15, "amb_tela_blanca"),
])

# ---------------------------------------------------------------- científico
blk("tanque_contencion", "Tanque de contención", "Containment tank", [
    B(1, 0, 1, 15, 3, 15, "amb_metal_oscuro"), B(2, 3, 2, 14, 28, 14, "amb_vidrio"), B(3, 3, 3, 13, 24, 13, "amb_liquido_verde"),
    B(1, 28, 1, 15, 32, 15, "amb_metal_oscuro"), B(7, 8, 7, 9, 20, 9, "amb_piel_muerta"),
], light=8)
blk("microscopio", "Microscopio", "Microscope", [
    B(4, 0, 4, 12, 1, 12, "amb_blanco"), B(9, 1, 8, 11, 10, 10, "amb_blanco"), B(6, 4, 6, 10, 5, 10, "amb_metal"),
    B(6, 7, 7, 8, 13, 9, "amb_negro", rot("z", 22.5, (7, 10, 8))),
], solid=False)
blk("matraces", "Matraces", "Lab flasks", [
    B(1, 0, 2, 6, 3, 7, "amb_vidrio"), B(2, 0, 3, 5, 2, 6, "amb_liquido_verde"), B(2.5, 3, 3.5, 4.5, 7, 5.5, "amb_vidrio"),
    B(8, 0, 2, 13, 4, 7, "amb_vidrio"), B(9, 0, 3, 12, 3, 6, "amb_vela_roja"), B(9.5, 4, 3.5, 11.5, 8, 5.5, "amb_vidrio"),
    B(4, 0, 10, 8, 6, 14, "amb_vidrio"), B(4.5, 0, 10.5, 7.5, 2, 13.5, "amb_tela_azul"),
], solid=False, light=4)

# ---------------------------------------------------------------- veterano / policía
blk("vitrina_medallas", "Vitrina de medallas", "Medal case", [
    B(2, 3, 14, 14, 13, 16, "amb_madera_oscura"), B(3, 4, 13.8, 13, 12, 14, "amb_medallas"),
], solid=False, kind="pared")
blk("casco_viejo", "Casco viejo", "Old helmet", [
    B(4, 0, 4, 12, 4, 12, "amb_verde_militar"), B(5, 4, 5, 11, 6, 11, "amb_verde_militar"), B(3, 0, 3, 13, 1, 13, "amb_verde_militar"),
], solid=False)
blk("bandera_doblada", "Bandera doblada", "Folded flag", [
    B(3, 0, 4, 13, 2, 12, "amb_madera_oscura"), B(4, 2, 5, 12, 4, 11, "amb_tela_blanca"), B(4, 2, 5, 12, 4.2, 7, "amb_rojo"),
    B(4, 2, 9, 12, 4.2, 11, "amb_verde_militar"),
], solid=False)
blk("esposas", "Esposas", "Handcuffs", [
    B(3, 0, 5, 7, 1, 9, "amb_metal"), B(9, 0, 7, 13, 1, 11, "amb_metal"), B(7, 0, 7.5, 9, 0.6, 8.5, "amb_metal"),
], solid=False)
blk("radio_policia", "Radio de policía", "Police radio", [
    B(5, 0, 6, 11, 9, 10, "amb_negro"), B(6, 4, 5.8, 10, 7, 6, "amb_pantalla"), B(9, 9, 7, 10, 14, 8, "amb_negro"),
], solid=False)
R = rot("x", -22.5, (8, 0, 13))
blk("escudo_antimotin", "Escudo antimotín", "Riot shield", [
    B(2, 0, 12, 14, 16, 13.5, "amb_vidrio", R), B(2, 0, 11.8, 3, 16, 13.7, "amb_negro", R), B(13, 0, 11.8, 14, 16, 13.7, "amb_negro", R),
    B(2, 15, 11.8, 14, 16, 13.7, "amb_negro", R), B(2, 0, 11.8, 14, 1, 13.7, "amb_negro", R),
    B(4, 9, 12.4, 12, 11, 13.6, "amb_blanco", R),
], solid=False, kind="pared")

# ---------------------------------------------------------------- cazador
blk("cabeza_venado", "Cabeza de venado", "Deer head", [
    B(4, 3, 15, 12, 13, 16, "amb_madera_oscura"),             # placa
    B(5.5, 5, 9, 10.5, 11, 15, "amb_pelaje"), B(6.5, 4, 5, 9.5, 8, 9, "amb_pelaje"), B(7, 4, 4.5, 9, 5.5, 5, "amb_negro"),
    B(5, 11, 11, 6, 16, 12, "amb_hueso", rot("z", 22.5, (5.5, 11, 11.5))), B(10, 11, 11, 11, 16, 12, "amb_hueso", rot("z", -22.5, (10.5, 11, 11.5))),
    B(3, 14, 11, 6, 15, 12, "amb_hueso"), B(10, 14, 11, 13, 15, 12, "amb_hueso"),
], solid=False, kind="pared")
blk("piel_suelo", "Piel en el suelo", "Hide rug", [
    B(2, 0, 1, 14, 0.4, 15, "amb_pelaje"), B(0, 0, 3, 2, 0.4, 6, "amb_pelaje"), B(14, 0, 3, 16, 0.4, 6, "amb_pelaje"),
    B(0, 0, 10, 2, 0.4, 13, "amb_pelaje"), B(14, 0, 10, 16, 0.4, 13, "amb_pelaje"),
], solid=False)
blk("trampa", "Trampa", "Bear trap", [
    B(3, 0, 3, 13, 1, 13, "amb_metal_oscuro"), B(3, 1, 3, 13, 4, 4, "amb_metal", rot("x", 22.5, (8, 1, 3.5))),
    B(3, 1, 12, 13, 4, 13, "amb_metal", rot("x", -22.5, (8, 1, 12.5))), B(6, 0.5, 6, 10, 1.5, 10, "amb_metal"),
], solid=False)

# ---------------------------------------------------------------- millonario
blk("lingotes", "Lingotes de oro", "Gold bars", [
    B(1, 0, 2, 7, 3, 6, "amb_oro"), B(8, 0, 2, 14, 3, 6, "amb_oro"), B(1, 0, 7, 7, 3, 11, "amb_oro"), B(8, 0, 7, 14, 3, 11, "amb_oro"),
    B(3, 3, 3, 9, 6, 7, "amb_oro"), B(7, 3, 6, 13, 6, 10, "amb_oro"), B(5, 6, 4, 11, 9, 8, "amb_oro"),
])
blk("estatua", "Estatua", "Statue", [
    B(3, 0, 3, 13, 8, 13, "amb_concreto"), B(5, 8, 6, 11, 18, 11, "amb_blanco"), B(6, 18, 6.5, 10, 23, 10.5, "amb_blanco"),
    B(3, 14, 7, 5, 18, 9, "amb_blanco"), B(11, 14, 7, 13, 18, 9, "amb_blanco"),
])

# ---------------------------------------------------------------- hospital improvisado
blk("cortina_hospital", "Cortina de hospital", "Hospital curtain", [
    B(0, 31, 7.5, 16, 32, 8.5, "amb_metal"), B(0, 2, 7.8, 16, 30, 8.2, "amb_tela_azul"),
], solid=False)
blk("suero", "Atril de suero", "IV stand", [
    B(5, 0, 5, 11, 1, 11, "amb_metal"), B(7.5, 1, 7.5, 8.5, 28, 8.5, "amb_metal"), B(5, 27, 7.5, 11, 28, 8.5, "amb_metal"),
    B(9, 20, 7, 11, 26, 9, "amb_vidrio"), B(9.5, 20, 7.5, 10.5, 23, 8.5, "amb_vela_roja"),
], solid=False)
blk("camilla", "Camilla", "Stretcher", [
    B(0, 0, 1, 2, 7, 3, "amb_metal"), B(14, 0, 1, 16, 7, 3, "amb_metal"), B(0, 0, 13, 2, 7, 15, "amb_metal"),
    B(14, 0, 13, 16, 7, 15, "amb_metal"), B(0, 7, 1, 16, 9, 15, "amb_tela_blanca"), B(0, 9, 2, 4, 11, 14, "amb_tela_blanca"),
    B(5, 9, 6, 13, 9.3, 11, "amb_sangre"),
])


# Solo los que ningún mod de decoración trae (los demás vienen de Doomsday, ZCraft, Horror Elements, The Last Day y
# Supplementaries): se quedan registrados estos.
KEEP = ("fajos_billetes", "altar_flores", "hierbas_colgando", "vitrina_medallas", "esposas", "escudo_antimotin")
BLOCKS[:] = [b for b in BLOCKS if b["key"] in KEEP]
_USED = {e["mat"] for b in BLOCKS for e in b["el"]}
for _m in list(MATERIALS):
    if _m not in _USED:
        del MATERIALS[_m]


# ====================================================================== salida

ALLF = ["north", "south", "east", "west", "up", "down"]


def model_json(b):
    mats = sorted({e["mat"] for e in b["el"]})
    tex = {m: f"{NS}:block/{m}" for m in mats}
    tex["particle"] = tex[mats[0]]
    els = []
    for e in b["el"]:
        o = {"from": e["from"], "to": e["to"], "faces": {f: {"texture": "#" + e["mat"]} for f in ALLF}}
        if "rotation" in e:
            o["rotation"] = e["rotation"]
        els.append(o)
    out = {"parent": "minecraft:block/block", "textures": tex, "elements": els,
            "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.55, 0.55, 0.55]}}}
    if "amb_vidrio" in mats:
        out["render_type"] = "minecraft:translucent"
    return out


def shape(b):
    """Caja envolvente aproximada (sin giros), recortada al bloque: sirve para el contorno y las colisiones."""
    x0 = min(e["from"][0] for e in b["el"])
    y0 = min(e["from"][1] for e in b["el"])
    z0 = min(e["from"][2] for e in b["el"])
    x1 = max(e["to"][0] for e in b["el"])
    y1 = max(e["to"][1] for e in b["el"])
    z1 = max(e["to"][2] for e in b["el"])
    c = lambda v: max(0.0, min(16.0, float(v)))   # noqa: E731
    box = [c(x0), c(y0), c(z0), c(x1), max(c(y1), 1.0), c(z1)]
    if box[4] - box[1] < 1:
        box[4] = box[1] + 1
    return box


def write_assets():
    names = {}
    for b in BLOCKS:
        k = b["key"]
        w(os.path.join(A, "models", "block", k + ".json"), model_json(b))
        w(os.path.join(A, "blockstates", k + ".json"),
          {"variants": {f"facing={d}": ({"model": f"{NS}:block/{k}"} if r == 0 else {"model": f"{NS}:block/{k}", "y": r})
                        for d, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        w(os.path.join(A, "models", "item", k + ".json"), {"parent": f"{NS}:block/{k}"})
        w(os.path.join(D, "loot_tables", "blocks", k + ".json"),
          {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{NS}:{k}"}],
                                                  "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
        names[k] = (b["es"], b["en"])
    for lf, idx in (("es_mx.json", 0), ("es_es.json", 0), ("en_us.json", 1)):
        p = os.path.join(A, "lang", lf)
        d = json.load(open(p, encoding="utf-8")) if os.path.exists(p) else {}
        for k, v in names.items():
            d[f"block.{NS}:{k}".replace(":", ".", 1).replace("block.imcraftprof.", "block.imcraftprof.")] = v[idx]
        json.dump(d, open(p, "w", encoding="utf-8"), indent=1, ensure_ascii=False)
    tag = os.path.join(ROOT, "data", "minecraft", "tags", "blocks", "mineable", "axe.json")
    t = json.load(open(tag)) if os.path.exists(tag) else {"replace": False, "values": []}
    for b in BLOCKS:
        v = f"{NS}:{b['key']}"
        if v not in t["values"]:
            t["values"].append(v)
    w(tag, t)


def write_java():
    os.makedirs(JAVA, exist_ok=True)
    rows = []
    for b in BLOCKS:
        s = shape(b)
        rows.append(f'        new Datos("{b["key"]}", {s[0]}, {s[1]}, {s[2]}, {s[3]}, {s[4]}, {s[5]}, {str(b["solid"]).lower()}, '
                    f'{b["light"]}, "{b["kind"]}")')
    src = '''package com.imcraft.profesiones.block.ambiente;

import java.util.List;

/** Generado por tools/ambiente.py: no editar a mano. Forma (en 16avos, mirando al norte), si choca, luz y tipo. */
public final class AmbienteDatos {

    public record Datos(String id, double x0, double y0, double z0, double x1, double y1, double z1, boolean solido, int luz,
                        String tipo) {}

    public static final List<Datos> TODOS = List.of(
''' + ",\n".join(rows) + '''
    );

    private AmbienteDatos() {}
}
'''
    open(os.path.join(JAVA, "AmbienteDatos.java"), "w", encoding="utf-8").write(src)


# ====================================================================== vista previa

def preview(outdir, texs):
    import muebles3d as M
    import barricadas_preview as BP
    M.rot_point = BP._rot
    names = list(MATERIALS)
    img = Image.new("RGBA", (16 * len(names), 16))
    pos = {}
    for i, n in enumerate(names):
        img.paste(texs[n], (16 * i, 0))
        pos[n] = (i, 0)
    cards = []
    for b in BLOCKS:
        cubes, bones, anim = [], {}, {}
        for i, e in enumerate(b["el"]):
            if e["mat"] == "amb_vidrio" and len(b["el"]) > 1:
                continue
            c = {"from": e["from"], "to": e["to"], "faces": {f: e["mat"] for f in M.FACE_CORNERS}}
            if "rotation" in e:
                bn = f"e{i}"
                c["bone"] = bn
                bones[bn] = e["rotation"]["origin"]
                ang = e["rotation"]["angle"]
                anim[bn] = {"x": (ang, 0, 0), "y": (0, ang, 0), "z": (0, 0, ang)}[e["rotation"]["axis"]]
            cubes.append(c)
        tall = max(e["to"][1] for e in b["el"]) > 16
        cards.append(M.card(b["es"], M.render([(cubes, img, pos, (0, 0, 0), bones, anim)], scale=11 if tall else 15)))
    os.makedirs(outdir, exist_ok=True)
    groups = [("1_propios", 0, len(cards))]
    out = []
    for name, a, z in groups:
        out.append(M.sheet(cards[a:z], 4, "Bloques de ambientación: " + name.split("_", 1)[1].replace("_", ", "),
                           os.path.join(outdir, f"ambiente_{name}.png")))
    return out


def main():
    texs = write_textures()
    write_assets()
    write_java()
    print(f"ambiente: {len(BLOCKS)} bloques, {len(MATERIALS)} materiales")
    if "--imagenes" in sys.argv:
        for p in preview(sys.argv[sys.argv.index("--imagenes") + 1], texs):
            print(p)


if __name__ == "__main__":
    main()

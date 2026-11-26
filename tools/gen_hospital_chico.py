"""Hospital chico para Lost Cities (1 chunk, 3 pisos + azotea).

Hormigón blanco con franjas verde agua y cruz roja. Reutiliza las herramientas de gen_police.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import gen_police as gp
from gen_police import Part, N

gp.PALETTE = {
    "#": "minecraft:white_concrete",
    "Q": "minecraft:white_concrete",
    "q": "minecraft:quartz_pillar",
    "B": "minecraft:cyan_concrete",                  # franja verde agua
    "b": "minecraft:light_gray_concrete",
    "G": "minecraft:light_blue_stained_glass",
    "F": "minecraft:polished_diorite",
    "f": "minecraft:white_concrete",
    "k": "minecraft:cyan_terracotta",
    "c": "minecraft:light_gray_concrete",
    "S": "minecraft:sea_lantern",
    "T": "minecraft:smooth_quartz_slab[type=top]",
    "O": "minecraft:smooth_quartz_slab[type=top]",   # mesa de operaciones
    "t": "minecraft:birch_slab[type=top]",
    "1": "minecraft:birch_door[facing=south,half=lower,hinge=left]",
    "2": "minecraft:birch_door[facing=south,half=upper,hinge=left]",
    "3": "minecraft:birch_door[facing=south,half=lower,hinge=right]",
    "4": "minecraft:birch_door[facing=south,half=upper,hinge=right]",
    "7": "minecraft:birch_door[facing=west,half=lower,hinge=left]",
    "8": "minecraft:birch_door[facing=west,half=upper,hinge=left]",
    "n": "minecraft:quartz_stairs[facing=north,half=bottom]",
    "h": "minecraft:birch_stairs[facing=south,half=bottom]",
    "H": "minecraft:birch_stairs[facing=north,half=bottom]",
    "J": "minecraft:birch_stairs[facing=west,half=bottom]",
    "j": "minecraft:birch_stairs[facing=east,half=bottom]",
    "y": "minecraft:white_bed[facing=west,part=head]",
    "Y": "minecraft:white_bed[facing=west,part=foot]",
    "e": "minecraft:white_bed[facing=east,part=head]",
    "E": "minecraft:white_bed[facing=east,part=foot]",
    "u": "minecraft:cauldron",
    "C": "minecraft:chest[facing=south]",
    "K": "minecraft:barrel[facing=up]",          # farmacia / gabinete médico
    "M": "minecraft:barrel[facing=up]",          # quirófano
    "Z": "minecraft:barrel[facing=up]",          # lockers del personal
    "d": "minecraft:brewing_stand",
    "P": "minecraft:potted_fern",
    "o": "minecraft:birch_fence",
    "L": "minecraft:bookshelf",
    "r": "minecraft:red_concrete",               # cruz roja
    "m": "minecraft:iron_block",
    "w": "minecraft:light_gray_concrete",        # tinaco
    "l": "minecraft:lightning_rod[facing=up]",
    " ": "minecraft:air",
}
gp.LOOT = {"C": "imcraftprof:hospital_cofre", "K": "imcraftprof:hospital_farmacia",
           "M": "imcraftprof:hospital_quirofano", "Z": "imcraftprof:hospital_locker"}
gp.COLORS.update({
    "minecraft:white_concrete": (207, 213, 214), "minecraft:cyan_concrete": (21, 119, 136),
    "minecraft:light_gray_concrete": (125, 125, 115), "minecraft:light_blue_stained_glass": (120, 170, 210),
    "minecraft:polished_diorite": (192, 193, 194), "minecraft:cyan_terracotta": (87, 91, 91),
    "minecraft:birch_slab": (196, 179, 123), "minecraft:birch_door": (205, 190, 140),
    "minecraft:birch_stairs": (196, 179, 123), "minecraft:brewing_stand": (120, 100, 80),
    "minecraft:birch_fence": (196, 179, 123), "minecraft:red_concrete": (142, 32, 32),
})
gp.LEGEND = [("Q", "Muro blanco"), ("B", "Franja verde agua"), ("r", "Cruz roja"), ("G", "Ventana"), ("1", "Puerta"),
             ("n", "Escalera"), ("T", "Mostrador"), ("O", "Mesa de operaciones"), ("t", "Mesa"), ("h", "Silla"),
             ("y", "Cama"), ("u", "Lavabo"), ("K", "Farmacia (botín)"), ("M", "Quirófano (botín)"),
             ("Z", "Locker (botín)"), ("C", "Cofre (botín)"), ("d", "Soporte de pociones"), ("P", "Planta"),
             ("S", "Luz"), ("o", "Barandal")]


def cross(p, side):
    """Cruz roja en un muro lateral (x = 0 u x = 15)."""
    x = 0 if side == "west" else 15
    for y in (2, 3, 4):
        for z in (7, 8):
            p.set(x, y, z, "r")
    for z in (6, 9):
        p.set(x, 3, z, "r")


def stairs_up(p, x0, z_from=13):
    """Escalera de 2 de ancho que sube hacia el norte, empezando en z_from."""
    for k in range(5):
        for x in (x0, x0 + 1):
            p.set(x, 1 + k, z_from - k, "n")


def arrival(p, x0, rail_x):
    """Llegada de una escalera desde el piso de abajo: hueco en el piso, escalón final y barandal."""
    for x in (x0, x0 + 1):
        p.fill(x, 0, 9, x, 0, 13, " ")
        p.set(x, 0, 8, "n")
    p.fill(rail_x, 1, 9, rail_x, 1, 13, "o")
    p.fill(x0, 1, 14, x0 + 1, 1, 14, "o")


# ------------------------------------------------------------------ planta baja: urgencias

def ground():
    p = Part(6)
    gp.floor(p, "F")
    for z in range(1, 7):
        for x in range(1, 15):
            p.set(x, 0, z, "f" if (x + z) % 2 == 0 else "k")
    gp.shell(p, door_north=True, door_south=True)
    cross(p, "west")
    cross(p, "east")
    # recepción
    p.fill(9, 1, 3, 12, 1, 3, "T")
    for x in (10, 12):
        p.set(x, 1, 4, "h")
    p.set(13, 1, 3, "C")
    # sala de espera
    for z in (2, 3, 4, 5):
        p.set(1, 1, z, "J")
    p.set(1, 1, 1, "P")
    p.set(14, 1, 1, "P")
    p.set(5, 1, 1, "P")
    # muro interior con puerta al pasillo
    p.fill(1, 1, 7, 14, 5, 7, "Q")
    p.fill(1, 4, 7, 14, 4, 7, "B")
    p.set(7, 1, 7, "1")
    p.set(7, 2, 7, "2")
    p.set(8, 1, 7, "3")
    p.set(8, 2, 7, "4")
    # urgencias (oeste): dos camas, gabinetes y lavabo
    p.fill(6, 1, 8, 6, 5, 14, "Q")
    p.set(6, 1, 11, "7")
    p.set(6, 2, 11, "8")
    for z in (9, 13):
        p.set(1, 1, z, "y")
        p.set(2, 1, z, "Y")
    p.set(1, 1, 11, "K")
    p.set(1, 2, 11, "K")
    p.set(5, 1, 14, "u")
    p.set(5, 1, 8, "K")
    # farmacia (centro-este)
    p.fill(8, 1, 8, 8, 5, 10, "Q")
    p.fill(9, 1, 11, 11, 5, 11, "Q")
    p.set(10, 1, 11, "1")
    p.set(10, 2, 11, "2")
    for x in (9, 10, 11):
        p.set(x, 1, 8, "K")
        p.set(x, 2, 8, "K")
    p.set(9, 1, 10, "d")
    # escalera al primer piso (este)
    p.fill(12, 1, 8, 12, 4, 13, "Q")
    stairs_up(p, 13)
    gp.ceiling_lights(p)
    return p


# ------------------------------------------------------------------ primer piso: habitaciones

def floor1():
    p = Part(6)
    gp.floor(p, "F")
    gp.shell(p)
    cross(p, "west")
    cross(p, "east")
    arrival(p, 13, 12)
    # tres habitaciones al norte
    p.fill(1, 1, 7, 14, 5, 7, "Q")
    for x in (5, 10):
        p.fill(x, 1, 1, x, 5, 6, "Q")
    for (x0, x1, door) in ((1, 4, 3), (6, 9, 8), (11, 14, 12)):
        p.set(door, 1, 7, "1")
        p.set(door, 2, 7, "2")
        p.set(x0, 1, 3, "y")
        p.set(x0 + 1, 1, 3, "Y")
        p.set(x0, 1, 1, "K")
        p.set(x1, 1, 1, "u")
        p.set(x1, 1, 5, "h" if x1 != 14 else "P")
    # estación de enfermería (sur)
    p.fill(5, 1, 11, 9, 1, 11, "T")
    p.set(6, 1, 12, "H")
    p.set(8, 1, 12, "H")
    p.set(5, 1, 14, "Z")
    p.set(6, 1, 14, "Z")
    p.set(7, 1, 14, "Z")
    p.set(9, 1, 14, "C")
    p.set(10, 1, 14, "K")
    # escalera al segundo piso (oeste)
    p.fill(3, 1, 8, 3, 4, 13, "Q")
    stairs_up(p, 1)
    gp.ceiling_lights(p)
    return p


# ------------------------------------------------------------------ segundo piso: quirófano y consultorio

def floor2():
    p = Part(6)
    gp.floor(p, "F")
    gp.shell(p)
    cross(p, "west")
    cross(p, "east")
    arrival(p, 1, 3)
    # quirófano (noroeste)
    p.fill(1, 1, 7, 14, 5, 7, "Q")
    p.fill(10, 1, 1, 10, 5, 6, "Q")
    p.set(5, 1, 7, "1")
    p.set(5, 2, 7, "2")
    p.set(6, 1, 7, "3")
    p.set(6, 2, 7, "4")
    p.fill(5, 1, 3, 5, 1, 4, "O")
    p.set(5, 5, 3, "S")
    p.set(5, 5, 4, "S")
    for x in (2, 3, 7, 8):
        p.set(x, 1, 1, "M")
    p.set(1, 1, 1, "u")
    p.set(9, 1, 1, "u")
    p.set(1, 1, 5, "d")
    # consultorio del médico (noreste)
    p.set(12, 1, 7, "1")
    p.set(12, 2, 7, "2")
    p.fill(12, 1, 3, 13, 1, 3, "t")
    p.set(12, 1, 2, "H")
    p.set(14, 1, 1, "L")
    p.set(14, 2, 1, "L")
    p.set(11, 1, 1, "Z")
    p.set(11, 1, 2, "Z")
    p.set(14, 1, 5, "P")
    # recuperación (sur): camas contra el muro este
    for z in (9, 12):
        p.set(14, 1, z, "e")
        p.set(13, 1, z, "E")
        p.set(14, 1, z + 1, "K")
    p.set(8, 1, 14, "C")
    p.set(5, 1, 14, "P")
    gp.ceiling_lights(p)
    return p


# ------------------------------------------------------------------ azotea con cruz roja

def roof():
    p = Part(4)
    gp.floor(p, "Q")
    for i in range(N):
        for (x, z) in ((i, 0), (i, 15), (0, i), (15, i)):
            p.set(x, 1, z, "B")
    for (x, z) in ((0, 0), (15, 0), (0, 15), (15, 15)):
        p.set(x, 1, z, "q")
    # cruz roja visible desde el aire
    for z in range(4, 12):
        for x in (7, 8):
            p.set(x, 0, z, "r")
    for x in range(4, 12):
        for z in (7, 8):
            p.set(x, 0, z, "r")
    p.fill(2, 1, 2, 3, 1, 3, "m")
    p.fill(12, 1, 11, 13, 3, 13, "w")
    p.set(2, 1, 13, "l")
    p.set(2, 2, 13, "l")
    return p


def build():
    parts = {"hospital_chico_planta_baja": ground(), "hospital_chico_piso1": floor1(),
             "hospital_chico_piso2": floor2(), "hospital_chico_azotea": roof()}
    for name, p in parts.items():
        gp.write_part(name, p)
    building = {
        "filler": "#", "rubble": "#",
        "allowDoors": False, "allowFillers": False, "overrideFloors": True,
        "minfloors": 3, "maxfloors": 3, "mincellars": 0, "maxcellars": 0,
        "preferslonely": 0.5,
        "palette": {"palette": gp.palette_json()},
        "parts": [
            {"part": "imcraftprof:hospital_chico_planta_baja", "ground": True},
            {"part": "imcraftprof:hospital_chico_piso1", "floor": 1, "top": False},
            {"part": "imcraftprof:hospital_chico_piso2", "range": "2,30", "top": False},
            {"part": "imcraftprof:hospital_chico_azotea", "top": True},
        ],
    }
    with open(f"{gp.OUT}/buildings/hospital_chico.json", "w") as f:
        json.dump(building, f, indent=1)
    used = set()
    for p in parts.values():
        for layer in p.g:
            for row in layer:
                used.update(row)
    missing = used - set(gp.PALETTE)
    assert not missing, missing
    return parts


def sheet(parts):
    from PIL import Image, ImageDraw, ImageFont
    stack = [parts["hospital_chico_planta_baja"], parts["hospital_chico_piso1"],
             parts["hospital_chico_piso2"], parts["hospital_chico_azotea"]]
    iso_img = gp.iso(stack)
    plans = [gp.plan(parts["hospital_chico_planta_baja"], "Planta baja: urgencias y farmacia"),
             gp.plan(parts["hospital_chico_piso1"], "Piso 1: habitaciones"),
             gp.plan(parts["hospital_chico_piso2"], "Piso 2: quirófano y consultorio")]
    pw = plans[0].width
    W = iso_img.width + 3 * pw + 40
    H = max(iso_img.height, plans[0].height + 150) + 20
    out = Image.new("RGB", (W, H), (34, 36, 42))
    out.paste(iso_img, (10, 10))
    for i, im in enumerate(plans):
        out.paste(im, (iso_img.width + 20 + i * (pw + 5), 10))
    d = ImageDraw.Draw(out)
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 13)
    lx, ly = iso_img.width + 20, plans[0].height + 25
    for i, (ch, txt) in enumerate(gp.LEGEND):
        cx = lx + (i % 5) * 200
        cy = ly + (i // 5) * 24
        d.rectangle([cx, cy, cx + 16, cy + 16], fill=gp.color(ch))
        d.text((cx + 22, cy), f"{ch}  {txt}", font=font, fill=(220, 220, 220))
    out.save(f"{gp.PREV}/hospital_chico.png")


if __name__ == "__main__":
    parts = build()
    sheet(parts)
    print("ok")

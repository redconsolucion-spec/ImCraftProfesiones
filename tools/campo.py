"""Estructuras del campo (fuera de las ciudades): ranchos, pueblitos, bases militares y puestos del cerco.

Cada casita se arma con el mismo motor de los edificios (lcgen: muros, puertas, muebles, botín, techo) y luego
se acomodan varias en una plantilla grande con caminos, corrales, pozos, torres, etc. El mod las coloca con
world/CampoStructures (estructuras sueltas) y world/QuarantineFence (puestos del cerco).

Uso:  python3 tools/campo.py               -> escribe data/imcraftprof/structures/campo/*.nbt y campo.json
      python3 tools/campo.py --imagenes DIR  -> además, vistas previas
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import lcgen  # noqa: E402
from lcgen import st, parse, make_style, Spec, Grid, COND_TABLES  # noqa: E402
from planos import Building  # noqa: E402
import catalogo  # noqa: E402

DATA = os.path.join(HERE, "..", "src", "main", "resources", "data", "imcraftprof")
OUT = os.path.join(DATA, "structures", "campo")


# ====================================================================== casitas (lcgen)

def plan(key, title, W, D):
    """Edificio de W×D bloques (muros incluidos). El margen solo sirve para que lcgen calcule el tamaño."""
    b = Building(key, title, 1 if W <= 16 else 2, 1 if D <= 16 else 2, "", "", "", "")
    b.margin = (b.ch * 16 - D, (b.cw * 16 - W) // 2, 0)
    if (b.cw * 16 - W) % 2:
        raise ValueError(f"{key}: el ancho debe ser par para centrar ({W})")
    return b


def casa_adobe():
    b = plan("campo_adobe", "Casa de adobe", 10, 8)
    f = b.floor("Planta única")
    f.room(1, 1, 4, 6, "Cocina", "servicio").room(5, 1, 8, 6, "Cuarto", "dormir")
    f.door(2, 0, "N").door(4, 4, "E")
    f.fd("k", "s", (1, 1)).fd("B", "s", (3, 1)).f("m", (2, 4)).fd("s", "n", (2, 5))
    f.f("b", (7, 4), (7, 5)).fd("C", "s", (5, 1)).fd("B", "w", (8, 1))
    style = make_style(wall="mud_bricks", corner="stripped_oak_log", stripe="mud_bricks", glass="glass_pane", inner="mud_bricks",
                       door="oak_door", wood="oak", storefront=False, roof="mud_bricks", step="mud_brick_stairs",
                       floors={"servicio": "packed_mud", "dormir": "oak_planks"},
                       techo="una_caida", techo_losa="imcraftprof:lamina_galvanizada_losa",
                       techo_escalera="imcraftprof:lamina_galvanizada_escalera", techo_lleno="imcraftprof:lamina_galvanizada",
                       marca="rf")
    return Spec(b, style, [0], {"B": "casa/bodega", "C": "casa/recamara", "k": "casa/cocina"}, 0)


def jacal():
    b = plan("campo_jacal", "Jacal", 8, 7)
    f = b.floor("Planta única")
    f.room(1, 1, 6, 5, "Cuarto", "dormir")
    f.door(3, 0, "N")
    f.f("b", (5, 3), (5, 4)).fd("k", "s", (1, 1)).fd("B", "s", (6, 1)).f("m", (2, 4))
    style = make_style(wall="spruce_planks", corner="spruce_log", stripe="spruce_planks", glass="glass_pane", inner="spruce_planks",
                       door="spruce_door", wood="spruce", storefront=False, roof="spruce_planks", step="spruce_stairs",
                       floors={"dormir": "coarse_dirt"},
                       techo="una_caida", techo_losa="imcraftprof:lamina_oxidada_losa",
                       techo_escalera="imcraftprof:lamina_oxidada_escalera", techo_lleno="imcraftprof:lamina_oxidada", marca="rf")
    return Spec(b, style, [0], {"B": "casa/bodega", "k": "casa/cocina"}, 0)


def casa_campo():
    b = plan("campo_casa", "Casa de campo de piedra", 12, 10)
    f = b.floor("Planta única")
    f.room(1, 1, 5, 8, "Sala", "publico").room(6, 1, 10, 4, "Cocina", "servicio").room(6, 5, 10, 8, "Recámara", "dormir")
    f.door(3, 0, "N").door(5, 2, "E").door(5, 6, "E")
    f.fd("S", "e", (1, 3), (1, 4)).f("T", (4, 7)).fd("C", "n", (2, 8))
    f.fd("k", "s", (7, 1)).fd("f", "s", (9, 1)).f("m", (8, 3)).fd("s", "w", (9, 3))
    f.f("b", (9, 6), (9, 7)).fd("E", "n", (7, 8))
    style = make_style(wall="cobblestone", corner="spruce_log", stripe="stone_bricks", glass="glass_pane", inner="spruce_planks",
                       door="spruce_door", wood="spruce", storefront=False, roof="spruce_planks", step="cobblestone_stairs",
                       floors={"publico": "spruce_planks", "servicio": "stone_bricks", "dormir": "spruce_planks"},
                       techo="dos_aguas", techo_escalera="spruce_stairs", techo_losa="spruce_slab", techo_lleno="spruce_planks",
                       marca="rf")
    return Spec(b, style, [0], {"C": "casa/sala", "E": "casa/recamara", "f": "casa/cocina", "T": "casa/sala"}, 0)


def tienda_rancho():
    b = plan("campo_tienda", "Tienda de rancho", 10, 8)
    f = b.floor("Planta única")
    f.room(1, 1, 8, 4, "Tienda", "bodega").room(1, 5, 8, 6, "Bodega", "bodega")
    f.door(4, 0, "N").door(6, 4, "S")
    f.row("M", 2, 3, 4, 3).fd("E", "e", (1, 1), (1, 2)).fd("E", "w", (8, 1), (8, 2)).f("K", (5, 3))
    f.row("B", 1, 6, 4, 6).fd("f", "n", (8, 6))
    style = make_style(wall="white_terracotta", corner="stripped_oak_log", stripe="red_terracotta", glass="glass_pane",
                       inner="white_terracotta", door="oak_door", wood="oak", storefront=False, roof="white_terracotta",
                       step="stone_stairs", floors={"bodega": "smooth_stone"},
                       techo="una_caida", techo_losa="imcraftprof:lamina_roja_losa", techo_escalera="imcraftprof:lamina_roja_escalera",
                       techo_lleno="imcraftprof:lamina_roja", marca="rf")
    return Spec(b, style, [0], {"B": "edificio/supermercado", "E": "edificio/supermercado", "f": "edificio/supermercado_refri"}, 0)


def granero():
    b = plan("campo_granero", "Troje", 10, 12)
    f = b.floor("Planta única")
    f.room(1, 1, 8, 10, "Granero", "bodega")
    f.door(4, 0, "N").door(5, 0, "N")
    f.row("h", 1, 7, 3, 10).row("h", 6, 8, 8, 10).fd("X", "e", (1, 2)).fd("B", "w", (8, 1), (8, 2)).fd("C", "e", (1, 4))
    style = make_style(wall="oak_planks", corner="stripped_oak_log", stripe="red_terracotta", glass="glass_pane", inner="oak_planks",
                       door="spruce_door", wood="oak", storefront=False, roof="oak_planks", step="oak_stairs",
                       floors={"bodega": "coarse_dirt"},
                       techo="dos_aguas", techo_escalera="imcraftprof:lamina_oxidada_escalera",
                       techo_losa="imcraftprof:lamina_oxidada_losa", techo_lleno="imcraftprof:lamina_oxidada", marca="rf")
    return Spec(b, style, [0], {"B": "edificio/granja", "C": "edificio/granja"}, 0)


def capilla():
    b = plan("campo_capilla", "Capilla", 8, 12)
    f = b.floor("Planta única")
    f.room(1, 1, 6, 10, "Capilla", "publico")
    f.door(3, 0, "N").door(4, 0, "N")
    for z in (3, 5, 7):
        f.row("Q", 1, z, 2, z).row("Q", 5, z, 6, z)
    f.f("j", (3, 9), (4, 9))
    style = make_style(wall="white_concrete", corner="stone_bricks", stripe="white_concrete", glass="glass_pane", inner="white_concrete",
                       door="dark_oak_door", wood="dark_oak", storefront=False, roof="white_concrete", step="stone_brick_stairs",
                       floors={"publico": "polished_andesite"},
                       techo="dos_aguas", techo_escalera="brick_stairs", techo_losa="brick_slab", techo_lleno="bricks", marca="rf")
    return Spec(b, style, [0], {}, 0)


MIL = dict(wall="green_terracotta", corner="spruce_log", stripe="green_concrete", glass="glass_pane", inner="light_gray_concrete",
           door="spruce_door", wood="spruce", storefront=False, roof="green_terracotta", step="stone_stairs", marca="rf",
           techo="dos_aguas", techo_escalera="imcraftprof:lamina_verde_escalera", techo_losa="imcraftprof:lamina_verde_losa",
           techo_lleno="imcraftprof:lamina_verde", techo_pendiente="baja")


def barraca(n):
    b = plan(f"base_barraca{n}", "Barraca", 18, 8)
    f = b.floor("Planta única")
    f.room(1, 1, 16, 6, "Dormitorio militar", "dormir")
    f.door(8, 0, "N").door(9, 0, "N")
    for x in (2, 5, 12, 15):
        f.f("b", (x, 5), (x, 6))
        f.f("d", (x - 1 if x < 9 else x + 1, 6))
    f.fd("d", "s", (2, 1), (3, 1), (14, 1), (15, 1)).f("m", (8, 4), (9, 4))
    style = make_style(floors={"dormir": "gray_concrete"}, **MIL)
    return Spec(b, style, [0], {"d": "edificio/policia_locker", "b": "edificio/reten"}, 0)


def armeria():
    b = plan("base_armeria", "Armería", 12, 8)
    f = b.floor("Planta única")
    f.room(1, 1, 10, 6, "Armería militar", "especial")
    f.door(5, 0, "N")
    f.fd("A", "s", (1, 1), (2, 1), (8, 1), (9, 1)).fd("R", "n", (2, 6), (4, 6), (7, 6), (9, 6)).f("B", (10, 3), (10, 4))
    style = make_style(floors={"especial": "gray_concrete"}, **MIL)
    return Spec(b, style, [0], {"A": "edificio/policia_armeria", "R": "edificio/policia_armeria", "B": "edificio/reten"}, 0)


def comandancia():
    b = plan("base_comandancia", "Comandancia", 12, 10)
    f = b.floor("Planta única")
    f.room(1, 1, 10, 5, "Mando", "oficina").room(1, 6, 5, 8, "Enfermería", "clinico").room(6, 6, 10, 8, "Radio", "oficina")
    f.door(5, 0, "N").door(3, 5, "S").door(8, 5, "S")
    f.row("D", 3, 3, 6, 3).fd("s", "n", (4, 4), (5, 4)).fd("C", "s", (9, 1)).f("G", (10, 8))
    f.f("b", (2, 7), (2, 8)).fd("E", "w", (5, 7))
    f.fd("D", "n", (8, 8)).fd("s", "s", (8, 7))
    style = make_style(floors={"oficina": "spruce_planks", "clinico": "white_concrete"}, **MIL)
    return Spec(b, style, [0], {"C": "edificio/reten", "E": "edificio/hospital", "D": "edificio/policia"}, 0)


def caseta():
    b = plan("puesto_caseta", "Caseta", 6, 6)
    f = b.floor("Planta única")
    f.room(1, 1, 4, 4, "Caseta militar", "oficina")
    f.door(2, 0, "N")
    f.fd("D", "n", (3, 4)).fd("s", "s", (3, 3)).fd("C", "s", (1, 1)).fd("B", "e", (1, 4))
    style = make_style(floors={"oficina": "spruce_planks"}, **dict(MIL, techo="una_caida"))
    return Spec(b, style, [0], {"C": "edificio/reten", "B": "edificio/reten", "D": "edificio/policia"}, 0)


def build(spec):
    """Casita armada: rejilla W×D, y=0 cimiento (queda a ras del suelo), y=1 piso."""
    b = lcgen.Builder(spec)
    g = b.build()
    return g


# ====================================================================== rejilla grande

class Canvas:
    def __init__(self, W, D):
        self.W, self.D = W, D
        self.b = {}
        self.loot = {}

    def set(self, x, y, z, state, loot=None):
        if 0 <= x < self.W and 0 <= z < self.D:
            self.b[(x, y, z)] = state
            if loot:
                self.loot[(x, y, z)] = loot
            else:
                self.loot.pop((x, y, z), None)

    def get(self, x, y, z):
        return self.b.get((x, y, z))

    def stamp(self, g, ox, oz, rot180=False):
        W = max(p[0] for p in g.b) + 1
        D = max(p[2] for p in g.b) + 1
        for (x, y, z), s in g.b.items():
            loot = g.loot.get((x, y, z))
            if rot180:
                x, z, s = W - 1 - x, D - 1 - z, rotate180(s)
            self.set(ox + x, y, oz + z, s, loot)
        return W, D


FLIP = {"north": "south", "south": "north", "east": "west", "west": "east"}


def rotate180(state):
    name, props = parse(state)
    if not props:
        return state
    out = {}
    for k, v in props.items():
        if k == "facing" and v in FLIP:
            v = FLIP[v]
        if k in FLIP:
            k = FLIP[k]
        out[k] = v
    return st(name, **out)


def ground(c, x0, z0, x1, z1, block="dirt_path", over=("minecraft:grass_block", "minecraft:gravel", "minecraft:coarse_dirt")):
    """Suelo (y=0). Sobre pasto, grava o tierra se puede pintar un camino; no pisa cimientos de casas."""
    for z in range(z0, z1 + 1):
        for x in range(x0, x1 + 1):
            cur = c.get(x, 0, z)
            if cur is None or cur in over:
                c.set(x, 0, z, st(block))


def fence_ring(c, x0, z0, x1, z1, block="oak_fence", gate_x=None, gate_top=False):
    for x in range(x0, x1 + 1):
        for z in (z0, z1):
            c.set(x, 1, z, st(block, north="false", east=str(x < x1).lower(), south="false", west=str(x > x0).lower(),
                              waterlogged="false"))
    for z in range(z0 + 1, z1):
        for x in (x0, x1):
            c.set(x, 1, z, st(block, north="true", east="false", south="true", west="false", waterlogged="false"))
    if gate_x is not None:
        c.set(gate_x, 1, z0 if gate_top else z1, st(block.replace("fence", "fence_gate"), facing="south", in_wall="false",
                                                    open="false", powered="false"))


def bars_line(c, x0, z0, x1, z1, y, block):
    """Malla (tipo barrote) en línea recta, con las conexiones puestas."""
    cells = [(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)]
    s = set(cells)
    for (x, z) in cells:
        c.set(x, y, z, st(block, north=str((x, z - 1) in s).lower(), south=str((x, z + 1) in s).lower(),
                          east=str((x + 1, z) in s).lower(), west=str((x - 1, z) in s).lower(), waterlogged="false"))


def well(c, x, z):
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            c.set(x + dx, 0, z + dz, st("cobblestone"))
            if dx or dz:
                c.set(x + dx, 1, z + dz, st("cobblestone_wall", up="true", north="none", south="none", east="none", west="none",
                                            waterlogged="false"))
    c.set(x, 0, z, st("water"))
    c.set(x, -1, z, st("water"))
    for dx, dz in ((-1, -1), (1, 1)):
        for y in (2, 3):
            c.set(x + dx, y, z + dz, st("oak_fence", north="false", east="false", south="false", west="false", waterlogged="false"))
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            c.set(x + dx, 4, z + dz, st("oak_slab", type="bottom", waterlogged="false"))


def tower(c, x, z, h=7):
    """Torre de vigilancia de madera 3×3: postes, escalera de mano, plataforma con barandal, techo y reflector."""
    log = st("spruce_log", axis="y")
    for dx, dz in ((0, 0), (2, 0), (0, 2), (2, 2)):
        for y in range(1, h + 4):
            c.set(x + dx, y, z + dz, log)
    for y in range(1, h + 1):
        c.set(x + 1, y, z + 3, st("ladder", facing="south", waterlogged="false"))
    for dx in range(3):
        for dz in range(3):
            c.set(x + dx, h, z + dz, st("spruce_planks"))
    c.set(x + 1, h, z + 2, st("spruce_trapdoor", facing="north", half="top", open="false", powered="false", waterlogged="false"))
    for dx in range(3):
        for dz in range(3):
            if dx in (0, 2) and dz in (0, 2):
                continue
            if dx == 1 and dz == 1:
                continue
            c.set(x + dx, h + 1, z + dz, st("spruce_fence", north="false", east="false", south="false", west="false",
                                            waterlogged="false"))
    for dx in range(-1, 4):
        for dz in range(-1, 4):
            c.set(x + dx, h + 4, z + dz, st("imcraftprof:lamina_verde_losa", type="bottom", waterlogged="false"))
    c.set(x + 1, h + 3, z + 1, st("lantern", hanging="true", waterlogged="false"))
    c.set(x + 1, h + 1, z + 1, st("imcraftprof:caja_municion", facing="south", open="false"), cond("edificio/reten"))


def cond(table):
    return lcgen.cond_id(table)


def sandbags(c, x0, z0, x1, z1, h=2):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            for y in range(1, h + 1):
                c.set(x, y, z, st("imcraftprof:costales"))


def concertina_line(c, x0, z0, x1, z1, y=1):
    facing = "north" if z0 == z1 else "east"
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            c.set(x, y, z, st("imcraftprof:concertina", facing=facing))


# ====================================================================== composiciones

def rancho():
    c = Canvas(44, 36)
    ground(c, 0, 0, 43, 35, "grass_block")
    # casa y troje con la entrada hacia el sur (camino, corral y huerto)
    c.stamp(build(casa_campo()), 4, 4, rot180=True)
    c.stamp(build(granero()), 28, 2, rot180=True)
    ground(c, 10, 18, 34, 19)               # camino que une todo
    ground(c, 11, 14, 12, 17)               # a la puerta de la casa
    ground(c, 32, 14, 33, 17)               # a la puerta del troje
    ground(c, 23, 20, 24, 35)               # salida al campo
    fence_ring(c, 4, 22, 21, 33, gate_x=12, gate_top=True)
    for x, z in ((8, 26), (15, 28), (18, 24)):
        c.set(x, 1, z, st("hay_block", axis="y"))
    c.set(6, 1, 31, st("water_cauldron", level="3"))
    well(c, 28, 24)
    for x in range(30, 42, 2):              # huerto
        for z in range(27, 34):
            c.set(x, 0, z, st("farmland", moisture="0"))
            c.set(x, 1, z, st("wheat", age=str((x + z) % 8)))
        for z in range(27, 34):
            c.set(x + 1, 0, z, st("coarse_dirt"))
    c.set(41, 0, 26, st("water"))
    return c, "Rancho"


def pueblito():
    c = Canvas(64, 48)
    ground(c, 0, 0, 63, 47, "grass_block")
    ground(c, 0, 22, 63, 25)                # calle de terracería
    ground(c, 30, 0, 33, 47)
    # al norte de la calle (miran al sur: se giran 180°)
    c.stamp(build(casa_adobe()), 4, 13, rot180=True)
    c.stamp(build(jacal()), 17, 14, rot180=True)
    c.stamp(build(capilla()), 38, 9, rot180=True)
    c.stamp(build(casa_adobe()), 50, 13, rot180=True)
    # al sur de la calle (miran al norte)
    c.stamp(build(tienda_rancho()), 4, 27)
    c.stamp(build(casa_campo()), 16, 27)
    c.stamp(build(jacal()), 38, 27)
    c.stamp(build(casa_adobe()), 50, 27)
    well(c, 31, 38)
    for x, z in ((14, 20), (36, 20), (14, 27), (48, 27)):
        for y in (1, 2, 3):
            c.set(x, y, z, st("oak_fence", north="false", east="false", south="false", west="false", waterlogged="false"))
        c.set(x, 4, z, st("lantern", hanging="false", waterlogged="false"))
    return c, "Pueblito"


def base_militar():
    c = Canvas(64, 64)
    ground(c, 0, 0, 63, 63, "gravel")
    ground(c, 4, 4, 59, 59, "coarse_dirt")
    # perímetro: malla de 2 y púas arriba; concertina afuera
    for (x0, z0, x1, z1) in ((3, 3, 60, 3), (3, 60, 60, 60), (3, 3, 3, 60), (60, 3, 60, 60)):
        bars_line(c, x0, z0, x1, z1, 1, "imcraftprof:malla_ciclonica")
        bars_line(c, x0, z0, x1, z1, 2, "imcraftprof:malla_ciclonica")
        bars_line(c, x0, z0, x1, z1, 3, "imcraftprof:malla_puas")
    concertina_line(c, 1, 1, 62, 1)
    concertina_line(c, 1, 62, 62, 62)
    concertina_line(c, 1, 2, 1, 61)
    concertina_line(c, 62, 2, 62, 61)
    # entrada al norte: hueco con caballetes y caseta
    for x in range(29, 35):
        for y in (1, 2, 3):
            c.b.pop((x, y, 3), None)
        c.b.pop((x, 1, 1), None)
    ground(c, 29, 0, 34, 40, "gravel")
    for x in (29, 32):
        c.set(x, 1, 6, st("imcraftprof:caballete_militar", facing="north"))
    c.stamp(build(caseta()), 22, 5)
    sandbags(c, 26, 1, 27, 2, 2)
    sandbags(c, 36, 1, 37, 2, 2)
    # torres en las esquinas
    for x, z in ((5, 5), (55, 5), (5, 55), (55, 55)):
        tower(c, x, z)
    # edificios
    c.stamp(build(barraca(1)), 6, 14)
    c.stamp(build(barraca(2)), 6, 26)
    c.stamp(build(armeria()), 40, 14)
    c.stamp(build(comandancia()), 40, 26)
    # helipuerto
    for x in range(10, 23):
        for z in range(42, 55):
            c.set(x, 0, z, st("light_gray_concrete"))
    for z in range(45, 52):
        c.set(13, 0, z, st("yellow_wool"))
        c.set(19, 0, z, st("yellow_wool"))
    for x in range(14, 19):
        c.set(x, 0, 48, st("yellow_wool"))
    # patio con costales y cajas
    sandbags(c, 40, 44, 52, 44, 2)
    sandbags(c, 40, 45, 40, 52, 2)
    for x, z in ((44, 48), (46, 48), (48, 50)):
        c.set(x, 1, z, st("imcraftprof:caja_militar", facing="north", open="false"), cond("edificio/reten"))
    for x, z in ((50, 48), (51, 52)):
        c.set(x, 1, z, st("imcraftprof:erizo_checo", facing="north"))
    # lugares de vehículos (concreto amarillo, como en las cocheras)
    for x in range(28, 37, 2):
        c.set(x, 0, 50, st("yellow_concrete"))
    return c, "Base militar"


def puesto():
    """Puesto del cerco (12×12): torre, caseta, costales y caballetes. El frente (z=0) da hacia afuera del mapa."""
    c = Canvas(12, 12)
    ground(c, 0, 0, 11, 11, "gravel")
    tower(c, 1, 1, h=6)
    c.stamp(build(caseta()), 6, 5)
    sandbags(c, 5, 1, 10, 1, 2)
    c.set(6, 1, 3, st("imcraftprof:caballete_militar", facing="north"))
    c.set(9, 1, 3, st("imcraftprof:caballete_militar", facing="north"))
    c.set(1, 1, 9, st("imcraftprof:caja_militar", facing="east", open="false"), cond("edificio/reten"))
    return c, "Puesto del cerco"


COMPOSITIONS = {"rancho": rancho, "pueblito": pueblito, "base_militar": base_militar, "puesto": puesto}


def check_entrances():
    """Cada puerta de planta baja debe dar, por algún lado, a un camino (o grava/tierra) a 5 casillas o menos."""
    bad, total = [], 0
    for key, fn in COMPOSITIONS.items():
        c, _ = fn()
        for (x, y, z), s in c.b.items():
            name, props = parse(s)
            if not name.endswith("_door") or props.get("half") != "lower" or y != 2:
                continue
            f = props.get("facing")
            dx, dz = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[f]
            floor = [c.get(x + dx * sg, 1, z + dz * sg) for sg in (1, -1)]
            if all(fl and "_stairs" not in fl and "_slab" not in fl for fl in floor):
                continue                     # puerta entre cuartos
            total += 1
            ok = False
            for sg in (1, -1):
                for k in range(1, 6):
                    ox, oz = x + dx * sg * k, z + dz * sg * k
                    if c.get(ox, 2, oz) not in (None, "minecraft:air"):
                        break
                    g = c.get(ox, 0, oz) or ""
                    if any(w in g for w in ("dirt_path", "gravel", "coarse_dirt", "light_gray_concrete")):
                        ok = True
                        break
                if ok:
                    break
            if not ok:
                bad.append((key, x, z, f))
    return bad, total


# ====================================================================== salida

def to_nbt(key, c):
    ys = [p[1] for p in c.b]
    ymin, ymax = min(ys), max(ys)
    H = ymax - ymin + 1
    # aire en todo el volumen para despejar pasto alto o ramas
    blocks = dict(c.b)
    for x in range(c.W):
        for z in range(c.D):
            for y in range(1, ymax + 1):
                blocks.setdefault((x, y, z), "minecraft:air")
    states, index, out = [], {}, []
    for (x, y, z), state in sorted(blocks.items(), key=lambda kv: (kv[0][1], kv[0][2], kv[0][0])):
        if state not in index:
            index[state] = len(states)
            states.append(state)
        e = {"pos": catalogo.t_list(3, [catalogo.t_int(x), catalogo.t_int(y - ymin), catalogo.t_int(z)]),
             "state": catalogo.t_int(index[state])}
        cid = c.loot.get((x, y, z))
        if cid:
            table = COND_TABLES.get(cid)
            if table:
                e["nbt"] = catalogo.t_comp({"LootTable": catalogo.t_str("imcraftprof:" + table)})
        out.append(catalogo.t_comp(e))
    pal = []
    for s in states:
        name, props = parse(s)
        e = {"Name": catalogo.t_str(name)}
        if props:
            e["Properties"] = catalogo.t_comp({k: catalogo.t_str(v) for k, v in props.items()})
        pal.append(catalogo.t_comp(e))
    root = catalogo.t_comp({
        "size": catalogo.t_list(3, [catalogo.t_int(c.W), catalogo.t_int(H), catalogo.t_int(c.D)]),
        "palette": catalogo.t_list(10, pal),
        "blocks": catalogo.t_list(10, out),
        "entities": catalogo.t_list(10, []),
        "DataVersion": catalogo.t_int(catalogo.DATA_VERSION),
    })
    os.makedirs(OUT, exist_ok=True)
    catalogo.write_nbt(os.path.join(OUT, key + ".nbt"), root)
    return {"ancho": c.W, "fondo": c.D, "alto": H, "abajo": -ymin}


EXTRA_COLORS = {
    "lamina_galvanizada": (180, 186, 190), "lamina_oxidada": (150, 86, 48), "lamina_roja": (160, 46, 40),
    "lamina_verde": (66, 112, 70), "lamina_azul": (50, 82, 140), "costales": (176, 152, 108), "concertina": (150, 154, 158),
    "erizo_checo": (78, 80, 82), "caballete_militar": (86, 98, 60), "malla_ciclonica": (176, 182, 186),
    "malla_puas": (150, 154, 158), "caja_militar": (78, 96, 52), "caja_municion": (70, 84, 50), "mud_bricks": (137, 104, 79),
    "packed_mud": (142, 106, 79), "cobblestone": (122, 122, 122), "grass_block": (98, 150, 60), "dirt_path": (148, 122, 65),
    "farmland": (90, 60, 34), "wheat": (200, 180, 80), "water": (50, 90, 200), "lantern": (240, 200, 90),
    "gravel": (131, 127, 126), "yellow_wool": (240, 190, 30),
}


def preview(key, title, c, out_dir):
    import lcpreview
    for k, v in EXTRA_COLORS.items():
        lcpreview.NAMED[k] = v
    for base in list(EXTRA_COLORS):
        for suf in ("_escalera", "_losa"):
            lcpreview.NAMED[base + suf] = EXTRA_COLORS[base]
    g = Grid(c.W, c.D)
    g.b = {p: s for p, s in c.b.items() if not s.endswith(":air")}
    ys = [p[1] for p in g.b]
    iso = lcpreview.iso_img(g, c.W, c.D, min(ys), max(ys), s=9 if max(c.W, c.D) <= 24 else (7 if max(c.W, c.D) <= 48 else 6))
    plan = lcpreview.plan_img(g, c.W, c.D, 2, 1, "Planta", S=12 if max(c.W, c.D) > 24 else 20)
    from PIL import Image, ImageDraw, ImageFont
    W = iso.width + plan.width + 30
    H = max(iso.height, plan.height) + 50
    im = Image.new("RGB", (W, H), (34, 36, 42))
    d = ImageDraw.Draw(im)
    d.text((10, 10), f"{title}  ({c.W}×{c.D} bloques)", font=ImageFont.truetype(lcpreview.BOLD, 20), fill=(240, 240, 240))
    im.paste(iso, (10, 44))
    im.paste(plan, (iso.width + 20, 44))
    os.makedirs(out_dir, exist_ok=True)
    p = os.path.join(out_dir, key + ".png")
    im.save(p)
    return p


def main():
    bad, total = check_entrances()
    print(f"puertas revisadas: {total}; sin camino: {bad}")
    info = {}
    imgs = sys.argv[sys.argv.index("--imagenes") + 1] if "--imagenes" in sys.argv else None
    for key, fn in COMPOSITIONS.items():
        c, title = fn()
        info[key] = dict(to_nbt(key, c), nombre=title)
        print(key, info[key])
        if imgs:
            print("  ", preview(key, title, c, imgs))
    with open(os.path.join(DATA, "campo.json"), "w", encoding="utf-8") as f:
        json.dump(info, f, indent=1, ensure_ascii=False)


if __name__ == "__main__":
    main()

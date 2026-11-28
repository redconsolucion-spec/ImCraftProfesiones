"""Edificios de pueblo (entrega 1 de 3.0.0): 15 construcciones rurales para el estilo de pueblo de Lost Cities.

Se arman con el mismo motor que el resto (lcgen) y se agregan en edificios.specs() con factor 0 en las ciudades;
el estilo de pueblo (gen_citystyles.py) les da su probabilidad.
Uso: python3 tools/lcpreview.py <clave>   (vista previa)
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from lcgen import make_style, Spec, FH  # noqa: E402
from campo import plan  # noqa: E402

RURAL = dict(storefront=False, marca="rf")


def lamina(color):
    return dict(techo_losa=f"imcraftprof:lamina_{color}_losa", techo_escalera=f"imcraftprof:lamina_{color}_escalera",
                techo_lleno=f"imcraftprof:lamina_{color}")


def teja():
    return dict(techo_escalera="imcraftprof:teja_escalera", techo_losa="imcraftprof:teja_losa", techo_lleno="imcraftprof:teja")


# Colonial (pueblo mágico): muro blanco, esquinas y franja de ladrillo, madera oscura, techo de teja
COLONIAL = dict(wall="white_concrete", corner="white_concrete", stripe="bricks", glass="glass_pane", inner="white_concrete",
                door="dark_oak_door", wood="dark_oak", roof="white_concrete", step="stone_brick_stairs", fence="iron_bars",
                techo="dos_aguas", **teja(), **RURAL)


def colonial(**over):
    floors = over.pop("floors", {})
    d = dict(COLONIAL)
    d.update(over)
    return make_style(floors=floors, **d)


def base_piedra(block="cobblestone", alto=1):
    """Zócalo de piedra: la parte baja del muro exterior (alto bloques) de otro material."""
    def post(bd):
        from lcgen import st
        g, W, D = bd.g, bd.s.W, bd.s.D
        wall = bd.st["wall"]
        for (x, y, z), state in list(g.b.items()):
            if 2 <= y < 2 + alto and (x in (0, W - 1) or z in (0, D - 1)) and state.split("[")[0].endswith(wall):
                g.set(x, y, z, st(block))
    return post


def macetas(y_floor, xs, z=1):
    """Macetas con flores en el balcón (piso de arriba, junto al barandal)."""
    def post(bd):
        from lcgen import st
        flores = ("potted_red_tulip", "potted_poppy", "potted_azure_bluet", "potted_orange_tulip")
        for i, x in enumerate(xs):
            if bd.g.get(x, y_floor, z) is None:
                bd.g.set(x, y_floor, z, st(flores[i % len(flores)]))
    return post


def junta(*posts):
    def post(bd):
        for p in posts:
            if p:
                p(bd)
    return post


# ---------------------------------------------------------------------------------------------- casas

def adobe_corral():
    b = plan("pueblo_adobe_corral", "Casa de adobe con corral", 14, 14)
    f = b.floor("Planta única")
    f.room(1, 1, 5, 6, "Cocina", "servicio").room(6, 1, 10, 6, "Cuarto", "dormir").room(11, 1, 12, 6, "Baño", "servicio")
    f.room(1, 7, 12, 12, "Corral", "exterior")
    f.door(3, 0, "N").door(5, 3, "E").door(10, 4, "E").door(3, 6, "S")
    f.fd("k", "s", (1, 1)).fd("f", "s", (2, 1)).f("m", (3, 4)).fd("s", "w", (4, 4)).fd("B", "e", (1, 5))
    f.f("b", (8, 5), (9, 5)).fd("C", "s", (9, 1)).fd("E", "e", (7, 1))
    f.f("w", (12, 1)).f("l", (12, 3))
    f.row("h", 9, 10, 12, 12).row("P", 1, 11, 6, 12).fd("B", "n", (12, 8))
    style = make_style(wall="mud_bricks", corner="stripped_oak_log", stripe="mud_bricks", glass="glass_pane", inner="mud_bricks",
                       door="oak_door", wood="oak", roof="mud_bricks", step="mud_brick_stairs", fence="oak_fence",
                       floors={"servicio": "packed_mud", "dormir": "oak_planks", "exterior": "coarse_dirt"},
                       techo="una_caida", **teja(), **RURAL)
    return Spec(b, style, [0], {"B": "casa/bodega", "C": "casa/recamara", "E": "casa/recamara", "f": "casa/cocina"}, 0,
                courtyards=("Corral",), post=base_piedra("cobblestone"))


def dos_aguas():
    b = plan("pueblo_dos_aguas", "Casa colonial de dos pisos", 12, 12)
    f = b.floor("Planta baja")
    f.room(1, 1, 6, 7, "Sala-comedor", "publico").room(7, 1, 10, 7, "Cocina", "servicio")
    f.room(1, 8, 4, 10, "Baño", "servicio").room(5, 8, 10, 10, "Bodega", "bodega")
    f.door(3, 0, "N").door(6, 3, "E").door(2, 7, "S").door(8, 7, "S")
    f.stair(2, 5, 6, 6)
    f.fd("S", "e", (1, 2), (1, 3)).fd("T", "w", (5, 1)).f("m", (3, 3)).fd("s", "e", (2, 3))
    f.fd("k", "w", (10, 1)).fd("f", "w", (10, 2)).fd("E", "s", (8, 1)).f("m", (8, 5)).fd("s", "w", (9, 5))
    f.f("w", (1, 10)).f("l", (3, 10)).fd("B", "n", (6, 10), (7, 10)).fd("E", "n", (9, 10))
    f = b.floor("Piso 1: recámaras y balcón")
    f.room(1, 1, 10, 2, "Balcón", "exterior").room(1, 3, 5, 4, "Recámara principal", "dormir")
    f.room(6, 3, 10, 4, "Recámara 2", "dormir").room(1, 5, 10, 7, "", "pasillo")
    f.room(1, 8, 6, 10, "Recámara 3", "dormir").room(7, 8, 10, 10, "Baño", "servicio")
    f.door(3, 2, "S").door(8, 2, "S").door(3, 4, "S").door(8, 4, "S").door(3, 7, "S").door(8, 7, "S")
    f.stair(2, 5, 6, 6)
    f.f("b", (1, 3), (1, 4)).fd("C", "w", (5, 3)).f("b", (10, 3), (10, 4)).fd("E", "e", (6, 3))
    f.f("b", (1, 9), (2, 9)).fd("C", "n", (5, 10)).f("w", (10, 10)).f("l", (8, 10))
    style = colonial(floors={"publico": "dark_oak_planks", "servicio": "terracotta", "dormir": "dark_oak_planks",
                             "bodega": "smooth_stone", "pasillo": "dark_oak_planks", "exterior": "terracotta"},
                     stair="dark_oak_stairs")
    return Spec(b, style, [0, 1], {"B": "casa/bodega", "C": "casa/recamara", "E": "casa/recamara", "f": "casa/cocina"}, 0,
                post=junta(base_piedra("stone_bricks"), macetas(FH + 1, (1, 3, 5, 7, 9))))


def una_caida():
    b = plan("pueblo_una_caida", "Casa de una caída", 10, 10)
    f = b.floor("Planta única")
    f.room(1, 1, 8, 4, "Cocina-comedor", "servicio").room(1, 5, 5, 8, "Recámara", "dormir").room(6, 5, 8, 8, "Baño", "servicio")
    f.door(4, 0, "N").door(3, 4, "S").door(7, 4, "S")
    f.fd("k", "s", (1, 1)).fd("f", "s", (2, 1)).f("m", (5, 3)).fd("s", "e", (4, 3)).fd("E", "w", (8, 1))
    f.f("b", (1, 7), (2, 7)).fd("C", "n", (4, 8)).f("w", (8, 8)).f("l", (6, 8))
    style = make_style(wall="stripped_birch_log", corner="birch_log", stripe="birch_planks", glass="glass_pane", inner="birch_planks",
                       door="birch_door", wood="birch", roof="birch_planks", step="birch_stairs",
                       floors={"servicio": "smooth_stone", "dormir": "birch_planks"},
                       techo="una_caida", **teja(), **RURAL)
    return Spec(b, style, [0], {"C": "casa/recamara", "E": "casa/cocina", "f": "casa/cocina"}, 0,
                post=base_piedra("cobblestone"))


def casa_cura():
    b = plan("pueblo_casa_cura", "Casa del cura", 12, 12)
    f = b.floor("Planta única")
    f.room(1, 1, 5, 5, "Despacho", "oficina").room(6, 1, 10, 5, "Cocina", "servicio")
    f.room(1, 6, 6, 10, "Recámara", "dormir").room(7, 6, 10, 10, "Baño", "servicio")
    f.door(3, 0, "N").door(5, 3, "E").door(3, 5, "S").door(8, 5, "S")
    f.fd("D", "s", (3, 2)).fd("s", "n", (3, 3)).fd("L", "e", (1, 2), (1, 3)).fd("C", "w", (5, 1))
    f.fd("k", "w", (10, 1)).fd("f", "w", (10, 2)).f("m", (8, 4)).fd("s", "w", (9, 4))
    f.f("b", (1, 9), (2, 9)).f("j", (5, 10)).fd("E", "n", (4, 10)).f("w", (10, 10)).f("l", (8, 10))
    style = colonial(corner="stone_bricks", floors={"oficina": "dark_oak_planks", "servicio": "polished_andesite",
                                                    "dormir": "dark_oak_planks"})
    return Spec(b, style, [0], {"C": "edificio/iglesia", "E": "casa/libros", "L": "casa/libros", "f": "casa/cocina"}, 0,
                post=base_piedra("stone_bricks", 2))


# ---------------------------------------------------------------------------------------------- campo

def troje():
    b = plan("pueblo_troje", "Troje", 10, 10)
    f = b.floor("Planta única")
    f.room(1, 1, 8, 8, "Troje", "bodega")
    f.door(4, 0, "N").door(5, 0, "N")
    f.row("h", 1, 6, 3, 8).row("x", 6, 6, 8, 8).fd("B", "e", (1, 2)).fd("B", "w", (8, 2)).fd("C", "e", (1, 4))
    style = make_style(wall="spruce_planks", corner="spruce_log", stripe="spruce_planks", glass="glass_pane", inner="spruce_planks",
                       door="spruce_door", wood="spruce", roof="spruce_planks", step="spruce_stairs",
                       floors={"bodega": "spruce_planks"}, techo="dos_aguas", techo_pendiente="alta",
                       **lamina("oxidada"), **RURAL)
    return Spec(b, style, [0], {"B": "edificio/granja", "C": "edificio/granja"}, 0)


def caballeriza():
    b = plan("pueblo_caballeriza", "Caballeriza", 14, 12)
    f = b.floor("Planta única")
    f.room(1, 1, 12, 5, "Pasillo", "bodega").room(1, 6, 4, 10, "Cuadra 1", "bodega").room(5, 6, 8, 10, "Cuadra 2", "bodega")
    f.room(9, 6, 12, 10, "Cuadra 3", "bodega")
    f.door(6, 0, "N").door(7, 0, "N").door(2, 5, "S").door(6, 5, "S").door(10, 5, "S")
    f.row("h", 1, 9, 2, 10).row("h", 7, 9, 8, 10).row("h", 11, 9, 12, 10)
    f.fd("X", "s", (1, 1)).fd("o", "s", (2, 1)).fd("B", "s", (11, 1)).fd("C", "s", (12, 1)).fd("x", "n", (12, 4))
    style = make_style(wall="dark_oak_planks", corner="dark_oak_log", stripe="dark_oak_planks", glass="glass_pane",
                       inner="spruce_planks", door="dark_oak_door", wood="dark_oak", roof="dark_oak_planks",
                       step="dark_oak_stairs", floors={"bodega": "coarse_dirt"},
                       techo="dos_aguas", **teja(), **RURAL)
    return Spec(b, style, [0], {"B": "edificio/granja", "C": "edificio/granja", "X": "edificio/ferreteria"}, 0,
                post=base_piedra("cobblestone"))


def herreria():
    b = plan("pueblo_herreria", "Herrería", 12, 10)
    f = b.floor("Planta única")
    f.room(1, 1, 10, 5, "Taller", "bodega").room(1, 6, 6, 8, "Bodega", "bodega").room(7, 6, 10, 8, "Baño", "servicio")
    f.door(4, 0, "N").door(5, 0, "N").door(3, 5, "S").door(8, 5, "S")
    f.fd("X", "s", (1, 1), (2, 1)).fd("O", "s", (9, 1)).fd("o", "s", (10, 1)).fd("e", "e", (1, 4)).fd("M", "w", (10, 3))
    f.fd("B", "n", (1, 8), (2, 8)).fd("E", "n", (4, 8), (5, 8)).f("w", (10, 8)).f("l", (8, 8))
    style = make_style(wall="stone_bricks", corner="polished_blackstone_bricks", stripe="cobblestone", glass="glass_pane",
                       inner="stone_bricks", door="spruce_door", wood="spruce", roof="stone_bricks", step="stone_brick_stairs",
                       floors={"bodega": "gravel", "servicio": "smooth_stone"},
                       techo="una_caida", **teja(), **RURAL)
    return Spec(b, style, [0], {"B": "edificio/ferreteria", "E": "edificio/ferreteria", "X": "edificio/ferreteria",
                                "O": "edificio/ferreteria", "o": "edificio/ferreteria", "e": "edificio/ferreteria"}, 0)


# ---------------------------------------------------------------------------------------------- negocios

def _local(key, title, wall, corner, stripe, floor, techo_color, mostrador_loot, extra=None, W=12, D=10, zocalo=None):
    """Local chico: tienda adelante (mostrador, estantes, caja), bodega y baño atrás."""
    b = plan(key, title, W, D)
    f = b.floor("Planta única")
    mid = D // 2 + 1
    f.room(1, 1, W - 2, mid, "Local", "publico").room(1, mid + 1, W - 5, D - 2, "Bodega", "bodega")
    f.room(W - 4, mid + 1, W - 2, D - 2, "Baño", "servicio")
    f.door(W // 2 - 1, 0, "N").door(2, mid, "S").door(W - 3, mid, "S")
    f.row("M", 3, 3, W - 5, 3).f("K", (W - 4, 3)).fd("E", "e", (1, 1), (1, 2)).fd("E", "w", (W - 2, 1), (W - 2, 2))
    f.fd("B", "n", (1, D - 2), (2, D - 2)).fd("f", "e", (W - 6, mid + 1))
    f.f("w", (W - 2, D - 2)).f("l", (W - 4, D - 2))
    if extra:
        extra(f, W, D, mid)
    style = make_style(wall=wall, corner=corner, stripe=stripe, glass="glass_pane", inner="white_terracotta", door="oak_door",
                       wood="oak", roof=wall, step="stone_stairs", floors={"publico": floor, "bodega": "smooth_stone",
                                                                            "servicio": "white_concrete"},
                       techo="dos_aguas" if techo_color == "teja" else "una_caida",
                       **(teja() if techo_color == "teja" else lamina(techo_color)), **RURAL)
    return Spec(b, style, [0], {"E": mostrador_loot, "B": "casa/bodega", "f": "edificio/supermercado_refri", "M": mostrador_loot}, 0,
                post=base_piedra(zocalo) if zocalo else None)


def tortilleria():
    def extra(f, W, D, mid):
        f.fd("k", "s", (4, 1), (5, 1)).fd("X", "s", (7, 1))
    return _local("pueblo_tortilleria", "Tortillería", "white_concrete", "white_concrete", "green_terracotta", "terracotta",
                  "teja", "edificio/supermercado", extra, zocalo="green_terracotta")


def carniceria():
    def extra(f, W, D, mid):
        f.fd("f", "s", (4, 1), (5, 1), (6, 1)).fd("m", "s", (8, 1))
    return _local("pueblo_carniceria", "Carnicería", "white_concrete", "white_concrete", "red_concrete", "white_concrete",
                  "teja", "edificio/supermercado_refri", extra, zocalo="red_terracotta")


def miscelanea():
    def extra(f, W, D, mid):
        f.row("E", 4, 1, 7, 1)
    return _local("pueblo_miscelanea", "Miscelánea", "yellow_terracotta", "white_concrete", "blue_terracotta", "terracotta",
                  "azul", "edificio/supermercado", extra, zocalo="blue_terracotta")


def cantina():
    b = plan("pueblo_cantina", "Cantina", 14, 12)
    f = b.floor("Planta única")
    f.room(1, 1, 12, 6, "Salón", "publico").room(1, 7, 6, 10, "Bodega", "bodega").room(7, 7, 9, 10, "Baño", "servicio")
    f.room(10, 7, 12, 10, "Cocina", "servicio")
    f.door(6, 0, "N").door(7, 0, "N").door(3, 6, "S").door(8, 6, "S").door(11, 6, "S")
    f.row("M", 2, 5, 7, 5).f("K", (8, 5)).fd("E", "s", (2, 6), (3, 6)).fd("u", "e", (1, 2))
    f.f("m", (10, 2), (10, 4)).fd("s", "w", (11, 2), (11, 4)).fd("s", "e", (9, 2), (9, 4))
    f.fd("B", "n", (1, 10), (2, 10), (3, 10)).f("w", (9, 10)).f("l", (7, 10)).fd("k", "w", (12, 8)).fd("f", "w", (12, 10))
    style = colonial(corner="dark_oak_log", floors={"publico": "dark_oak_planks", "bodega": "spruce_planks",
                                                    "servicio": "terracotta"})
    return Spec(b, style, [0], {"E": "edificio/bar", "M": "edificio/bar", "B": "casa/bodega", "f": "edificio/supermercado_refri"}, 0,
                post=base_piedra("stone_bricks", 2))


# ---------------------------------------------------------------------------------------------- servicios

def presidencia():
    b = plan("pueblo_presidencia", "Presidencia municipal", 14, 12)
    f = b.floor("Planta baja")
    f.room(1, 1, 12, 4, "Recepción", "publico").room(1, 5, 6, 10, "Oficina del presidente", "oficina")
    f.room(7, 5, 9, 10, "Archivo", "bodega").room(10, 5, 12, 10, "Baño", "servicio")
    f.door(4, 0, "N").door(5, 0, "N").door(3, 4, "S").door(8, 4, "S").door(11, 4, "S")
    f.stair(8, 2, 12, 3)
    f.row("Q", 2, 2, 3, 2).row("M", 5, 3, 6, 3)
    f.fd("D", "s", (3, 7)).fd("s", "n", (3, 8)).fd("C", "w", (6, 10)).fd("L", "e", (1, 9), (1, 10))
    f.fd("E", "e", (7, 6), (7, 7), (7, 8)).fd("B", "w", (9, 10)).f("w", (12, 10)).f("l", (10, 10))
    f = b.floor("Piso 1: cabildo y balcón")
    f.room(1, 1, 6, 2, "Balcón", "exterior").room(1, 3, 6, 4, "Archivo alto", "bodega").room(7, 1, 12, 4, "", "pasillo")
    f.room(1, 5, 12, 10, "Sala de cabildo", "oficina")
    f.door(6, 1, "E").door(6, 3, "E").door(10, 4, "S")
    f.stair(8, 2, 12, 3)
    f.fd("E", "s", (1, 3), (2, 3), (3, 3), (4, 3)).row("m", 3, 7, 10, 7)
    f.fd("s", "s", (3, 6), (5, 6), (7, 6), (9, 6)).fd("s", "n", (4, 8), (6, 8), (8, 8), (10, 8))
    f.fd("D", "n", (6, 10)).fd("s", "s", (6, 9)).fd("L", "e", (1, 9), (1, 10)).fd("C", "w", (12, 10))
    style = colonial(wall="smooth_sandstone", corner="cut_sandstone", inner="white_concrete",
                     floors={"publico": "polished_andesite", "oficina": "dark_oak_planks", "bodega": "smooth_stone",
                             "servicio": "white_concrete", "pasillo": "polished_andesite", "exterior": "terracotta"},
                     stair="dark_oak_stairs")
    return Spec(b, style, [0, 1], {"C": "casa/oficina", "E": "casa/oficina", "B": "casa/oficina", "L": "casa/libros"}, 0,
                post=junta(base_piedra("stone_bricks"), macetas(FH + 1, (2, 4)), post_bandera))


def escuelita():
    b = plan("pueblo_escuelita", "Escuelita rural", 14, 12)
    f = b.floor("Planta única")
    f.room(1, 1, 12, 7, "Salón", "publico").room(1, 8, 6, 10, "Dirección", "oficina").room(7, 8, 12, 10, "Baños", "servicio")
    f.door(6, 0, "N").door(3, 7, "S").door(9, 7, "S")
    f.row("y", 4, 1, 9, 1).fd("D", "s", (2, 2))
    for z in (4, 6):
        f.fd("p", "n", (3, z), (5, z), (8, z), (10, z))
    f.fd("D", "s", (3, 9)).fd("C", "n", (1, 10)).fd("L", "w", (6, 9))
    f.f("w", (8, 10), (10, 10)).f("l", (12, 9))
    style = make_style(wall="white_concrete", corner="white_concrete", stripe="green_terracotta", glass="glass_pane",
                       inner="white_concrete", door="oak_door", wood="oak", roof="white_concrete", step="stone_stairs",
                       floors={"publico": "oak_planks", "oficina": "oak_planks", "servicio": "white_concrete"},
                       techo="dos_aguas", **teja(), **RURAL)
    return Spec(b, style, [0], {"C": "edificio/escuela", "L": "casa/libros", "D": "edificio/escuela"}, 0,
                post=base_piedra("green_terracotta"))


def centro_salud():
    b = plan("pueblo_centro_salud", "Centro de salud rural", 14, 12)
    f = b.floor("Planta única")
    f.room(1, 1, 12, 4, "Sala de espera", "publico").room(1, 5, 6, 10, "Consultorio", "clinico")
    f.room(7, 5, 9, 10, "Farmacia", "clinico").room(10, 5, 12, 10, "Baño", "servicio")
    f.door(6, 0, "N").door(3, 4, "S").door(8, 4, "S").door(11, 4, "S")
    f.row("Q", 2, 2, 5, 2).row("Q", 8, 2, 11, 2)
    f.fd("D", "e", (2, 6)).fd("s", "w", (3, 6)).f("b", (1, 9), (2, 9)).fd("E", "w", (6, 9), (6, 10))
    f.fd("E", "e", (7, 6), (7, 7), (7, 8)).fd("M", "w", (9, 6)).f("w", (12, 10)).f("l", (10, 10))
    style = make_style(wall="white_concrete", corner="light_blue_concrete", stripe="light_blue_concrete", glass="glass_pane",
                       inner="white_concrete", door="birch_door", wood="birch", roof="white_concrete", step="quartz_stairs",
                       floors={"publico": "white_concrete", "clinico": "white_concrete", "servicio": "white_concrete"},
                       techo="dos_aguas", **teja(), **RURAL)
    return Spec(b, style, [0], {"E": "edificio/hospital_farmacia", "M": "edificio/hospital_farmacia", "D": "casa/consultorio"}, 0,
                post=post_cruz)


# ---------------------------------------------------------------------------------------------- mercado (2 chunks)

def mercado():
    b = plan("pueblo_mercado", "Mercado de pueblo", 28, 14)
    f = b.floor("Planta única")
    f.room(1, 1, 26, 9, "Nave", "publico").room(1, 10, 8, 12, "Bodega", "bodega").room(9, 10, 12, 12, "Baños", "servicio")
    f.room(13, 10, 26, 12, "Fondita", "servicio")
    f.door(13, 0, "N").door(14, 0, "N").door(0, 5, "W").door(27, 5, "E").door(4, 9, "S").door(10, 9, "S").door(19, 9, "S")
    for x0 in (2, 8, 16, 22):          # puestos: mostrador en U con caja
        f.row("M", x0, 3, x0 + 3, 3).fd("E", "s", (x0, 1), (x0 + 3, 1)).f("K", (x0 + 1, 2))
        f.row("M", x0, 7, x0 + 3, 7).fd("E", "n", (x0 + 1, 8), (x0 + 2, 8))
    f.fd("B", "n", (1, 12), (2, 12), (3, 12), (5, 12)).f("w", (9, 12), (11, 12)).f("l", (12, 11))
    f.fd("k", "n", (25, 12)).fd("f", "n", (26, 12)).f("m", (16, 11), (20, 11)).fd("s", "e", (15, 11), (19, 11))
    style = make_style(wall="bricks", corner="stone_bricks", stripe="orange_terracotta", glass="glass_pane", inner="white_terracotta",
                       door="spruce_door", wood="spruce", roof="bricks", step="brick_stairs",
                       floors={"publico": "polished_andesite", "bodega": "smooth_stone", "servicio": "terracotta"},
                       techo="dos_aguas", **teja(), **RURAL)
    return Spec(b, style, [0], {"E": "edificio/supermercado", "M": "edificio/supermercado", "B": "edificio/supermercado",
                                "f": "edificio/supermercado_refri"}, 0)


# ---------------------------------------------------------------------------------------------- detalles

def post_bandera(bd):
    """Asta con bandera tricolor genérica (verde, blanco, rojo; sin escudo) en la esquina del frente."""
    from lcgen import st
    g = bd.g
    top = bd.roof_y + 1
    for y in range(top, top + 5):
        g.set(1, y, 0, st("iron_bars"))
    for i, c in enumerate(("green_wool", "white_wool", "red_wool")):
        g.set(2 + i, top + 4, 0, st(c))
        g.set(2 + i, top + 3, 0, st(c))


def post_cruz(bd):
    """Cruz roja sobre la entrada."""
    from lcgen import st
    g = bd.g
    cx = bd.s.W // 2
    y0 = bd.roof_y + 1
    for dy in range(3):
        g.set(cx, y0 + dy, 0, st("red_concrete"))
    g.set(cx - 1, y0 + 1, 0, st("red_concrete"))
    g.set(cx + 1, y0 + 1, 0, st("red_concrete"))


ALL = (adobe_corral, dos_aguas, una_caida, casa_cura, troje, caballeriza, herreria, tortilleria, carniceria, miscelanea,
       cantina, presidencia, escuelita, centro_salud, mercado)


def specs():
    out = []
    for fn in ALL:
        sp = fn()
        sp.style["sidewalk"] = "grass_block"
        sp.style["curb"] = "dirt_path"
        out.append(sp)
    return out

"""Todos los edificios de ImCraft para Lost Cities.

Uso:  python3 tools/edificios.py         -> genera partes, edificios, multiedificios, condiciones y estilos de ciudad
Las vistas previas se generan con tools/lcpreview.py.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import planos  # noqa: E402
import lcgen  # noqa: E402
from lcgen import make_style, Spec, st  # noqa: E402

B = planos.Building


# ====================================================================== planos propios (comisaría, hospital chico)

def plan_policia():
    b = B("policia", "Estación de policía", 1, 1, "Poco común", "Cuarzo liso con franjas azules",
          "Recepción, celdas, oficinas; sótano con armería y evidencias.", "")
    f = b.floor("Sótano: armería y evidencias")
    f.room(1, 1, 6, 14, "Archivo", "bodega").room(7, 1, 14, 7, "Armería", "especial").room(7, 8, 14, 14, "Evidencias", "bodega")
    f.door(6, 10, "E").door(10, 7, "S").door(6, 4, "E")
    f.stair(1, 1, 2, 2)
    f.row("A", 14, 1, 14, 6).row("R", 8, 1, 12, 1).f("X", (13, 1)).f("C", (8, 6))
    f.row("B", 13, 9, 13, 13).row("B", 8, 13, 11, 13).row("E", 8, 9, 10, 9)
    f.row("L", 1, 6, 1, 13).row("E", 4, 13, 5, 13).f("D", (4, 8)).f("s", (4, 9))
    f = b.floor("Planta baja: recepción y celdas")
    f.room(1, 1, 14, 6, "Recepción", "publico").room(1, 7, 4, 10, "Celda 1", "dormir").room(1, 11, 4, 14, "Celda 2", "dormir")
    f.room(5, 7, 9, 14, "Pasillo", "pasillo").room(10, 7, 14, 14, "Oficina", "oficina")
    f.door(7, 0, "N").door(8, 0, "N").door(7, 6, "S").door(9, 11, "E")
    f.fd("M", "n", (5, 4), (6, 4), (8, 4), (9, 4), (10, 4)).fd("K", "n", (7, 4))
    f.fd("s", "n", (6, 5), (9, 5))
    f.fd("S", "w", (14, 2), (14, 3), (14, 4)).f("P", (14, 1), (4, 1), (11, 1))
    f.row("i", 4, 7, 4, 10).row("i", 4, 11, 4, 14).gap((4, 8), (4, 12))
    f.f("b", (1, 9), (2, 9)).f("w", (1, 7)).f("b", (1, 13), (2, 13)).f("w", (1, 11))
    f.stair(12, 8, 13, 13)
    f.fd("D", "e", (10, 8)).fd("s", "w", (11, 8)).fd("D", "e", (10, 10)).fd("s", "w", (11, 10))
    f.row("d", 14, 8, 14, 9).f("C", (14, 14)).f("E", (10, 14))
    f = b.floor("Primer piso: oficinas y comedor")
    f.room(1, 1, 6, 6, "Capitán", "oficina").room(7, 1, 14, 7, "Oficinas", "oficina")
    f.room(1, 7, 11, 14, "Comedor", "servicio").room(12, 8, 14, 14, "", "pasillo")
    f.room(1, 1, 6, 6, "Capitán", "oficina")
    f.door(6, 4, "E").door(11, 10, "E").door(12, 7, "N")
    f.stair(12, 8, 13, 13)
    f.fd("D", "s", (3, 3)).fd("s", "n", (3, 4)).f("L", (1, 1), (1, 2)).f("C", (5, 1)).f("P", (1, 5))
    for x in (8, 11):
        f.fd("D", "s", (x, 2), (x + 1, 2)).fd("s", "n", (x, 3))
        f.fd("D", "s", (x, 5), (x + 1, 5)).fd("s", "n", (x, 6))
    f.row("d", 14, 1, 14, 3)
    f.row("m", 4, 10, 6, 10).f("s", (4, 9), (6, 9), (4, 11), (6, 11))
    f.row("k", 1, 8, 1, 8).f("f", (1, 9)).f("T", (10, 13)).row("S", 7, 13, 9, 13).f("w", (1, 14))
    f = b.floor("Azotea")
    f.room(1, 1, 14, 14, "Azotea", "exterior")
    f.f("G", (3, 3)).f("B", (12, 12), (12, 11))
    return b


def plan_carcel():
    b = B("carcel", "Cárcel", 2, 2, "Muy rara", "Hormigón gris, rejas y patio", "Bloque de celdas en dos pisos.", "")
    f = b.floor("Planta baja (el segundo piso de celdas es igual)")
    f.room(1, 1, 30, 3, "Control y entrada", "oficina")
    f.room(1, 4, 2, 9, "", "pasillo").room(1, 17, 2, 22, "", "pasillo")
    for i, x in enumerate(range(3, 21, 3)):
        f.room(x, 4, x + 2, 8, f"C{i + 1}", "dormir").room(x, 18, x + 2, 22, f"C{i + 7}", "dormir")
        f.f("i", (x + 1, 9)).gap((x, 9)).f("b", (x, 6), (x, 7)).f("w", (x + 1, 4))
        f.f("i", (x + 1, 17)).gap((x, 17)).f("b", (x, 20), (x, 21)).f("w", (x + 1, 22))
    f.room(1, 10, 20, 16, "Pasillo de celdas", "pasillo")
    f.room(21, 4, 30, 12, "Armería", "especial").room(21, 13, 30, 22, "Enfermería", "clinico")
    f.room(1, 23, 15, 30, "Comedor", "publico").room(16, 23, 30, 30, "Patio", "exterior")
    f.door(15, 0, "N").door(16, 0, "N").door(1, 3, "S").door(25, 3, "S").door(20, 14, "E").door(1, 22, "S").door(15, 26, "E")
    f.fd("M", "n", *[(x, 2) for x in range(4, 13)]).fd("D", "s", (20, 2), (21, 2)).fd("s", "n", (20, 3), (21, 3))
    f.row("A", 30, 5, 30, 11).row("R", 22, 5, 27, 5).row("d", 22, 11, 27, 11)
    f.f("b", (23, 15), (24, 15)).f("b", (23, 19), (24, 19)).row("E", 30, 14, 30, 21).f("l", (21, 22))
    for z in (25, 28):
        f.row("m", 3, z, 11, z)
        f.row("s", 3, z + 1, 11, z + 1)
    f.row("k", 1, 30, 4, 30).f("f", (5, 30)).f("x", (20, 28), (24, 25), (28, 29), (21, 28))
    f.stair(18, 11, 19, 15)
    return b


def plan_hospital_chico():
    b = B("hospital_chico", "Hospital chico", 1, 1, "Poco común", "Hormigón blanco, franja verde agua y cruz roja",
          "Urgencias y farmacia, habitaciones, quirófano.", "")
    f = b.floor("Planta baja: urgencias y farmacia")
    f.room(1, 1, 14, 7, "Urgencias y espera", "publico").room(1, 8, 7, 14, "Farmacia", "especial")
    f.room(8, 8, 14, 14, "Consultorio", "clinico")
    f.door(6, 0, "N").door(7, 0, "N").door(8, 0, "N").door(9, 0, "N").door(4, 7, "S").door(10, 7, "S")
    f.fd("M", "n", (4, 4), (5, 4), (6, 4), (8, 4), (9, 4)).fd("K", "n", (7, 4)).fd("s", "n", (5, 5), (8, 5))
    f.fd("S", "e", (1, 2), (1, 3), (1, 4), (1, 5)).f("P", (1, 1), (14, 6))
    f.stair(13, 1, 14, 6)
    f.row("E", 1, 10, 1, 13).row("E", 4, 10, 4, 13).row("E", 3, 14, 6, 14).f("C", (6, 9))
    f.f("b", (13, 10), (14, 10)).f("b", (13, 13), (14, 13)).f("l", (8, 14)).fd("D", "w", (10, 9)).f("s", (9, 9))
    f = b.floor("Piso 1: habitaciones")
    for i, z in enumerate((1, 6)):
        f.room(1, z, 6, z + 4, f"Cuarto {i + 1}", "dormir")
    f.room(1, 11, 6, 14, "Baños", "servicio").room(7, 1, 12, 14, "", "pasillo").room(13, 7, 14, 14, "Enfermería", "clinico")
    f.room(13, 1, 14, 6, "", "pasillo")
    f.door(6, 3, "E").door(6, 8, "E").door(6, 12, "E").door(13, 9, "W")
    f.stair(13, 1, 14, 6)
    for z in (2, 7):
        f.f("b", (1, z), (2, z)).f("b", (1, z + 2), (2, z + 2)).f("B", (5, z))
    f.f("w", (1, 12), (1, 14)).f("l", (4, 14), (5, 14))
    f.row("M", 8, 6, 11, 6).f("s", (9, 7), (10, 7)).row("d", 8, 14, 11, 14).f("P", (12, 1))
    f.row("E", 14, 8, 14, 13).f("C", (14, 14))
    f = b.floor("Piso 2: quirófano")
    f.room(1, 1, 8, 9, "Quirófano", "especial").room(1, 10, 8, 14, "Esterilización", "clinico")
    f.room(9, 1, 14, 14, "", "pasillo")
    f.door(8, 5, "E").door(8, 12, "E").door(4, 9, "S")
    f.stair(13, 1, 14, 6)
    f.row("m", 4, 4, 4, 6).row("E", 1, 1, 6, 1).f("l", (8, 1)).f("G", (1, 8))
    f.row("B", 1, 13, 5, 13).row("E", 1, 10, 1, 12).row("d", 10, 14, 13, 14).f("C", (14, 9))
    f.fd("D", "w", (12, 10)).fd("s", "e", (11, 10))
    f = b.floor("Azotea")
    f.room(1, 1, 14, 14, "Azotea", "exterior")
    f.f("G", (2, 2), (3, 2)).f("B", (12, 13))
    return b


# ====================================================================== retoques a los planos existentes

def tweak(b):
    k = b.key
    if k == "escuela":
        # el gimnasio va bajo techo
        for fl in b.floors:
            fl.rooms = [(r[0], r[1], r[2], r[3], r[4], "servicio" if r[4] == "Gimnasio" else r[5]) for r in fl.rooms]
            fl.stairs = [(15, 2, 16, 6)]
    if k == "motel":
        fl = b.floors[0]
        fl.stairs = [(1, 9, 2, 14)]
        fl.door(6, 12, "E")
        fl.furn = [it for it in fl.furn if not (it[0] in (1, 2) and 9 <= it[1] <= 14)]
        fl.furn.append((1, 7, "u"))
    if k == "bomberos":
        for fl in b.floors:
            fl.stairs = [(28, 2, 29, 7)]
            fl.furn = [it for it in fl.furn if not (it[0] in (28, 29) and 2 <= it[1] <= 7)]
    if k == "libreria":
        for fl in b.floors:
            fl.stairs = [(12, 10, 13, 14)]
    if k == "hospital_grande":
        f3 = b.floors[2]
        f3.rooms = [(1, 1, 14, 14, "Quirófano 1", "especial"), (17, 1, 30, 12, "Quirófano 2", "especial"),
                    (17, 13, 30, 16, "", "pasillo"), (1, 17, 14, 30, "UCI", "clinico"),
                    (17, 17, 30, 30, "Dirección", "oficina"), (15, 1, 16, 30, "", "pasillo")]
        f3.doors = [(14, 7, "E"), (17, 7, "W"), (14, 23, "E"), (17, 23, "W"), (20, 12, "S"), (20, 16, "S")]
        for fl in b.floors[:3]:
            fl.stairs = [(23, 15, 28, 16)]
            fl.furn = [it for it in fl.furn if not (23 <= it[0] <= 28 and 15 <= it[1] <= 16)]
    return b


# ====================================================================== estilos y especificaciones

def specs():
    P = {b.key: tweak(b) for b in planos.edificios()}
    P["policia"] = plan_policia()
    P["hospital_chico"] = plan_hospital_chico()
    P["carcel"] = plan_carcel()
    out = []

    def add(key, style, stories, loot, factor, **kw):
        out.append(Spec(P[key], style, stories, loot, factor, **kw))

    add("policia", make_style(wall="smooth_quartz", corner="quartz_pillar", stripe="blue_concrete", glass="light_gray_stained_glass",
                              inner="white_concrete", door="dark_oak_door", wood="dark_oak", kcolor="blue", sofa="blue",
                              step="quartz_stairs", stair="quartz_stairs",
                              floors={"publico": "white_concrete", "oficina": "polished_andesite", "dormir": "gray_concrete",
                                      "pasillo": "polished_andesite", "servicio": "light_gray_concrete"}),
        [1, 2], {"A": "edificio/policia_armeria", "R": "edificio/policia_armeria", "C": "edificio/policia",
                 "E": "edificio/policia", "d": "edificio/policia_locker", "B": "edificio/policia", "f": "casa/cocina"},
        0.06, cellar=0, roof=3, post=post_policia)
    add("hospital_chico", make_style(wall="white_concrete", corner="quartz_pillar", stripe="cyan_concrete",
                                     glass="light_blue_stained_glass", inner="smooth_quartz", door="birch_door", wood="birch",
                                     kcolor="white", sofa="cyan", step="quartz_stairs", stair="quartz_stairs",
                                     floors={"publico": "light_gray_concrete", "especial": "white_concrete",
                                             "dormir": "smooth_quartz", "pasillo": "light_gray_concrete"}),
        [0, 1, 2], {"E": "edificio/hospital_farmacia", "C": "edificio/hospital", "d": "edificio/hospital_locker",
                    "B": "edificio/hospital_quirofano"},
        0.05, roof=3, post=post_hospital)
    add("libreria", make_style(wall="bricks", corner="stone_bricks", stripe="green_concrete", glass="glass", inner="birch_planks",
                               door="spruce_door", wood="spruce", kcolor="green", sofa="green", step="brick_stairs", stair="spruce_stairs",
                               floors={"publico": "spruce_planks", "bodega": "oak_planks", "especial": "dark_oak_planks",
                                       "oficina": "spruce_planks", "pasillo": "spruce_planks"}),
        [0, 1], {"E": "casa/biblioteca", "C": "casa/biblioteca", "B": "casa/bodega"}, 0.05)
    add("videoclub", make_style(wall="black_concrete", corner="gray_concrete", stripe="purple_concrete", glass="gray_stained_glass",
                                inner="light_gray_concrete", door="dark_oak_door", wood="dark_oak", kcolor="black", sofa="red",
                                step="blackstone_stairs", floors={"publico": "gray_concrete", "especial": "red_concrete",
                                                                   "bodega": "polished_andesite", "servicio": "white_concrete"}),
        [0], {"c": "casa/sala", "B": "casa/bodega", "C": "casa/sala", "T": "casa/sala"}, 0.05)
    add("hospital_grande", make_style(wall="white_concrete", corner="light_gray_concrete", stripe="cyan_concrete",
                                      glass="light_blue_stained_glass", inner="smooth_quartz", door="birch_door", wood="birch",
                                      kcolor="white", sofa="cyan", step="quartz_stairs", stair="quartz_stairs",
                                      floors={"publico": "light_gray_concrete", "pasillo": "light_gray_concrete",
                                              "dormir": "smooth_quartz", "especial": "white_concrete", "exterior": "gray_concrete"}),
        [0, 1, 1, 2], {"E": "edificio/hospital_farmacia", "C": "edificio/hospital", "B": "edificio/hospital",
                       "d": "edificio/hospital_locker", "f": "casa/cocina"},
        0.04, roof=3, covered=("Entrada de ambulancias",), post=post_hospital)
    add("bomberos", make_style(wall="bricks", corner="red_nether_bricks", stripe="yellow_concrete", glass="glass",
                               inner="white_concrete", door="spruce_door", wood="spruce", kcolor="red", sofa="red", bed="red",
                               step="brick_stairs", stair="spruce_stairs",
                               floors={"bodega": "gray_concrete", "dormir": "spruce_planks", "publico": "white_concrete",
                                       "especial": "light_gray_concrete"}),
        [0, 1], {"C": "casa/oficina", "A": "casa/cochera", "d": "casa/lavanderia", "B": "casa/bodega", "f": "casa/cocina",
                 "e": "casa/cochera", "T": "casa/sala"}, 0.05)
    add("gasolinera", make_style(wall="white_concrete", corner="red_concrete", stripe="red_concrete", glass="glass",
                                 inner="white_concrete", door="birch_door", wood="birch", kcolor="red",
                                 floors={"publico": "white_concrete", "bodega": "gray_concrete", "exterior": "gray_concrete"}),
        [0], {"E": "casa/cocina", "f": "casa/cocina", "B": "casa/cochera", "C": "casa/cochera"}, 0.06,
        covered=("Bombas (techado)",))
    add("supermercado", make_style(wall="smooth_sandstone", corner="cut_sandstone", stripe="orange_concrete", glass="glass",
                                   inner="white_concrete", door="birch_door", wood="birch", kcolor="orange", step="sandstone_stairs",
                                   floors={"publico": "white_concrete", "clinico": "light_blue_concrete", "especial": "red_terracotta",
                                           "bodega": "gray_concrete", "exterior": "gray_concrete"}),
        [0], {"E": "casa/cocina", "f": "casa/cocina", "B": "casa/bodega", "C": "casa/cocina"}, 0.05)
    add("ferreteria", make_style(wall="stone_bricks", corner="chiseled_stone_bricks", stripe="yellow_concrete", glass="glass",
                                 inner="spruce_planks", door="spruce_door", wood="spruce", kcolor="gray",
                                 floors={"publico": "polished_andesite", "bodega": "spruce_planks", "exterior": "gravel"}),
        [0], {"E": "casa/cochera", "B": "casa/bodega", "C": "casa/cochera"}, 0.05, courtyards=("Patio de madera",))
    add("armas", make_style(wall="gray_concrete", corner="black_concrete", stripe="black_concrete", glass="iron_bars",
                            inner="light_gray_concrete", door="dark_oak_door", wood="dark_oak", kcolor="gray", storefront=False,
                            step="blackstone_stairs",
                            floors={"publico": "polished_andesite", "especial": "gray_concrete", "servicio": "smooth_stone"}),
        [0], {"R": "edificio/policia_armeria", "A": "casa/armeria", "B": "edificio/policia_armeria", "C": "casa/armeria"}, 0.015)
    add("escuela", make_style(wall="orange_terracotta", corner="white_concrete", stripe="white_concrete", glass="glass",
                              inner="smooth_sandstone", door="oak_door", wood="oak", kcolor="white", storefront=False,
                              floors={"publico": "oak_planks", "servicio": "smooth_stone", "oficina": "oak_planks",
                                      "pasillo": "polished_andesite", "especial": "white_concrete"}),
        [0, 1], {"C": "casa/biblioteca", "d": "casa/sala", "E": "casa/biblioteca", "f": "casa/cocina"}, 0.04)
    add("iglesia", make_style(wall="polished_diorite", corner="stone_bricks", stripe="chiseled_stone_bricks",
                              glass="yellow_stained_glass", inner="polished_diorite", door="dark_oak_door", wood="dark_oak",
                              storefront=False, step="stone_brick_stairs",
                              floors={"publico": "polished_andesite", "especial": "smooth_quartz", "oficina": "dark_oak_planks"}),
        [0], {"C": "casa/comedor", "B": "casa/bodega"}, 0.05, post=post_iglesia)
    add("bar", make_style(wall="dark_oak_planks", corner="dark_oak_log", stripe="red_concrete", glass="glass", inner="spruce_planks",
                          door="dark_oak_door", wood="dark_oak", kcolor="red", sofa="red", step="dark_oak_stairs",
                          floors={"publico": "dark_oak_planks", "servicio": "white_concrete", "bodega": "spruce_planks"}),
        [0], {"E": "casa/cocina", "f": "casa/cocina", "B": "casa/bodega"}, 0.08)
    add("motel", make_style(wall="smooth_sandstone", corner="cut_sandstone", stripe="light_blue_concrete", glass="glass",
                            inner="white_concrete", door="warped_door", wood="oak", kcolor="light_blue", sofa="blue",
                            bed="light_blue", fence="oak_fence", step="sandstone_stairs",
                            floors={"dormir": "oak_planks", "publico": "white_concrete", "exterior": "smooth_stone"}),
        [0, 0], {"B": "casa/recamara", "C": "casa/oficina", "T": "casa/sala"}, 0.05)
    add("carcel", make_style(wall="gray_concrete", corner="stone_bricks", stripe="black_concrete", glass="iron_bars",
                             inner="light_gray_concrete", door="spruce_door", wood="spruce", kcolor="gray", storefront=False,
                             fence="iron_bars",
                             floors={"dormir": "smooth_stone", "pasillo": "polished_andesite", "oficina": "polished_andesite",
                                     "publico": "light_gray_concrete", "especial": "gray_concrete", "clinico": "white_concrete"}),
        [0, 0], {"A": "edificio/policia_armeria", "R": "edificio/policia_armeria", "d": "edificio/policia_locker",
                 "E": "edificio/hospital", "C": "casa/oficina"}, 0.015, courtyards=("Patio",))
    add("reten", make_style(wall="green_terracotta", corner="spruce_log", stripe="green_concrete", glass="glass",
                            inner="green_terracotta", door="spruce_door", wood="spruce", kcolor="green", storefront=False,
                            fence="spruce_fence", floors={"dormir": "green_concrete", "oficina": "spruce_planks",
                                                           "especial": "gray_concrete", "exterior": "gray_concrete"}),
        [0], {"A": "edificio/policia_armeria", "B": "casa/bodega", "E": "edificio/hospital", "C": "edificio/policia"}, 0.02,
        courtyards=("Camino con barrera",))
    add("granja", make_style(wall="birch_planks", corner="stripped_birch_log", stripe="red_terracotta", glass="glass",
                             inner="birch_planks", door="birch_door", wood="birch", kcolor="white", roof="red_terracotta",
                             fence="oak_fence", storefront=False, step="birch_stairs",
                             floors={"publico": "oak_planks", "servicio": "white_concrete", "dormir": "oak_planks",
                                     "bodega": "spruce_planks"}),
        [0], {"B": "casa/bodega", "f": "casa/cocina", "C": "casa/cochera", "T": "casa/sala"}, 0.04,
        courtyards=("Establo y huerto",))
    return out


# ====================================================================== detalles especiales

def post_policia(bd):
    g = bd.g
    # letrero azul sobre la entrada
    for x in range(5, 11):
        g.set(x, lcgen.FH + 1, 0, st("blue_concrete"))
    g.set(7, lcgen.FH + 1, 0, st("sea_lantern"))
    g.set(8, lcgen.FH + 1, 0, st("sea_lantern"))


def post_hospital(bd):
    """Cruz roja en la fachada norte, sobre la entrada."""
    g = bd.g
    cx = bd.s.W // 2 if bd.s.plan.cw == 1 else 21
    y0 = lcgen.FH + 1
    for dy in range(4):
        g.set(cx - 1, y0 + dy, 0, st("red_concrete"))
        g.set(cx, y0 + dy, 0, st("red_concrete"))
    for dx in (-2, 1):
        g.set(cx + dx, y0 + 1, 0, st("red_concrete"))
        g.set(cx + dx, y0 + 2, 0, st("red_concrete"))


def post_iglesia(bd):
    """Campanario en la esquina del atrio (cabe en la parte de azotea: 6 capas)."""
    g = bd.g
    top = bd.roof_y
    for y in range(top, top + 6):
        for x in range(0, 4):
            for z in range(0, 4):
                edge = x in (0, 3) or z in (0, 3)
                arch = y in (top + 3, top + 4) and edge and (x in (1, 2) or z in (1, 2))
                if y == top or y == top + 5 or (edge and not arch):
                    g.set(x, y, z, st("stone_bricks"))
                else:
                    g.set(x, y, z, None)
    g.set(1, top + 4, 1, st("bell", attachment="ceiling", facing="north"))


# ====================================================================== estilos de ciudad

def citystyles(all_specs):
    singles = [{"factor": s.factor, "value": f"imcraftprof:{s.key}"} for s in all_specs if s.plan.cw == s.plan.ch == 1]
    multis = [{"factor": s.factor, "value": f"imcraftprof:{s.key}"} for s in all_specs if s.plan.cw * s.plan.ch > 1]
    p = os.path.join(os.path.dirname(os.path.abspath(__file__)), "gen_citystyles.py")
    src = open(p).read()
    import re
    src = re.sub(r"OURS = \[.*?\n\]", "OURS = " + json.dumps(singles, indent=4).replace("\n]", ",\n]"), src, flags=re.S)
    src = re.sub(r"OURS_MULTI = \[.*?\]", "OURS_MULTI = " + json.dumps(multis), src, flags=re.S)
    open(p, "w").write(src)


if __name__ == "__main__":
    only = sys.argv[1:]
    all_specs = specs()
    for s in all_specs:
        if only and s.key not in only:
            continue
        bd, g, names = lcgen.generate(s)
        print(f"{s.key}: {len(names)} chunk(s), {len(g.b)} bloques, {len({v for v in g.b.values()})} estados")
        for n in bd.notes:
            print("   ", n)
    if not only:
        citystyles(all_specs)

"""Paquete 2: casas, departamentos y comercios de barrio.

Edificios de 1 chunk: 14 × 13 (x 0..13, z 0..12; el frente con la entrada es z=0).
Edificios de 2×1: 30 × 13.
"""
import planos

B = planos.Building

# ---------------------------------------------------------------- botín de casa por tipo de cuarto
CASA = {
    "f": "casa/cocina", "M": "casa/cocina", "E": "casa/cocina", "E@dormir": "casa/recamara", "E@servicio": "casa/lavanderia",
    "E@bodega": "casa/bodega", "E@oficina": "casa/oficina", "C": "casa/recamara", "C@bodega": "casa/cochera",
    "C@oficina": "casa/oficina", "B": "casa/bodega", "B@dormir": "casa/recamara", "T": "casa/sala", "D": "casa/oficina",
}


def casa_chica():
    b = B("casa_chica", "Casa chica", 1, 1, "Muy común", "Ladrillo o estuco", "Sala, cocina, dos recámaras y baño.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 7, 6, "Sala-comedor", "publico").room(8, 1, 12, 6, "Cocina", "servicio")
    f.room(1, 7, 6, 11, "Recámara", "dormir").room(7, 7, 9, 11, "Baño", "servicio").room(10, 7, 12, 11, "Recámara 2", "dormir")
    f.door(4, 0, "N").door(7, 3, "E").door(3, 6, "S").door(8, 6, "S").door(11, 6, "S")
    f.fd("S", "e", (1, 2), (1, 3), (1, 4)).fd("T", "w", (6, 2)).f("m", (4, 5), (5, 5)).fd("s", "n", (4, 6)).f("P", (6, 1))
    f.fd("f", "w", (12, 1)).fd("k", "w", (12, 2)).fd("M", "w", (12, 3), (12, 4)).fd("E", "s", (9, 1), (10, 1))
    f.f("m", (9, 5)).fd("s", "e", (8, 5))
    f.f("b", (1, 10), (2, 10)).fd("E", "s", (5, 7), (6, 7)).f("C", (6, 11))
    f.f("w", (7, 11)).f("l", (8, 11))
    f.f("b", (11, 10), (12, 10)).f("B", (10, 11))
    return b


def casa_dos_pisos():
    b = B("casa_dos_pisos", "Casa de dos pisos", 1, 1, "Común", "Estuco con franja", "Sala, cocina, estudio y lavandería; arriba 3 recámaras.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 7, 7, "Sala", "publico").room(8, 1, 12, 7, "Cocina-comedor", "servicio")
    f.room(1, 8, 4, 11, "Baño", "servicio").room(5, 8, 8, 11, "Lavandería", "servicio").room(9, 8, 12, 11, "Estudio", "oficina")
    f.door(4, 0, "N").door(5, 0, "N").door(7, 3, "E").door(2, 7, "S").door(6, 7, "S").door(10, 7, "S")
    f.stair(2, 5, 6, 6)
    f.fd("S", "e", (1, 2), (1, 3)).fd("T", "s", (4, 1)).f("P", (7, 1))
    f.fd("f", "w", (12, 1)).fd("k", "w", (12, 2)).fd("M", "w", (12, 3), (12, 4)).fd("E", "s", (8, 1), (9, 1))
    f.row("m", 9, 6, 10, 6).fd("s", "n", (9, 7)).fd("s", "s", (10, 5))
    f.f("w", (1, 11)).f("l", (3, 11)).fd("E", "n", (5, 11), (6, 11), (7, 11)).f("B", (8, 9))
    f.fd("D", "w", (12, 9)).fd("s", "e", (11, 9)).f("L", (12, 11), (11, 11))
    f = b.floor("Piso 1: recámaras")
    f.room(1, 1, 6, 4, "Recámara principal", "dormir").room(7, 1, 12, 4, "Recámara 2", "dormir")
    f.room(1, 5, 12, 6, "", "pasillo")
    f.room(1, 7, 6, 11, "Recámara 3", "dormir").room(7, 7, 9, 11, "Baño", "servicio").room(10, 7, 12, 11, "Clóset", "bodega")
    f.door(3, 4, "S").door(9, 4, "S").door(3, 7, "N").door(8, 7, "N").door(11, 7, "N")
    f.stair(2, 5, 6, 6)
    f.f("b", (1, 2), (2, 2)).fd("T", "w", (6, 2)).fd("E", "s", (4, 1), (5, 1))
    f.f("b", (11, 2), (12, 2)).f("C", (7, 1))
    f.f("b", (1, 10), (2, 10)).f("C", (6, 11)).fd("S", "n", (4, 11))
    f.f("w", (7, 11)).f("l", (8, 11)).row("B", 10, 11, 12, 11).fd("E", "e", (10, 8))
    return b


def casa_cochera():
    b = B("casa_cochera", "Casa con cochera", 1, 1, "Común", "Ladrillo con portón", "Cochera con taller, sala, cocina, recámara y baño.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 5, 11, "Cochera", "bodega").room(6, 1, 12, 5, "Sala", "publico")
    f.room(6, 6, 12, 8, "Cocina", "servicio").room(6, 9, 10, 11, "Recámara", "dormir").room(11, 9, 12, 11, "Baño", "servicio")
    f.door(2, 0, "N").door(3, 0, "N").door(4, 0, "N").door(9, 0, "N")
    f.door(5, 3, "E").door(9, 5, "S").door(7, 8, "S").door(11, 8, "S")
    f.f("V", *[(x, z) for x in range(2, 5) for z in range(3, 9)])
    f.fd("X", "e", (1, 10)).fd("E", "e", (1, 8), (1, 9)).f("B", (5, 11), (4, 11))
    f.fd("S", "w", (12, 2), (12, 3)).fd("T", "s", (8, 1)).f("m", (8, 3)).f("P", (12, 1))
    f.fd("k", "w", (12, 6)).fd("f", "w", (12, 7)).fd("M", "e", (6, 7)).f("m", (9, 7))
    f.f("b", (6, 11), (7, 11)).f("C", (10, 9))
    f.f("w", (12, 11)).f("l", (11, 11))
    return b


def departamentos():
    b = B("departamentos", "Edificio de departamentos", 1, 1, "Común", "Concreto con balcones", "Cuatro pisos, dos departamentos por piso.", "")
    f = b.floor("Cada piso: dos departamentos")
    f.room(1, 1, 4, 6, "Depto A: sala-cocina", "servicio").room(1, 7, 4, 11, "Depto A: recámara", "dormir")
    f.room(5, 1, 8, 11, "", "pasillo")
    f.room(9, 1, 12, 6, "Depto B: sala-cocina", "servicio").room(9, 7, 12, 11, "Depto B: recámara", "dormir")
    f.door(6, 0, "N").door(7, 0, "N").door(4, 3, "E").door(8, 3, "E").door(2, 6, "S").door(10, 6, "S")
    f.stair(5, 4, 6, 9)
    for (x0, x1, front) in ((1, 4, "e"), (9, 12, "w")):
        kx = x0 if x0 == 1 else x1
        f.fd("k", front, (kx, 1)).fd("f", front, (kx, 2)).f("m", (x0 + 1 if x0 == 1 else x1 - 1, 4))
        f.fd("S", front, (kx, 5)).f("b", (x0, 10), (x0 + 1, 10)).f("C", (x1 if x0 == 1 else x0, 11)).f("l", (x1 if x0 == 1 else x0, 7))
        f.fd("T", "n", (x0 + 1, 11))
    f.f("P", (8, 1))
    f = b.floor("Azotea")
    f.room(1, 1, 12, 11, "Azotea", "exterior")
    f.f("B", (2, 2)).f("G", (11, 10))
    return b


def vecindad():
    b = B("vecindad", "Vecindad", 2, 1, "Común", "Cuartos alrededor de un patio", "Doce cuartos, patio con lavaderos y baños comunes.", "")
    f = b.floor("Planta baja")
    f.room(13, 1, 16, 4, "Zaguán", "pasillo").room(1, 5, 28, 7, "Patio", "exterior")
    units = []
    for x in (1, 5, 9, 17, 21, 25):
        units.append((x, 1, x + 3, 4, "N"))
    for x in (1, 5, 9, 13, 17, 21):
        units.append((x, 8, x + 3, 11, "S"))
    for i, (x0, z0, x1, z1, side) in enumerate(units):
        f.room(x0, z0, x1, z1, f"Cuarto {i + 1}", "dormir")
        if side == "N":
            f.door(x0 + 1, z1, "S")
            f.f("b", (x0, 2), (x0 + 1, 2)).fd("k", "s", (x0 + 2, 1)).f("C", (x0 + 2, 3))
        else:
            f.door(x0 + 1, z0, "N")
            f.f("b", (x0, 10), (x0 + 1, 10)).fd("k", "n", (x0 + 2, 11)).f("C", (x0 + 2, 9))
    f.room(25, 8, 28, 11, "Baños", "servicio").door(26, 8, "N").f("w", (25, 11), (27, 11)).f("l", (28, 9))
    f.door(14, 0, "N").door(15, 0, "N").door(14, 4, "S")
    f.f("l", (3, 6), (8, 6), (20, 6), (24, 6)).f("P", (12, 6), (17, 6), (1, 6), (28, 6))
    return b


def tiendita():
    b = B("tiendita", "Tiendita de la esquina", 1, 1, "Muy común", "Fachada pintada con anuncio de refresco", "Abarrotes, bodega y cuarto del dueño.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 12, 8, "Tienda", "publico").room(1, 9, 8, 11, "Bodega", "bodega").room(9, 9, 12, 11, "Cuarto del dueño", "dormir")
    f.door(6, 0, "N").door(7, 0, "N").door(4, 8, "S").door(10, 8, "S")
    f.fd("E", "e", *[(1, z) for z in range(2, 8)]).row("E", 4, 3, 4, 6).row("E", 7, 3, 7, 6)
    f.fd("f", "w", (12, 1), (12, 2), (12, 3)).fd("M", "n", (10, 6), (11, 6)).fd("K", "n", (9, 6)).fd("s", "n", (10, 7))
    f.row("B", 1, 11, 6, 11).f("B", (8, 10))
    f.f("b", (11, 11), (12, 11)).fd("T", "w", (12, 9))
    return b


def farmacia():
    b = B("farmacia", "Farmacia", 1, 1, "Común", "Blanco con cruz verde", "Mostrador, estantes de medicina, bodega y consultorio.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 12, 7, "Farmacia", "publico").room(1, 8, 7, 11, "Bodega de medicinas", "especial").room(8, 8, 12, 11, "Consultorio", "clinico")
    f.door(6, 0, "N").door(7, 0, "N").door(4, 7, "S").door(10, 7, "S")
    f.fd("E", "e", *[(1, z) for z in range(2, 7)]).row("E", 5, 2, 8, 2)
    f.fd("M", "n", (4, 5), (5, 5), (7, 5), (8, 5)).fd("K", "n", (6, 5)).fd("E", "s", (4, 6), (5, 6), (7, 6), (8, 6))
    f.f("P", (12, 1))
    f.fd("E", "n", *[(x, 11) for x in range(1, 7)]).f("C", (7, 9))
    f.f("b", (11, 10), (12, 10)).fd("D", "e", (8, 9)).fd("s", "w", (9, 9)).f("l", (8, 11))
    return b


def panaderia():
    b = B("panaderia", "Panadería", 1, 1, "Común", "Ladrillo con toldo", "Mostrador de pan y obrador con hornos.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 12, 5, "Tienda", "publico").room(1, 6, 12, 11, "Obrador", "servicio")
    f.door(6, 0, "N").door(7, 0, "N").door(3, 5, "S")
    f.fd("M", "n", (3, 3), (4, 3), (5, 3), (7, 3), (8, 3), (9, 3)).fd("K", "n", (6, 3)).fd("E", "s", (1, 1), (12, 1))
    f.fd("k", "n", *[(x, 11) for x in range(5, 12)]).row("m", 5, 8, 9, 8).f("B", (1, 11), (2, 11), (1, 10)).fd("f", "w", (12, 7))
    return b


def fonda():
    b = B("fonda", "Fonda", 1, 1, "Común", "Fachada de colores con mesas", "Comedor, cocina y baño.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 12, 7, "Comedor", "publico").room(1, 8, 8, 11, "Cocina", "servicio").room(9, 8, 12, 11, "Baño", "servicio")
    f.door(6, 0, "N").door(7, 0, "N").door(4, 7, "S").door(10, 7, "S")
    for (x, z) in ((2, 3), (2, 6), (6, 3), (6, 6), (10, 3)):
        f.f("m", (x, z), (x + 1, z)).fd("s", "s", (x, z - 1)).fd("s", "n", (x + 1, z + 1))
    f.fd("M", "n", (10, 6), (11, 6)).fd("K", "n", (12, 6))
    f.fd("k", "n", (1, 11), (2, 11), (3, 11)).fd("f", "n", (4, 11)).row("m", 5, 9, 7, 9).fd("E", "e", (1, 9))
    f.f("w", (12, 11)).f("l", (9, 11))
    return b


def papeleria():
    b = B("papeleria", "Papelería", 1, 1, "Común", "Fachada amarilla", "Estantes de útiles, copiadora y bodega.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 12, 8, "Tienda", "publico").room(1, 9, 12, 11, "Bodega", "bodega")
    f.door(6, 0, "N").door(7, 0, "N").door(3, 8, "S")
    f.fd("E", "e", *[(1, z) for z in range(2, 8)]).row("E", 4, 3, 4, 6).row("E", 7, 3, 7, 6)
    f.fd("M", "w", (12, 3), (12, 5)).fd("K", "w", (12, 4)).fd("u", "w", (12, 7))
    f.row("B", 1, 11, 7, 11).fd("E", "w", (12, 10), (12, 11))
    return b


def lavanderia():
    b = B("lavanderia", "Lavandería", 1, 1, "Común", "Azul claro", "Lavaderos, mostrador y bodega de ropa olvidada.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 12, 8, "Lavandería", "servicio").room(1, 9, 12, 11, "Bodega", "bodega")
    f.door(6, 0, "N").door(7, 0, "N").door(3, 8, "S")
    f.fd("l", "e", *[(1, z) for z in range(2, 8)]).fd("l", "w", *[(12, z) for z in range(3, 8)])
    f.row("m", 5, 4, 8, 4).fd("s", "s", (5, 3), (8, 3)).fd("M", "n", (11, 1)).fd("K", "n", (10, 1))
    f.row("E", 1, 11, 12, 11).f("B", (12, 9))
    return b


def taller():
    b = B("taller", "Taller mecánico", 2, 1, "Común", "Lámina gris con portones", "Taller con fosas, oficina y bodega de refacciones.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 20, 11, "Taller", "bodega").room(21, 1, 28, 5, "Oficina", "oficina").room(21, 6, 28, 11, "Bodega de refacciones", "bodega")
    f.door(4, 0, "N").door(5, 0, "N").door(6, 0, "N").door(13, 0, "N").door(14, 0, "N").door(15, 0, "N").door(24, 0, "N")
    f.door(20, 3, "E").door(20, 8, "E")
    f.f("V", *[(x, z) for x in (4, 5, 6, 13, 14, 15) for z in range(3, 9)])
    f.fd("X", "e", (1, 3), (1, 7)).fd("E", "e", (1, 4), (1, 5), (1, 6), (1, 8), (1, 9)).fd("X", "w", (20, 10))
    f.row("B", 8, 11, 11, 11).row("B", 16, 11, 19, 11).fd("G", "s", (10, 1))
    f.fd("D", "s", (24, 2)).fd("s", "n", (24, 3)).f("C", (28, 1)).fd("S", "w", (28, 3), (28, 4))
    f.row("E", 21, 11, 27, 11).row("B", 23, 8, 26, 8).f("C", (28, 9))
    return b


def bodega():
    b = B("bodega", "Bodega / almacén", 2, 1, "Común", "Lámina y concreto", "Almacén con racks de cajas y oficina.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 22, 11, "Almacén", "bodega").room(23, 1, 28, 11, "Oficina", "oficina")
    f.door(8, 0, "N").door(9, 0, "N").door(10, 0, "N").door(25, 0, "N").door(22, 6, "E")
    for x in (3, 7, 12, 16, 20):
        f.row("B", x, 3, x, 9)
    f.fd("E", "e", (1, 2), (1, 3), (1, 4)).fd("X", "e", (1, 10))
    f.fd("D", "s", (25, 3), (26, 3)).fd("s", "n", (25, 4)).f("C", (28, 1)).fd("d", "w", (28, 9), (28, 10))
    return b


def banco():
    b = B("banco", "Banco", 1, 1, "Poco común", "Cantera clara con columnas", "Ventanillas, oficinas y bóveda.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 12, 6, "Sala de clientes", "publico").room(1, 7, 7, 11, "Oficinas", "oficina").room(8, 7, 12, 11, "Bóveda", "especial")
    f.door(6, 0, "N").door(7, 0, "N").door(4, 6, "S").door(10, 6, "S")
    f.fd("M", "n", (3, 4), (4, 4), (6, 4), (7, 4), (9, 4)).fd("K", "n", (5, 4), (8, 4)).fd("s", "n", (4, 5), (8, 5))
    f.fd("S", "e", (1, 1), (1, 2)).f("P", (12, 1))
    f.fd("D", "e", (1, 8), (1, 10)).fd("s", "w", (2, 8), (2, 10)).f("C", (7, 11)).fd("E", "w", (7, 8))
    f.fd("A", "w", (12, 8), (12, 9), (12, 10), (12, 11)).row("B", 8, 11, 11, 11)
    return b


def oficinas():
    b = B("oficinas", "Edificio de oficinas", 1, 1, "Común", "Vidrio y concreto", "Recepción y tres pisos de oficinas.", "")
    f = b.floor("Planta baja: recepción")
    f.room(1, 1, 12, 7, "Recepción", "publico").room(1, 8, 8, 11, "Archivo", "bodega").room(9, 8, 12, 11, "", "pasillo")
    f.door(6, 0, "N").door(7, 0, "N").door(4, 7, "S")
    f.stair(11, 2, 12, 7)
    f.fd("M", "n", (4, 4), (5, 4), (7, 4)).fd("K", "n", (6, 4)).fd("s", "n", (5, 5)).fd("S", "e", (1, 2), (1, 3)).f("P", (1, 6), (9, 1))
    f.fd("E", "n", *[(x, 11) for x in range(1, 8)]).row("B", 1, 9, 3, 9)
    f.f("w", (12, 11)).f("l", (10, 11))
    f = b.floor("Pisos 1-3: oficinas")
    f.room(1, 1, 10, 11, "Oficina abierta", "oficina").room(11, 1, 12, 11, "", "pasillo")
    f.stair(11, 2, 12, 7)
    for z in (2, 5, 8):
        f.fd("D", "s", (2, z), (3, z), (6, z), (7, z)).fd("s", "n", (2, z + 1), (6, z + 1))
    f.fd("E", "w", (10, 2), (10, 3)).f("C", (10, 11)).f("P", (1, 11)).fd("d", "w", (12, 10), (12, 11))
    return b


# ---------------------------------------------------------------- especificaciones

def specs(make_style, Spec):
    out = []

    def add(plan, style, stories, loot, factor, **kw):
        out.append(Spec(plan, style, stories, loot, factor, **kw))

    add(casa_chica(), make_style(wall="white_terracotta", corner="bricks", stripe="red_terracotta", glass="glass", inner="white_concrete",
                                 door="oak_door", wood="oak", kcolor="white", sofa="brown", bed="red", storefront=False,
                                 roof="bricks", step="brick_stairs",
                                 floors={"publico": "oak_planks", "servicio": "white_concrete", "dormir": "spruce_planks"}),
        [0], dict(CASA), 0.30)
    add(casa_dos_pisos(), make_style(wall="smooth_sandstone", corner="cut_sandstone", stripe="orange_terracotta", glass="glass",
                                     inner="white_concrete", door="spruce_door", wood="spruce", kcolor="white", sofa="green", bed="blue",
                                     storefront=False, step="sandstone_stairs", stair="spruce_stairs",
                                     floors={"publico": "spruce_planks", "servicio": "white_concrete", "dormir": "oak_planks",
                                             "oficina": "spruce_planks", "pasillo": "oak_planks", "bodega": "oak_planks"}),
        [0, 1], dict(CASA), 0.22)
    add(casa_cochera(), make_style(wall="bricks", corner="stone_bricks", stripe="white_concrete", glass="glass", inner="white_concrete",
                                   door="dark_oak_door", wood="dark_oak", kcolor="gray", sofa="gray", bed="gray", storefront=False,
                                   step="brick_stairs",
                                   floors={"bodega": "gray_concrete", "publico": "dark_oak_planks", "servicio": "white_concrete",
                                           "dormir": "spruce_planks"}),
        [0], dict(CASA, **{"E@bodega": "casa/cochera", "B": "casa/cochera"}), 0.18)
    add(departamentos(), make_style(wall="light_gray_concrete", corner="gray_concrete", stripe="cyan_terracotta", glass="glass",
                                    inner="white_concrete", door="birch_door", wood="birch", kcolor="white", sofa="light_blue",
                                    bed="light_blue", storefront=False, step="stone_brick_stairs", stair="stone_brick_stairs",
                                    floors={"servicio": "white_concrete", "dormir": "birch_planks", "pasillo": "polished_andesite"}),
        [0, 0, 0, 0], dict(CASA), 0.16, roof=1)
    add(vecindad(), make_style(wall="pink_terracotta", corner="white_terracotta", stripe="light_blue_terracotta", glass="glass",
                               inner="white_terracotta", door="jungle_door", wood="jungle", kcolor="white", bed="pink", storefront=False,
                               fence="jungle_fence", step="sandstone_stairs",
                               floors={"dormir": "terracotta", "servicio": "white_concrete", "pasillo": "terracotta", "exterior": "smooth_stone"}),
        [0], dict(CASA), 0.07, courtyards=("Patio",))
    add(tiendita(), make_style(wall="yellow_terracotta", corner="red_terracotta", stripe="red_concrete", glass="glass", inner="white_concrete",
                               door="oak_door", wood="oak", kcolor="red", storefront=True,
                               floors={"publico": "white_concrete", "bodega": "gray_concrete", "dormir": "oak_planks"}),
        [0], {"E": "edificio/supermercado", "f": "edificio/supermercado_refri", "B": "casa/bodega", "T": "casa/sala", "C": "casa/recamara"}, 0.14)
    add(farmacia(), make_style(wall="white_concrete", corner="green_concrete", stripe="green_concrete", glass="glass",
                               inner="white_concrete", door="birch_door", wood="birch", kcolor="white", step="quartz_stairs",
                               floors={"publico": "white_concrete", "especial": "light_gray_concrete", "clinico": "white_concrete"}),
        [0], {"E": "edificio/hospital_farmacia", "C": "edificio/hospital", "M": "edificio/hospital_farmacia"}, 0.08)
    add(panaderia(), make_style(wall="bricks", corner="stone_bricks", stripe="orange_concrete", glass="glass", inner="white_terracotta",
                                door="spruce_door", wood="spruce", kcolor="orange", step="brick_stairs",
                                floors={"publico": "terracotta", "servicio": "white_concrete"}),
        [0], {"E": "edificio/supermercado", "B": "casa/bodega", "f": "edificio/supermercado_refri"}, 0.08)
    add(fonda(), make_style(wall="lime_terracotta", corner="orange_terracotta", stripe="magenta_terracotta", glass="glass",
                            inner="white_terracotta", door="acacia_door", wood="acacia", kcolor="orange",
                            floors={"publico": "terracotta", "servicio": "white_concrete"}),
        [0], {"E": "edificio/bar", "f": "edificio/supermercado_refri", "M": "casa/cocina"}, 0.08)
    add(papeleria(), make_style(wall="yellow_concrete", corner="white_concrete", stripe="blue_concrete", glass="glass",
                                inner="white_concrete", door="oak_door", wood="oak", kcolor="blue",
                                floors={"publico": "white_concrete", "bodega": "oak_planks"}),
        [0], {"E": "edificio/escuela", "E@bodega": "casa/bodega", "B": "casa/bodega"}, 0.06)
    add(lavanderia(), make_style(wall="light_blue_terracotta", corner="white_concrete", stripe="blue_concrete", glass="glass",
                                 inner="white_concrete", door="birch_door", wood="birch", kcolor="light_blue",
                                 floors={"servicio": "white_concrete", "bodega": "gray_concrete"}),
        [0], {"E": "casa/lavanderia", "B": "casa/lavanderia", "M": "casa/lavanderia"}, 0.06)
    add(taller(), make_style(wall="gray_concrete", corner="black_concrete", stripe="yellow_concrete", glass="glass",
                             inner="light_gray_concrete", door="spruce_door", wood="spruce", kcolor="gray", storefront=False,
                             step="stone_brick_stairs",
                             floors={"bodega": "gray_concrete", "oficina": "polished_andesite"}),
        [0], {"E": "edificio/ferreteria", "B": "casa/cochera", "C": "casa/cochera", "C@oficina": "casa/oficina", "D": "casa/oficina"}, 0.07)
    add(bodega(), make_style(wall="light_gray_concrete", corner="gray_concrete", stripe="orange_concrete", glass="glass",
                             inner="light_gray_concrete", door="spruce_door", wood="spruce", kcolor="gray", storefront=False,
                             floors={"bodega": "gray_concrete", "oficina": "polished_andesite"}),
        [0], {"B": "casa/bodega", "E": "edificio/ferreteria", "C": "casa/oficina", "d": "casa/lavanderia"}, 0.07)
    add(banco(), make_style(wall="smooth_sandstone", corner="quartz_pillar", stripe="cut_sandstone", glass="glass", inner="white_concrete",
                            door="dark_oak_door", wood="dark_oak", kcolor="white", sofa="red", storefront=False, step="sandstone_stairs",
                            floors={"publico": "polished_diorite", "oficina": "dark_oak_planks", "especial": "polished_andesite"}),
        [0], {"A": "casa/armeria", "B": "casa/oficina", "C": "casa/oficina", "E": "casa/oficina"}, 0.04)
    add(oficinas(), make_style(wall="light_blue_stained_glass", corner="light_gray_concrete", stripe="gray_concrete", glass="glass",
                               inner="white_concrete", door="birch_door", wood="birch", kcolor="white", sofa="gray", storefront=False,
                               step="stone_brick_stairs", stair="stone_brick_stairs",
                               floors={"publico": "polished_andesite", "oficina": "light_gray_concrete", "bodega": "gray_concrete",
                                       "pasillo": "polished_andesite"}),
        [0, 1, 1, 1], {"E": "casa/oficina", "C": "casa/oficina", "D": "casa/oficina", "B": "casa/bodega", "d": "casa/oficina"}, 0.08)
    return out

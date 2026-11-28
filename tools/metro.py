"""Edificios de metrópoli (3.2.0, Parte 2): torres y edificios grandes. Solo los usa el estilo de metrópoli.

Cada torre: planta baja (vestíbulo, local o recepción) y un piso tipo que se repite. La escalera va en el mismo
lugar en todos los pisos. Uso: python3 tools/lcpreview.py <clave>
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from lcgen import make_style, Spec, st, FH  # noqa: E402
import planos  # noqa: E402

B = planos.Building
OFI = {"E": "casa/oficina", "C": "casa/oficina", "D": "casa/oficina", "B": "casa/bodega", "d": "casa/oficina", "M": "casa/oficina"}
CASA = {"C": "casa/recamara", "f": "casa/cocina", "T": "casa/sala", "B": "casa/bodega", "E": "casa/recamara"}


def torre(wall, corner, stripe, glass="glass", **over):
    floors = over.pop("floors", {})
    d = dict(wall=wall, corner=corner, stripe=stripe, glass=glass, inner="white_concrete", door="birch_door", wood="birch",
             kcolor="white", sofa="gray", storefront=True, step="stone_brick_stairs", stair="stone_brick_stairs")
    d.update(over)
    f = {"publico": "polished_andesite", "oficina": "light_gray_concrete", "bodega": "gray_concrete", "pasillo": "polished_andesite",
         "servicio": "white_concrete", "dormir": "light_gray_carpet" if False else "birch_planks", "clinico": "white_concrete",
         "especial": "polished_diorite", "exterior": "gray_concrete"}
    f.update(floors)
    return make_style(floors=f, **d)


def _lobby(f, title="Vestíbulo"):
    """Planta baja de torre 1x1: vestíbulo con recepción, archivo y baño; escalera en (11,2)-(12,7)."""
    f.room(1, 1, 10, 7, title, "publico").room(11, 1, 12, 11, "", "pasillo").room(1, 8, 6, 11, "Archivo", "bodega")
    f.room(7, 8, 10, 11, "Baño", "servicio")
    f.door(5, 0, "N").door(6, 0, "N").door(10, 4, "E").door(3, 7, "S").door(10, 9, "E")
    f.stair(11, 2, 12, 7)
    f.row("M", 3, 4, 6, 4).f("K", (4, 4)).fd("s", "n", (5, 5)).fd("S", "e", (1, 2), (1, 3)).f("P", (1, 6), (9, 1))
    f.fd("E", "n", (1, 11), (2, 11), (3, 11)).f("B", (5, 9)).f("w", (7, 11), (9, 11)).f("l", (8, 9))


def _oficinas(f):
    f.room(1, 1, 10, 11, "Oficina abierta", "oficina").room(11, 1, 12, 11, "", "pasillo")
    f.door(10, 9, "E")
    f.stair(11, 2, 12, 7)
    for z in (2, 5, 8):
        f.fd("D", "s", (2, z), (3, z), (6, z), (7, z)).fd("s", "n", (2, z + 1), (6, z + 1))
    f.fd("E", "w", (10, 2), (10, 3)).f("C", (10, 11)).f("P", (1, 11)).fd("d", "w", (12, 10), (12, 11))


def torre_oficinas():
    b = B("metro_torre_oficinas", "Torre de oficinas", 1, 1, "Metrópoli", "", "Vestíbulo y 11 pisos de oficinas.", "")
    _lobby(b.floor("Planta baja"))
    _oficinas(b.floor("Piso tipo: oficinas"))
    return Spec(b, torre("light_blue_stained_glass", "gray_concrete", "white_concrete"), [0] + [1] * 11, dict(OFI), 0)


def rascacielos():
    b = B("metro_rascacielos", "Rascacielos", 1, 1, "Metrópoli", "", "Vestíbulo y 19 pisos: oficinas y salas de juntas.", "")
    _lobby(b.floor("Planta baja"), "Gran vestíbulo")
    _oficinas(b.floor("Piso tipo: oficinas"))
    f = b.floor("Piso tipo: juntas")
    f.room(1, 1, 10, 6, "Sala de juntas", "oficina").room(1, 7, 10, 11, "Dirección", "oficina").room(11, 1, 12, 11, "", "pasillo")
    f.door(10, 3, "E").door(10, 9, "E")
    f.stair(11, 2, 12, 7)
    f.row("m", 3, 3, 8, 3).fd("s", "s", (3, 2), (5, 2), (7, 2)).fd("s", "n", (4, 4), (6, 4), (8, 4)).fd("y", "e", (1, 3))
    f.fd("D", "s", (5, 9)).fd("s", "n", (5, 10)).fd("L", "e", (1, 8), (1, 9)).fd("S", "w", (10, 10), (10, 11)).f("C", (1, 11))
    stories = [0] + [1, 1, 2] * 6 + [1]
    return Spec(b, torre("black_stained_glass", "black_concrete", "gray_concrete", glass="gray_stained_glass"), stories,
                dict(OFI, L="casa/libros"), 0, post=antena_alta)


def hotel():
    b = B("metro_hotel", "Hotel", 1, 1, "Metrópoli", "", "Recepción y restaurante; 9 pisos de cuartos.", "")
    f = b.floor("Planta baja: recepción y restaurante")
    f.room(1, 1, 10, 5, "Recepción", "publico").room(11, 1, 12, 11, "", "pasillo").room(1, 6, 10, 11, "Restaurante", "publico")
    f.door(5, 0, "N").door(6, 0, "N").door(10, 3, "E").door(5, 5, "S").door(10, 8, "E")
    f.stair(11, 2, 12, 7)
    f.row("M", 3, 3, 7, 3).f("K", (5, 3)).fd("S", "e", (1, 1), (1, 2)).f("P", (9, 1))
    f.f("m", (2, 8), (5, 8), (8, 8), (2, 10), (5, 10), (8, 10)).fd("s", "e", (1, 8), (4, 8), (7, 8)).fd("s", "w", (3, 10), (6, 10), (9, 10))
    f = b.floor("Piso tipo: cuartos")
    f.room(1, 1, 5, 5, "Cuarto 1", "dormir").room(6, 1, 10, 5, "Cuarto 2", "dormir").room(1, 6, 10, 6, "", "pasillo")
    f.room(1, 7, 5, 11, "Cuarto 3", "dormir").room(6, 7, 10, 11, "Cuarto 4", "dormir").room(11, 1, 12, 11, "", "pasillo")
    f.door(3, 5, "S").door(8, 5, "S").door(3, 7, "N").door(8, 7, "N").door(10, 6, "E")
    f.stair(11, 2, 12, 7)
    for (x0, z0, front) in ((1, 1, "s"), (6, 1, "s"), (1, 9, "n"), (6, 9, "n")):
        f.f("b", (x0, z0 + (0 if front == "s" else 1)), (x0 + 1, z0 + (0 if front == "s" else 1)))
        f.fd("T", front, (x0 + 4, z0 + (0 if front == "s" else 2))).f("w", (x0 + 4, z0 + (2 if front == "s" else 0)))
        f.f("l", (x0 + 3, z0 + (2 if front == "s" else 0)))
    return Spec(b, torre("smooth_sandstone", "cut_sandstone", "red_concrete", glass="glass", sofa="red", bed="white",
                         floors={"dormir": "red_carpet" if False else "dark_oak_planks"}),
                [0] + [1] * 9, dict(CASA, T="casa/sala"), 0)


def departamentos_altos():
    b = B("metro_deptos_altos", "Departamentos altos", 1, 1, "Metrópoli", "", "Torre de 10 pisos, dos departamentos por piso.", "")
    for n in ("Planta baja", "Piso tipo"):
        f = b.floor(n)
        f.room(1, 1, 4, 6, "Depto A: sala-cocina", "servicio").room(1, 7, 4, 11, "Depto A: recámara", "dormir")
        f.room(5, 1, 8, 11, "", "pasillo")
        f.room(9, 1, 12, 6, "Depto B: sala-cocina", "servicio").room(9, 7, 12, 11, "Depto B: recámara", "dormir")
        if n == "Planta baja":
            f.door(6, 0, "N").door(7, 0, "N")
        f.door(4, 3, "E").door(8, 3, "E").door(2, 6, "S").door(10, 6, "S")
        f.stair(5, 4, 6, 9)
        for (x0, x1, front) in ((1, 4, "e"), (9, 12, "w")):
            kx = x0 if x0 == 1 else x1
            f.fd("k", front, (kx, 1)).fd("f", front, (kx, 2)).f("m", (x0 + 1 if x0 == 1 else x1 - 1, 4))
            f.fd("S", front, (kx, 5)).f("b", (x0, 10), (x0 + 1, 10)).f("C", (x1 if x0 == 1 else x0, 11)).f("l", (x1 if x0 == 1 else x0, 7))
    return Spec(b, torre("white_concrete", "light_gray_concrete", "orange_terracotta", glass="glass", storefront=False,
                         floors={"servicio": "white_concrete", "dormir": "birch_planks"}),
                [0] + [1] * 9, dict(CASA), 0)


def obra_negra():
    b = B("metro_obra_negra", "Torre en obra negra", 1, 1, "Metrópoli", "", "Construcción abandonada de 8 pisos.", "")
    for n in ("Planta baja: bodega de obra", "Piso tipo: losa vacía"):
        f = b.floor(n)
        f.room(1, 1, 10, 11, "Losa", "bodega").room(11, 1, 12, 11, "", "pasillo")
        if n.startswith("Planta"):
            f.door(5, 0, "N").door(6, 0, "N")
            f.row("x", 2, 9, 5, 9).fd("B", "n", (7, 11), (8, 11)).f("X", (2, 2)).fd("o", "s", (3, 2))
        else:
            f.f("x", (3, 4), (7, 8)).f("B", (9, 2))
        f.door(10, 9, "E")
        f.stair(11, 2, 12, 7)
    style = torre("gray_concrete", "stone_bricks", "gray_concrete", glass="iron_bars", inner="gray_concrete", storefront=False,
                  floors={"bodega": "gray_concrete", "pasillo": "gray_concrete"}, azotea_viva=False)
    return Spec(b, style, [0] + [1] * 7, {"B": "edificio/ferreteria", "o": "edificio/ferreteria", "X": "edificio/ferreteria"}, 0,
                post=varillas)


def gobierno():
    b = B("metro_gobierno", "Edificio de gobierno", 1, 1, "Metrópoli", "", "Ventanillas y 4 pisos de oficinas.", "")
    _lobby(b.floor("Planta baja: ventanillas"), "Ventanillas")
    _oficinas(b.floor("Piso tipo"))
    return Spec(b, torre("smooth_quartz", "quartz_pillar", "gray_concrete", glass="glass", door="dark_oak_door", wood="dark_oak"),
                [0, 1, 1, 1, 1], dict(OFI), 0, post=asta)


def banco_central():
    b = B("metro_banco", "Banco central", 1, 1, "Metrópoli", "", "Cajas, bóveda en el sótano y oficinas.", "")
    f = b.floor("Sótano: bóveda")
    f.room(1, 1, 10, 11, "Bóveda", "especial").room(11, 1, 12, 11, "", "pasillo")
    f.door(10, 9, "E")
    f.stair(11, 2, 12, 7)
    f.fd("A", "e", (1, 2), (1, 4), (1, 6), (1, 8)).fd("A", "w", (10, 2), (10, 4)).f("i", (5, 1), (5, 2), (5, 3), (5, 5), (5, 6))
    f = b.floor("Planta baja: cajas")
    f.room(1, 1, 10, 7, "Cajas", "publico").room(11, 1, 12, 11, "", "pasillo").room(1, 8, 10, 11, "Gerencia", "oficina")
    f.door(5, 0, "N").door(6, 0, "N").door(10, 4, "E").door(10, 9, "E")
    f.stair(11, 2, 12, 7)
    f.row("M", 2, 5, 9, 5).f("K", (3, 5), (6, 5), (9, 5)).row("Q", 2, 2, 4, 2).row("Q", 7, 2, 9, 2)
    f.fd("D", "s", (4, 9)).fd("s", "n", (4, 10)).fd("C", "n", (1, 11)).fd("E", "n", (7, 11), (8, 11))
    _oficinas(b.floor("Piso tipo"))
    return Spec(b, torre("smooth_sandstone", "quartz_pillar", "cut_sandstone", glass="glass", door="dark_oak_door", wood="dark_oak"),
                [1, 2, 2, 2, 2], dict(OFI, A="casa/armeria"), 0, cellar=0)


def radio_tv():
    b = B("metro_radio_tv", "Estación de radio y TV", 1, 1, "Metrópoli", "", "Cabinas, estudio y antena en la azotea.", "")
    f = b.floor("Planta baja: recepción")
    _lobby(f, "Recepción")
    f = b.floor("Piso tipo: cabinas")
    f.room(1, 1, 10, 5, "Estudio", "especial").room(1, 6, 5, 11, "Cabina 1", "oficina").room(6, 6, 10, 11, "Cabina 2", "oficina")
    f.room(11, 1, 12, 11, "", "pasillo")
    f.door(10, 3, "E").door(3, 5, "S").door(8, 5, "S")
    f.stair(11, 2, 12, 7)
    f.row("m", 3, 3, 7, 3).fd("s", "s", (3, 2), (5, 2), (7, 2)).f("G", (1, 1)).fd("e", "s", (10, 1))
    f.fd("D", "n", (2, 11), (3, 11), (7, 11), (8, 11)).fd("s", "s", (2, 10), (7, 10)).fd("E", "e", (1, 8), (6, 8))
    return Spec(b, torre("red_concrete", "white_concrete", "white_concrete", glass="glass"), [0, 1, 1, 1, 1], dict(OFI, e="casa/oficina"),
                0, post=antena_alta)


def estacionamiento():
    b = B("metro_estacionamiento", "Estacionamiento de varios pisos", 1, 1, "Metrópoli", "", "Seis pisos de cajones.", "")
    f = b.floor("Piso tipo: cajones")
    f.room(1, 1, 10, 11, "Cajones", "bodega").room(11, 1, 12, 11, "", "pasillo")
    f.door(4, 0, "N").door(5, 0, "N").door(6, 0, "N").door(10, 9, "E")
    f.stair(11, 2, 12, 7)
    f.f("V", *[(x, z) for x in (2, 3, 8, 9) for z in (2, 5, 8)]).fd("e", "w", (10, 1)).fd("B", "n", (1, 11))
    style = torre("light_gray_concrete", "gray_concrete", "yellow_concrete", glass="iron_bars", storefront=False,
                  floors={"bodega": "gray_concrete"})
    return Spec(b, style, [0] * 6, {"B": "casa/cochera", "e": "casa/cochera"}, 0)


def restaurantes_oficinas():
    b = B("metro_restaurantes", "Restaurantes y oficinas", 1, 1, "Metrópoli", "", "Dos pisos de restaurantes y 6 de oficinas.", "")
    f = b.floor("Planta baja y piso 1: restaurante")
    f.room(1, 1, 10, 7, "Restaurante", "publico").room(1, 8, 6, 11, "Cocina", "servicio").room(7, 8, 10, 11, "Baño", "servicio")
    f.room(11, 1, 12, 11, "", "pasillo")
    f.door(5, 0, "N").door(6, 0, "N").door(10, 4, "E").door(3, 7, "S").door(8, 7, "S")
    f.stair(11, 2, 12, 7)
    f.f("m", (2, 2), (5, 2), (8, 2), (2, 5), (5, 5), (8, 5)).fd("s", "e", (1, 2), (4, 2), (7, 2), (1, 5), (4, 5), (7, 5))
    f.fd("k", "n", (1, 11), (2, 11)).fd("f", "n", (3, 11)).fd("M", "w", (6, 9)).f("w", (10, 11)).f("l", (8, 11))
    _oficinas(b.floor("Piso tipo: oficinas"))
    return Spec(b, torre("bricks", "black_concrete", "white_concrete", glass="glass"), [0, 0, 1, 1, 1, 1, 1, 1],
                dict(OFI, f="edificio/supermercado_refri", M="casa/cocina"), 0)


def consultorios():
    b = B("metro_consultorios", "Torre de consultorios", 1, 1, "Metrópoli", "", "Farmacia abajo y 5 pisos de consultorios.", "")
    f = b.floor("Planta baja: farmacia")
    f.room(1, 1, 10, 11, "Farmacia", "clinico").room(11, 1, 12, 11, "", "pasillo")
    f.door(5, 0, "N").door(6, 0, "N").door(10, 9, "E")
    f.stair(11, 2, 12, 7)
    f.row("M", 2, 5, 8, 5).f("K", (5, 5)).fd("E", "n", *[(x, 11) for x in range(1, 10)]).fd("E", "w", (10, 7))
    f = b.floor("Piso tipo: consultorios")
    f.room(1, 1, 5, 5, "Consultorio 1", "clinico").room(6, 1, 10, 5, "Consultorio 2", "clinico").room(1, 6, 10, 6, "", "pasillo")
    f.room(1, 7, 5, 11, "Consultorio 3", "clinico").room(6, 7, 10, 11, "Sala de espera", "publico").room(11, 1, 12, 11, "", "pasillo")
    f.door(3, 5, "S").door(8, 5, "S").door(3, 7, "N").door(8, 7, "N").door(10, 6, "E")
    f.stair(11, 2, 12, 7)
    for x0 in (1, 6):
        f.f("b", (x0, 2), (x0, 3)).fd("D", "w", (x0 + 4, 2)).fd("s", "e", (x0 + 3, 2)).fd("E", "s", (x0 + 2, 1))
    f.f("b", (1, 9), (1, 10)).fd("D", "w", (5, 9)).row("Q", 7, 10, 9, 10)
    return Spec(b, torre("white_concrete", "cyan_concrete", "cyan_concrete", glass="glass"), [0, 1, 1, 1, 1, 1],
                {"E": "edificio/hospital_farmacia", "M": "edificio/hospital_farmacia", "D": "casa/consultorio"}, 0, post=cruz)


def entrada_metro():
    b = B("metro_entrada", "Entrada del metro", 1, 1, "Metrópoli", "", "Taquillas y andén en el sótano.", "")
    f = b.floor("Sótano: andén")
    f.room(1, 1, 12, 4, "Andén", "publico").room(1, 5, 12, 11, "Vías", "bodega")
    f.door(10, 4, "S")
    f.stair(11, 1, 12, 3) if False else None
    f.stair(7, 1, 11, 2)
    f.row("Q", 2, 3, 5, 3).f("e", (1, 1)).row("i", 1, 5, 12, 5)
    f = b.floor("Planta baja: taquillas")
    f.room(1, 1, 12, 11, "Taquillas", "publico")
    f.door(5, 0, "N").door(6, 0, "N")
    f.stair(7, 1, 11, 2)
    f.row("M", 2, 6, 5, 6).f("K", (3, 6)).f("i", (7, 6), (8, 6), (10, 6), (11, 6)).fd("u", "w", (12, 9)).f("N", (3, 0), (8, 0))
    return Spec(b, torre("orange_concrete", "white_concrete", "white_concrete", glass="glass", storefront=False,
                         floors={"publico": "polished_andesite", "bodega": "gravel"}),
                [1], {"M": "casa/oficina", "e": "casa/oficina"}, 0, cellar=0)


# ---------------------------------------------------------------------------------------------- grandes (varios chunks)

def tienda_departamental():
    b = B("metro_departamental", "Tienda departamental", 2, 1, "Metrópoli", "", "Tres pisos de tienda.", "")
    for n in ("Planta baja", "Piso tipo"):
        f = b.floor(n)
        f.room(1, 1, 25, 11, "Tienda", "publico").room(26, 1, 28, 11, "", "pasillo")
        if n == "Planta baja":
            f.door(12, 0, "N").door(13, 0, "N").door(14, 0, "N")
        f.door(25, 9, "E")
        f.stair(27, 2, 28, 7)
        for x in (3, 9, 15, 21):
            f.row("E", x, 4, x + 3, 4).row("E", x, 8, x + 3, 8)
        f.fd("E", "s", *[(x, 1) for x in range(1, 25) if x not in (11, 12, 13, 14, 15)])
        f.row("M", 11, 10, 14, 10).f("K", (12, 10))
    return Spec(b, torre("white_concrete", "red_concrete", "red_concrete", glass="glass"), [0, 1, 1],
                {"E": "casa/recamara", "M": "edificio/supermercado"}, 0)


def centro_comercial():
    b = B("metro_plaza", "Centro comercial", 2, 2, "Metrópoli", "", "Locales alrededor de un pasillo central, dos pisos.", "")
    for n in ("Planta baja", "Piso 1"):
        f = b.floor(n)
        f.room(1, 1, 28, 3, "Pasillo", "pasillo").room(13, 4, 16, 26, "Pasillo central", "pasillo")
        for i, (x0, x1) in enumerate(((1, 6), (7, 12), (17, 22), (23, 28))):
            for j, (z0, z1) in enumerate(((4, 10), (11, 17), (18, 26))):
                kind = "publico" if j < 2 else ("servicio" if i in (1, 2) else "publico")
                f.room(x0, z0, x1, z1, f"Local {i}{j}", kind)
                door_x = x1 if x1 == 12 or x1 == 6 else x0
                if x1 in (12,):
                    f.door(12, z0 + 2, "E")
                elif x0 == 17:
                    f.door(17, z0 + 2, "W")
                else:
                    f.door(x0 + 2, z0, "N") if z0 == 4 else None
                f.fd("E", "s", (x0 + 1, z0)).f("M", (x0 + 2, z1 - 1)).f("K", (x0 + 3, z1 - 1))
        # locales de las orillas sin puerta al pasillo central: puerta al pasillo de enfrente o al vecino
        for (x0, z0) in ((1, 11), (1, 18), (23, 11), (23, 18)):
            f.door(x0 + 2, z0, "N")
        if n == "Planta baja":
            f.door(14, 0, "N").door(15, 0, "N").door(14, 27, "S").door(15, 27, "S")
        f.stair(13, 22, 14, 26)
        f.row("Q", 15, 6, 15, 9).row("Q", 15, 14, 15, 17).f("P", (16, 5), (16, 12))
    return Spec(b, torre("light_gray_concrete", "white_concrete", "orange_concrete", glass="glass"), [0, 1],
                {"E": "casa/recamara", "M": "edificio/supermercado", "K": "edificio/supermercado"}, 0)


def universidad():
    b = B("metro_universidad", "Universidad", 2, 1, "Metrópoli", "", "Salones, biblioteca y laboratorio; 4 pisos.", "")
    for n in ("Planta baja: biblioteca", "Piso tipo: salones"):
        f = b.floor(n)
        f.room(13, 1, 16, 11, "", "pasillo")
        if n.startswith("Planta"):
            f.room(1, 1, 12, 11, "Biblioteca", "oficina").room(17, 1, 28, 11, "Laboratorio", "clinico")
            f.door(14, 0, "N").door(15, 0, "N")
            f.fd("L", "s", *[(x, 1) for x in range(1, 12)]).row("m", 3, 5, 9, 5).row("m", 3, 8, 9, 8)
            f.fd("s", "n", (4, 6), (6, 6), (8, 6), (4, 9), (6, 9), (8, 9))
            f.row("X", 19, 4, 26, 4).row("X", 19, 8, 26, 8).fd("E", "s", (17, 1), (18, 1), (27, 1), (28, 1))
        else:
            f.room(1, 1, 12, 11, "Salón A", "publico").room(17, 1, 28, 11, "Salón B", "publico")
            for x0 in (1, 17):
                f.row("y", x0 + 3, 1, x0 + 8, 1)
                for z in (4, 7, 10):
                    f.fd("p", "n", (x0 + 1, z), (x0 + 3, z), (x0 + 5, z), (x0 + 7, z), (x0 + 9, z))
        f.door(12, 5, "W").door(17, 5, "E")
        f.stair(13, 3, 14, 8)
    return Spec(b, torre("bricks", "stone_bricks", "white_concrete", glass="glass", storefront=False), [0, 1, 1, 1],
                {"L": "casa/libros", "E": "casa/laboratorio", "X": "casa/laboratorio"}, 0)


# ---------------------------------------------------------------------------------------------- detalles

def antena_alta(bd):
    """Antena de comunicaciones en la azotea: mástil de barrotes de 10 bloques con luces."""
    g = bd.g
    x, z = 3, 3
    top = bd.roof_y + 1
    for y in range(top, top + 10):
        g.set(x, y, z, st("iron_bars"))
    g.set(x, top + 10, z, st("lightning_rod", facing="up"))
    g.set(x, top + 5, z, st("redstone_lamp", lit="true"))


def varillas(bd):
    """Obra negra: varillas saliendo de la losa de arriba en una rejilla."""
    g = bd.g
    top = bd.roof_y + 1
    for x in range(0, bd.s.W, 3):
        for z in range(0, bd.s.D, 3):
            if g.get(x, top, z) is None:
                g.set(x, top, z, st("iron_bars"))
                g.set(x, top + 1, z, st("iron_bars"))


def asta(bd):
    g = bd.g
    top = bd.roof_y + 1
    for y in range(top, top + 6):
        g.set(2, y, 1, st("iron_bars"))
    for i, c in enumerate(("green_wool", "white_wool", "red_wool")):
        g.set(3 + i, top + 5, 1, st(c))
        g.set(3 + i, top + 4, 1, st(c))


def cruz(bd):
    g = bd.g
    cx = bd.s.W // 2
    y0 = bd.roof_y + 1
    for dy in range(3):
        g.set(cx, y0 + dy, 0, st("lime_concrete"))
    g.set(cx - 1, y0 + 1, 0, st("lime_concrete"))
    g.set(cx + 1, y0 + 1, 0, st("lime_concrete"))


ALL = (torre_oficinas, rascacielos, hotel, departamentos_altos, obra_negra, gobierno, banco_central, radio_tv, estacionamiento,
       restaurantes_oficinas, consultorios, entrada_metro, tienda_departamental, centro_comercial, universidad)


def specs():
    return [fn() for fn in ALL]

"""Edificios de ciudad (3.2.0): 15 construcciones de barrio mexicano. Solo los usa el estilo de ciudad normal.

Casi todos son "negocio abajo y casa arriba", con fachadas de colores, rejas y letrero.
Uso: python3 tools/lcpreview.py <clave>
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from lcgen import make_style, Spec  # noqa: E402
import planos  # noqa: E402

B = planos.Building
CASA = {"C": "casa/recamara", "f": "casa/cocina", "T": "casa/sala", "B": "casa/bodega", "E": "casa/recamara"}


def fachada(wall, stripe, corner="white_concrete", **over):
    """Fachada de barrio: muro de color, franja y esquinas, rejas en las ventanas de arriba."""
    floors = over.pop("floors", {})
    d = dict(wall=wall, corner=corner, stripe=stripe, glass="glass_pane", inner="white_concrete", door="spruce_door",
             wood="spruce", kcolor="white", step="stone_brick_stairs", stair="stone_brick_stairs", storefront=True)
    d.update(over)
    f = {"publico": "white_concrete", "bodega": "gray_concrete", "servicio": "white_concrete", "dormir": "oak_planks",
         "pasillo": "polished_andesite", "oficina": "oak_planks", "clinico": "white_concrete", "exterior": "gray_concrete"}
    f.update(floors)
    return make_style(floors=f, **d)


def _casa_arriba(b):
    """Piso 1: departamento del dueño (sala-cocina, dos recámaras, baño)."""
    f = b.floor("Piso 1: casa")
    f.room(1, 1, 8, 6, "Sala-cocina", "servicio").room(9, 1, 12, 4, "Recámara", "dormir")
    f.room(9, 5, 12, 11, "", "pasillo").room(1, 7, 5, 11, "Recámara 2", "dormir").room(6, 7, 8, 11, "Baño", "servicio")
    f.door(10, 5, "N").door(9, 6, "W").door(9, 9, "W").door(3, 6, "S")
    f.stair(11, 7, 12, 11)
    f.fd("k", "s", (1, 1)).fd("f", "s", (2, 1)).f("m", (4, 3)).fd("s", "e", (3, 3)).fd("S", "w", (8, 2), (8, 3)).fd("T", "e", (5, 6))
    f.f("b", (12, 1), (12, 2)).fd("C", "s", (9, 1))
    f.f("b", (1, 10), (2, 10)).fd("E", "n", (4, 11)).f("w", (8, 11)).f("l", (6, 11))
    return f


def negocio(key, title, extra, style, loot, desc=""):
    """Negocio en planta baja (local, bodega, baño, escalera al fondo) y casa arriba."""
    b = B(key, title, 1, 1, "Común", "", desc, "")
    f = b.floor("Planta baja: " + title.lower())
    f.room(1, 1, 12, 6, title, "publico").room(1, 7, 6, 11, "Bodega", "bodega").room(7, 7, 8, 11, "Baño", "servicio")
    f.room(9, 7, 12, 11, "", "pasillo")
    f.door(5, 0, "N").door(6, 0, "N").door(3, 6, "S").door(7, 6, "S").door(10, 6, "S")
    f.stair(11, 7, 12, 11)
    f.fd("B", "n", (1, 11), (2, 11), (3, 11)).fd("E", "e", (1, 8), (1, 9)).f("w", (8, 11)).f("l", (7, 9))
    f.f("N", (2, 0), (9, 0))
    extra(f)
    _casa_arriba(b)
    return Spec(b, style, [0, 1], dict(CASA, **loot), 0)


# ---------------------------------------------------------------------------------------------- negocios con casa

def estetica():
    def e(f):
        f.fd("s", "n", (2, 2), (4, 2), (6, 2)).fd("E", "s", (2, 1), (4, 1), (6, 1)).row("Q", 8, 5, 11, 5)
        f.fd("l", "s", (8, 1), (10, 1)).fd("M", "w", (12, 2), (12, 3)).f("K", (12, 4)).f("P", (1, 5))
    return negocio("ciudad_estetica", "Estética", e, fachada("pink_terracotta", "magenta_concrete"),
                   {"E": "casa/bano", "M": "casa/bano"})


def consultorio():
    def e(f):
        f.row("Q", 1, 2, 4, 2).row("Q", 1, 4, 4, 4).fd("M", "w", (6, 3)).fd("s", "e", (5, 3))
        f.f("b", (10, 2), (10, 3)).fd("D", "w", (12, 5)).fd("s", "e", (11, 5)).fd("E", "s", (8, 1), (9, 1), (12, 1))
    return negocio("ciudad_consultorio", "Consultorio", e,
                   fachada("white_concrete", "light_blue_concrete", corner="light_blue_terracotta", floors={"publico": "white_concrete"}),
                   {"E": "edificio/hospital_farmacia", "D": "casa/consultorio", "M": "casa/consultorio"})


def ropa():
    def e(f):
        f.fd("E", "s", (1, 1), (2, 1), (3, 1), (4, 1), (8, 1), (9, 1), (10, 1), (11, 1), (12, 1))
        f.row("E", 4, 3, 7, 3).row("M", 9, 5, 11, 5).f("K", (12, 5))
    return negocio("ciudad_ropa", "Tienda de ropa", e, fachada("light_blue_terracotta", "blue_concrete"),
                   {"E": "casa/recamara", "M": "casa/recamara"})


def zapateria():
    def e(f):
        f.fd("E", "s", *[(x, 1) for x in range(1, 13) if x not in (5, 6)]).row("Q", 4, 4, 8, 4).row("M", 10, 5, 11, 5).f("K", (12, 5))
    return negocio("ciudad_zapateria", "Zapatería", e, fachada("orange_terracotta", "brown_concrete"),
                   {"E": "casa/recamara", "M": "casa/recamara"})


def taqueria():
    def e(f):
        f.row("M", 8, 1, 12, 1).fd("k", "n", (9, 2), (10, 2)).fd("f", "w", (12, 3))
        f.f("m", (2, 2), (2, 4), (5, 3)).fd("s", "e", (1, 2), (1, 4), (4, 3)).fd("s", "w", (3, 2), (3, 4), (6, 3)).f("K", (11, 5))
    return negocio("ciudad_taqueria", "Taquería", e, fachada("red_terracotta", "yellow_concrete", corner="yellow_terracotta"),
                   {"M": "casa/cocina", "f": "edificio/supermercado_refri"})


def polleria():
    def e(f):
        f.row("M", 3, 3, 10, 3).fd("f", "s", (3, 1), (4, 1), (9, 1), (10, 1)).fd("k", "s", (6, 1), (7, 1)).f("K", (11, 3))
    return negocio("ciudad_polleria", "Pollería", e, fachada("yellow_terracotta", "orange_concrete"),
                   {"M": "casa/cocina", "f": "edificio/supermercado_refri"})


def ciber():
    def e(f):
        for x in (2, 5, 8):
            f.fd("D", "s", (x, 1)).fd("s", "n", (x, 2))
            f.fd("D", "n", (x, 5)).fd("s", "s", (x, 4))
        f.fd("u", "w", (12, 1), (12, 2)).row("M", 11, 4, 12, 4).f("K", (11, 5))
    return negocio("ciudad_ciber", "Cibercafé", e, fachada("lime_terracotta", "green_concrete"),
                   {"D": "casa/oficina", "M": "casa/oficina"})


def refaccionaria():
    def e(f):
        f.fd("E", "s", *[(x, 1) for x in range(1, 13) if x not in (5, 6)]).row("M", 2, 4, 9, 4).f("K", (10, 4)).fd("O", "w", (12, 4))
    return negocio("ciudad_refaccionaria", "Refaccionaria", e,
                   fachada("light_gray_concrete", "red_concrete", corner="gray_concrete"),
                   {"E": "edificio/ferreteria", "M": "edificio/ferreteria", "O": "edificio/ferreteria"})


def miscelanea_casa():
    def e(f):
        f.row("M", 2, 3, 9, 3).f("K", (10, 3)).fd("E", "s", *[(x, 1) for x in range(1, 13) if x not in (5, 6)])
        f.fd("f", "w", (12, 4), (12, 5))
    return negocio("ciudad_abarrotes", "Abarrotes", e, fachada("blue_terracotta", "white_concrete", corner="light_blue_concrete"),
                   {"E": "edificio/supermercado", "M": "edificio/supermercado", "f": "edificio/supermercado_refri"})


# ---------------------------------------------------------------------------------------------- casas

def duplex():
    """Dos departamentos: uno abajo y otro arriba, con escalera al frente."""
    b = B("ciudad_duplex", "Dúplex", 1, 1, "Común", "", "Departamento abajo y arriba.", "")
    for n in ("Planta baja: depto A", "Piso 1: depto B"):
        f = b.floor(n)
        f.room(1, 1, 3, 11, "", "pasillo").room(4, 1, 12, 5, "Sala-cocina", "servicio")
        f.room(4, 6, 8, 11, "Recámara", "dormir").room(9, 6, 10, 11, "Baño", "servicio").room(11, 6, 12, 11, "Recámara 2", "dormir")
        if n.startswith("Planta"):
            f.door(2, 0, "N")
        f.door(3, 3, "E").door(6, 5, "S").door(9, 5, "S").door(11, 5, "S")
        f.stair(1, 4, 2, 9)
        f.fd("k", "s", (12, 1)).fd("f", "s", (11, 1)).f("m", (8, 3)).fd("s", "w", (9, 3)).fd("S", "e", (4, 2), (4, 3)).fd("T", "n", (6, 5))
        f.f("b", (4, 10), (5, 10)).fd("C", "n", (8, 11)).f("w", (10, 11)).f("l", (9, 11)).f("b", (12, 10), (12, 11))
    return Spec(b, fachada("cyan_terracotta", "white_concrete", storefront=False), [0, 1], dict(CASA), 0)


def esquina_cochera():
    b = B("ciudad_esquina", "Casa de esquina con cochera", 1, 1, "Común", "", "Cochera techada, casa de dos pisos.", "")
    f = b.floor("Planta baja: cochera y sala")
    f.room(1, 1, 5, 11, "Cochera", "bodega").room(6, 1, 12, 6, "Sala-comedor", "publico")
    f.room(6, 7, 9, 11, "Cocina", "servicio").room(10, 7, 12, 11, "", "pasillo")
    f.door(3, 0, "N").door(8, 0, "N").door(5, 3, "E").door(7, 6, "S").door(11, 6, "S")
    f.stair(11, 7, 12, 11)
    f.f("V", (2, 3), (3, 3), (2, 6), (3, 6), (2, 9), (3, 9)).fd("O", "e", (1, 1)).fd("B", "e", (1, 11)).fd("o", "w", (5, 11))
    f.fd("S", "w", (12, 2), (12, 3)).fd("T", "e", (6, 3)).f("m", (9, 5)).fd("s", "n", (9, 6))
    f.fd("k", "e", (6, 8)).fd("f", "e", (6, 9)).fd("E", "n", (8, 11))
    _casa_arriba(b)
    return Spec(b, fachada("peach" if False else "orange_terracotta", "white_concrete", corner="bricks", storefront=False),
                [0, 1], dict(CASA, **{"B": "casa/cochera", "O": "casa/cochera", "o": "casa/cochera"}), 0)


# ---------------------------------------------------------------------------------------------- servicios

def gimnasio():
    b = B("ciudad_gimnasio", "Gimnasio", 1, 1, "Poco común", "", "Pesas, regaderas y lockers.", "")
    f = b.floor("Planta única")
    f.room(1, 1, 12, 7, "Pesas", "publico").room(1, 8, 6, 11, "Vestidores", "servicio").room(7, 8, 12, 11, "Oficina", "oficina")
    f.door(5, 0, "N").door(6, 0, "N").door(3, 7, "S").door(9, 7, "S")
    f.f("X", (2, 2), (4, 2), (8, 2), (10, 2)).row("Q", 2, 5, 4, 5).row("Q", 8, 5, 10, 5).fd("M", "w", (12, 3)).f("K", (12, 4))
    f.f("N", (3, 0), (8, 0))
    f.fd("d", "s", (1, 8), (2, 8), (3, 8)).f("w", (6, 11)).f("l", (4, 11), (5, 11)).fd("D", "s", (10, 9)).fd("s", "n", (10, 10))
    f.fd("C", "w", (12, 11))
    return Spec(b, fachada("black_concrete", "yellow_concrete", corner="gray_concrete", floors={"publico": "black_concrete"}),
                [0], {"d": "edificio/hospital_locker", "C": "casa/oficina", "M": "casa/oficina"}, 0)


def correos():
    b = B("ciudad_correos", "Oficina de correos", 1, 1, "Poco común", "", "Ventanillas y bodega de paquetes.", "")
    f = b.floor("Planta única")
    f.room(1, 1, 12, 5, "Ventanillas", "publico").room(1, 6, 12, 11, "Paquetería", "bodega")
    f.door(5, 0, "N").door(6, 0, "N").door(10, 5, "S")
    f.row("M", 2, 4, 8, 4).f("K", (3, 4), (7, 4)).row("Q", 2, 2, 4, 2).row("Q", 8, 2, 10, 2)
    f.row("B", 1, 7, 6, 7).row("B", 1, 9, 6, 9).fd("E", "w", (12, 7), (12, 8), (12, 9)).f("x", (8, 11), (9, 11), (10, 11))
    return Spec(b, fachada("white_concrete", "red_concrete", corner="green_concrete", storefront=False),
                [0], {"B": "casa/bodega", "E": "casa/oficina", "M": "casa/oficina"}, 0)


def lavado_autos():
    b = B("ciudad_lavado", "Lavado de autos", 1, 1, "Poco común", "", "Patio de lavado y caseta.", "")
    f = b.floor("Planta única")
    f.room(1, 1, 8, 11, "Patio de lavado", "exterior").room(9, 1, 12, 6, "Caseta", "oficina").room(9, 7, 12, 11, "Bodega", "bodega")
    f.door(10, 0, "N").door(10, 6, "S")
    f.f("V", (3, 3), (4, 3), (3, 7), (4, 7)).fd("e", "w", (8, 5))
    f.fd("D", "w", (12, 3)).fd("s", "e", (11, 3)).f("K", (12, 5)).fd("B", "n", (9, 11), (10, 11)).fd("E", "w", (12, 8), (12, 9))
    return Spec(b, fachada("light_blue_concrete", "white_concrete", corner="blue_concrete", storefront=False),
                [0], {"B": "casa/cochera", "E": "casa/cochera", "e": "casa/cochera", "D": "casa/oficina"}, 0,
                courtyards=("Patio de lavado",))


def guarderia():
    b = B("ciudad_guarderia", "Guardería", 1, 1, "Poco común", "", "Salón de juegos, cunas y cocina.", "")
    f = b.floor("Planta única")
    f.room(1, 1, 7, 6, "Salón de juegos", "publico").room(8, 1, 12, 6, "Cunas", "dormir")
    f.room(1, 7, 5, 11, "Cocina", "servicio").room(6, 7, 8, 11, "Baños", "servicio").room(9, 7, 12, 11, "Dirección", "oficina")
    f.door(3, 0, "N").door(7, 3, "E").door(3, 6, "S").door(7, 6, "S").door(10, 6, "S")
    f.f("m", (3, 3), (5, 3)).fd("s", "n", (3, 4), (5, 4)).fd("y", "s", (2, 1)).f("P", (1, 6), (7, 1))
    f.f("b", (9, 2), (9, 3)).f("b", (11, 2), (11, 3)).fd("E", "w", (12, 5))
    f.fd("k", "e", (1, 8)).fd("f", "e", (1, 9)).f("m", (3, 10)).f("w", (6, 11), (8, 11)).f("l", (7, 9))
    f.fd("D", "w", (12, 9)).fd("s", "e", (11, 9)).fd("C", "n", (9, 11))
    return Spec(b, fachada("yellow_terracotta", "lime_concrete", corner="light_blue_concrete", storefront=False),
                [0], {"E": "casa/recamara", "C": "casa/oficina", "f": "casa/cocina"}, 0)


ALL = (duplex, esquina_cochera, estetica, consultorio, ropa, zapateria, taqueria, polleria, ciber, gimnasio, correos,
       refaccionaria, lavado_autos, guarderia, miscelanea_casa)


def specs():
    return [fn() for fn in ALL]

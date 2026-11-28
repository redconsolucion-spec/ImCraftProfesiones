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


# ====================================================================== edificios de 1 chunk (14 × 13 + banqueta)
# Coordenadas dentro del edificio: x 0..13, z 0..12. Muros en x=0/13 y z=0/12; el frente (entrada) es z=0.

def plan_libreria():
    b = B("libreria", "Librería", 1, 1, "Común", "Ladrillo rojo con marquesina verde y vitrina",
          "Tienda de libros en planta baja; bodega y oficina arriba.", "")
    f = b.floor("Planta baja: tienda")
    f.room(1, 1, 12, 7, "Tienda", "publico").room(1, 8, 6, 11, "Rincón de lectura", "publico").room(7, 8, 12, 11, "Libros raros", "especial")
    f.door(6, 0, "N").door(7, 0, "N").door(3, 7, "S").door(9, 7, "S")
    f.stair(11, 2, 12, 6)
    f.row("L", 1, 2, 1, 6).row("L", 4, 2, 4, 5).row("L", 7, 2, 7, 5)
    f.fd("M", "n", (9, 1)).fd("K", "n", (10, 1))
    f.fd("S", "e", (1, 9), (1, 10)).f("m", (3, 10)).f("P", (5, 11))
    f.fd("E", "w", (12, 8), (12, 9), (12, 10), (12, 11)).f("C", (8, 11)).f("L", (8, 8), (9, 8))
    f = b.floor("Piso 1: bodega y oficina")
    f.room(1, 1, 8, 11, "Bodega", "bodega").room(9, 1, 12, 11, "Oficina", "oficina")
    f.door(8, 9, "E")
    f.stair(11, 2, 12, 6)
    f.row("B", 1, 1, 6, 1).row("E", 1, 3, 1, 10).row("B", 4, 4, 4, 8).f("C", (7, 11))
    f.fd("D", "w", (11, 9)).fd("s", "e", (10, 9)).f("L", (12, 11), (11, 11)).f("P", (9, 11))
    return b


def plan_videoclub():
    b = B("videoclub", "Videoclub", 1, 1, "Común", "Fachada negra con letrero de neón",
          "Estantes de películas, sala de proyección y bodega.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 12, 8, "Tienda", "publico").room(1, 9, 6, 11, "Proyección", "especial").room(7, 9, 12, 11, "Bodega", "bodega")
    f.door(6, 0, "N").door(7, 0, "N").door(3, 8, "S").door(9, 8, "S")
    f.f("N", (2, 0), (3, 0), (10, 0), (11, 0))
    f.fd("c", "e", *[(1, z) for z in range(2, 8)]).row("c", 4, 3, 4, 6).row("c", 7, 3, 7, 6)
    f.fd("M", "n", (10, 6), (11, 6)).fd("K", "n", (9, 6)).fd("s", "n", (10, 7))
    f.fd("u", "w", (12, 2), (12, 3))
    f.fd("S", "n", (2, 11), (3, 11), (4, 11)).fd("T", "s", (3, 9))
    f.row("B", 8, 11, 11, 11).f("C", (12, 9))
    return b


def plan_ferreteria():
    b = B("ferreteria", "Ferretería", 1, 1, "Común", "Piedra con franja amarilla",
          "Pasillos de herramientas, bodega y patio de madera.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 12, 7, "Tienda", "publico").room(1, 8, 7, 11, "Bodega", "bodega").room(8, 8, 12, 11, "Patio de madera", "exterior")
    f.door(6, 0, "N").door(7, 0, "N").door(4, 7, "S").door(10, 7, "S")
    f.fd("E", "e", *[(1, z) for z in range(2, 7)]).row("E", 4, 2, 4, 5).row("E", 7, 2, 7, 5).row("E", 10, 2, 10, 5)
    f.fd("M", "w", (12, 4), (12, 6)).fd("K", "w", (12, 5))
    f.row("B", 1, 11, 5, 11).f("C", (7, 9)).fd("X", "s", (1, 8))
    f.f("B", (12, 11), (11, 11)).f("X", (8, 11))
    return b


def plan_armas():
    b = B("armas", "Tienda de armas", 1, 1, "Rara", "Gris oscuro con rejas",
          "Mostrador, vitrinas, bóveda y taller.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 12, 6, "Tienda", "publico").room(1, 7, 6, 11, "Bóveda", "especial").room(7, 7, 12, 11, "Taller", "servicio")
    f.door(6, 0, "N").door(7, 0, "N").door(3, 6, "S").door(9, 6, "S")
    f.fd("R", "e", (1, 2), (1, 3), (1, 4), (1, 5)).fd("R", "w", (12, 2), (12, 3), (12, 4), (12, 5))
    f.fd("M", "n", (5, 4), (7, 4), (8, 4)).fd("K", "n", (6, 4))
    f.fd("A", "e", (1, 8), (1, 9), (1, 10), (1, 11)).row("B", 3, 11, 5, 11)
    f.fd("X", "w", (12, 8)).fd("D", "n", (9, 11)).fd("s", "s", (9, 10)).f("C", (8, 8))
    return b


def plan_bar():
    b = B("bar", "Bar / restaurante", 1, 1, "Común", "Madera oscura con franja roja",
          "Barra, mesas, cocina, baños y bodega.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 12, 7, "Salón", "publico").room(1, 8, 6, 11, "Cocina", "servicio")
    f.room(7, 8, 9, 11, "Baños", "servicio").room(10, 8, 12, 11, "Bodega", "bodega")
    f.door(6, 0, "N").door(7, 0, "N").door(3, 7, "S").door(8, 7, "S").door(11, 7, "S")
    f.fd("M", "w", (12, 2), (12, 3), (12, 5)).fd("K", "w", (12, 4)).fd("s", "e", (11, 2), (11, 3), (11, 4), (11, 5))
    for (x, z) in ((3, 3), (3, 6), (7, 3), (7, 6)):
        f.f("m", (x, z)).fd("s", "e", (x - 1, z)).fd("s", "w", (x + 1, z))
    f.f("k", (1, 9), (1, 10)).f("f", (1, 11)).f("m", (4, 10)).f("E", (6, 11))
    f.f("w", (7, 11), (9, 11)).f("l", (8, 9))
    f.row("B", 10, 11, 12, 11).f("E", (12, 9))
    return b


def plan_policia():
    b = B("policia", "Estación de policía", 1, 1, "Poco común", "Cuarzo liso con franjas azules",
          "Recepción, celdas y oficina; arriba capitán, oficinas y comedor; sótano con armería.", "")
    f = b.floor("Sótano: armería y evidencias")
    f.room(1, 1, 5, 11, "Archivo", "bodega").room(6, 1, 12, 5, "Armería", "especial").room(6, 6, 12, 11, "Evidencias", "bodega")
    f.door(5, 3, "E").door(9, 5, "S")
    f.stair(1, 1, 2, 2)
    f.fd("A", "w", (12, 1), (12, 2), (12, 3), (12, 4)).fd("R", "s", (7, 1), (8, 1), (9, 1), (10, 1)).fd("X", "s", (11, 1))
    f.fd("B", "w", (12, 7), (12, 8), (12, 9), (12, 10)).row("B", 7, 11, 10, 11).fd("E", "s", (7, 7), (8, 7))
    f.fd("L", "e", *[(1, z) for z in range(5, 11)]).fd("D", "n", (3, 9)).fd("s", "s", (3, 8))
    f = b.floor("Planta baja: recepción y celdas")
    f.room(1, 1, 12, 5, "Recepción", "publico").room(1, 6, 3, 8, "Celda 1", "dormir").room(1, 9, 3, 11, "Celda 2", "dormir")
    f.room(4, 6, 7, 11, "Pasillo", "pasillo").room(8, 6, 12, 11, "Oficina", "oficina")
    f.door(6, 0, "N").door(7, 0, "N").door(5, 5, "S").door(7, 8, "E")
    f.fd("M", "n", (4, 3), (5, 3), (7, 3), (8, 3)).fd("K", "n", (6, 3)).fd("s", "n", (5, 4), (7, 4))
    f.fd("S", "w", (12, 1), (12, 2)).f("P", (10, 1), (3, 1))
    f.f("i", (3, 6), (3, 8), (3, 9), (3, 11)).gap((3, 7), (3, 10))
    f.f("b", (1, 7), (2, 7)).f("w", (1, 6)).f("b", (1, 10), (2, 10)).f("w", (1, 9))
    f.stair(11, 6, 12, 11)
    f.fd("D", "e", (8, 7), (8, 9)).fd("s", "w", (9, 7), (9, 9)).fd("d", "n", (8, 11), (9, 11)).f("C", (10, 11))
    f = b.floor("Primer piso: oficinas y comedor")
    f.room(1, 1, 5, 5, "Capitán", "oficina").room(6, 1, 12, 5, "Oficinas", "oficina")
    f.room(1, 6, 9, 11, "Comedor", "servicio").room(10, 6, 12, 11, "", "pasillo")
    f.door(5, 3, "E").door(10, 5, "S")
    f.stair(11, 6, 12, 11)
    f.fd("D", "s", (3, 2)).fd("s", "n", (3, 3)).f("L", (1, 1), (1, 2)).f("C", (4, 1)).f("P", (1, 4))
    f.fd("D", "s", (7, 2), (8, 2)).fd("s", "n", (7, 3)).fd("D", "s", (10, 2), (11, 2)).fd("s", "n", (10, 3))
    f.fd("d", "w", (12, 4)).fd("d", "n", (7, 5), (8, 5))
    f.row("m", 3, 8, 5, 8).fd("s", "s", (3, 7), (5, 7)).fd("s", "n", (3, 9), (5, 9))
    f.f("k", (1, 11), (2, 11)).f("f", (3, 11)).fd("T", "w", (9, 7)).fd("S", "e", (7, 11), (8, 11))
    f = b.floor("Azotea")
    f.room(1, 1, 12, 11, "Azotea", "exterior")
    f.f("G", (2, 2)).f("B", (9, 10), (9, 9))
    return b


def plan_hospital_chico():
    b = B("hospital_chico", "Hospital chico", 1, 1, "Poco común", "Hormigón blanco, franja verde agua y cruz roja",
          "Urgencias y farmacia, habitaciones, quirófano.", "")
    f = b.floor("Planta baja: urgencias y farmacia")
    f.room(1, 1, 12, 6, "Urgencias y espera", "publico").room(1, 7, 6, 11, "Farmacia", "especial")
    f.room(7, 7, 12, 11, "Consultorio", "clinico")
    f.door(5, 0, "N").door(6, 0, "N").door(7, 0, "N").door(8, 0, "N").door(3, 6, "S").door(9, 6, "S")
    f.stair(11, 1, 12, 6)
    f.fd("M", "n", (4, 3), (5, 3), (7, 3), (8, 3)).fd("K", "n", (6, 3)).fd("s", "n", (5, 4), (7, 4))
    f.fd("S", "e", (1, 2), (1, 3), (1, 4), (1, 5)).f("P", (1, 1))
    f.fd("E", "e", (1, 8), (1, 9), (1, 10)).fd("E", "n", (2, 11), (3, 11), (4, 11), (5, 11)).f("C", (5, 8))
    f.f("b", (11, 9), (12, 9)).f("b", (11, 11), (12, 11)).f("l", (7, 11)).fd("D", "e", (8, 8)).fd("s", "w", (9, 8))
    f = b.floor("Piso 1: habitaciones")
    f.room(1, 1, 5, 4, "Cuarto 1", "dormir").room(1, 5, 5, 8, "Cuarto 2", "dormir").room(1, 9, 5, 11, "Baños", "servicio")
    f.room(6, 1, 12, 7, "", "pasillo").room(11, 8, 12, 11, "", "pasillo").room(6, 8, 10, 11, "Enfermería", "clinico")
    f.door(5, 2, "E").door(5, 6, "E").door(5, 10, "E").door(8, 7, "S")
    f.stair(11, 1, 12, 6)
    f.f("b", (1, 2), (2, 2)).f("B", (4, 1)).f("b", (1, 6), (2, 6)).f("B", (4, 5))
    f.f("w", (1, 11), (2, 11)).f("l", (4, 11))
    f.fd("M", "e", (7, 2), (7, 3), (7, 4)).fd("s", "w", (8, 3)).fd("d", "w", (12, 9), (12, 10))
    f.fd("E", "w", (10, 8), (10, 9), (10, 10)).f("C", (6, 11)).f("b", (7, 10), (8, 10))
    f = b.floor("Piso 2: quirófano")
    f.room(1, 1, 7, 7, "Quirófano", "especial").room(1, 8, 7, 11, "Esterilización", "clinico").room(8, 1, 12, 11, "", "pasillo")
    f.door(7, 4, "E").door(7, 9, "E").door(4, 7, "S")
    f.stair(11, 1, 12, 6)
    f.row("m", 3, 3, 3, 5).fd("E", "s", (1, 1), (2, 1), (3, 1), (4, 1)).f("l", (6, 1)).f("G", (1, 6))
    f.fd("B", "n", (1, 11), (2, 11), (3, 11), (4, 11)).fd("E", "e", (1, 8), (1, 9))
    f.fd("d", "n", (9, 11), (10, 11)).f("C", (12, 11)).fd("D", "e", (9, 8)).fd("s", "w", (10, 8))
    f = b.floor("Azotea")
    f.room(1, 1, 12, 11, "Azotea", "exterior")
    f.f("G", (2, 2), (3, 2)).f("B", (9, 10))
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


# ====================================================================== ajuste de los grandes al tamaño con banqueta

def shrink(b, W, D):
    """Quita columnas/filas interiores (donde menos estorba) para que el plano quepa en W×D."""
    oldW, oldD = b.cw * 16, b.ch * 16
    rx, rz = oldW - W, oldD - D

    def pick(axis, n, size):
        cost = {c: 0.0 for c in range(2, size - 2)}
        for fl in b.floors:
            for (x0, z0, x1, z1, name, kind) in fl.rooms:
                a0, a1 = (x0, x1) if axis == 0 else (z0, z1)
                for c in range(a0, a1 + 1):
                    if c in cost and a1 - a0 + 1 <= 5:
                        cost[c] += 60
                    if c in cost and c in (a0, a1):
                        cost[c] += 8
            for it in fl.furn:
                c = it[axis]
                if c in cost:
                    cost[c] += 3
            for (x, z, sd) in fl.doors:
                c = (x, z)[axis]
                for cc in (c - 1, c, c + 1):
                    if cc in cost:
                        cost[cc] += 25
            for (x0, z0, x1, z1) in fl.stairs:
                a0, a1 = (x0, x1) if axis == 0 else (z0, z1)
                for c in range(a0 - 1, a1 + 2):
                    if c in cost:
                        cost[c] += 500
        chosen = []
        for c in sorted(cost, key=lambda c: (cost[c], abs(c - size / 2))):
            if all(abs(c - o) > 2 for o in chosen):
                chosen.append(c)
            if len(chosen) == n:
                break
        return sorted(chosen)

    RX, RZ = pick(0, rx, oldW), pick(1, rz, oldD)

    def f(v, R):
        return v - sum(1 for r in R if r < v)

    def fe(v, R):  # fin de rango
        return f(v + 1, R) - 1

    for fl in b.floors:
        fl.rooms = [(f(x0, RX), f(z0, RZ), fe(x1, RX), fe(z1, RZ), n, k) for (x0, z0, x1, z1, n, k) in fl.rooms]
        fl.doors = [(f(x, RX), f(z, RZ), sd) for (x, z, sd) in fl.doors]
        fl.stairs = [(f(x0, RX), f(z0, RZ), fe(x1, RX), fe(z1, RZ)) for (x0, z0, x1, z1) in fl.stairs]
        seen, furn = set(), []
        for it in fl.furn:
            if it[0] in RX or it[1] in RZ:
                continue
            nx, nz = f(it[0], RX), f(it[1], RZ)
            if (nx, nz) in seen:
                continue
            seen.add((nx, nz))
            furn.append((nx, nz) + tuple(it[2:]))
        fl.furn = furn
        fl.gaps = [(f(x, RX), f(z, RZ)) for (x, z) in getattr(fl, "gaps", []) if x not in RX and z not in RZ]
    b.removed = (RX, RZ)
    return b


def flip_z(b, D):
    """Voltea el plano de frente a atrás (para que la entrada quede al frente, donde va la banqueta ancha)."""
    sw = {"N": "S", "S": "N", "n": "s", "s": "n"}
    for fl in b.floors:
        fl.rooms = [(x0, D - 1 - z1, x1, D - 1 - z0, n, k) for (x0, z0, x1, z1, n, k) in fl.rooms]
        fl.doors = [(x, D - 1 - z, sw.get(sd, sd)) for (x, z, sd) in fl.doors]
        fl.stairs = [(x0, D - 1 - z1, x1, D - 1 - z0) for (x0, z0, x1, z1) in fl.stairs]
        fl.furn = [(it[0], D - 1 - it[1], it[2]) + ((sw.get(it[3], it[3]),) if len(it) > 3 else ()) for it in fl.furn]
        fl.gaps = [(x, D - 1 - z) for (x, z) in getattr(fl, "gaps", [])]
    return b


FLIP = {"escuela", "motel"}


# ====================================================================== estilos y especificaciones

def specs():
    P = {b.key: tweak(b) for b in planos.edificios()}
    for fn in (plan_policia, plan_hospital_chico, plan_libreria, plan_videoclub, plan_ferreteria, plan_armas, plan_bar):
        bb = fn()
        P[bb.key] = bb
    P["carcel"] = plan_carcel()
    for bb in P.values():
        if bb.cw * bb.ch > 1:
            shrink(bb, bb.cw * 16 - 2, bb.ch * 16 - 3)
        if bb.key in FLIP:
            flip_z(bb, bb.ch * 16 - 3)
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
        [0, 1], {"E": "edificio/libreria", "C": "casa/biblioteca", "B": "casa/bodega"}, 0.05)
    add("videoclub", make_style(wall="black_concrete", corner="gray_concrete", stripe="purple_concrete", glass="gray_stained_glass",
                                inner="light_gray_concrete", door="dark_oak_door", wood="dark_oak", kcolor="black", sofa="red",
                                step="blackstone_stairs", floors={"publico": "gray_concrete", "especial": "red_concrete",
                                                                   "bodega": "polished_andesite", "servicio": "white_concrete"}),
        [0], {"c": "edificio/videoclub", "B": "casa/bodega", "C": "edificio/videoclub", "T": "casa/sala"}, 0.05)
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
        [0, 1], {"C": "edificio/bomberos", "A": "casa/cochera", "d": "edificio/bomberos", "B": "casa/bodega", "f": "casa/cocina",
                 "e": "edificio/bomberos", "T": "casa/sala"}, 0.05)
    add("gasolinera", make_style(wall="white_concrete", corner="red_concrete", stripe="red_concrete", glass="glass",
                                 inner="white_concrete", door="birch_door", wood="birch", kcolor="red",
                                 floors={"publico": "white_concrete", "bodega": "gray_concrete", "exterior": "gray_concrete"}),
        [0], {"E": "edificio/gasolinera", "f": "edificio/supermercado_refri", "B": "casa/cochera", "C": "edificio/gasolinera"}, 0.06,
        covered=("Bombas (techado)",))
    add("supermercado", make_style(wall="smooth_sandstone", corner="cut_sandstone", stripe="orange_concrete", glass="glass",
                                   inner="white_concrete", door="birch_door", wood="birch", kcolor="orange", step="sandstone_stairs",
                                   floors={"publico": "white_concrete", "clinico": "light_blue_concrete", "especial": "red_terracotta",
                                           "bodega": "gray_concrete", "exterior": "gray_concrete"}),
        [0], {"E": "edificio/supermercado", "f": "edificio/supermercado_refri", "B": "casa/bodega", "C": "edificio/supermercado"}, 0.05)
    add("ferreteria", make_style(wall="stone_bricks", corner="chiseled_stone_bricks", stripe="yellow_concrete", glass="glass",
                                 inner="spruce_planks", door="spruce_door", wood="spruce", kcolor="gray",
                                 floors={"publico": "polished_andesite", "bodega": "spruce_planks", "exterior": "gravel"}),
        [0], {"E": "edificio/ferreteria", "B": "casa/bodega", "C": "edificio/ferreteria"}, 0.05, courtyards=("Patio de madera",))
    add("armas", make_style(wall="gray_concrete", corner="black_concrete", stripe="black_concrete", glass="iron_bars",
                            inner="light_gray_concrete", door="dark_oak_door", wood="dark_oak", kcolor="gray", storefront=False,
                            step="blackstone_stairs",
                            floors={"publico": "polished_andesite", "especial": "gray_concrete", "servicio": "smooth_stone"}),
        [0], {"R": "edificio/armas", "A": "edificio/policia_armeria", "B": "edificio/armas", "C": "casa/armeria"}, 0.015)
    add("escuela", make_style(wall="orange_terracotta", corner="white_concrete", stripe="white_concrete", glass="glass",
                              inner="smooth_sandstone", door="oak_door", wood="oak", kcolor="white", storefront=False,
                              floors={"publico": "oak_planks", "servicio": "smooth_stone", "oficina": "oak_planks",
                                      "pasillo": "polished_andesite", "especial": "white_concrete"}),
        [0, 1], {"C": "edificio/escuela", "d": "edificio/escuela", "E": "edificio/escuela", "f": "casa/cocina"}, 0.04)
    add("iglesia", make_style(wall="polished_diorite", corner="stone_bricks", stripe="chiseled_stone_bricks",
                              glass="yellow_stained_glass", inner="polished_diorite", door="dark_oak_door", wood="dark_oak",
                              storefront=False, step="stone_brick_stairs",
                              floors={"publico": "polished_andesite", "especial": "smooth_quartz", "oficina": "dark_oak_planks"}),
        [0], {"C": "edificio/iglesia", "B": "casa/bodega"}, 0.05, post=post_iglesia)
    add("bar", make_style(wall="dark_oak_planks", corner="dark_oak_log", stripe="red_concrete", glass="glass", inner="spruce_planks",
                          door="dark_oak_door", wood="dark_oak", kcolor="red", sofa="red", step="dark_oak_stairs",
                          floors={"publico": "dark_oak_planks", "servicio": "white_concrete", "bodega": "spruce_planks"}),
        [0], {"E": "edificio/bar", "f": "edificio/supermercado_refri", "B": "casa/bodega"}, 0.08)
    add("motel", make_style(wall="smooth_sandstone", corner="cut_sandstone", stripe="light_blue_concrete", glass="glass",
                            inner="white_concrete", door="warped_door", wood="oak", kcolor="light_blue", sofa="blue",
                            bed="light_blue", fence="oak_fence", step="sandstone_stairs",
                            floors={"dormir": "oak_planks", "publico": "white_concrete", "exterior": "smooth_stone"}),
        [0, 0], {"B": "edificio/motel", "C": "casa/oficina", "T": "casa/sala"}, 0.05)
    add("carcel", make_style(wall="gray_concrete", corner="stone_bricks", stripe="black_concrete", glass="iron_bars",
                             inner="light_gray_concrete", door="spruce_door", wood="spruce", kcolor="gray", storefront=False,
                             fence="iron_bars",
                             floors={"dormir": "smooth_stone", "pasillo": "polished_andesite", "oficina": "polished_andesite",
                                     "publico": "light_gray_concrete", "especial": "gray_concrete", "clinico": "white_concrete"}),
        [0, 0], {"A": "edificio/policia_armeria", "R": "edificio/policia_armeria", "d": "edificio/carcel",
                 "E": "edificio/hospital", "C": "edificio/carcel"}, 0.015, courtyards=("Patio",))
    add("reten", make_style(wall="green_terracotta", corner="spruce_log", stripe="green_concrete", glass="glass",
                            inner="green_terracotta", door="spruce_door", wood="spruce", kcolor="green", storefront=False,
                            fence="spruce_fence", floors={"dormir": "green_concrete", "oficina": "spruce_planks",
                                                           "especial": "gray_concrete", "exterior": "gray_concrete"}),
        [0], {"A": "edificio/reten", "B": "edificio/reten", "E": "edificio/hospital", "C": "edificio/reten"}, 0.02,
        courtyards=("Camino con barrera",))
    import residencial
    out.extend(residencial.specs(make_style, Spec))
    import casas
    out.extend(casas.specs())
    # casas rurales (las del campo) como lotes de pueblo: patio de pasto y orilla de terracería
    import campo
    for fn in (campo.casa_adobe, campo.jacal, campo.casa_campo, campo.tienda_rancho, campo.capilla):
        sp = fn()
        sp.style["sidewalk"] = "grass_block"
        sp.style["curb"] = "dirt_path"
        out.append(sp)
    # edificios de pueblo (3.0.0): solo los usa el estilo de pueblo (factor 0 en las ciudades)
    import pueblo
    out.extend(pueblo.specs())
    # 3.2.0: barrio de ciudad (entran a la lista normal) y torres de metrópoli (solo su estilo: factor 0)
    import ciudad
    for sp in ciudad.specs():
        sp.factor = 0.06
        out.append(sp)
    import metro
    out.extend(metro.specs())
    # 3.3.0: casas especiales (raras). Las de ciudad entran a la lista común con peso bajo; las de pueblo y metrópoli
    # solo a su estilo (gen_citystyles.py).
    import especiales
    for sp in especiales.specs():
        sp.factor = 0.012 if sp.key in ("esp_prepper", "esp_barricada", "esp_veterano", "esp_policia", "esp_bandidos") else 0
        out.append(sp)
    add("granja", make_style(wall="birch_planks", corner="stripped_birch_log", stripe="red_terracotta", glass="glass",
                             inner="birch_planks", door="birch_door", wood="birch", kcolor="white", roof="red_terracotta",
                             fence="oak_fence", storefront=False, step="birch_stairs",
                             floors={"publico": "oak_planks", "servicio": "white_concrete", "dormir": "oak_planks",
                                     "bodega": "spruce_planks"}),
        [0], {"B": "edificio/granja", "f": "casa/cocina", "C": "edificio/granja", "T": "casa/sala"}, 0.04,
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
    cx = bd.s.W // 2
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

def importados():
    p = os.path.join(os.path.dirname(os.path.abspath(__file__)), "importados.json")
    return json.load(open(p)) if os.path.exists(p) else {}


def citystyles(all_specs):
    singles = [{"factor": s.factor, "value": f"imcraftprof:{s.key}"} for s in all_specs if s.plan.cw == s.plan.ch == 1]
    multis = [{"factor": s.factor, "value": f"imcraftprof:{s.key}"} for s in all_specs if s.plan.cw * s.plan.ch > 1]
    for k, v in importados().items():     # casas copiadas de otros mundos (importar.py)
        (singles if v["chunks"] == [1, 1] else multis).append({"factor": v["factor"], "value": f"imcraftprof:{k}"})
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
        bd, g, names = s.generate() if hasattr(s, "generate") else lcgen.generate(s)
        print(f"{s.key}: {len(names)} chunk(s), {len(g.b)} bloques, {len({v for v in g.b.values()})} estados")
        for n in bd.notes:
            print("   ", n)
    if not only:
        citystyles(all_specs)
        sizes = {s.key: [s.plan.cw, s.plan.ch] for s in all_specs}
        sizes.update({k: v["chunks"] for k, v in importados().items()})
        out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data", "imcraftprof", "edificios.json")
        json.dump(sizes, open(out, "w"), indent=1)

"""Planos de los edificios propuestos para ImCraft (solo diseño, no se usan en el mod todavía).

Cada edificio: tamaño en chunks (16x16 bloques), pisos con cuartos, puertas, escaleras y muebles.
Genera un SVG por edificio en /home/claude/planos/.
"""
import html
import os

OUT = os.environ.get("PLANOS_OUT", "/home/claude/planos")
CELL = 18

ROOM_COLORS = {
    "publico": ("#FAEEDA", "#854F0B"),
    "oficina": ("#E6F1FB", "#185FA5"),
    "servicio": ("#F1EFE8", "#5F5E5A"),
    "dormir": ("#EEEDFE", "#534AB7"),
    "clinico": ("#E1F5EE", "#0F6E56"),
    "bodega": ("#F5E6D3", "#7A4A1E"),
    "especial": ("#FCEBEB", "#A32D2D"),
    "exterior": ("#EAF3DE", "#3B6D11"),
    "pasillo": ("#FFFFFF", "#888780"),
}

FURN = {
    "L": ("Librero", "#7A4A1E"), "E": ("Estante con botín", "#BA7517"), "M": ("Mostrador", "#888780"),
    "K": ("Caja registradora", "#5F5E5A"), "S": ("Sillón", "#993556"), "s": ("Silla", "#B4B2A9"),
    "m": ("Mesa", "#A88A5A"), "D": ("Escritorio", "#A88A5A"), "C": ("Cofre con botín", "#BA7517"),
    "B": ("Caja / barril con botín", "#854F0B"), "T": ("Tele", "#2C2C2A"), "k": ("Estufa", "#444441"),
    "f": ("Refri / hielera", "#85B7EB"), "b": ("Cama", "#AFA9EC"), "w": ("Excusado", "#D3D1C7"),
    "l": ("Lavabo", "#B5D4F4"), "R": ("Vitrina de armas", "#A32D2D"), "P": ("Planta", "#639922"),
    "A": ("Cofre de armería", "#791F1F"), "G": ("Generador", "#EF9F27"), "V": ("Vehículo", "#D85A30"),
    "g": ("Bomba de gasolina", "#E24B4A"), "X": ("Banco de trabajo", "#5F5E5A"), "p": ("Pupitre", "#C0A070"),
    "Q": ("Banca", "#8A6A40"), "i": ("Barrotes", "#5F5E5A"), "x": ("Costales", "#C2A878"),
    "N": ("Letrero de neón", "#D4537E"), "c": ("Cinta VHS (botín)", "#534AB7"), "H": ("Helipuerto", "#E24B4A"),
    "a": ("Ambulancia", "#F0F0F0"), "t": ("Tienda de campaña", "#3B6D11"), "d": ("Lockers", "#378ADD"),
    "j": ("Escenario / púlpito", "#7A4A1E"), "z": ("Campana", "#EF9F27"), "h": ("Heno / establo", "#EF9F27"),
    "y": ("Pizarrón", "#27500A"), "u": ("Juego de arcade", "#7F77DD"), "e": ("Extintor / equipo", "#E24B4A"),
}


class Floor:
    def __init__(self, title):
        self.title = title
        self.rooms, self.doors, self.furn, self.stairs, self.labels, self.gaps = [], [], [], [], [], []

    def room(self, x0, z0, x1, z1, name, kind="publico"):
        self.rooms.append((x0, z0, x1, z1, name, kind))
        return self

    def door(self, x, z, side):
        self.doors.append((x, z, side))
        return self

    def f(self, code, *cells):
        for c in cells:
            self.furn.append((c[0], c[1], code))
        return self

    def row(self, code, x0, z0, x1, z1):
        for z in range(z0, z1 + 1):
            for x in range(x0, x1 + 1):
                self.furn.append((x, z, code))
        return self

    def fd(self, code, front, *cells):
        """Mueble con frente fijo (n, s, e, w)."""
        for c in cells:
            self.furn.append((c[0], c[1], code, front))
        return self

    def gap(self, *cells):
        """Hueco abierto (sin puerta) en un muro."""
        self.gaps.extend(cells)
        return self

    def stair(self, x0, z0, x1, z1):
        self.stairs.append((x0, z0, x1, z1))
        return self


class Building:
    def __init__(self, key, title, cw, ch, rarity, style, desc, loot):
        self.key, self.title, self.cw, self.ch = key, title, cw, ch
        self.rarity, self.style, self.desc, self.loot = rarity, style, desc, loot
        self.floors = []

    def floor(self, title):
        f = Floor(title)
        self.floors.append(f)
        return f


def svg_floor(b, fl, ox, oy):
    W, H = b.cw * 16, b.ch * 16
    out = []
    S = CELL
    out.append(f'<text x="{ox}" y="{oy - 8}" font-size="14" font-weight="500" fill="#2C2C2A">{html.escape(fl.title)}</text>')
    out.append(f'<rect x="{ox}" y="{oy}" width="{W * S}" height="{H * S}" fill="#F7F6F2" stroke="#2C2C2A" stroke-width="3"/>')
    for (x0, z0, x1, z1, name, kind) in fl.rooms:
        fill, stroke = ROOM_COLORS[kind]
        out.append(f'<rect x="{ox + x0 * S}" y="{oy + z0 * S}" width="{(x1 - x0 + 1) * S}" height="{(z1 - z0 + 1) * S}" '
                   f'fill="{fill}" stroke="#2C2C2A" stroke-width="2"/>')
    for (x0, z0, x1, z1) in fl.stairs:
        for i in range(x0, x1 + 1):
            for j in range(z0, z1 + 1):
                out.append(f'<rect x="{ox + i * S + 1}" y="{oy + j * S + 1}" width="{S - 2}" height="{S - 2}" fill="#D3D1C7"/>')
                out.append(f'<line x1="{ox + i * S + 2}" y1="{oy + j * S + S / 2}" x2="{ox + i * S + S - 2}" '
                           f'y2="{oy + j * S + S / 2}" stroke="#888780" stroke-width="1"/>')
        out.append(f'<text x="{ox + (x0 + x1 + 1) * S / 2}" y="{oy + (z0 + z1 + 1) * S / 2 + 4}" font-size="11" '
                   f'text-anchor="middle" fill="#2C2C2A">Esc</text>')
    for item in fl.furn:
        x, z, code = item[:3]
        name, col = FURN[code]
        out.append(f'<rect x="{ox + x * S + 2}" y="{oy + z * S + 2}" width="{S - 4}" height="{S - 4}" rx="3" fill="{col}"/>')
        light = col.upper() in ("#F0F0F0", "#D3D1C7", "#B5D4F4", "#B4B2A9", "#AFA9EC", "#85B7EB", "#EF9F27", "#C2A878", "#C0A070")
        out.append(f'<text x="{ox + x * S + S / 2}" y="{oy + z * S + S / 2 + 4}" font-size="11" text-anchor="middle" '
                   f'fill="{"#2C2C2A" if light else "#FFFFFF"}">{code}</text>')
    for (x, z, side) in fl.doors:
        cx, cz = ox + x * S, oy + z * S
        if side == "N":
            r = (cx + 2, cz - 3, S - 4, 6)
        elif side == "S":
            r = (cx + 2, cz + S - 3, S - 4, 6)
        elif side == "W":
            r = (cx - 3, cz + 2, 6, S - 4)
        else:
            r = (cx + S - 3, cz + 2, 6, S - 4)
        out.append(f'<rect x="{r[0]}" y="{r[1]}" width="{r[2]}" height="{r[3]}" fill="#1D9E75"/>')
    for (x0, z0, x1, z1, name, kind) in fl.rooms:
        if not name:
            continue
        _, stroke = ROOM_COLORS[kind]
        cx = ox + (x0 + x1 + 1) * S / 2
        cy = oy + z0 * S + 3
        tw = len(name) * 6.6 + 10
        out.append(f'<rect x="{cx - tw / 2}" y="{cy}" width="{tw}" height="15" rx="3" fill="#FFFFFF" '
                   f'stroke="{stroke}" stroke-width="1"/>')
        out.append(f'<text x="{cx}" y="{cy + 11}" font-size="11" font-weight="500" text-anchor="middle" '
                   f'fill="{stroke}">{html.escape(name)}</text>')
    return out, W * S, H * S


def svg_building(b):
    pad = 24
    widths = []
    parts = []
    x = pad
    top = 150
    maxh = 0
    per_row = 3 if b.cw == 1 else (2 if b.cw == 2 else 1)
    col = 0
    row_y = top
    row_h = 0
    for fl in b.floors:
        s, w, h = svg_floor(b, fl, x, row_y)
        parts += s
        row_h = max(row_h, h)
        col += 1
        x += w + 36
        widths.append(x)
        if col >= per_row:
            col = 0
            x = pad
            row_y += row_h + 50
            row_h = 0
    total_w = max(max(widths) + pad, 900)
    total_h = row_y + (row_h if col else 0) + 30
    used = sorted({item[2] for fl in b.floors for item in fl.furn})
    lx, ly = pad, total_h + 10
    legend = []
    per = max(1, int((total_w - 2 * pad) // 190))
    for i, code in enumerate(used):
        name, colr = FURN[code]
        cx = lx + (i % per) * 190
        cy = ly + (i // per) * 22
        legend.append(f'<rect x="{cx}" y="{cy}" width="14" height="14" rx="3" fill="{colr}"/>')
        legend.append(f'<text x="{cx + 20}" y="{cy + 11}" font-size="12" fill="#444441">{code} {html.escape(name)}</text>')
    total_h = ly + ((len(used) + per - 1) // per) * 22 + 20
    head = [
        f'<text x="{pad}" y="34" font-size="22" font-weight="500" fill="#2C2C2A">{html.escape(b.title)}</text>',
        f'<text x="{pad}" y="58" font-size="13" fill="#5F5E5A">{b.cw}×{b.ch} chunks · {len(b.floors)} niveles · '
        f'{html.escape(b.rarity)} · {html.escape(b.style)}</text>',
        f'<text x="{pad}" y="82" font-size="13" fill="#2C2C2A">{html.escape(b.desc)}</text>',
        f'<text x="{pad}" y="104" font-size="13" fill="#854F0B">Botín: {html.escape(b.loot)}</text>',
    ]
    body = "\n".join(head + parts + legend)
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{total_w}" height="{total_h}" '
            f'viewBox="0 0 {total_w} {total_h}" font-family="sans-serif"><rect width="100%" height="100%" fill="#FFFFFF"/>'
            f'{body}</svg>')


# ====================================================================== EDIFICIOS

def edificios():
    out = []

    # ---------------------------------------------------------------- Librería
    b = Building("libreria", "Librería", 1, 1, "Poco común (1-2 por ciudad)",
                 "Ladrillo rojo con marquesina verde y vitrina",
                 "La mejor fuente de libros de habilidad. Planta de venta, rincón de lectura y bodega arriba.",
                 "libros vol. I-V de todas las habilidades, revistas de recetas; libros raros tras el mostrador")
    f = b.floor("Planta baja: tienda")
    f.room(1, 1, 14, 9, "Tienda", "publico").room(1, 10, 6, 14, "Rincón de lectura", "publico")
    f.room(7, 10, 10, 14, "Libros raros", "especial").room(11, 10, 14, 14, "", "pasillo")
    f.door(7, 0, "N").door(8, 0, "N").door(4, 9, "S").door(8, 9, "S")
    f.row("L", 1, 1, 1, 8).row("L", 14, 1, 14, 6).row("L", 4, 3, 4, 7).row("L", 7, 3, 7, 7).row("L", 10, 3, 10, 7)
    f.row("M", 11, 8, 13, 8).f("K", (12, 8))
    f.f("S", (2, 12), (3, 12)).f("m", (2, 13)).f("P", (5, 14)).row("E", 7, 14, 10, 14).f("C", (8, 11))
    f.stair(12, 11, 13, 14)
    f = b.floor("Piso 1: bodega y oficina")
    f.room(1, 1, 9, 14, "Bodega", "bodega").room(10, 1, 14, 8, "Oficina", "oficina").room(10, 9, 14, 14, "", "pasillo")
    f.door(10, 4, "W").door(12, 8, "S")
    f.row("B", 1, 1, 8, 1).row("B", 1, 4, 6, 4).row("B", 1, 7, 6, 7).row("E", 1, 10, 6, 10).f("C", (8, 13))
    f.f("D", (12, 3)).f("s", (12, 4)).f("L", (14, 1), (14, 2)).f("C", (11, 1))
    f.stair(12, 11, 13, 14)
    out.append(b)

    # ---------------------------------------------------------------- Videoclub
    b = Building("videoclub", "Videoclub", 1, 1, "Poco común",
                 "Fachada negra con franjas moradas y letrero de neón",
                 "Anaqueles con cintas VHS de habilidades y películas; cuarto trasero con teles para verlas.",
                 "cintas VHS de habilidad y de recetas, películas, palomitas, refrescos")
    f = b.floor("Planta única")
    f.room(1, 1, 14, 9, "Sala de venta", "publico").room(1, 10, 7, 14, "Cuarto de proyección", "especial")
    f.room(8, 10, 11, 14, "Bodega", "bodega").room(12, 10, 14, 14, "Baño", "servicio")
    f.door(7, 0, "N").door(8, 0, "N").door(4, 9, "S").door(9, 9, "S").door(13, 9, "S")
    f.row("N", 3, 0, 5, 0).row("N", 10, 0, 12, 0)
    f.row("c", 1, 2, 1, 8).row("c", 4, 3, 5, 7).row("c", 8, 3, 9, 7).row("c", 14, 2, 14, 6)
    f.row("M", 11, 8, 13, 8).f("K", (12, 8)).f("u", (12, 2), (12, 3))
    f.f("T", (1, 11), (4, 11)).f("S", (2, 13), (3, 13), (5, 13)).f("m", (6, 12))
    f.row("B", 8, 14, 11, 14).f("C", (11, 11)).f("w", (14, 14)).f("l", (12, 14))
    out.append(b)

    # ---------------------------------------------------------------- Hospital grande
    b = Building("hospital_grande", "Hospital grande", 2, 2, "Raro (1 por ciudad grande)",
                 "Hormigón blanco y gris claro, franja verde agua, helipuerto",
                 "Urgencias con entrada de ambulancias, tres pisos de cuartos, quirófanos, UCI y helipuerto.",
                 "todo el equipo de First Aid, uniformes de médico, libros de primeros auxilios vol. III-V")
    f = b.floor("Planta baja: urgencias")
    f.room(1, 1, 12, 9, "Entrada de ambulancias", "exterior").room(13, 1, 30, 12, "Recepción y espera", "publico")
    f.room(1, 10, 12, 30, "Urgencias", "clinico").room(13, 13, 21, 22, "Farmacia", "especial")
    f.room(22, 13, 30, 22, "Rayos X", "clinico").room(13, 23, 30, 30, "Cafetería", "publico")
    f.door(21, 0, "N").door(22, 0, "N").door(12, 5, "E").door(12, 16, "E").door(17, 12, "S").door(26, 12, "S").door(20, 22, "S")
    f.f("a", (4, 4), (5, 4), (4, 5), (5, 5)).f("a", (8, 4), (9, 4), (8, 5), (9, 5))
    f.row("M", 16, 6, 23, 6).f("K", (19, 6)).row("Q", 25, 2, 29, 2).row("Q", 25, 4, 29, 4).f("P", (14, 2), (30, 10))
    for z in (12, 16, 20, 24, 28):
        f.f("b", (2, z), (3, z)).f("B", (2, z + 1))
    f.f("l", (11, 11), (11, 29)).row("E", 14, 14, 20, 14).row("E", 14, 17, 18, 17).f("C", (20, 21))
    f.f("X", (26, 16)).f("D", (24, 20)).f("s", (24, 21))
    f.row("m", 16, 26, 18, 26).row("m", 22, 26, 24, 26).row("f", 28, 24, 30, 24).f("k", (14, 24))
    f.stair(28, 14, 29, 19)
    f = b.floor("Pisos 1-2: habitaciones")
    for i, x in enumerate(range(1, 30, 5)):
        f.room(x, 1, x + 4, 4, f"Cuarto {i + 1}", "dormir").room(x, 27, x + 4, 30, f"Cuarto {i + 7}", "dormir")
    f.room(1, 5, 30, 8, "", "pasillo").room(1, 23, 30, 26, "", "pasillo").room(1, 9, 30, 22, "Enfermería y lockers", "clinico")
    for x in range(1, 30, 5):
        f.door(x + 2, 4, "S").door(x + 2, 27, "N")
        f.f("b", (x, 2), (x + 1, 2)).f("B", (x + 3, 2)).f("b", (x, 29), (x + 1, 29)).f("B", (x + 3, 29))
    f.row("M", 10, 13, 20, 13).f("s", (12, 14), (16, 14)).row("d", 3, 10, 3, 20).row("E", 25, 10, 25, 18).f("C", (15, 18))
    f.stair(28, 14, 29, 19)
    f = b.floor("Piso 3: quirófanos y UCI")
    f.room(1, 1, 14, 14, "Quirófano 1", "especial").room(17, 1, 30, 14, "Quirófano 2", "especial")
    f.room(1, 17, 14, 30, "UCI", "clinico").room(17, 17, 30, 30, "Dirección", "oficina").room(15, 1, 16, 30, "", "pasillo")
    f.door(14, 7, "E").door(17, 7, "W").door(14, 23, "E").door(17, 23, "W")
    f.f("m", (7, 7), (7, 8)).f("m", (23, 7), (23, 8)).row("E", 1, 1, 6, 1).row("E", 24, 1, 29, 1).f("l", (13, 1), (18, 1))
    for z in (19, 22, 25, 28):
        f.f("b", (2, z), (3, z)).f("G", (5, z))
    f.f("D", (22, 22), (23, 22)).f("s", (22, 23)).row("L", 30, 18, 30, 22).f("C", (29, 29)).row("d", 18, 29, 21, 29)
    f.stair(28, 14, 29, 16)
    f = b.floor("Azotea: helipuerto")
    f.room(1, 1, 30, 30, "Azotea", "exterior")
    f.row("H", 10, 10, 21, 10).row("H", 10, 21, 21, 21).row("H", 10, 10, 10, 21).row("H", 21, 10, 21, 21)
    f.row("H", 14, 13, 14, 18).row("H", 17, 13, 17, 18).row("H", 14, 15, 17, 16)
    f.f("G", (3, 3), (4, 3)).f("B", (27, 27), (28, 27))
    out.append(b)

    # ---------------------------------------------------------------- Estación de bomberos
    b = Building("bomberos", "Estación de bomberos", 2, 1, "Poco común",
                 "Ladrillo rojo, portones blancos, franja amarilla",
                 "Cochera con autobomba y equipo, dormitorios y cocina arriba, torre de mangueras.",
                 "uniformes de bombero, hachas, botas, extintores (decorativos), comida")
    f = b.floor("Planta baja: cochera")
    f.room(1, 1, 20, 14, "Cochera", "bodega").room(21, 1, 30, 7, "Oficina", "oficina").room(21, 8, 30, 14, "Equipo", "especial")
    f.door(6, 0, "N").door(7, 0, "N").door(8, 0, "N").door(13, 0, "N").door(14, 0, "N").door(15, 0, "N")
    f.door(21, 4, "W").door(21, 11, "W")
    f.row("V", 5, 3, 9, 10).row("V", 12, 3, 16, 10).row("e", 1, 1, 1, 6).row("X", 1, 12, 4, 12)
    f.f("D", (24, 3), (25, 3)).f("s", (24, 4)).f("C", (29, 2)).row("d", 22, 13, 29, 13).row("A", 29, 9, 29, 11)
    f.stair(28, 4, 29, 6)
    f = b.floor("Piso 1: dormitorios y cocina")
    f.room(1, 1, 14, 14, "Dormitorio", "dormir").room(15, 1, 26, 9, "Cocina y comedor", "publico")
    f.room(15, 10, 26, 14, "Baños", "servicio").room(27, 1, 30, 14, "", "pasillo")
    f.door(14, 5, "E").door(26, 5, "E").door(26, 12, "E")
    for z in (2, 5, 8, 11):
        f.f("b", (2, z), (3, z)).f("B", (5, z)).f("b", (12, z), (13, z))
    f.row("k", 16, 1, 18, 1).f("f", (19, 1)).row("m", 19, 5, 23, 5).f("s", (19, 4), (21, 4), (23, 4), (19, 6), (21, 6), (23, 6))
    f.f("w", (16, 13), (18, 13)).f("l", (21, 13), (23, 13)).f("T", (25, 2))
    f.stair(28, 4, 29, 6)
    out.append(b)

    # ---------------------------------------------------------------- Gasolinera
    b = Building("gasolinera", "Gasolinera", 2, 1, "Común en carreteras y orillas de ciudad",
                 "Techo blanco sobre pilares, franja roja, tienda de vidrio",
                 "Bombas bajo techo, tiendita de conveniencia, baños y bodega con bidones.",
                 "bidones de gasolina, comida chatarra, refrescos, agua, cantimploras")
    f = b.floor("Planta única")
    f.room(1, 1, 17, 14, "Bombas (techado)", "exterior").room(18, 1, 30, 9, "Tienda", "publico")
    f.room(18, 10, 24, 14, "Bodega", "bodega").room(25, 10, 30, 14, "Baños", "servicio")
    f.door(18, 4, "W").door(18, 5, "W").door(21, 9, "S").door(27, 9, "S")
    f.f("g", (5, 5), (5, 9), (11, 5), (11, 9)).f("V", (7, 7), (8, 7), (9, 7))
    f.row("E", 21, 3, 21, 7).row("E", 24, 3, 24, 7).row("f", 30, 1, 30, 6).row("M", 19, 8, 21, 8).f("K", (20, 8))
    f.row("B", 18, 13, 23, 13).f("G", (23, 10)).f("C", (19, 10)).f("w", (26, 14), (29, 14)).f("l", (27, 11))
    out.append(b)

    # ---------------------------------------------------------------- Supermercado
    b = Building("supermercado", "Supermercado", 2, 2, "Poco común (1 por ciudad)",
                 "Fachada beige con franja naranja y letrero grande",
                 "Pasillos de estantes, cajas, refrigeradores, carnicería y gran bodega de carga.",
                 "mucha comida (Farmer's Delight si está), agua, semillas, trapos, refrescos")
    f = b.floor("Planta única")
    f.room(1, 1, 30, 4, "Cajas y entrada", "publico").room(1, 5, 24, 24, "Piso de venta", "publico")
    f.room(25, 5, 30, 24, "Refrigerados", "clinico").room(1, 25, 12, 30, "Carnicería", "especial")
    f.room(13, 25, 24, 30, "Bodega", "bodega").room(25, 25, 30, 30, "Andén de carga", "exterior")
    f.door(14, 0, "N").door(15, 0, "N").door(16, 0, "N").door(17, 0, "N").door(6, 24, "S").door(18, 24, "S").door(25, 27, "W")
    for x in (4, 8, 12, 16, 20):
        f.row("K", x, 2, x, 2).row("M", x + 1, 2, x + 2, 2)
    for x in (3, 7, 11, 15, 19, 23):
        f.row("E", x, 7, x, 22)
    # refrigerados: pegados al muro del fondo y abiertos al piso de venta (antes quedaban encerrados)
    f.gap(*[(24, z) for z in range(7, 23)])
    f.fd("f", "w", *[(30, z) for z in range(6, 24)])
    f.row("f", 1, 27, 1, 30).row("X", 4, 28, 9, 28).row("B", 13, 26, 23, 26).row("B", 13, 29, 23, 29)
    f.f("C", (24, 30)).f("V", (27, 27), (28, 27), (27, 28), (28, 28))
    out.append(b)

    # ---------------------------------------------------------------- Ferretería
    b = Building("ferreteria", "Ferretería", 1, 1, "Poco común",
                 "Bloques de piedra con letrero amarillo",
                 "Estantes de herramientas y material, mostrador, patio de madera y taller atrás.",
                 "herramientas, clavos, madera, cuerda, revistas de herrería y mecánica, generadores (raro)")
    f = b.floor("Planta única")
    f.room(1, 1, 14, 9, "Tienda", "publico").room(1, 10, 8, 14, "Taller", "bodega").room(9, 10, 14, 14, "Patio de madera", "exterior")
    f.door(7, 0, "N").door(8, 0, "N").door(4, 9, "S").door(11, 9, "S")
    f.row("E", 1, 2, 1, 8).row("E", 4, 3, 4, 7).row("E", 7, 3, 7, 7).row("E", 10, 3, 10, 7).row("M", 12, 2, 14, 2).f("K", (13, 2))
    f.row("X", 1, 11, 4, 11).f("B", (7, 11), (7, 12)).f("G", (2, 14)).f("C", (6, 14)).row("B", 10, 12, 13, 13)
    out.append(b)

    # ---------------------------------------------------------------- Tienda de armas
    b = Building("armas", "Tienda de armas", 1, 1, "Muy rara",
                 "Hormigón gris con rejas negras en ventanas",
                 "Vitrinas, mostrador blindado, campo de tiro corto y cuarto fuerte con la mercancía buena.",
                 "armas TaCZ, munición, accesorios, chalecos, revistas de armas y explosivos")
    f = b.floor("Planta única")
    f.room(1, 1, 14, 7, "Sala de venta", "publico").room(1, 8, 9, 14, "Campo de tiro", "servicio")
    f.room(10, 8, 14, 14, "Cuarto fuerte", "especial")
    f.door(7, 0, "N").door(5, 7, "S").door(12, 7, "S")
    f.row("R", 1, 1, 1, 6).row("R", 14, 1, 14, 4).row("M", 4, 5, 11, 5).f("K", (7, 5)).row("i", 1, 7, 3, 7)
    f.row("i", 1, 10, 8, 10).f("m", (2, 9), (5, 9), (8, 9)).row("A", 14, 9, 14, 13).row("B", 10, 13, 12, 13).f("C", (10, 9))
    out.append(b)

    # ---------------------------------------------------------------- Escuela
    b = Building("escuela", "Escuela", 2, 2, "Poco común",
                 "Ladrillo naranja, ventanas grandes, cancha al lado",
                 "Salones con pupitres, biblioteca, cafetería, dirección y gimnasio.",
                 "libros vol. I-II, papel, mochilas, comida de cafetería, revistas")
    f = b.floor("Planta baja")
    f.room(1, 1, 14, 14, "Salón 1", "publico").room(17, 1, 30, 14, "Salón 2", "publico")
    f.room(15, 1, 16, 30, "", "pasillo").room(1, 15, 14, 30, "Gimnasio", "exterior")
    f.room(17, 15, 30, 22, "Cafetería", "publico").room(17, 23, 30, 30, "Dirección", "oficina")
    f.door(15, 31, "S").door(16, 31, "S").door(14, 7, "E").door(17, 7, "W").door(14, 22, "E").door(17, 18, "W").door(17, 26, "W")
    for z in (4, 7, 10):
        for x in (3, 6, 9):
            f.f("p", (x, z)).f("p", (x + 17, z))
    f.row("y", 1, 2, 1, 6).row("y", 30, 2, 30, 6).f("D", (12, 2), (27, 2))
    f.row("m", 19, 17, 23, 17).row("m", 19, 20, 23, 20).row("k", 28, 15, 30, 15).f("f", (30, 16))
    f.f("D", (22, 26), (23, 26)).f("s", (22, 27)).row("L", 30, 24, 30, 28).f("C", (18, 29)).row("d", 2, 15, 12, 15)
    f.stair(15, 2, 16, 4)
    f = b.floor("Piso 1")
    f.room(1, 1, 14, 14, "Salón 3", "publico").room(17, 1, 30, 14, "Laboratorio", "especial")
    f.room(15, 1, 16, 30, "", "pasillo").room(1, 15, 14, 30, "Biblioteca", "publico").room(17, 15, 30, 30, "Salón 4", "publico")
    f.door(14, 7, "E").door(17, 7, "W").door(14, 22, "E").door(17, 22, "W")
    for z in (4, 7, 10):
        for x in (3, 6, 9):
            f.f("p", (x, z)).f("p", (x + 17, z + 15))
    f.row("m", 19, 5, 27, 5).row("m", 19, 9, 27, 9).row("E", 30, 2, 30, 12).row("L", 1, 16, 1, 29).row("L", 5, 18, 5, 27)
    f.row("L", 9, 18, 9, 27).row("m", 12, 20, 13, 21).f("C", (13, 29))
    f.stair(15, 2, 16, 4)
    out.append(b)

    # ---------------------------------------------------------------- Iglesia
    b = Building("iglesia", "Iglesia", 1, 2, "Poco común",
                 "Piedra clara con vitrales y campanario",
                 "Nave con bancas, altar, sacristía y campanario; refugio improvisado de sobrevivientes.",
                 "velas, comida enlatada, agua, vendas (refugio), libros")
    f = b.floor("Planta única")
    f.room(1, 1, 14, 5, "Atrio", "publico").room(1, 6, 14, 24, "Nave", "publico").room(1, 25, 9, 30, "Altar", "especial")
    f.room(10, 25, 14, 30, "Sacristía", "oficina")
    f.door(7, 0, "N").door(8, 0, "N").door(7, 5, "S").door(8, 5, "S").door(12, 24, "S")
    for z in range(8, 23, 2):
        f.row("Q", 2, z, 5, z).row("Q", 10, z, 13, z)
    f.row("j", 3, 27, 7, 27).f("C", (2, 29)).row("x", 1, 20, 1, 23).f("b", (13, 9), (13, 10)).f("D", (12, 27)).row("L", 14, 26, 14, 29)
    f.f("z", (2, 2)).f("B", (13, 2), (13, 3))
    out.append(b)

    # ---------------------------------------------------------------- Bar / restaurante
    b = Building("bar", "Bar / restaurante", 1, 1, "Común",
                 "Madera oscura con toldo rojo",
                 "Barra con bancos, mesas, cocina industrial, baños y bodega.",
                 "comida, bebidas, revista de cocina, utensilios")
    f = b.floor("Planta única")
    f.room(1, 1, 14, 9, "Salón", "publico").room(1, 10, 8, 14, "Cocina", "servicio").room(9, 10, 11, 14, "Baños", "servicio")
    f.room(12, 10, 14, 14, "Bodega", "bodega")
    f.door(7, 0, "N").door(4, 9, "S").door(10, 9, "S").door(13, 9, "S")
    f.row("M", 10, 2, 10, 8).row("s", 9, 3, 9, 7).row("E", 14, 2, 14, 8)
    for (x, z) in ((2, 2), (5, 2), (2, 5), (5, 5)):
        f.f("m", (x, z), (x + 1, z)).f("s", (x, z + 1), (x + 1, z + 1))
    f.row("k", 1, 11, 3, 11).f("f", (1, 14), (2, 14)).row("X", 5, 13, 7, 13).f("w", (9, 14), (11, 14)).row("B", 12, 13, 14, 13)
    f.f("T", (1, 8)).f("u", (6, 8))
    out.append(b)

    # ---------------------------------------------------------------- Motel
    b = Building("motel", "Motel", 2, 1, "Común en carreteras",
                 "Estuco crema con puertas azules y pasillo exterior",
                 "Fila de cuartos con baño, recepción con oficina y cuarto de lavado.",
                 "ropa civil, curitas, cantimploras, algo de dinero escondido")
    f = b.floor("Planta baja (y piso 1 igual)")
    f.room(1, 1, 6, 14, "Recepción", "publico").room(7, 11, 30, 14, "Pasillo exterior", "exterior")
    for i, x in enumerate(range(7, 31, 6)):
        f.room(x, 1, x + 5, 10, f"Cuarto {i + 1}", "dormir").door(x + 2, 10, "S")
        f.f("b", (x + 1, 2), (x + 2, 2)).f("B", (x + 4, 2)).f("T", (x + 4, 6)).f("w", (x + 1, 9)).f("l", (x + 3, 9))
    f.door(3, 14, "S").row("M", 2, 6, 5, 6).f("K", (3, 6)).f("D", (2, 3)).f("C", (5, 2)).f("u", (1, 12))
    f.stair(1, 13, 2, 14)
    out.append(b)

    # ---------------------------------------------------------------- Cárcel
    b = Building("carcel", "Cárcel", 2, 2, "Muy rara (fuera de la ciudad, como Rosewood)",
                 "Hormigón gris, bardas con alambre y torres",
                 "Bloque de celdas en dos pisos, patio, comedor, enfermería, armería y control.",
                 "uniformes de guardia, equipo antimotines, armas en la armería, comida en el comedor")
    f = b.floor("Planta baja (el segundo piso de celdas es igual)")
    f.room(1, 1, 30, 3, "Control y entrada", "oficina").room(1, 4, 20, 22, "", "servicio")
    for i, x in enumerate(range(2, 20, 3)):
        f.room(x, 4, x + 2, 8, f"C{i + 1}", "dormir").room(x, 18, x + 2, 22, f"C{i + 7}", "dormir")
    f.room(1, 10, 20, 16, "Pasillo de celdas", "pasillo")
    f.room(21, 4, 30, 12, "Armería", "especial").room(21, 13, 30, 22, "Enfermería", "clinico")
    f.room(1, 23, 15, 30, "Comedor", "publico").room(16, 23, 30, 30, "Patio", "exterior")
    f.door(15, 0, "N").door(16, 0, "N").door(10, 3, "S").door(25, 3, "S").door(21, 17, "W").door(8, 22, "S").door(16, 26, "W")
    for x in range(2, 20, 3):
        f.row("i", x, 9, x + 2, 9).f("b", (x, 6), (x, 7)).f("w", (x + 2, 5))
        f.row("i", x, 17, x + 2, 17).f("b", (x, 19), (x, 20)).f("w", (x + 2, 22))
    f.row("M", 4, 2, 12, 2).f("D", (20, 2), (21, 2)).row("A", 30, 5, 30, 11).row("R", 22, 5, 27, 5).row("d", 22, 11, 27, 11)
    f.f("b", (23, 15), (24, 15)).f("b", (23, 19), (24, 19)).row("E", 30, 14, 30, 21)
    for z in (25, 28):
        f.row("m", 3, z, 11, z)
    f.row("k", 1, 30, 4, 30).f("x", (20, 28), (24, 25), (28, 29))
    f.stair(18, 12, 19, 14)
    out.append(b)

    # ---------------------------------------------------------------- Base militar / retén
    b = Building("reten", "Retén militar", 2, 1, "Rara (entradas de ciudad)",
                 "Costales, bardas de malla y tiendas de campaña verdes",
                 "Barrera en el camino, tiendas de campaña, mando, enfermería de campaña y depósito de armas.",
                 "equipo militar de Marbled's, armas y munición, raciones, vendas")
    f = b.floor("Planta única (al aire libre)")
    f.room(1, 1, 30, 4, "Camino con barrera", "exterior").room(1, 5, 10, 14, "Tiendas", "dormir")
    f.room(11, 5, 20, 14, "Mando", "oficina").room(21, 5, 30, 14, "Depósito y enfermería", "especial")
    f.row("x", 1, 4, 12, 4).row("x", 19, 4, 30, 4).row("i", 13, 2, 18, 2).f("V", (4, 2), (5, 2), (25, 2), (26, 2))
    f.f("t", (2, 6), (3, 6), (2, 7), (3, 7)).f("t", (6, 6), (7, 6), (6, 7), (7, 7)).f("b", (2, 11), (3, 11), (6, 11), (7, 11))
    f.row("m", 14, 8, 17, 8).f("s", (14, 9), (16, 9)).f("G", (19, 13)).f("C", (12, 6))
    f.row("A", 22, 6, 26, 6).row("B", 22, 8, 26, 8).f("b", (28, 11), (29, 11)).row("E", 30, 6, 30, 9)
    out.append(b)

    # ---------------------------------------------------------------- Granja / casa de campo
    b = Building("granja", "Granja con casa de campo", 2, 1, "Común fuera de las ciudades",
                 "Madera clara con techo rojo y establo",
                 "Casa de una planta y establo con heno, gallinero y huerto: zona ideal para agricultura.",
                 "semillas, herramientas de granja, comida, revista de caza, generador (raro)")
    f = b.floor("Planta única")
    f.room(1, 1, 7, 7, "Sala", "publico").room(8, 1, 14, 7, "Cocina", "servicio").room(1, 8, 7, 14, "Recámara", "dormir")
    f.room(8, 8, 10, 14, "Baño", "servicio").room(11, 8, 14, 14, "Bodega", "bodega").room(16, 1, 30, 14, "Establo y huerto", "exterior")
    f.door(4, 0, "N").door(7, 4, "E").door(4, 7, "S").door(9, 7, "S").door(12, 7, "S").door(14, 11, "E")
    f.f("S", (2, 2), (3, 2)).f("T", (2, 5)).row("k", 9, 1, 11, 1).f("f", (14, 1)).row("m", 10, 4, 11, 4)
    f.f("b", (2, 10), (3, 10)).f("B", (6, 9)).f("w", (9, 13)).f("l", (8, 9)).row("B", 11, 13, 14, 13).f("G", (14, 9))
    f.row("h", 17, 2, 22, 3).row("i", 17, 6, 22, 6).row("X", 25, 2, 28, 2).row("P", 24, 9, 29, 13).f("C", (30, 1))
    out.append(b)
    return out


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for b in edificios():
        with open(f"{OUT}/{b.key}.svg", "w") as fh:
            fh.write(svg_building(b))
        print(b.key, len(b.floors))

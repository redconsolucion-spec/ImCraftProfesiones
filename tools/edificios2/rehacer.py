"""Rehace el interior (muros, escaleras, muebles) de edificios del catálogo conservando el cascarón."""
import collections
from nbtlib import Compound, String
from redeco import load, save, nm, props, B, AIR, STEP, OPP, CW, CCW

WHITE = "minecraft:white_concrete"
PANEL = B("simplylight:illuminant_panel", facing="down")


class Bld:
    def __init__(self, name):
        self.name = name
        self.S = load(f"/home/claude/jars/x_imc333/data/imcraftprof/structures/catalogo/{name}.nbt")
        self.b, self.e = self.S["blocks"], self.S["bes"]

    # ---------------- básicos
    def put(self, x, y, z, st, loot=None):
        self.b[(x, y, z)] = st
        self.e.pop((x, y, z), None)
        if loot:
            self.e[(x, y, z)] = Compound({"LootTable": String(loot if ":" in loot else "imcraftprof:" + loot)})

    def get(self, x, y, z):
        return self.b.get((x, y, z), AIR)

    def fill(self, x1, y1, z1, x2, y2, z2, st):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                for z in range(min(z1, z2), max(z1, z2) + 1):
                    self.put(x, y, z, st)

    def clear(self, x1, y1, z1, x2, y2, z2):
        self.fill(x1, y1, z1, x2, y2, z2, AIR)

    def save(self, path):
        save(self.S, path)

    # ---------------- plano ASCII de un piso
    def plan(self, rows, x0, z0, y, h, floor_mats, wall=WHITE, wood="spruce"):
        """rows: lista de strings (z0 hacia el sur, x0 hacia el este).
        '#' muro  '.' piso  'D' puerta (se orienta sola)  'A' vano abierto (arco de 3 de alto)
        'E' se respeta lo que haya (cascarón)  ' ' no tocar.  Letras minúsculas = material de piso (floor_mats)."""
        cells = {}
        for dz, row in enumerate(rows):
            for dx, ch in enumerate(row):
                cells[(x0 + dx, z0 + dz)] = ch
        for (x, z), ch in cells.items():
            if ch in " E":
                continue
            fm = floor_mats.get(ch.lower()) if ch.lower() in floor_mats else None
            if fm:
                self.put(x, y - 1, z, fm)
            if ch == "#":
                self.fill(x, y, z, x, y + h - 1, z, wall)
            elif ch in "DA":
                self.clear(x, y, z, x, y + h - 1, z)
                if ch == "A":
                    self.fill(x, y + 3, z, x, y + h - 1, z, wall)
                else:
                    self.fill(x, y + 2, z, x, y + h - 1, z, wall)
                    ns = cells.get((x, z - 1), "#") not in "#E" or cells.get((x, z + 1), "#") not in "#E"
                    facing = "south" if ns else "east"
                    self.put(x, y, z, B(f"minecraft:{wood}_door", facing=facing, half="lower", hinge="left", open=False, powered=False))
                    self.put(x, y + 1, z, B(f"minecraft:{wood}_door", facing=facing, half="upper", hinge="left", open=False, powered=False))
            else:
                self.clear(x, y, z, x, y + h - 1, z)
        return cells

    # ---------------- muebles (mismas convenciones que en toda la serie)
    @staticmethod
    def rf(name, front, **p): return B(f"refurbished_furniture:{name}", facing=OPP[front], **p)
    @staticmethod
    def hc(name, facing, **p): return B(f"handcrafted:{name}", facing=facing, **p)
    @staticmethod
    def lamp(color="white"): return B(f"another_furniture:{color}_lamp", facing="up", base=True, lit=True)

    def shapes(self, n):
        return ["single"] if n == 1 else ["right"] + ["middle"] * (n - 2) + ["left"]

    def couch(self, cells, facing, color, wood):
        """cells en orden; la fila debe correr perpendicular a facing."""
        d = (cells[1][0] - cells[0][0], cells[1][1] - cells[0][1]) if len(cells) > 1 else (0, 0)
        along = next((k for k, v in STEP.items() if v == d), CW[facing])
        sh = self.shapes(len(cells))
        if along == CCW[facing]:
            sh = sh[::-1]
        for (x, y, z), s in zip(cells, sh):
            self.put(x, y, z, self.hc(f"{wood}_couch", facing, shape=s, color=color, waterlogged=False))

    def bed(self, x, y, z, head, width=2, color="white", wood="spruce", stands=True, lamp="white", loot="casa/recamara"):
        sdx, sdz = STEP[CW[head]]
        hdx, hdz = STEP[head]
        sh = self.shapes(width)
        for i in range(width):
            hx, hz = x + sdx * i, z + sdz * i
            self.put(hx, y, hz, B(f"handcrafted:{wood}_fancy_bed", facing=head, part="head", shape=sh[i], color=color, occupied=False))
            self.put(hx - hdx, y, hz - hdz, B(f"handcrafted:{wood}_fancy_bed", facing=head, part="foot", shape=sh[i], color=color, occupied=False))
        if stands:
            for (nx, nz) in ((x - sdx, z - sdz), (x + sdx * width, z + sdz * width)):
                self.put(nx, y, nz, self.hc(f"{wood}_nightstand", OPP[head], color="none", waterlogged=False), loot=loot)
                self.put(nx, y + 1, nz, self.lamp(lamp))

    def cama(self, style, x, y, z, head, color="white", wood="spruce", stands=True, lamp="white", loot="casa/recamara", color2=None):
        """Estilos de cama. (x,z) = cabecera de la primera plaza; las plazas crecen hacia CW[head].
        fancy2  matrimonial Handcrafted (2)       fancy3  king Handcrafted (3)
        fancy1  individual Handcrafted (1)        vanilla2 matrimonial de 2 camas vanilla con repisa de cabecera
        vanilla1 individual vanilla con repisa     gemelas  2 individuales vanilla con buró en medio (ocupa 3)
        litera  litera vanilla (2 alturas, necesita 4 de alto)   hospital  cama de hospital (horror)"""
        sdx, sdz = STEP[CW[head]]
        hdx, hdz = STEP[head]
        def vbed(px, py, pz, col):
            self.put(px, py, pz, B(f"minecraft:{col}_bed", facing=head, part="head", occupied=False))
            self.put(px - hdx, py, pz - hdz, B(f"minecraft:{col}_bed", facing=head, part="foot", occupied=False))
        def stand(px, pz):
            self.put(px, y, pz, self.hc(f"{wood}_nightstand", OPP[head], color="none", waterlogged=False), loot=loot)
            self.put(px, y + 1, pz, self.lamp(lamp))
        def shelf(cells):
            sh = ["single"] if len(cells) == 1 else ["left"] + ["middle"] * (len(cells) - 2) + ["right"]
            for (px, pz), s in zip(cells, sh):
                self.put(px, y + 1, pz, B(f"another_furniture:{wood}_shelf", facing=OPP[head], horizontal=s))
        if style.startswith("fancy"):
            n = int(style[-1])
            self.bed(x, y, z, head, n, color, wood, stands=stands, lamp=lamp, loot=loot)
            return n
        if style in ("vanilla1", "vanilla2"):
            n = int(style[-1])
            for i in range(n):
                vbed(x + sdx * i, y, z + sdz * i, color)
            shelf([(x + sdx * i, z + sdz * i) for i in range(n)])
            if stands:
                for (px, pz) in ((x - sdx, z - sdz), (x + sdx * n, z + sdz * n)):
                    stand(px, pz)
            return n
        if style == "gemelas":
            vbed(x, y, z, color)
            stand(x + sdx, z + sdz)
            vbed(x + 2 * sdx, y, z + 2 * sdz, color2 or color)
            return 3
        if style == "litera":
            vbed(x, y, z, color)
            for k in (0, 1):
                self.put(x - hdx * k, y + 1, z - hdz * k, B(f"minecraft:{wood}_slab", type="top", waterlogged=False))
            vbed(x, y + 2, z, color2 or color)
            if stands:
                stand(x - sdx, z - sdz) if self.get(x - sdx, y, z - sdz) == AIR else None
            return 1
        if style == "hospital":
            self.put(x, y, z, B("horror_element_mod:hospital_bed", facing=OPP[head]))
            return 1
        raise ValueError(style)

    def table(self, cells, y, wood, color):
        cs = set(cells)
        from redeco import table_shape
        for (x, z) in cells:
            self.put(x, y, z, B(f"handcrafted:{wood}_table",
                                shape=table_shape((x, z - 1) in cs, (x + 1, z) in cs, (x, z + 1) in cs, (x - 1, z) in cs),
                                color=color, waterlogged=False))

    def chair(self, x, y, z, facing, wood, color):
        self.put(x, y, z, self.hc(f"{wood}_chair", facing, color=color, waterlogged=False))

    def kitchen(self, cells, y, front, cab="white", app="light", uppers=True, loot="casa/cocina"):
        seq = ["fridge", "cab", "sink", "drawer", "stove", "drawer", "cab", "drawer"][:len(cells)]
        if "stove" not in seq: seq[-1] = "stove"
        micro = False
        for (x, z), k in zip(cells, seq):
            back = OPP[front]
            wall_up = nm(self.get(x + STEP[back][0], y + 2, z + STEP[back][1]))
            up_ok = uppers and "glass" not in wall_up and "pane" not in wall_up and wall_up != AIR
            if k == "fridge":
                self.put(x, y, z, self.rf("light_freezer", front, open=False), loot=loot)
                self.put(x, y + 1, z, self.rf("light_fridge", front, open=False), loot=loot)
                continue
            if k == "cab": self.put(x, y, z, self.rf(f"{cab}_kitchen_cabinetry", front, shape="default"))
            elif k == "sink": self.put(x, y, z, self.rf(f"{cab}_kitchen_sink", front))
            elif k == "drawer": self.put(x, y, z, self.rf(f"{cab}_kitchen_drawer", front, open=False), loot=loot)
            elif k == "stove":
                self.put(x, y, z, self.rf(f"{app}_stove", front, open=False))
                if up_ok: self.put(x, y + 2, z, self.rf(f"{app}_range_hood", front, powered=False))
                continue
            if up_ok:
                self.put(x, y + 2, z, self.rf(f"{cab}_kitchen_storage_cabinet", front, hinge="left", open=False), loot=loot)
            if not micro and k in ("cab", "drawer"):
                self.put(x, y + 1, z, self.rf(f"{app}_microwave", front, open=False)); micro = True

    def tv(self, x, y, z, front, wood, loot="casa/sala"):
        self.put(x, y, z, self.rf(f"{wood}_drawer", front, open=False), loot=loot)
        self.put(x, y + 1, z, self.rf("television", front, powered=False))

    def bath(self, a, b, y, color="white"):
        d = next(k for k, v in STEP.items() if v == (b[0] - a[0], b[1] - a[1]))
        self.put(a[0], y, a[1], B(f"refurbished_furniture:{color}_bath", facing=d, type="bottom"))
        self.put(b[0], y, b[1], B(f"refurbished_furniture:{color}_bath", facing=d, type="head"))

    def cupboard(self, x, y, z, facing, wood, loot=None):
        self.put(x, y, z, B(f"handcrafted:{wood}_cupboard", facing=facing, type=2), loot=loot)

    def desk(self, x, y, z, facing, wood, color, pc=True, loot="casa/oficina"):
        """Escritorio pegado al muro; la silla queda del lado de la habitación (opuesto a facing)."""
        self.put(x, y, z, self.hc(f"{wood}_desk", facing, color=color, waterlogged=False), loot=loot)
        if pc: self.put(x, y + 1, z, self.rf("computer", OPP[facing], powered=False))
        dx, dz = STEP[OPP[facing]]
        self.chair(x + dx, y, z + dz, facing, wood, color)

    def rug(self, x1, z1, x2, z2, y, color):
        self.fill(x1, y, z1, x2, y, z2, f"minecraft:{color}_carpet")

    def stairs_line(self, cells, y0, going, mat, base):
        """Escalera recta de 1 de ancho; cells en orden de subida; rellena debajo con base."""
        for i, (x, z) in enumerate(cells):
            self.put(x, y0 + i, z, B(mat, facing=going, half="bottom", shape="straight", waterlogged=False))
            for yy in range(y0, y0 + i):
                self.put(x, yy, z, base)

    def light(self, x, y, z):
        self.put(x, y, z, PANEL)

"""Comercios y edificios públicos del catálogo: se conserva el cascarón y se rehace el interior según el giro.

Planta de negocio: zona pública al frente (piso de venta, comedor, sala de espera, aula...) y cuartos de servicio
atrás (bodega, baño, oficina, cocina, consultorio...). Pisos de arriba: vivienda (como las casas) u otro uso
(oficinas, cuartos de hospital, aulas, dormitorio, celdas). Loot principal tomado del edificio original.
"""
import collections, sys, random
from nbtlib import Compound, String
from redeco import load, save, nm, B, AIR, STEP, OPP, CW, CCW, hc, rf, lamp_af, add, PLANTS, is_open
from exterior import is_air, is_door, is_glass, is_solid_wall, decorate
import casa_auto
from casa_auto import Casa, Cuarto, _W, TRIMS, FENCES, CAT, COLORS
from caminar import walk


def imc(n, f, **p):
    return B(f"imcraftprof:{n}", facing=f, **p)


# ------------------------------------------------------------------ muebles de negocio
class Local(Cuarto):
    # utilidades -------------------------------------------------------
    def _wall_cells(self):
        out = []
        for d in STEP:
            for run in self.runs(d, 1):
                for c in run: out.append((c, d))
        return out

    def _entrance(self):
        ds = [c for (c, d) in self.R["doors"]] or list(self.R["stairs"]) or [next(iter(self.C))]
        return ds[0]

    def along_walls(self, maker, frac=.6, loot=None, need_up=False, shuffle=True, prefer_far=False):
        cand = self._wall_cells()
        if shuffle: self.rng.shuffle(cand)
        if prefer_far:
            e = self._entrance(); cand.sort(key=lambda cd: -(abs(cd[0][0] - e[0]) + abs(cd[0][1] - e[1])))
        goal = max(1, int(len(cand) * frac)); n = 0
        for c, d in cand:
            if n >= goal: break
            if not self.free(c): continue
            if need_up and (not self.solid_wall(c, d, self.y + 1) or self.R["height"] < 3): continue
            r = maker(c, d)
            if not r: continue
            bl, conts = r
            if self.commit(bl, [c], conts, groups=[[c]]): n += 1
        return n > 0

    def islas(self, maker, aisle=2, double=True, margin=2):
        """Filas de muebles en medio del cuarto (góndolas), con pasillos."""
        xs = [c[0] for c in self.C]; zs = [c[1] for c in self.C]
        x0, x1, z0, z1 = min(xs), max(xs), min(zs), max(zs)
        long_x = (x1 - x0) >= (z1 - z0)
        placed = 0
        # filas paralelas al lado largo, empezando a 'aisle'+1 del muro
        lo, hi = (z0, z1) if long_x else (x0, x1)
        a0, a1 = (x0, x1) if long_x else (z0, z1)
        k = lo + aisle + 1
        while k + (1 if double else 0) <= hi - aisle - 1:
            rows = [k, k + 1] if double else [k]
            for t in range(a0 + margin + 1, a1 - margin):
                for r_i, r in enumerate(rows):
                    c = (t, r) if long_x else (r, t)
                    if not self.free(c): continue
                    f = ("north" if r_i == 0 else "south") if long_x else ("west" if r_i == 0 else "east")
                    res = maker(c, f)
                    if not res: continue
                    bl, conts = res
                    if self.commit(bl, [c], conts, groups=[[c]]): placed += 1
            k += len(rows) + aisle
        return placed > 0

    def mostrador(self, top="computer", mat="oak", counter="smooth_stone", loot=None, gap=1):
        """Mostrador suelto de 3, paralelo a un muro y separado 'gap' (pasillo del encargado), cerca de la entrada."""
        y = self.y
        e = self._entrance()
        best = None
        for d in STEP:
            for run in self.runs(d, 4):
                for i in range(len(run) - 2):
                    seg = run[i:i + 3]
                    cnt = [add(c, OPP[d], gap + 1) for c in seg]
                    beh = [add(c, OPP[d], k) for c in seg for k in range(1, gap + 1)]
                    if not all(self.free(c) for c in cnt + beh): continue
                    dist = min(abs(c[0] - e[0]) + abs(c[1] - e[1]) for c in cnt)
                    if dist < 3: continue
                    if not self.ok_conn(set(cnt + beh), [cnt]): continue
                    sc = -abs(dist - 5)
                    if best is None or sc > best[0]: best = (sc, d, seg, cnt, beh)
        if not best:
            return False
        _, d, seg, cnt, beh = best
        f = OPP[d]
        bl, conts = {}, []
        for k, c in enumerate(cnt):
            p = (c[0], y, c[1])
            bl[p] = B(f"handcrafted:{mat}_counter", facing=f, counter=f"{counter}", type="1"); conts.append(p)
        mid = cnt[1]
        if top == "computer": bl[(mid[0], y + 1, mid[1])] = rf("computer", d, powered=False)
        elif top: bl[(mid[0], y + 1, mid[1])] = top
        bl[(cnt[0][0], y + 1, cnt[0][1])] = "another_furniture:service_bell"
        # silla del encargado
        b0 = beh[1] if len(beh) > 1 else beh[0]
        bl[(b0[0], y, b0[1])] = B(f"another_furniture:{mat}_chair", facing=d, tucked=False, variant=1)
        ok = self.commit(bl, cnt + [b0], conts, groups=[cnt, [b0]])
        if ok:
            self.used |= set(beh)       # pasillo del encargado: no se amuebla
            self.reserved |= set(beh)
        return ok

    def mesas(self, n=6, mat="oak", color="white", sillas=4):
        y = self.y; placed = 0
        cells = sorted(self.C, key=lambda c: (c[1], c[0]))
        for c in cells:
            if placed >= n: break
            ring = [add(c, d) for d in STEP]
            near = [(c[0] + dx, c[1] + dz) for dx in (-1, 0, 1) for dz in (-1, 0, 1)]
            if not all(self.free(q) for q in near): continue
            if any(c in self.walls[d] for d in STEP): continue
            bl = {(c[0], y, c[1]): B(f"handcrafted:{mat}_table", shape="single", color=color, waterlogged=False)}
            ch = []
            dirs = list(STEP) if sillas == 4 else ["north", "south"]
            for d in dirs:
                q = add(c, d)
                bl[(q[0], y, q[1])] = hc(f"{mat}_chair", OPP[d], color=color, waterlogged=False); ch.append(q)
            if self.commit(bl, [c] + ch, groups=[[c] + ch]):
                placed += 1
                if self.rng.random() < .6:
                    self.S["blocks"][(c[0], y + 1, c[1])] = B("minecraft:candle", candles=self.rng.randint(1, 3), lit=True, waterlogged=False)
        return placed > 0

    def filas(self, kind="pupitre", mat="oak", color="white", loot=None, central=False):
        """Filas mirando al muro del frente (el opuesto a la entrada). kind: pupitre | banca | pc | silla."""
        y = self.y
        e = self._entrance()
        # muro del frente: dirección más lejana a la entrada
        cx = sum(c[0] for c in self.C) / len(self.C); cz = sum(c[1] for c in self.C) / len(self.C)
        vx, vz = cx - e[0], cz - e[1]
        front = ("east" if vx > 0 else "west") if abs(vx) >= abs(vz) else ("south" if vz > 0 else "north")
        fx, fz = STEP[front]
        # escritorio del maestro / altar al frente
        placed = 0
        xs = [c[0] for c in self.C]; zs = [c[1] for c in self.C]
        if front in ("north", "south"):
            rows = sorted({c[1] for c in self.C}, reverse=(front == "south"))
            cols = sorted({c[0] for c in self.C})
        else:
            rows = sorted({c[0] for c in self.C}, reverse=(front == "east"))
            cols = sorted({c[1] for c in self.C})
        mk = lambda r, t: (t, r) if front in ("north", "south") else (r, t)
        face = OPP[front]          # los asientos miran hacia el frente => facing = front
        lo, hi = cols[0] + 1, cols[-1] - 1
        mid = (cols[0] + cols[-1]) / 2
        for ri, r in enumerate(rows[2::2]):
            for t in range(lo, hi + 1):
                if central and abs(t - mid) < 1: continue
                c = mk(r, t)
                if not self.free(c): continue
                if kind == "pupitre":
                    dsk = add(c, front)
                    if not self.free(dsk) or dsk in [mk(rows[0], tt) for tt in cols] : continue
                    bl = {(dsk[0], y, dsk[1]): hc(f"{mat}_desk", face, color=color, waterlogged=False),
                          (c[0], y, c[1]): hc(f"{mat}_chair", front, color=color, waterlogged=False)}
                    if self.commit(bl, [c, dsk], [(dsk[0], y, dsk[1])] if loot else [], groups=[[c, dsk]]): placed += 1
                elif kind == "pc":
                    dsk = add(c, front)
                    if not self.free(dsk): continue
                    bl = {(dsk[0], y, dsk[1]): hc(f"{mat}_desk", face, color=color, waterlogged=False),
                          (dsk[0], y + 1, dsk[1]): rf("computer", face, powered=False),
                          (c[0], y, c[1]): B(f"refurbished_furniture:{mat}_chair", facing=front, tucked=False)}
                    if self.commit(bl, [c, dsk], [(dsk[0], y, dsk[1])] if loot else [], groups=[[c, dsk]]): placed += 1
                elif kind == "banca":
                    bl = {(c[0], y, c[1]): hc(f"{mat}_bench", front, color=color, shape="single", waterlogged=False)}
                    if self.commit(bl, [c], groups=[[c]]): placed += 1
                elif kind == "silla":
                    bl = {(c[0], y, c[1]): B(f"another_furniture:{mat}_chair", facing=front, tucked=False, variant=2)}
                    if self.commit(bl, [c], groups=[[c]]): placed += 1
        return placed > 0, front

    # programas de zona pública -------------------------------------------
    def P(self):
        return self.casa.prof

    def tienda(self):
        p = self.P(); y = self.y
        self.mostrador(top="computer", mat=self.st["wood"], counter=p.get("counter", "smooth_stone"))
        shelf = p.get("shelf", "anaquel")
        def mk(c, d):
            f = OPP[d]; pp = (c[0], y, c[1])
            if shelf == "anaquel":
                return ({pp: imc("anaquel_metalico", f, half="lower", carga="lleno"), (c[0], y + 1, c[1]): imc("anaquel_metalico", f, half="upper", carga="lleno")}, [pp])
            if shelf == "libros":
                bl = {pp: imc("estanteria_libros", f, carga="lleno")}
                if self.solid_wall(c, d, y + 1) and self.R["height"] >= 3: bl[(c[0], y + 1, c[1])] = "minecraft:bookshelf"
                return (bl, [pp])
            if shelf == "cajas":
                return ({pp: imc("cajas_carton", f, cantidad=str(self.rng.randint(1, 3)), carga="lleno")}, [pp])
            if shelf == "vitrina":
                return ({pp: imc("vitrina_medallas", f)}, [])
            if shelf == "ropa":
                return ({pp: hc(f"{self.st['wood']}_cupboard", f) if False else B(f"handcrafted:{self.st['wood']}_cupboard", facing=f, type=2),
                         (c[0], y + 1, c[1]): B(f"another_furniture:{self.rng.choice(COLORS)}_curtain", facing=f, vertical="down", horizontal="single", open=False)}, [pp])
            if shelf == "refri":
                return ({pp: rf("light_freezer", f, open=False), (c[0], y + 1, c[1]): rf("light_fridge", f, open=False)}, [pp, (c[0], y + 1, c[1])])
            return None
        self.along_walls(mk, frac=p.get("wall_frac", .7), need_up=shelf in ("anaquel", "refri", "ropa"))
        if len(self.C) >= 40 and p.get("islas", True):
            isl = p.get("isla", "anaquel")
            def mki(c, f):
                pp = (c[0], y, c[1])
                if isl == "anaquel":
                    return ({pp: imc("anaquel_metalico", f, half="lower", carga="lleno"), (c[0], y + 1, c[1]): imc("anaquel_metalico", f, half="upper", carga="lleno")}, [pp])
                if isl == "cajas":
                    return ({pp: imc("cajas_carton", f, cantidad=str(self.rng.randint(1, 3)), carga="lleno")}, [pp])
                if isl == "mesa":
                    return ({pp: B(f"handcrafted:{self.st['wood']}_table", shape="single", color="none", waterlogged=False)}, [])
                if isl == "puesto":
                    return ({pp: B(f"handcrafted:{self.st['wood']}_counter", facing=f, counter="spruce_planks", type="2"),
                             (c[0], y + 1, c[1]): self.rng.choice(["minecraft:melon", "minecraft:pumpkin", "minecraft:hay_block", "farmersdelight:cabbage_crate", "minecraft:barrel"]) if False else
                             self.rng.choice(["minecraft:melon", "minecraft:pumpkin", "minecraft:barrel[facing=up,open=false]", "minecraft:potted_bamboo"])}, [pp])
                return None
            self.islas(mki, aisle=2, double=True)
        return True

    def super(self):
        p = self.P(); y = self.y
        # cajas de cobro cerca de la entrada
        for _ in range(2 if len(self.C) > 150 else 1):
            self.mostrador(top="computer", mat=self.st["wood"], counter="smooth_stone")
        def refr(c, d):
            f = OPP[d]; pp = (c[0], y, c[1])
            return ({pp: rf("light_freezer", f, open=False), (c[0], y + 1, c[1]): rf("light_fridge", f, open=False)}, [pp, (c[0], y + 1, c[1])])
        self.casa.refri_slots = []
        n0 = len(self.loot_slots)
        self.along_walls(refr, frac=.3, need_up=True, prefer_far=True, shuffle=False)
        self.casa.refri_slots = self.loot_slots[n0:]
        def ana(c, d):
            f = OPP[d]; pp = (c[0], y, c[1])
            return ({pp: imc("anaquel_metalico", f, half="lower", carga="lleno"), (c[0], y + 1, c[1]): imc("anaquel_metalico", f, half="upper", carga="lleno")}, [pp])
        self.along_walls(ana, frac=.5, need_up=True)
        self.islas(lambda c, f: ({(c[0], y, c[1]): imc("anaquel_metalico", f, half="lower", carga="lleno"),
                                  (c[0], y + 1, c[1]): imc("anaquel_metalico", f, half="upper", carga="lleno")}, [(c[0], y, c[1])]), aisle=2)
        return True

    def restaurante(self):
        y = self.y; p = self.P()
        self.mostrador(top=p.get("barra_top", "minecraft:potted_azalea_bush"), mat=self.st["wood"], counter=p.get("counter", "bricks"))
        self.mesas(n=12, mat=self.st["wood"], color=self.st["cloth"], sillas=p.get("sillas", 4))
        return True

    def bar(self):
        y = self.y
        # barra con bancos altos
        e = self._entrance()
        done = False
        for d in sorted(STEP, key=lambda d: -len(self.walls[d])):
            for run in self.runs(d, 4):
                seg = run[:min(5, len(run))]
                cnt = [add(c, OPP[d], 2) for c in seg]
                stools = [add(c, OPP[d], 3) for c in seg]
                beh = [add(c, OPP[d], 1) for c in seg]
                if not all(self.free(c) for c in cnt + stools + beh): continue
                if not self.ok_conn(set(seg + cnt + stools + beh), [seg, cnt]): continue
                bl = {}
                for c in seg: bl[(c[0], y, c[1])] = B("minecraft:barrel", facing="up", open=False)
                for c in seg[::2]: bl[(c[0], y + 1, c[1])] = rf(f"{self.st['wood']}_storage_jar", d)
                for c in cnt: bl[(c[0], y, c[1])] = B(f"handcrafted:{self.st['wood']}_counter", facing=OPP[d], counter="dark_oak_planks", type="1")
                for c in stools: bl[(c[0], y, c[1])] = f"another_furniture:{self.rng.choice(['red', 'black', 'brown'])}_tall_stool"
                conts = [(c[0], y, c[1]) for c in seg]
                if self.commit(bl, seg + cnt + stools, conts, groups=[seg, cnt] + [[s] for s in stools]):
                    self.used |= set(beh); self.reserved |= set(beh); done = True; break
            if done: break
        self.mesas(n=6, mat=self.st["wood"], color="none", sillas=4)
        return True

    def oficina_pub(self):
        y = self.y
        self.mostrador(top="computer", mat=self.st["wood"], counter="quartz_block")
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): hc(f"{self.st['wood']}_bench", OPP[d], color=self.st["cloth"], shape="single", waterlogged=False)}, []), frac=.25)
        self.along_walls(self._escritorio, frac=.3)
        return True

    def _escritorio(self, c, d):
        y = self.y; f = OPP[d]; ch = add(c, f)
        if not self.free(ch): return None
        bl = {(c[0], y, c[1]): hc(f"{self.st['wood']}_desk", f, color=self.st["cloth"], waterlogged=False),
              (c[0], y + 1, c[1]): rf("computer", d, powered=False),
              (ch[0], y, ch[1]): B(f"refurbished_furniture:{self.st['wood']}_chair", facing=d, tucked=False)}
        return bl, [(c[0], y, c[1])]

    def clinica(self):
        y = self.y
        self.mostrador(top="computer", mat=self.st["wood"], counter="quartz_block")
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): B(f"another_furniture:{self.st['wood']}_chair", facing=OPP[d], tucked=False, variant=3)}, []), frac=.35)
        return True

    def aula(self):
        ok, front = self.filas("pupitre", mat=self.st["wood"], color=self.st["cloth"], loot=True)
        y = self.y
        # pizarrón: muro del frente con libreros a los lados y escritorio del maestro
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): "minecraft:bookshelf", (c[0], y + 1, c[1]): "minecraft:bookshelf"}, [])
                         if d != front else None, frac=.15, need_up=True)
        return True

    def ciber(self):
        self.mostrador(top="computer", mat=self.st["wood"], counter="smooth_stone")
        self.along_walls(self._escritorio, frac=.55)
        return True

    def iglesia(self):
        ok, front = self.filas("banca", mat=self.st["wood"], color="red", central=True)
        y = self.y
        # altar al frente, centrado
        fr = [c for c in self.walls[front] if self.free(c)]
        if fr:
            fr.sort(key=lambda c: c[0] + c[1]); m = fr[len(fr) // 2]
            bl = {(m[0], y, m[1]): imc("altar_flores", OPP[front])}
            for q in (add(m, CW[front]), add(m, CCW[front])):
                if self.free(q): bl[(q[0], y, q[1])] = B("minecraft:candle", candles=4, lit=True, waterlogged=False)
            self.commit(bl, [m], groups=[[m]])
        return True

    def taller(self):
        y = self.y
        items = ["minecraft:crafting_table", "minecraft:anvil[facing=north]", "minecraft:smithing_table", "caja_herramientas",
                 "gabinete_herramientas", "minecraft:grindstone[face=floor,facing=north]", "anaquel", "minecraft:barrel[facing=up,open=false]"]
        k = [0]
        def mk(c, d):
            it = items[k[0] % len(items)]; k[0] += 1
            pp = (c[0], y, c[1]); f = OPP[d]
            if it == "caja_herramientas": return ({pp: imc("caja_herramientas", f)}, [pp])
            if it == "gabinete_herramientas": return ({pp: imc("gabinete_herramientas", f)}, [pp])
            if it == "anaquel":
                if not self.solid_wall(c, d, y + 1): return None
                return ({pp: imc("anaquel_metalico", f, half="lower", carga="lleno"), (c[0], y + 1, c[1]): imc("anaquel_metalico", f, half="upper", carga="lleno")}, [pp])
            if "barrel" in it: return ({pp: it}, [pp])
            if "anvil" in it or "grindstone" in it: it = it.replace("north", CW[d])
            return ({pp: it}, [])
        self.along_walls(mk, frac=.55)
        return True

    def gimnasio(self):
        y = self.y
        self.mostrador(top="computer", mat=self.st["wood"])
        def mk(c, d):
            pp = (c[0], y, c[1]); f = OPP[d]
            r = self.rng.random()
            if r < .35 and self.solid_wall(c, d, y + 1):
                return ({pp: imc("taquilla_personal", f, half="lower", open=False), (c[0], y + 1, c[1]): imc("taquilla_personal", f, half="upper", open=False)}, [pp])
            if r < .7: return ({pp: hc(f"{self.st['wood']}_bench", f, color="black", shape="single", waterlogged=False)}, [])
            return ({pp: "minecraft:anvil[facing=%s]" % CW[d]}, [])
        self.along_walls(mk, frac=.5)
        # tapetes de ejercicio
        self.islas(lambda c, f: ({(c[0], y, c[1]): "minecraft:black_carpet"}, []), aisle=1, double=False)
        return True

    def estetica(self):
        y = self.y
        self.mostrador(top="computer", mat=self.st["wood"], counter="quartz_block")
        def mk(c, d):
            ch = add(c, OPP[d])
            if not self.free(ch): return None
            return ({(c[0], y, c[1]): rf("white_basin", OPP[d]), (ch[0], y, ch[1]): B("refurbished_furniture:white_chair" if False else f"refurbished_furniture:{self.st['wood']}_chair", facing=d, tucked=False)}, [])
        self.along_walls(lambda c, d: (lambda r: (r[0], r[1]) if r else None)(mk(c, d)), frac=.3)
        return True

    def lavanderia_pub(self):
        y = self.y
        self.mostrador(top="computer", mat=self.st["wood"])
        def mk(c, d):
            pp = (c[0], y, c[1]); f = OPP[d]
            return ({pp: rf(f"{self.st['cab']}_kitchen_sink", f), (c[0], y + 1, c[1]): "minecraft:air"}, []) if self.rng.random() < .5 else \
                   ({pp: B("minecraft:barrel", facing="up", open=False)}, [pp])
        self.along_walls(mk, frac=.6)
        return True

    def bodega_pub(self):
        y = self.y
        def mk(c, d):
            pp = (c[0], y, c[1]); f = OPP[d]
            if self.solid_wall(c, d, y + 1) and self.rng.random() < .6:
                return ({pp: imc("anaquel_metalico", f, half="lower", carga="lleno"), (c[0], y + 1, c[1]): imc("anaquel_metalico", f, half="upper", carga="lleno")}, [pp])
            return ({pp: imc("cajas_carton", f, cantidad=str(self.rng.randint(1, 3)), carga="lleno")}, [pp])
        self.along_walls(mk, frac=.7)
        self.islas(lambda c, f: ({(c[0], y, c[1]): imc("cajas_carton", f, cantidad=str(self.rng.randint(1, 3)), carga="lleno")}, [(c[0], y, c[1])]), aisle=2)
        return True

    def cochera(self):
        y = self.y
        def mk(c, d):
            pp = (c[0], y, c[1]); f = OPP[d]
            it = self.rng.choice(["caja", "gab", "barril", "anaquel"])
            if it == "caja": return ({pp: imc("caja_herramientas", f)}, [pp])
            if it == "gab": return ({pp: imc("gabinete_herramientas", f)}, [pp])
            if it == "barril": return ({pp: B("minecraft:barrel", facing="up", open=False)}, [pp])
            if self.solid_wall(c, d, y + 1):
                return ({pp: imc("anaquel_metalico", f, half="lower", carga="lleno"), (c[0], y + 1, c[1]): imc("anaquel_metalico", f, half="upper", carga="lleno")}, [pp])
            return None
        self.along_walls(mk, frac=.35)
        return True

    def laboratorio(self):
        y = self.y
        items = ["minecraft:brewing_stand", "minecraft:cauldron", "sink", "counter", "cab", "minecraft:crafting_table"]
        k = [0]
        def mk(c, d):
            it = items[k[0] % len(items)]; k[0] += 1
            pp = (c[0], y, c[1]); f = OPP[d]
            if it == "sink": return ({pp: rf("white_kitchen_sink", f)}, [])
            if it == "counter": return ({pp: B(f"handcrafted:{self.st['wood']}_counter", facing=f, counter="quartz_block", type="1"),
                                         (c[0], y + 1, c[1]): "minecraft:brewing_stand"}, [pp])
            if it == "cab": return ({pp: rf("light_gray_kitchen_drawer", f, open=False)}, [pp])
            return ({pp: it}, [])
        self.along_walls(mk, frac=.6)
        if len(self.C) >= 30:
            self.islas(lambda c, f: ({(c[0], y, c[1]): B(f"handcrafted:{self.st['wood']}_counter", facing=f, counter="quartz_block", type="2")}, [(c[0], y, c[1])]), aisle=2)
        return True

    def biblioteca(self):
        y = self.y
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): imc("estanteria_libros", OPP[d], carga="lleno"), (c[0], y + 1, c[1]): "minecraft:bookshelf"}, [(c[0], y, c[1])])
                         if self.solid_wall(c, d, y + 1) else None, frac=.65)
        self.mesas(n=4, mat=self.st["wood"], color="green", sillas=2)
        return True

    def trinchera(self):
        """Piso de francotirador: costales frente a ventanas, cajas de munición, catre."""
        y = self.y; n = 0
        for d in STEP:
            for c in list(self.walls[d]):
                if not self.free(c): continue
                if is_glass(self.S["blocks"].get((c[0] + STEP[d][0], y + 1, c[1] + STEP[d][1]), AIR)):
                    if self.commit({(c[0], y, c[1]): "imcraftprof:costales"}, [c]): n += 1
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): imc("caja_municion", OPP[d], open=False)}, [(c[0], y, c[1])]), frac=.12)
        self.cama(force_small=True) if len(self.C) >= 20 else None
        return n > 0

    def obra(self):
        y = self.y
        mats = ["minecraft:bricks", "minecraft:stone_bricks", "imcraftprof:costales", "minecraft:oak_planks", "cajas", "minecraft:barrel[facing=up,open=false]",
                "imcraftprof:lamina_galvanizada", "minecraft:gravel", "minecraft:sand"]
        def mk(c, d):
            it = self.rng.choice(mats); pp = (c[0], y, c[1])
            if it == "cajas": return ({pp: imc("cajas_carton", OPP[d], cantidad="3", carga="algo")}, [pp])
            bl = {pp: it}
            if self.rng.random() < .4 and "costales" not in it and "barrel" not in it: bl[(c[0], y + 1, c[1])] = it
            return (bl, [pp] if "barrel" in it else [])
        self.along_walls(mk, frac=.3)
        return True

    def lobby(self):
        y = self.y
        self.mostrador(top="computer", mat=self.st["wood"], counter="quartz_block")
        for d in sorted(STEP, key=lambda d: -len(self.walls[d])):
            ok = False
            for run in self.runs(d, 3):
                cells = run[:4]
                bl = {}
                for c in cells:
                    bl[(c[0], y, c[1])] = B(f"refurbished_furniture:{self.st['wood']}_mail_box", facing=OPP[d], enabled=False)
                    bl[(c[0], y + 1, c[1])] = B(f"refurbished_furniture:{self.st['wood']}_mail_box", facing=OPP[d], enabled=False)
                if self.commit(bl, cells, groups=[[c] for c in cells]): ok = True; break
            if ok: break
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): B(f"another_furniture:{self.st['couch']}_sofa", facing=OPP[d], type="single")}, []), frac=.15)
        return True

    def anden(self):
        y = self.y
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): hc(f"{self.st['wood']}_bench", OPP[d], color="gray", shape="single", waterlogged=False)}, []), frac=.3)
        return True

    def local(self):
        """Local de plaza: cada cuarto con giro al azar."""
        g = self.rng.choice(["ropa", "cajas", "libros", "restaurante", "ciber", "anaquel"])
        if g == "restaurante": return self.restaurante()
        if g == "ciber": return self.ciber()
        old = dict(self.casa.prof)
        self.casa.prof = dict(old, shelf=g, isla="mesa" if g in ("ropa", "libros") else "cajas")
        try: return self.tienda()
        finally: self.casa.prof = old

    def _front(self):
        e = self._entrance()
        cx = sum(c[0] for c in self.C) / len(self.C); cz = sum(c[1] for c in self.C) / len(self.C)
        vx, vz = cx - e[0], cz - e[1]
        return ("east" if vx > 0 else "west") if abs(vx) >= abs(vz) else ("south" if vz > 0 else "north")

    def _dist_front(self, c, front, k=4):
        fx, fz = STEP[front]
        for i in range(1, k + 1):
            if (c[0] + fx * i, c[1] + fz * i) not in self.C: return i
        return 99

    def escenario(self, deep=3, pantalla=False):
        y = self.y; front = self._front()
        stage = [c for c in self.C if self._dist_front(c, front) <= deep and self.free(c)]
        back = [c for c in stage if self._dist_front(c, front) == 1]
        if pantalla:
            bl = {}
            for c in back:
                for yy in (y + 1, y + 2, y + 3): bl[(c[0], yy, c[1])] = "minecraft:white_wool"
                bl[(c[0], y, c[1])] = "minecraft:black_wool"
            self.commit(bl, back, groups=[[c] for c in back]) if self.ok_conn(set(back)) else None
        else:
            self.commit({(c[0], y, c[1]): "minecraft:dark_oak_slab[type=bottom,waterlogged=false]" for c in stage}, stage, soft=True)
            bl = {(c[0], y + 1, c[1]): B("another_furniture:red_curtain", facing=OPP[front], vertical="down", horizontal="middle", open=False) for c in back}
            bl.update({(c[0], y + 2, c[1]): B("another_furniture:red_curtain", facing=OPP[front], vertical="up", horizontal="middle", open=False) for c in back})
            for p, v in bl.items(): self.S["blocks"][p] = v
        return front

    def _butacas(self, front, desde=5, color="red"):
        y = self.y; n = 0
        xs = sorted({c[0] for c in self.C}); zs = sorted({c[1] for c in self.C})
        along = xs if front in ("north", "south") else zs
        mid = (along[0] + along[-1]) / 2
        for c in sorted(self.C, key=lambda c: self._dist_front(c, front, 60)):
            d = self._dist_front(c, front, 60)
            if d < desde or (d - desde) % 2: continue
            a = c[0] if front in ("north", "south") else c[1]
            if a in (along[0], along[-1]) or abs(a - mid) < 1: continue
            if not self.free(c): continue
            if self.commit({(c[0], y, c[1]): B(f"another_furniture:{self.st['wood']}_chair", facing=front, tucked=False, variant=6)}, [c], groups=[[c]]): n += 1
        return n

    def teatro(self):
        front = self.escenario(3)
        self._butacas(front, desde=5)
        return True

    def cine(self):
        front = self.escenario(1, pantalla=True)
        self._butacas(front, desde=4)
        return True

    def terminal(self):
        y = self.y
        self.mostrador(top="computer", mat=self.st["wood"], counter="quartz_block")
        self.mostrador(top="computer", mat=self.st["wood"], counter="quartz_block")
        self.islas(lambda c, f: ({(c[0], y, c[1]): hc(f"{self.st['wood']}_bench", f, color="blue", shape="single", waterlogged=False)}, []), aisle=2, double=True)
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): self.rng.choice(PLANTS)}, []), frac=.08)
        return True

    def museo(self):
        y = self.y
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): imc("vitrina_medallas", OPP[d])}, []), frac=.35)
        piezas = ["minecraft:decorated_pot[facing=north,waterlogged=false]", "minecraft:skeleton_skull[rotation=8]",
                  "minecraft:amethyst_cluster[facing=up,waterlogged=false]", "minecraft:lodestone", "minecraft:bell[attachment=floor,facing=north,powered=false]",
                  "minecraft:respawn_anchor[charges=0]", "minecraft:enchanting_table", "minecraft:sea_lantern"]
        self.islas(lambda c, f: ({(c[0], y, c[1]): "minecraft:chiseled_quartz_block", (c[0], y + 1, c[1]): self.rng.choice(piezas)}, []), aisle=3, double=False, margin=2)
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): hc(f"{self.st['wood']}_bench", OPP[d], color="black", shape="single", waterlogged=False)}, []), frac=.06)
        return True

    # cuartos de servicio ---------------------------------------------------
    def bodega(self):
        return self.bodega_pub()

    def oficina(self):
        y = self.y
        self.along_walls(self._escritorio, frac=.35)
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): rf(f"{self.st['wood']}_storage_cabinet", OPP[d], hinge="left", open=False)}, [(c[0], y, c[1])]), frac=.2)
        return True

    def cocina_rest(self):
        ok = Cuarto.cocina(self)
        y = self.y
        def mk(c, d):
            pp = (c[0], y, c[1]); f = OPP[d]
            r = self.rng.random()
            if r < .3: return ({pp: rf(f"{self.st['app']}_stove", f, open=False)}, [])
            if r < .6: return ({pp: rf(f"{self.st['cab']}_kitchen_drawer", f, open=False), (c[0], y + 1, c[1]): rf(f"{self.st['wood']}_cutting_board", f)}, [pp])
            if self.solid_wall(c, d, y + 1):
                return ({pp: rf("light_freezer", f, open=False), (c[0], y + 1, c[1]): rf("light_fridge", f, open=False)}, [pp, (c[0], y + 1, c[1])])
            return None
        self.along_walls(mk, frac=.45)
        return True

    def consultorio(self):
        y = self.y
        placed = False
        for d in STEP:
            for run in self.runs(d, 1):
                c = run[0]
                if self.commit({(c[0], y, c[1]): B("horror_element_mod:hospital_bed", facing=OPP[d])}, [c]):
                    placed = True; break
            if placed: break
        self.along_walls(self._escritorio, frac=.12)
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): rf(f"{self.st['wood']}_storage_cabinet", OPP[d], hinge="left", open=False)}, [(c[0], y, c[1])]), frac=.25)
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): rf("white_basin", OPP[d])}, []), frac=.05)
        return True

    def cuarto_hosp(self):
        y = self.y
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): B("horror_element_mod:hospital_bed", facing=OPP[d])}, []), frac=.3)
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): rf(f"{self.st['wood']}_storage_cabinet", OPP[d], hinge="left", open=False)}, [(c[0], y, c[1])]), frac=.15)
        return True

    def vestidor(self):
        y = self.y
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): imc("taquilla_personal", OPP[d], half="lower", open=False),
                                         (c[0], y + 1, c[1]): imc("taquilla_personal", OPP[d], half="upper", open=False)}, [(c[0], y, c[1])])
                         if self.solid_wall(c, d, y + 1) else None, frac=.6)
        return True

    def armeria(self):
        y = self.y
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): imc(self.rng.choice(["caja_municion", "caja_militar"]), OPP[d], open=False)}, [(c[0], y, c[1])]), frac=.5)
        return self.vestidor()

    def dormitorio(self):
        y = self.y
        def mk(c, d):
            f = add(c, OPP[d])
            if not self.free(f): return None
            col = self.rng.choice(COLORS)
            return ({(c[0], y, c[1]): B(f"minecraft:{col}_bed", facing=d, part="head", occupied=False),
                     (f[0], y, f[1]): B(f"minecraft:{col}_bed", facing=d, part="foot", occupied=False)}, [])
        cand = self._wall_cells(); n = 0
        for c, d in cand:
            if n >= max(2, len(self.C) // 8): break
            r = mk(c, d) if self.free(c) else None
            if not r: continue
            f = add(c, OPP[d])
            if self.commit(r[0], [c, f], groups=[[c, f]]): n += 1
        self.vestidor()
        return n > 0

    def celda(self):
        y = self.y
        for d in STEP:
            for run in self.runs(d, 1):
                c = run[0]; f = add(c, OPP[d])
                if self.free(f) and self.commit({(c[0], y, c[1]): B("minecraft:gray_bed", facing=d, part="head", occupied=False),
                                                 (f[0], y, f[1]): B("minecraft:gray_bed", facing=d, part="foot", occupied=False)}, [c, f], groups=[[c, f]]):
                    break
            else: continue
            break
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): rf("white_toilet", OPP[d])}, []), frac=.05)
        return True

    def refri(self):
        y = self.y
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): rf("light_freezer", OPP[d], open=False), (c[0], y + 1, c[1]): rf("light_fridge", OPP[d], open=False)},
                                       [(c[0], y, c[1]), (c[0], y + 1, c[1])]) if self.solid_wall(c, d, y + 1) else None, frac=.6)
        return True

    def recepcion(self):
        y = self.y
        self.mostrador(top="computer", mat=self.st["wood"], counter="quartz_block")
        self.along_walls(lambda c, d: ({(c[0], y, c[1]): B(f"another_furniture:{self.st['wood']}_chair", facing=OPP[d], tucked=False, variant=3)}, []), frac=.25)
        return True


# ------------------------------------------------------------------ perfiles
# pub: programa de la zona pública; back: cuartos de servicio por prioridad (el más chico siempre baño);
# alta: uso de pisos de arriba; L: tabla de loot principal
def P(pub, back=("bodega", "oficina"), alta="casa", **kw):
    d = dict(pub=pub, back=back, alta=alta); d.update(kw); return d


PERFILES = {
    "armas": P("tienda", ("armeria", "oficina"), shelf="vitrina", isla="cajas", L="edificio/armas"),
    "banco": P("oficina_pub", ("oficina", "bodega"), L="casa/oficina"),
    "bar": P("bar", ("bodega",), L="edificio/bar"),
    "bodega": P("bodega_pub", ("oficina",), L="casa/bodega"),
    "bomberos": P("cochera", ("vestidor", "oficina", "cocina_rest"), alta="dormitorio", L="edificio/bomberos"),
    "campo_capilla": P("iglesia", (), unico=True, L="casa/libros"),
    "campo_tienda": P("tienda", ("bodega",), shelf="cajas", L="edificio/supermercado"),
    "carcel": P("recepcion", ("armeria", "oficina", "celda"), alta="celdas", muchos=True, L="edificio/carcel"),
    "ciudad_abarrotes": P("tienda", ("bodega", "refri"), L="edificio/supermercado"),
    "ciudad_ciber": P("ciber", ("bodega",), L="casa/oficina"),
    "ciudad_consultorio": P("clinica", ("consultorio", "bodega"), L="edificio/hospital_farmacia"),
    "ciudad_correos": P("oficina_pub", ("bodega", "oficina"), L="casa/oficina"),
    "ciudad_esquina": P("tienda", ("bodega",), shelf="cajas", L="edificio/supermercado"),
    "ciudad_estetica": P("estetica", ("bodega",), L="casa/bano"),
    "ciudad_gimnasio": P("gimnasio", ("vestidor", "oficina"), L="edificio/hospital_locker"),
    "ciudad_guarderia": P("aula", ("cocina_rest", "oficina"), L="edificio/escuela"),
    "ciudad_lavado": P("cochera", ("oficina",), L="casa/cochera"),
    "ciudad_polleria": P("restaurante", ("cocina_rest", "refri"), L="edificio/supermercado_refri"),
    "ciudad_refaccionaria": P("tienda", ("bodega",), isla="cajas", L="edificio/ferreteria"),
    "ciudad_ropa": P("tienda", ("bodega",), shelf="ropa", isla="mesa", L="casa/recamara"),
    "ciudad_taqueria": P("restaurante", ("cocina_rest", "bodega"), L="casa/cocina"),
    "ciudad_zapateria": P("tienda", ("bodega",), shelf="cajas", isla="mesa", L="casa/recamara"),
    "escuela": P("aula", ("oficina",), alta="aulas", muchos=True, L="edificio/escuela"),
    "ferreteria": P("tienda", ("bodega", "oficina"), isla="cajas", L="edificio/ferreteria"),
    "fonda": P("restaurante", ("cocina_rest",), L="edificio/bar"),
    "gasolinera": P("tienda", ("bodega", "refri"), L="edificio/gasolinera"),
    "hospital_chico": P("clinica", ("consultorio", "bodega"), alta="hospital", L="edificio/hospital_farmacia"),
    "hospital_grande": P("clinica", ("consultorio",), alta="hospital", muchos=True, L="edificio/hospital_farmacia"),
    "iglesia": P("iglesia", ("oficina",), L="casa/libros"),
    "lavanderia": P("lavanderia_pub", ("bodega",), L="casa/lavanderia"),
    "libreria": P("tienda", ("bodega",), shelf="libros", isla="mesa", alta="casa", L="edificio/libreria"),
    "oficinas": P("recepcion", ("oficina",), alta="oficinas", L="casa/oficina"),
    "panaderia": P("tienda", ("cocina_rest",), shelf="cajas", isla="mesa", L="edificio/supermercado"),
    "papeleria": P("tienda", ("bodega",), shelf="libros", isla="cajas", L="edificio/escuela"),
    "policia": P("recepcion", ("armeria", "celda", "oficina"), alta="oficinas", sotano="bodega_pub", L="edificio/policia"),
    "pueblo_cantina": P("bar", ("bodega",), L="edificio/bar"),
    "pueblo_carniceria": P("tienda", ("refri",), shelf="refri", isla="mesa", L="edificio/supermercado_refri"),
    "pueblo_centro_salud": P("clinica", ("consultorio",), L="edificio/hospital_farmacia"),
    "pueblo_escuelita": P("aula", (), L="edificio/escuela"),
    "pueblo_herreria": P("taller", ("bodega",), L="edificio/ferreteria"),
    "pueblo_mercado": P("tienda", ("bodega",), shelf="cajas", isla="puesto", L="edificio/supermercado"),
    "pueblo_miscelanea": P("tienda", ("bodega",), shelf="cajas", L="edificio/supermercado"),
    "pueblo_presidencia": P("oficina_pub", ("oficina",), alta="oficinas", L="casa/oficina"),
    "pueblo_tortilleria": P("tienda", ("cocina_rest",), shelf="cajas", isla="mesa", L="edificio/supermercado"),
    "reten": P("recepcion", ("armeria", "celda"), L="edificio/reten"),
    "supermercado": P("super", ("bodega", "refri", "oficina"), L="edificio/supermercado"),
    "taller": P("taller", ("bodega", "oficina"), L="edificio/ferreteria"),
    "tiendita": P("tienda", ("bodega",), shelf="cajas", L="edificio/supermercado"),
    "videoclub": P("tienda", ("bodega",), shelf="libros", isla="cajas", L="edificio/videoclub"),
    "motel": P("recepcion", ("cama_motel",), alta="motel", muchos=True, L="edificio/motel"),
}
PERFILES.update({
    "departamentos": P("lobby", ("bodega",), alta="depto", L="casa/sala"),
    "metro_banco": P("oficina_pub", ("oficina", "bodega"), alta="oficinas", sotano="bodega_pub", L="casa/oficina"),
    "metro_consultorios": P("clinica", ("consultorio",), alta="consultorios", L="edificio/hospital_farmacia"),
    "metro_departamental": P("tienda", ("bodega",), alta_pub="tienda", shelf="ropa", isla="mesa", L="casa/recamara"),
    "metro_entrada": P("lobby", (), unico=True, sotano="anden", L="casa/oficina"),
    "metro_gobierno": P("oficina_pub", ("oficina",), alta="oficinas", L="casa/oficina"),
    "metro_hotel": P("lobby", ("bodega",), alta="motel", L="casa/sala"),
    "metro_obra_negra": P("obra", (), alta_pub="obra", unico=True, L="edificio/ferreteria"),
    "metro_plaza": P("local", ("local", "bano"), alta_pub="local", muchos=True, L="edificio/supermercado"),
    "metro_radio_tv": P("recepcion", ("oficina",), alta="oficinas", L="casa/oficina"),
    "metro_rascacielos": P("lobby", ("oficina",), alta="oficinas", L="casa/oficina"),
    "metro_restaurantes": P("restaurante", ("cocina_rest",), alta_pub="restaurante", L="edificio/supermercado_refri"),
    "metro_torre_oficinas": P("lobby", ("oficina",), alta="oficinas", L="casa/oficina"),
    "metro_universidad": P("biblioteca", ("laboratorio", "oficina", "aula"), alta="aulas_lab", muchos=True, L="casa/libros"),
    "esp_bandidos": P("bodega_pub", ("dormitorio", "armeria"), alta="dormitorio", muchos=True, esp=True, sotano="bodega_pub", L="casa/bodega"),
    "esp_barricada": P("hogar", (), alta="casa", esp=True, sotano="bodega_pub", L="casa/recamara"),
    "esp_boticario": P("tienda", ("laboratorio",), shelf="libros", isla="mesa", alta="casa", esp=True, sotano="laboratorio", L="edificio/hospital_farmacia"),
    "esp_cazador": P("hogar", (), esp=True, L="casa/armeria"),
    "esp_curandera": P("hogar", (), esp=True, L="casa/consultorio"),
    "esp_francotirador": P("recepcion", ("armeria",), alta_pub="trinchera", esp=True, L="casa/armeria"),
    "esp_hospital": P("clinica", ("consultorio",), alta="hospital", esp=True, L="edificio/hospital_farmacia"),
    "esp_laboratorio": P("laboratorio", ("oficina", "bodega"), alta_pub="laboratorio", esp=True, sotano="laboratorio", L="casa/laboratorio"),
    "esp_narco": P("bodega_pub", ("oficina", "armeria"), alta="casa", esp=True, sotano="laboratorio", L="casa/bodega"),
    "esp_penthouse": P("lobby", ("oficina",), alta="oficinas_pent", esp=True, L="casa/oficina"),
    "esp_policia": P("recepcion", ("armeria", "celda"), esp=True, L="edificio/policia"),
    "esp_prepper": P("hogar", (), alta="bunker", esp=True, sotano="bodega_pub", L="casa/armeria"),
    "esp_veterano": P("hogar", (), esp=True, L="casa/armeria"),
})
PERFILES.update({
    "catedral": P("iglesia", (), unico=True, L="casa/libros"),
    "parroquia": P("iglesia", (), unico=True, L="casa/libros"),
    "palacio_gobierno": P("oficina_pub", ("oficina", "bodega"), alta="oficinas", L="casa/oficina"),
    "palacio_municipal": P("oficina_pub", ("oficina",), alta="oficinas", L="casa/oficina"),
    "museo": P("museo", ("bodega", "oficina"), alta_pub="museo", L="casa/biblioteca"),
    "teatro": P("teatro", ("vestidor", "bodega"), L="casa/sala"),
    "cine": P("cine", ("bodega",), L="casa/sala"),
    "centro_comercial": P("local", ("local", "bano"), alta_pub="local", muchos=True, L="edificio/supermercado"),
    "mercado_abastos": P("tienda", (), shelf="cajas", isla="puesto", unico=True, L="edificio/supermercado"),
    "hotel_lujo": P("lobby", ("bodega", "cocina_rest"), alta="motel", L="casa/sala"),
    "terminal_autobuses": P("terminal", ("oficina", "bodega"), L="casa/oficina"),
    "estacion_tren": P("terminal", ("oficina", "bodega"), L="casa/oficina"),
    "torre_mirador": P("lobby", ("oficina",), alta="oficinas", L="casa/oficina"),
})
CONSERVAR = ("granja", "pueblo_troje", "pueblo_caballeriza", "metro_estacionamiento")      # graneros: se dejan como están

ALTA_TIPO = {"oficinas": "oficina", "hospital": "cuarto_hosp", "aulas": "aula", "dormitorio": "dormitorio", "celdas": "celda", "motel": "cama_motel",
             "consultorios": "consultorio", "aulas_lab": "aula", "bunker": "bodega", "oficinas_pent": "oficina"}
LOOT_TIPO = {"laboratorio": "casa/laboratorio", "biblioteca": "casa/biblioteca", "trinchera": "casa/armeria", "obra": "edificio/ferreteria",
             "bodega": "casa/bodega", "oficina": "casa/oficina", "cocina_rest": "casa/cocina", "consultorio": "edificio/hospital_farmacia",
             "cuarto_hosp": "edificio/hospital", "vestidor": "edificio/hospital_locker", "armeria": "edificio/policia_armeria",
             "dormitorio": "edificio/bomberos", "celda": "edificio/carcel", "refri": "edificio/supermercado_refri", "aula": "edificio/escuela",
             "bano": "casa/bano"}


class Comercio(Casa):
    cuarto_cls = Local

    def __init__(self, name, prof):
        super().__init__(name)
        self.prof = prof
        self.L = prof["L"]
        if prof.get("esp"):
            self.max_markers = 80
            self.KEEP_MARK = ("poner/tacz", "poner/steelhold", "poner/vehicle_restored", "poner/horror_element_mod", "poner/doomsday_decoration",
                              "poner/zcraft_decorations", "poner/the_last_day", "poner/imcraftprof")
        if name in ("hospital_chico", "hospital_grande"): LOOT_TIPO["vestidor"] = "edificio/hospital_locker"
        if name == "policia": LOOT_TIPO["vestidor"] = "edificio/policia_locker"

    def biz(self, i):
        e = self.ent_i()
        if i < e: return True
        if self.prof["pub"] == "hogar" and i == e: return False
        return i == e or self.prof["alta"] not in ("casa", "depto") or bool(self.prof.get("alta_pub"))

    def home_floor(self, i):
        return not self.biz(i)

    def kitchen_floor(self, i, ground):
        if self.biz(i): return False
        return ground or self.prof["alta"] == "depto"

    def ent_i(self):
        ys = {p[1] for p, _ in self.sh.ext_doors}
        for k, y in enumerate(self.sh.levels):
            if y in ys: return k
        return 0

    def is_ground(self, i, lv):
        return i == self.ent_i()

    def pubtype(self, i):
        e = self.ent_i()
        if i == e: return self.prof["pub"]
        if i < e: return self.prof.get("sotano", "bodega_pub")
        return self.prof.get("alta_pub")

    def floor_kind(self, i, ground, multi, area):
        if not self.biz(i):
            if self.prof["alta"] == "depto" and i > self.ent_i(): return "pb", (2, 3)
            return Casa.floor_kind(self, i, ground, multi, area)
        if self.prof.get("unico"): return "unico", (0, 0)
        if self.pubtype(i) in ("trinchera", "restaurante", "tienda") and i != self.ent_i(): return "com", (1, 2)
        if self.prof.get("muchos") or (i > 0):
            return "muchos", (2, 4)
        return "com", (1, 3)

    def assign_floor(self, i, rooms, ent, ground, multi, top_many, nd):
        if not self.biz(i):
            if self.prof["alta"] == "depto" and i > self.ent_i(): return Casa.assign(self, rooms, ent, True, False, top_many, nd)
            return Casa.assign(self, rooms, ent, ground, multi, top_many, nd)
        n = len(rooms); A = [len(r) for r in rooms]
        types = [None] * n
        if self.pubtype(i):
            types[ent] = "pub"
        else:
            types[ent] = "pasillo"
        others = sorted([k for k in range(n) if k != ent], key=lambda k: A[k])
        if others and A[others[0]] >= 4 and (len(others) >= 2 or n == 2 and i == 0):
            types[others[0]] = "bano"; others = others[1:]
        others.sort(key=lambda k: -A[k])
        if self.pubtype(i):
            back = list(self.prof["back"]) or ["bodega"]
            for j, k in enumerate(others):
                types[k] = back[j] if j < len(back) else (back[-1] if self.prof.get("muchos") else back[j % len(back)])
                if self.prof.get("muchos") and self.prof["pub"] in ("aula",) : types[k] = "aula"
            # un cuarto chico que dio "baño" pero el giro necesita más: ok
        else:
            t = ALTA_TIPO.get(self.prof["alta"], "oficina")
            for k in others: types[k] = t
            if n == 1: types[ent] = t
        # cuarto de entrada enorme en edificio de muchos cuartos: sigue siendo público
        return types

    def floor_for(self, ty):
        if ty in ("bano", "cocina_rest", "consultorio", "cuarto_hosp", "refri", "estetica"): return self.tile
        if ty in ("oficina", "aula"): return f"minecraft:{self.wood}_planks"
        return Casa.floor_for(self, ty)

    def programa(self, ty, R):
        if ty == "pub": return [self.pubtype(self.cur_i)]
        if ty == "pasillo": return ["recepcion"] if len(R) >= 20 else []
        if ty == "cama_motel": return ["cama", "bano"] if len(R) >= 14 else ["cama"]
        if ty in ("bano",): return ["bano"]
        try:
            return Casa.programa(self, ty, R)
        except KeyError:
            return [ty]

    def loot_table(self, k):
        if k in (self.prof["pub"], self.prof.get("alta_pub"), "pub", "recepcion", "lobby", "local"): return self.L
        if k == "refri" and self.L == "edificio/supermercado": return "edificio/supermercado_refri"
        if k in LOOT_TIPO: return LOOT_TIPO[k]
        return Casa.loot_table(self, k)

    def relleno_kind(self, ty):
        if ty == "pub":
            return None if self.pubtype(self.cur_i) in ("tienda", "super", "bodega_pub", "taller", "cochera", "aula", "iglesia", "obra", "trinchera", "laboratorio", "local", "biblioteca", "teatro", "cine", "museo", "terminal") else "hall"
        if ty in ("pasillo",) or ty in LOOT_TIPO or ty == "cama_motel":
            return {"bano": "bano", "oficina": "estudio", "aula": None, "cama_motel": "cama"}.get(ty, None)
        return Casa.relleno_kind(self, ty)


def hacer(name, outdir="out_com", verbose=True):
    if name in CONSERVAR:
        sys.path.insert(0, "/home/claude/ciudad")
        from escalones import arreglar_bloques
        S = load(CAT + name + ".nbt"); arreglar_bloques(S["blocks"]); save(S, f"{outdir}/{name}.nbt")
        if verbose: print(f"== {name}: se conserva (granero)")
        return None, []
    c = Comercio(name, PERFILES[name]).run()
    r = c.rng
    from redeco import fix_missing
    fix_missing(c.S, r, c.style())
    f, g = r.choice(FENCES)
    rel = decorate(_W(c), trim=r.choice(TRIMS), shutter=r.choice(["spruce", "dark_oak", "oak"]),
                   fence="minecraft:" + f, gate=g, pilaster=None, shutters=False)
    starts = [(inn[0], p[1], inn[1]) for p, inn in c.sh.ext_doors]
    if not starts:
        y0, cells = c.targets[0]; q = next(iter(cells)); starts = [(q[0], y0, q[1])]
    seen = set()
    for s in starts: seen |= walk(c.b, s)
    fails = [(y, ty, len(cells)) for (y, cells, ty) in c.rooms if not any((x, y, z) in seen for x, z in cells)]
    save(c.S, f"{outdir}/{name}.nbt")
    if verbose:
        print(f"== {name}  pisos {c.sh.levels}  escaleras {len(c.stairs)}  {'OK' if not fails else 'FALLA ' + str(fails)}")
        for l in c.log: print(l)
    return c, fails


if __name__ == "__main__":
    import os; os.makedirs("out_com", exist_ok=True)
    for n in sys.argv[1:] or list(PERFILES) + list(CONSERVAR):
        try:
            hacer(n)
        except Exception as e:
            import traceback; print("==", n, "ERROR", repr(e)); traceback.print_exc(limit=3)

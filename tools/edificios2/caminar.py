"""Simulador de recorrido (mismas reglas que en toda la serie: medio escalón y cabeza)."""
from collections import deque
from redeco import nm, AIR
PASS = ("carpet", "_door", "pressure_plate", "torch", "lantern", "candle", "flower", "grass", "fern",
        "illuminant_panel", "button", "lever", "rail", "sign", "banner", "vine", "lily_of_the_valley", "poppy", "dandelion")
def passable(b):
    n = nm(b).split(":")[1]
    if n in ("air", "cave_air", "void_air", "tall_grass", "large_fern"): return True
    return any(k in n for k in PASS) and "potted" not in n and "trapdoor" not in n
def walk(blocks, start):
    get = lambda p: blocks.get(p, AIR)
    ok = lambda x, y, z: passable(get((x, y, z))) and passable(get((x, y + 1, z))) and not passable(get((x, y - 1, z)))
    seen = {start}; q = deque([start])
    while q:
        x, y, z = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, nz = x + dx, z + dz
            for dy in (0, 1, -1, -2, -3):
                ny = y + dy
                if not ok(nx, ny, nz): continue
                if dy == 1:
                    below_o, below_d = get((x, y - 1, z)), get((nx, ny - 1, nz))  # con estado: medio bloque de verdad
                    if not (nm(below_d).endswith("stairs") and "half=top" not in below_d) and not (nm(below_d).endswith("slab") and "type=bottom" in below_d): continue
                    if not (passable(get((x, y + 2, z))) and passable(get((nx, ny + 1, nz)))): continue
                n = (nx, ny, nz)
                if n not in seen: seen.add(n); q.append(n)
                break
    return seen

"""Arranca el servidor de prueba, busca cada edificio de ImCraft, genera sus chunks y guarda el mundo.

Escribe prueba/encontrados.json con {edificio: [x, z, tipo]}.
"""
import json
import os
import re
import subprocess
import sys
import threading
import time

EDIFICIOS = ["policia", "hospital_chico", "libreria", "videoclub", "ferreteria", "armas", "bar",
             "hospital_grande00", "bomberos00", "gasolinera00", "supermercado00", "escuela00", "iglesia00",
             "motel00", "carcel00", "reten00", "granja00",
             "casa_chica", "casa_dos_pisos", "casa_cochera", "departamentos", "vecindad00", "tiendita", "farmacia",
             "panaderia", "fonda", "papeleria", "lavanderia", "taller00", "bodega00", "banco", "oficinas", "casa_moderna00"]
SIZES = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources",
                                    "data", "imcraftprof", "edificios.json")))
VEHICULOS = ["smart_car", "sports_car", "mini_bus", "moped", "dirt_bike", "mini_bike", "off_roader", "golf_cart",
             "quad_bike", "atv", "shopping_cart", "tractor", "dune_buggy"]
ORIGENES = [(0, 0), (5000, 0), (0, 5000), (-5000, 0), (0, -5000), (5000, 5000), (-5000, -5000)]

srv = subprocess.Popen(["bash", "run.sh", "nogui"], stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                       stderr=subprocess.STDOUT, text=True, bufsize=1)
lines = []
lock = threading.Lock()
log = open("servidor.log", "w")


def reader():
    for line in srv.stdout:
        log.write(line)
        log.flush()
        with lock:
            lines.append(line)


threading.Thread(target=reader, daemon=True).start()


def wait_for(pattern, timeout, start=0):
    rx = re.compile(pattern)
    t0 = time.time()
    while time.time() - t0 < timeout:
        with lock:
            for i in range(start, len(lines)):
                m = rx.search(lines[i])
                if m:
                    return i, m
        if srv.poll() is not None:
            return None, None
        time.sleep(0.5)
    return None, None


def cmd(c):
    srv.stdin.write(c + "\n")
    srv.stdin.flush()


_, ok = wait_for(r"Done \(", 1500)
if not ok:
    print("El servidor no arrancó")
    sys.exit(1)
print("Servidor listo")
cmd("profesion servicios")
time.sleep(5)

found = {}
for name in EDIFICIOS:
    for (ox, oz) in ORIGENES:
        with lock:
            start = len(lines)
        cmd(f"execute positioned {ox} 64 {oz} run profesion buscar {name}")
        i, m = wait_for(r"(imcraftprof:\S+) en (-?\d+), (-?\d+)|No encontré|no tiene Lost Cities", 180, start)
        if m and m.group(1):
            found[name] = [int(m.group(2)), int(m.group(3)), m.group(1)]
            print(f"{name}: {found[name]}")
            break
        if m and "no tiene" in m.group(0):
            print("Lost Cities no está activo")
            break
    else:
        print(f"{name}: no encontrado")

# generar los chunks de cada edificio (con un chunk de margen)
for name, (bx, bz, typ) in found.items():
    cx, cz = bx >> 4, bz >> 4
    size = max(SIZES.get(name[:-2] if name.endswith("00") else name, [1, 1]))
    x0, z0 = (cx - 1) * 16, (cz - 1) * 16
    x1, z1 = (cx + size + 1) * 16 - 1, (cz + size + 1) * 16 - 1
    cmd(f"forceload add {x0} {z0} {x1} {z1}")
    time.sleep(25)
time.sleep(30)
for v in VEHICULOS:
    cmd(f"execute if entity @e[type=vehicle_restored:{v}]")
    time.sleep(1)
time.sleep(3)
with lock:
    veh = [l for l in lines if "Test passed" in l or "Test failed" in l or "Vehículos abandonados" in l]
print("Vehículos:", *veh, sep="\n  ")
cmd("time add 600000")
time.sleep(10)
cmd("profesion servicios")
time.sleep(5)
cmd("save-all flush")
wait_for(r"Saved the game", 300)
cmd("stop")
srv.wait(timeout=300)
json.dump(found, open("encontrados.json", "w"), indent=1)
print("Listo")

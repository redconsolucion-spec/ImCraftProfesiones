import sys; sys.path.insert(0,'.')
from autos import *
def armar(nombre, tipo, centro, puertas_args, def_args, pintura=(64, 92, 70)):
    caras, ventanas = modelo(nombre, pintura, centro)
    caras += [c for c in ruedas_de(nombre)]
    piezas = []
    if tipo:
        for q, n in ventanas:
            piezas += tablones_cara(q, n) if tipo == 'improvisada' else rejas_cara(q, n)
        if puertas_args: piezas += puertas(tipo, *puertas_args)
        x0, x1, y0, zf = def_args
        piezas += defensa(tipo, x0, x1, y0, y0 + 10, zf)
        piezas += puas(tipo, x0, x1, y0, zf)
    return caras, piezas
RUEDAS = {'off_roader_body': ((-4.5, 17.5), (-9, 17), 7, 4), 'mini_bus_body': ((-5, 18), (-10, 17), 7, 4)}
def ruedas_de(nombre):
    (xa, xb), (za, zb), diam, ancho = RUEDAS[nombre]
    out = []
    for x in (xa, xb):
        for z in (za, zb):
            out += caja([x, -1, z], [x + ancho, -1 + diam, z + diam], (26, 26, 28))
    return out
def hoja(nombre, titulo, centro, puertas_args, def_args, pintura, salida):
    filas = []
    for yaw, nom in ((-35, 'frente'), (145, 'atrás')):
        fila = []
        for t, tit in ((None, 'Sin piezas'), ('improvisada', 'Improvisado'), ('reforzada', 'Reforzado')):
            c, p = armar(nombre, t, centro, puertas_args, def_args, pintura)
            fila.append(dibujar(c, yaw, encima=p, esc=10, W=600, H=500, titulo=f'{titulo}: {tit} ({nom})'))
        filas.append(fila)
    W, H = filas[0][0].size
    out = Image.new('RGB', (W * 3, H * 2), (255, 255, 255))
    for j, f in enumerate(filas):
        for i, im in enumerate(f): out.paste(im, (i * W, j * H))
    out.save(salida)
hoja('off_roader_body', 'Todoterreno', (8, 12, 8), (-4.05, 20.05, 4, 12, -8, 14), (-4.5, 20.5, 2, 32), (70, 92, 64), '/home/claude/scr/out/todoterreno_piezas.png')
hoja('mini_bus_body', 'Minibús', (8, 12, 8), (-4.1, 20.1, 2, 11, -2.5, 16.5), (-4, 20, 1, 32.5), (128, 128, 128), '/home/claude/scr/out/minibus_piezas.png')

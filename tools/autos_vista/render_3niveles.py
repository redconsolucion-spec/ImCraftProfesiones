import sys; sys.path.insert(0,'.')
from autos import *
exec(open('render_otros.py').read().split("def hoja(")[0].split("def armar(")[0])
RUEDAS = {'off_roader_body': ((-4.5, 17.5), (-9, 17), 7, 4), 'mini_bus_body': ((-5, 18), (-10, 17), 7, 4),
          'smart_car_body': ((-1.5, 14.5), (-4.5, 17.5), 6, 3)}
def ruedas_de(nombre):
    (xa, xb), (za, zb), diam, ancho = RUEDAS[nombre]
    out = []
    for x in (xa, xb):
        for z in (za, zb):
            out += caja([x, -1 if diam > 6 else 0, z], [x + ancho, (-1 if diam > 6 else 0) + diam, z + diam], (26, 26, 28))
    return out
AUTOS = [('smart_car_body', 'Compacto', (150, 60, 48), (-2.05, 18.05, 3, 12, 0, 15), (-1, 17, 2, 26.7), False),
         ('off_roader_body', 'Todoterreno', (70, 92, 64), (-4.05, 20.05, 4, 12, -8, 14), (-4.5, 20.5, 2, 32), False),
         ('mini_bus_body', 'Minibús', (128, 128, 128), (-4.1, 20.1, 2, 11, -2.5, 16.5), (-4, 20, 0.5, 32.5), True)]
def armar(auto, nivel):
    nombre, _, pintura, pa, (x0, x1, y0, zf), pala_ = auto
    caras, ventanas = modelo(nombre, pintura, (8, 12, 8))
    caras += ruedas_de(nombre)
    piezas = []
    if nivel:
        for q, n in ventanas: piezas += ventana(nivel, q, n)
        piezas += costados(nivel, *pa)
        piezas += defensa3(nivel, x0, x1, y0, zf, pala_)
        if not (nivel == 'reforzada' and pala_): piezas += puas3(nivel, x0, x1, y0, zf, pala_)
    return caras, piezas
yaw = float(sys.argv[1]) if len(sys.argv) > 1 else -35
sal = sys.argv[2] if len(sys.argv) > 2 else '/home/claude/scr/out/tres_niveles.png'
filas = []
for auto in AUTOS:
    fila = []
    for nivel, tit in (('madera', 'Madera'), ('laminas', 'Láminas'), ('reforzada', 'Reforzada')):
        c, p = armar(auto, nivel)
        fila.append(dibujar(c, yaw, encima=p, pitch=24, esc=10 if auto[0] != 'smart_car_body' else 11, W=600, H=480, titulo=f'{auto[1]}: {tit}'))
    filas.append(fila)
W, H = filas[0][0].size
out = Image.new('RGB', (W * 3, H * 3), (255, 255, 255))
for j, f in enumerate(filas):
    for i, im in enumerate(f): out.paste(im, (i * W, j * H))
out.save(sal); print(out.size)

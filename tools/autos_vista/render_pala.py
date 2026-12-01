import sys; sys.path.insert(0,'.')
from autos import *
exec(open('render_otros.py').read().split("def hoja(")[0])
def armar_pala():
    caras, ventanas = modelo('mini_bus_body', (128,128,128), (8,12,8))
    caras += ruedas_de('mini_bus_body')
    piezas = []
    for q, n in ventanas: piezas += rejas_cara(q, n)
    piezas += puertas('reforzada', -4.1, 20.1, 2, 11, -2.5, 16.5)
    piezas += pala(-4, 20, 0.5, 11, 32.5, adelante=13)
    return caras, piezas
vistas = [(-35, 24, 'frente', 10), (20, 10, 'de frente, bajo', 10), (-90, 89, 'desde arriba', 7)]
ims = []
for yaw, pitch, nom, esc in vistas:
    c, p = armar_pala()
    ims.append(dibujar(c, yaw, encima=p, pitch=pitch, esc=esc, W=600, H=520, titulo=f'Minibús reforzado con pala ({nom})'))
W, H = ims[0].size
out = Image.new('RGB', (W * 3, H), (255, 255, 255))
for i, im in enumerate(ims): out.paste(im, (i * W, 0))
out.save('/home/claude/scr/out/minibus_pala.png'); print(out.size)

"""Dibuja la vista previa que vuelca CallesVista.java (calles, caminos, puentes y edificios girados, vistos desde arriba).
Uso: python3 calles_vista.py vista.json salida.png [escala] [--sin-limpiar] [--recorte=x,z,ancho,alto]
  --recorte: solo esa parte (en bloques del mundo).
  --sin-limpiar: los árboles naturales se quedan donde no estorban (patios, baldíos, entre las casas sueltas);
  sin la opción se quitan en toda la zona del lugar (opción limpiar_arboles_ciudad del mod).
Necesita nbtlib y Pillow. La vista de arriba de cada .nbt se guarda en /tmp/imcraft_tops.pkl."""
import json, os, pickle, random, sys
from PIL import Image, ImageDraw, ImageFont
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from colores_bloques import color

RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/data/imcraftprof/structures')
CACHE = '/tmp/imcraft_tops.pkl'


def tops():
    if os.path.exists(CACHE):
        return pickle.load(open(CACHE, 'rb'))
    import nbtlib
    out = {}
    for carpeta in ('catalogo', 'espacio_publico'):
        for f in os.listdir(os.path.join(RAIZ, carpeta)):
            if not f.endswith('.nbt'): continue
            n = nbtlib.load(os.path.join(RAIZ, carpeta, f))
            W, H, D = map(int, n['size'])
            pal = [str(s['Name']) for s in n['palette']]
            top = {}
            for b in n['blocks']:
                nm = pal[int(b['state'])]
                if nm in ('minecraft:air', 'minecraft:structure_void', 'minecraft:cave_air', 'minecraft:light'): continue
                x, y, z = map(int, b['pos'])
                if (x, z) not in top or y > top[(x, z)][0]: top[(x, z)] = (y, nm)
            out[carpeta + '/' + f[:-4]] = dict(W=W, D=D, H=H, top=top)
    pickle.dump(out, open(CACHE, 'wb'))
    return out


COL = {0: None, 1: (58, 58, 62), 2: (95, 92, 88), 3: (235, 190, 40), 4: (235, 235, 235), 5: (235, 235, 235), 6: (176, 174, 168),
       7: (140, 140, 136), 8: (96, 150, 62), 9: (150, 118, 72), 10: (131, 127, 126), 11: (82, 80, 78), 12: (140, 140, 136)}
PASTO, AGUA = (110, 160, 70), (52, 95, 218)


def main():
    v = json.load(open(sys.argv[1]))
    salida = sys.argv[2]
    esc = int(sys.argv[3]) if len(sys.argv) > 3 and sys.argv[3].isdigit() else 2
    limpiar = '--sin-limpiar' not in sys.argv
    T = tops()
    W, H, x0, z0 = v['w'], v['h'], v['x0'], v['z0']
    px = [[PASTO] * W for _ in range(H)]
    ocupado = [[False] * W for _ in range(H)]
    rng = random.Random(7)
    for j, fila in enumerate(v['suelo']):
        for i, ch in enumerate(fila):
            if ch == 'W':
                px[j][i] = AGUA; ocupado[j][i] = True
                continue
            c = COL[ord(ch) - ord('a')]
            if c:
                px[j][i] = c; ocupado[j][i] = True
            elif (i * 7 + j * 13) % 5 == 0:
                px[j][i] = (104, 152, 66)
    for j, fila in enumerate(v['puente']):
        for i, ch in enumerate(fila):
            if ch == '1': px[j][i] = (60, 60, 64) if px[j][i] != COL[3] else px[j][i]
            elif ch == '2': px[j][i] = (40, 40, 44)
            elif ch == '3': px[j][i] = (150, 150, 150)
    # celdas del lugar (patios, lotes)
    ch_ = len(v['celdaPorColumna']) // v['cw']
    zona = set()
    for k, c in enumerate(v['celdaPorColumna']):
        cx, cz = k // ch_, k % ch_
        if c != '.': zona.add((cx, cz))
    # edificios
    for ruta, ox, oz, rot in v['piezas']:
        if ruta is None:
            continue
        t = T.get(ruta)
        if not t: continue
        Wd, Dd = t['W'], t['D']
        for (bx, bz), (y, n) in t['top'].items():
            x, z, w_, d_ = bx, bz, Wd, Dd
            for _ in range(rot):
                x, z, w_, d_ = d_ - 1 - z, x, d_, w_
            i, j = ox + x - x0, oz + z - z0
            if 0 <= i < W and 0 <= j < H:
                c = color(n)
                sh = 0.72 + 0.28 * min(1, y / max(1, t['H']))
                px[j][i] = tuple(int(q * sh) for q in c)
                ocupado[j][i] = True
        # lo que ocupa el edificio no lleva árboles
        rw, rd = (Wd, Dd) if rot % 2 == 0 else (Dd, Wd)
        for j in range(max(0, oz - z0), min(H, oz - z0 + rd)):
            for i in range(max(0, ox - x0), min(W, ox - x0 + rw)): ocupado[j][i] = True
    im = Image.new('RGB', (W, H))
    im.putdata([c for f in px for c in f])
    im = im.resize((W * esc, H * esc), Image.NEAREST)
    d = ImageDraw.Draw(im)
    # árboles naturales (de ejemplo): fuera del lugar siempre; dentro solo si no se limpia
    for _ in range(W * H // 260):
        i, j = rng.randrange(2, W - 2), rng.randrange(2, H - 2)
        if any(ocupado[jj][ii] for jj in range(j - 2, j + 3) for ii in range(i - 2, i + 3)): continue
        enzona = ((x0 + i) // 16 - v['cx0'], (z0 + j) // 16 - v['cz0']) in zona
        if enzona and limpiar: continue
        r = esc * 2.2
        d.ellipse([i * esc - r, j * esc - r, i * esc + r, j * esc + r], fill=(46, 100, 38), outline=(30, 70, 25))
    for x, z, tipo, dr in v['objetos']:
        cx, cz = (x - x0) * esc + esc // 2, (z - z0) * esc + esc // 2
        r = max(2, esc // 2)
        if tipo == 'ARBOL':
            d.ellipse([cx - r * 2, cz - r * 2, cx + r * 2, cz + r * 2], fill=(50, 105, 40))
        elif tipo in ('SEMAFORO', 'ALTO'):
            d.rectangle([cx - r, cz - r, cx + r, cz + r], fill=(220, 60, 40) if tipo == 'SEMAFORO' else (200, 30, 30), outline=(255, 255, 255))
        else:
            d.ellipse([cx - r, cz - r, cx + r, cz + r], fill=(255, 230, 120), outline=(30, 30, 30))
    try:
        font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 18)
    except OSError:
        font = None
    titulo = v['nombre'] + ('  ·  árboles: se limpian' if limpiar else '  ·  árboles: se quedan')
    for a in sys.argv:
        if a.startswith('--recorte='):
            rx, rz, rw, rh = map(int, a.split('=')[1].split(','))
            im = im.crop(((rx - x0) * esc, (rz - z0) * esc, (rx - x0 + rw) * esc, (rz - z0 + rh) * esc))
            d = ImageDraw.Draw(im)
    d.rectangle([0, 0, im.width, 28], fill=(30, 30, 30))
    d.text((8, 4), titulo, fill=(255, 255, 255), font=font)
    im.save(salida)


if __name__ == '__main__':
    main()

"""Núcleo de los modelos 3D realistas con relieve (5.11).

Cada modelo es una lista de cajas (px, cubo 0..16; se permite -16..32) con un MATERIAL. Cada cara se pinta aparte
en la textura propia del modelo, a 4 texeles por px, con veta/cepillado a lo largo de la pieza, bisel (orilla clara
arriba-izquierda y oscura abajo-derecha), manchas y desgaste: eso da el relieve. Luego se empaca en una textura
cuadrada (potencia de 2) y se escribe el modelo de Minecraft con uv explícitas (misma orientación que las uv automáticas
de vanilla). El visor 3D usa la misma textura y las mismas uv, así que se ve igual que en el juego.

Uso desde los generadores por familia (p. ej. tools/componentes3d.py):
  caja(a, b, mat, rot=None)   rot = (eje, ángulo, origen) como en Minecraft (±22.5 o ±45)
  escribir_modelo(nombre, cajas, display, carpeta_tex)  -> models/item/<nombre>.json + textures/item/<carpeta>/<nombre>.png
  vista_html(grupos, salida, titulo)
"""
import base64, io, json, math, os, random
from PIL import Image

A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'imcraftprof')
RES = 4  # texeles por px de modelo


def caja(a, b, mat, rot=None, caras=None, res=None, mats=None):
    """caras: lista de caras a pintar (por defecto las 6); las demás se omiten (no se dibujan).
    res: texeles por px de esta caja (para etiquetas pintadas); mats: material por cara {cara: material} (lo demás usa mat)."""
    return {'a': [round(v, 3) for v in a], 'b': [round(v, 3) for v in b], 'm': mat, 'r': rot, 'f': caras, 'res': res, 'mats': mats}


def girar(cajas, rot):
    """Pone la misma rotación a todas las cajas (p. ej. Z -45 para herramientas en diagonal)."""
    return [dict(c, r=rot) for c in cajas]


# ------------------------------------------------------------------ materiales
def _c(rgb, f):
    return tuple(max(0, min(255, int(round(v * f)))) for v in rgb)


def _mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


MATERIALES = {
    # nombre: (color base, tipo de pintura, variación)
    'madera': ((152, 108, 64), 'veta', 0.10),
    'madera_clara': ((186, 146, 96), 'veta', 0.08),
    'madera_oscura': ((104, 70, 42), 'veta', 0.10),
    'madera_quemada': ((58, 40, 28), 'veta', 0.12),
    'corteza': ((92, 70, 48), 'corteza', 0.14),
    'hierro': ((172, 176, 182), 'metal', 0.05),
    'hierro_filo': ((222, 226, 230), 'metal', 0.03),
    'acero': ((128, 138, 152), 'metal', 0.05),
    'acero_filo': ((198, 208, 220), 'metal', 0.03),
    'oro': ((232, 186, 60), 'metal', 0.05),
    'oro_filo': ((255, 226, 120), 'metal', 0.03),
    'netherita': ((76, 66, 72), 'metal', 0.06),
    'netherita_filo': ((140, 126, 134), 'metal', 0.04),
    'fierro_negro': ((62, 62, 66), 'metal', 0.06),
    'laton': ((196, 160, 74), 'metal', 0.05),
    'pedernal': ((70, 66, 66), 'pedernal', 0.12),
    'pedernal_filo': ((132, 126, 122), 'pedernal', 0.08),
    'piedra': ((128, 128, 126), 'piedra', 0.12),
    'piedra_filo': ((162, 162, 158), 'piedra', 0.08),
    'cuero': ((120, 74, 42), 'cuero', 0.08),
    'cuero_oscuro': ((78, 48, 30), 'cuero', 0.08),
    'hueso': ((226, 218, 190), 'hueso', 0.06),
    'cuerda': ((196, 170, 120), 'cuerda', 0.10),
    'fibra': ((150, 160, 92), 'cuerda', 0.12),
    'tendon': ((214, 192, 146), 'tendon', 0.08),
    'clavo': ((96, 98, 104), 'metal', 0.06),
    'barro': ((166, 104, 70), 'piedra', 0.08),
    'barro_hueco': ((70, 40, 28), 'piedra', 0.06),
    'molde_metal': ((130, 134, 140), 'metal', 0.05),
    'molde_hueco': ((46, 48, 52), 'metal', 0.05),
    'pluma': ((236, 236, 230), 'cuerda', 0.05),
    'oxido': ((140, 82, 46), 'piedra', 0.14),
    'pintura_motor': ((58, 104, 78), 'metal', 0.05),
    'polvo_hueso': ((238, 234, 222), 'piedra', 0.05),
    'grieta': ((40, 38, 36), 'piedra', 0.05),
    'cobre': ((190, 112, 70), 'metal', 0.06),
    'pieza': ((228, 228, 228), 'metal', 0.05),
    'pieza_filo': ((250, 250, 250), 'metal', 0.03),
    # 5.11 lotes 2-4
    'hojalata': ((206, 210, 214), 'metal', 0.04),
    'hojalata_oscura': ((150, 154, 160), 'metal', 0.05),
    'vidrio': ((214, 236, 240), 'vidrio', 0.03),
    'tapa': ((182, 150, 70), 'metal', 0.05),
    'papel': ((236, 230, 214), 'liso', 0.04),
    'et_carne': ((176, 40, 36), 'liso', 0.04), 'et_pescado': ((46, 96, 170), 'liso', 0.04), 'et_guiso': ((214, 122, 40), 'liso', 0.04),
    'et_fruta': ((228, 196, 50), 'liso', 0.04), 'et_verdura': ((60, 140, 66), 'liso', 0.04), 'et_pan': ((226, 204, 156), 'liso', 0.04),
    'et_otro': ((232, 232, 228), 'liso', 0.03),
    'c_carne': ((128, 58, 44), 'piedra', 0.12), 'c_pescado': ((176, 176, 166), 'piedra', 0.10), 'c_guiso': ((120, 80, 42), 'piedra', 0.10),
    'c_fruta': ((232, 150, 52), 'piedra', 0.10), 'c_verdura': ((82, 150, 60), 'piedra', 0.14), 'c_pan': ((190, 110, 40), 'piedra', 0.08),
    'c_otro': ((170, 160, 130), 'piedra', 0.10),
    'blanco': ((240, 240, 236), 'liso', 0.03), 'rojo': ((200, 36, 32), 'liso', 0.03), 'negro': ((30, 30, 32), 'liso', 0.03),
    'verde': ((70, 150, 60), 'liso', 0.04), 'naranja': ((230, 130, 40), 'liso', 0.04), 'amarillo': ((240, 210, 60), 'liso', 0.04),
    'cafe': ((120, 70, 36), 'liso', 0.04), 'azul': ((60, 110, 200), 'liso', 0.04),
    'plastico': ((228, 228, 224), 'liso', 0.03), 'hule': ((44, 44, 48), 'piedra', 0.06),
    'sal': ((238, 226, 226), 'piedra', 0.08), 'sal_rosa': ((228, 196, 196), 'piedra', 0.10),
    'tierra': ((92, 64, 40), 'piedra', 0.16), 'composta': ((58, 42, 28), 'piedra', 0.18), 'paja': ((206, 180, 100), 'cuerda', 0.12),
    'podrido': ((104, 92, 50), 'piedra', 0.16), 'moho': ((120, 160, 90), 'piedra', 0.18), 'moho_blanco': ((210, 214, 200), 'piedra', 0.08),
    'brasa': ((255, 140, 40), 'piedra', 0.20), 'llama': ((255, 200, 70), 'liso', 0.10), 'hollin': ((40, 36, 34), 'piedra', 0.10),
    'ladrillo': ((150, 74, 54), 'piedra', 0.12), 'carne_seca': ((120, 50, 38), 'piedra', 0.10),
    # 5.12 herramientas armadas
    'diamante': ((96, 226, 214), 'metal', 0.05),
}


def _ruido(rng, w, h, amp):
    return [[1 + (rng.random() * 2 - 1) * amp for _ in range(w)] for _ in range(h)]


def pintar(mat, w, h, largo_horizontal, rng):
    """Imagen w×h de una cara. largo_horizontal: la veta/cepillado corre a lo ancho (True) o a lo alto (False).
    mat puede ser un nombre de MATERIALES, una tupla (color, tipo, variación) o ('img', imagen PIL) para una cara pintada."""
    if isinstance(mat, tuple) and mat[0] == 'img':
        return mat[1].convert('RGBA').resize((w, h), Image.NEAREST)
    base, tipo, var = MATERIALES[mat] if isinstance(mat, str) else mat
    img = Image.new('RGBA', (w, h))
    px = img.load()
    # Trabajo en coordenadas (s = a lo largo, t = a lo ancho de la veta)
    L, T = (w, h) if largo_horizontal else (h, w)

    def put(s, t, col):
        x, y = (s, t) if largo_horizontal else (t, s)
        px[x, y] = (*col, 255)

    ruido = _ruido(rng, L, T, var * 0.6)
    if tipo == 'veta':
        fase = rng.random() * 6.28
        nudo = (rng.randrange(L), rng.randrange(T)) if L > 10 and rng.random() < 0.5 else None
        for t in range(T):
            for s in range(L):
                onda = math.sin(t * 1.9 + math.sin(s * 0.22 + fase) * 1.4 + fase)
                f = 1 + 0.10 * onda
                if onda > 0.75: f -= 0.10          # líneas de la veta
                if nudo:
                    d = math.hypot((s - nudo[0]) * 0.5, t - nudo[1])
                    if d < 2.2: f *= 0.72 + d * 0.08
                put(s, t, _c(base, f * ruido[t][s]))
    elif tipo == 'corteza':
        for t in range(T):
            for s in range(L):
                f = 1 + (0.18 if (t + (s // 5)) % 3 == 0 else -0.06)
                put(s, t, _c(base, f * ruido[t][s]))
    elif tipo == 'metal':
        lineas = [1 + (rng.random() * 2 - 1) * var for _ in range(T)]
        for t in range(T):
            for s in range(L):
                f = lineas[t] * (1 + (rng.random() * 2 - 1) * var * 0.4)
                put(s, t, _c(base, f))
        for _ in range(max(1, L * T // 40)):   # rayones
            s0, t0 = rng.randrange(L), rng.randrange(T)
            for k in range(rng.randint(2, 5)):
                if s0 + k < L: put(s0 + k, t0, _c(base, 1.14))
    elif tipo == 'pedernal':
        centros = [(rng.random() * L, rng.random() * T, 1.5 + rng.random() * 3) for _ in range(max(2, L * T // 30))]
        for t in range(T):
            for s in range(L):
                f = 1.0
                for cx, cy, r in centros:
                    d = math.hypot(s - cx, t - cy)
                    if d < r: f = 0.9 + 0.25 * (d / r)   # lascas (concoides)
                put(s, t, _c(base, f * ruido[t][s]))
    elif tipo == 'piedra':
        for t in range(T):
            for s in range(L):
                f = ruido[t][s] * (0.85 if rng.random() < 0.08 else 1) * (1.1 if rng.random() < 0.05 else 1)
                put(s, t, _c(base, f))
    elif tipo == 'cuero':
        for t in range(T):
            for s in range(L):
                f = ruido[t][s] * (0.92 if (s + t) % 7 == 0 else 1)
                put(s, t, _c(base, f))
    elif tipo == 'hueso':
        for t in range(T):
            for s in range(L):
                f = ruido[t][s] * (0.82 if rng.random() < 0.04 else 1)
                put(s, t, _c(base, f))
    elif tipo in ('cuerda', 'tendon'):
        paso = 3 if tipo == 'cuerda' else 5
        for t in range(T):
            for s in range(L):
                k = (s + t) % paso
                f = (1.12 if k == 0 else 0.86 if k == paso - 1 else 1) * ruido[t][s]
                put(s, t, _c(base, f))
    elif tipo == 'camuflaje':   # 5.13: manchas de 3 tonos sobre la base, con trama de tela
        tonos = [_c(base, 0.72), _c((126, 112, 72), 1), _c((52, 50, 38), 1)]
        mapa = [[base] * L for _ in range(T)]
        for _ in range(max(3, L * T // 18)):
            cx, cy, r, col = rng.random() * L, rng.random() * T, 1.5 + rng.random() * 2.5, rng.choice(tonos)
            for t in range(T):
                for s in range(L):
                    if ((s - cx) / (r * 1.6)) ** 2 + ((t - cy) / r) ** 2 < 1: mapa[t][s] = col
        for t in range(T):
            for s in range(L):
                put(s, t, _c(mapa[t][s], ruido[t][s] * (0.93 if (s + t) % 4 == 0 else 1)))
    elif tipo == 'vidrio':
        for t in range(T):
            for s in range(L):
                x, y = (s, t) if largo_horizontal else (t, s)
                a = 150 if (x == 0 or y == 0 or x == w - 1 or y == h - 1) else 70
                if (x + y) % 9 == 0: a = 120     # reflejos
                px[x, y] = (*_c(base, ruido[t][s]), a)
        return img
    elif tipo == 'esmerilado':   # 5.16.0: vidrio esmerilado (lechoso, granulado, casi opaco)
        for t in range(T):
            for s in range(L):
                x, y = (s, t) if largo_horizontal else (t, s)
                a = 215 if (x == 0 or y == 0 or x == w - 1 or y == h - 1) else 168 + rng.randrange(-14, 15)
                px[x, y] = (*_c(base, ruido[t][s] * (0.96 + rng.random() * 0.08)), a)
        return img
    else:
        for t in range(T):
            for s in range(L):
                put(s, t, _c(base, ruido[t][s]))
    # bisel solo en las orillas paralelas a la veta (las piezas en tramos se ven continuas): clara arriba/izq., oscura abajo/der.
    if w >= 3 and h >= 3:
        if largo_horizontal:
            for x in range(w):
                r, g, b, a = px[x, 0]; px[x, 0] = (*_c((r, g, b), 1.16), a)
                r, g, b, a = px[x, h - 1]; px[x, h - 1] = (*_c((r, g, b), 0.72), a)
        else:
            for y in range(h):
                r, g, b, a = px[0, y]; px[0, y] = (*_c((r, g, b), 1.12), a)
                r, g, b, a = px[w - 1, y]; px[w - 1, y] = (*_c((r, g, b), 0.75), a)
    return img


# ------------------------------------------------------------------ caras, uv y empacado
# Por cara: (eje horizontal de la textura, eje vertical); igual que las uv automáticas de vanilla.
EJES = {'north': (0, 1), 'south': (0, 1), 'east': (2, 1), 'west': (2, 1), 'up': (0, 2), 'down': (0, 2)}
CARAS = ('north', 'south', 'east', 'west', 'up', 'down')


def _caras(c):
    dims = [c['b'][k] - c['a'][k] for k in range(3)]
    largo = max(range(3), key=lambda k: dims[k])
    for f in (c['f'] or CARAS):
        eh, ev = EJES[f]
        q = c.get('res') or RES
        w = max(1, int(round(dims[eh] * q)))
        h = max(1, int(round(dims[ev] * q)))
        yield f, w, h, (largo == eh) if largo in (eh, ev) else (w >= h)


def _empacar(rects):
    """rects: [(id, w, h)] -> (lado, {id: (x, y)}); estantes por alto."""
    total = sum(w * h for _, w, h in rects)
    lado = 16
    while True:
        while lado * lado < total * 1.15: lado *= 2
        pos, x, y, alto = {}, 0, 0, 0
        ok = True
        for i, w, h in sorted(rects, key=lambda r: -r[2]):
            if w > lado: ok = False; break
            if x + w > lado: x, y, alto = 0, y + alto, 0
            if y + h > lado: ok = False; break
            pos[i] = (x, y); x += w; alto = max(alto, h)
        if ok: return lado, pos
        lado *= 2


def construir(cajas, semilla):
    """-> (imagen, lista de elementos con caras {f: uv en 0..16})"""
    rng = random.Random(semilla)
    piezas, rects = [], []
    for ci, c in enumerate(cajas):
        for f, w, h, horiz in _caras(c):
            img = pintar((c.get('mats') or {}).get(f, c['m']), w, h, horiz, rng)
            piezas.append(((ci, f), img)); rects.append(((ci, f), w, h))
    lado, pos = _empacar(rects)
    tex = Image.new('RGBA', (lado, lado), (0, 0, 0, 0))
    for k, img in piezas: tex.paste(img, pos[k])
    k = 16 / lado
    elems = []
    for ci, c in enumerate(cajas):
        caras = {}
        for f, w, h, _ in _caras(c):
            x, y = pos[(ci, f)]
            caras[f] = [round(x * k, 4), round(y * k, 4), round((x + w) * k, 4), round((y + h) * k, 4)]
        to = [max(c['b'][i], c['a'][i] + 0.01) for i in range(3)]
        elems.append({'from': c['a'], 'to': to, 'caras': caras, 'r': c['r']})
    return tex, elems


def modelo_json(elems, tex_ref, display, tinte=False, translucido=False):
    out = []
    for e in elems:
        el = {'from': e['from'], 'to': e['to'], 'faces': {f: dict({'uv': uv, 'texture': '#t'}, **({'tintindex': 0} if tinte else {})) for f, uv in e['caras'].items()}}
        if e['r']:
            ax, ang, org = e['r']
            el['rotation'] = {'origin': [round(v, 3) for v in org], 'axis': ax, 'angle': ang}
        out.append(el)
    m = {'textures': {'t': tex_ref, 'particle': tex_ref}, 'elements': out}
    if translucido: m['render_type'] = 'minecraft:translucent'
    if display: m['display'] = display
    return m


def escribir_modelo(nombre, cajas, display, carpeta_tex, carpeta_modelo='item', tinte=False, translucido=False):
    tex, elems = construir(cajas, nombre)
    d = os.path.join(A, 'textures', 'item', carpeta_tex)
    os.makedirs(d, exist_ok=True)
    tex.save(os.path.join(d, nombre.replace('/', '_') + '.png'))
    ref = f'imcraftprof:item/{carpeta_tex}/' + nombre.replace('/', '_')
    p = os.path.join(A, 'models', carpeta_modelo, nombre + '.json')
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w', encoding='utf-8') as fh:
        json.dump(modelo_json(elems, ref, display, tinte, translucido), fh, indent=1)


# ------------------------------------------------------------------ visor
def _png64(img):
    b = io.BytesIO(); img.save(b, 'PNG')
    return 'data:image/png;base64,' + base64.b64encode(b.getvalue()).decode()


def datos_vista(nombre, titulo, cajas, display=None):
    tex, elems = construir(cajas, nombre)
    return {'id': nombre, 't': titulo, 'tex': _png64(tex), 'lado': tex.size[0], 'gui': (display or {}).get('gui'),
            'e': [{'a': e['from'], 'b': e['to'], 'c': e['caras'], 'r': e['r']} for e in elems]}


def vista_html(grupos, salida, titulo, nota=''):
    """grupos: [(nombre del grupo, [(id, título, cajas, display)])]"""
    datos = [{'g': g, 'items': [datos_vista(*x) for x in items]} for g, items in grupos]
    plantilla = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'real3d_visor.html'), encoding='utf-8').read()
    html = plantilla.replace('/*DATOS*/', json.dumps(datos, separators=(',', ':'))).replace('{{TITULO}}', titulo).replace('{{NOTA}}', nota)
    open(salida, 'w', encoding='utf-8').write(html)
    return sum(len(g['items']) for g in datos)

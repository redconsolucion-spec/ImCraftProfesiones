import json, html, sys
sys.path.insert(0,'.')
from datos import H
URLS = """90ed91fc6e6cb43e598e52c8355dd33b 9bd47e226f1385a116ec10ed7c78463a c01f510cbdd608f404a129403ebc57cf a3164dd4d85a485631adea2fb0654d6a d4a9348184bc9c01d414a80005cdf8ee c4d093b673e8e4ef4cf68fef546e9592 b71db80c457a2de8f3c3fdcfd69972d5 0c77358b180c04cf43b4cac59cd2fbb8 2f5c6728c6c45be949e23d789bf1991c d174cd05f7e4f92affe239be3afcb14c 145fa6302c013d87b8f386a48c408101 ca3326c3ea5c3419961d5bc097259845 93472f94791032b1f64f8d1b5164fe13 3f365d34c22fb9eef6216034c357aa44 b3cd78079fd101157ba8c6b71ca1f3a2 ac900c5871378ce336589d04c96a3f0e 1b5f9023ae19cd27ec9d50dc7eb66899 a77abd223279154435580dc35844a3c2 e8bc1ecf6ed90034e6043c142f72be7c d1cab457a276f84956e71037b43be7bb 399fed446e1934b95616e0b6f59b511e 259d225ecce7edf2724f5534a7a6e419 a2f4c2ed33ff2c4d6c4bbc34abd6184d a4fa7c98c7c1f05a05a415e53c494682 1f23128cba0a150e8345c02a5197b24f 78655c9243cdee0f42297431d8e71e2b""".split()
import os
names = sorted(os.listdir('svg'))
URL = {n[:-4]: "/_blob/" + u for n, u in zip(names, URLS)}
BY = {h["n"]: h for h in H}
COL = {"pub": "#E9C9A0", "serv": "#BFD9E8", "dorm": "#D5C8E6", "bod": "#C9C6BE", "ext": "#BFDDB0",
       "cub": "#E3D8B8", "com": "#F2B27A", "obra": "#B8B4AC", "terr": "#E6E2D6"}
LEG = [("pub", "Sala / comedor"), ("serv", "Cocina / baño"), ("dorm", "Recámara"), ("bod", "Bodega / estudio"), ("com", "Comercio"),
       ("ext", "Patio / jardín"), ("cub", "Techado abierto"), ("terr", "Terraza / azotea"), ("obra", "En obra")]
e = html.escape

def size_of(h):
    W = h["chunks"][0]
    return (290, 312) if W <= 14 else (386, 408 if h["chunks"][1] > 13 else 216)

def card(h):
    w, ht = size_of(h)
    n = len(h["pisos"])
    imgs = "".join(
        f'<figure style="margin: 0; display: flex; flex-direction: column; gap: 6px">'
        f'<img src="{URL[f"casa{h["n"]:02d}_{k}"]}" alt="Plano {e(h["nombre"])}: {e(fl[0])}" style="width: {w}px; height: {ht}px; display: block">'
        f'<figcaption style="font-size: 13px; color: #55534E; font-weight: 600">{e(fl[0])}</figcaption></figure>'
        for k, fl in enumerate(h["pisos"]))
    cw = n * w + (n - 1) * 16
    ch = f'{h["chunks"][0]//14 if h["chunks"][0]>14 else 1}'
    chunks = {(14, 13): "1 chunk", (30, 13): "2×1 chunks", (30, 29): "2×2 chunks"}[h["chunks"]]
    pisos = "1 piso" if n == 1 else (f"{n} niveles")
    return f'''<article style="width: {cw + 40}px; box-sizing: border-box; background: #FFFFFF; border: 1px solid #DEDBD3; border-radius: 10px; padding: 20px; display: flex; flex-direction: column; gap: 14px">
<div style="display: flex; align-items: baseline; gap: 12px">
<span style="font-family: 'Space Grotesk', sans-serif; font-size: 15px; font-weight: 700; color: #2F6F8F">{h["n"]:02d}</span>
<h2 style="margin: 0; font-family: 'Space Grotesk', sans-serif; font-size: 22px; font-weight: 700; color: #22211F">{e(h["nombre"])}</h2>
</div>
<div style="display: flex; gap: 8px; flex-wrap: wrap">
<span style="font-size: 12px; font-weight: 600; color: #22211F; background: #EDEBE5; border-radius: 999px; padding: 4px 10px">{chunks}</span>
<span style="font-size: 12px; font-weight: 600; color: #22211F; background: #EDEBE5; border-radius: 999px; padding: 4px 10px">{pisos}</span>
<span style="font-size: 12px; font-weight: 600; color: #1F4E66; background: #DCEAF1; border-radius: 999px; padding: 4px 10px">{e(h["rareza"])}</span>
</div>
<div style="display: flex; gap: 16px">{imgs}</div>
<p style="margin: 0; font-size: 14px; line-height: 1.45; color: #33322E">{e(h["desc"])}</p>
<p style="margin: 0; font-size: 13px; line-height: 1.45; color: #55534E"><strong style="color: #22211F">Forma:</strong> {e(h["porque"])}</p>
<p style="margin: 0; font-size: 13px; line-height: 1.45; color: #55534E"><strong style="color: #22211F">Botín:</strong> {e(h["botin"])}</p>
</article>'''

def legend():
    items = "".join(f'<div style="display: flex; align-items: center; gap: 8px"><span style="width: 18px; height: 18px; border-radius: 3px; background: {COL[k]}; border: 1px solid #A9A69E"></span><span style="font-size: 13px; color: #33322E">{e(v)}</span></div>' for k, v in LEG)
    return f'<div style="display: flex; flex-wrap: wrap; gap: 10px 22px; align-items: center">{items}<span style="font-size: 13px; color: #55534E">Gris claro alrededor: banqueta · arriba: la calle (frente) · línea punteada: límite de chunk</span></div>'

def board(fname, title, sub, ids, W, Hh, intro=True):
    cards = "\n".join(card(BY[i]) for i in ids)
    leg = legend() if intro else ""
    doc = f'''<!doctype html>
<html lang="es">
<head>
<meta charset="utf-8">
<title>{e(title)}</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
<link rel="preconnect" href="https://fonts.googleapis.com">
<link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;600;700&amp;family=Space+Grotesk:wght@500;700&amp;display=swap" rel="stylesheet">
<style>
body{{margin:0}}
a{{color:#2F6F8F}}a:hover{{color:#1F4E66}}
</style>
</helmet>
<div style="width: {W}px; min-height: {Hh}px; box-sizing: border-box; padding: 56px; background: #F4F3EF; font-family: Inter, sans-serif; display: flex; flex-direction: column; gap: 28px">
<header style="display: flex; flex-direction: column; gap: 10px">
<p style="margin: 0; font-size: 13px; font-weight: 700; letter-spacing: 2px; color: #2F6F8F">IMCRAFT · PAQUETE DE CASAS</p>
<h1 style="margin: 0; font-family: 'Space Grotesk', sans-serif; font-size: 44px; font-weight: 700; color: #22211F">{e(title)}</h1>
<p style="margin: 0; font-size: 16px; line-height: 1.5; color: #44423D; max-width: 1100px">{e(sub)}</p>
</header>
{leg}
<div style="display: flex; flex-wrap: wrap; gap: 24px; align-items: flex-start">
{cards}
</div>
</div>
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{{"$preview":{{"width":{W},"height":{Hh}}}}}'>
class Component extends DCLogic {{
renderVals() {{
return {{}};
}}
}}
</script>
</body>
</html>
'''
    open(f"root/project/{fname}", "w").write(doc)

BOARDS = [
 ("Main.dc.html", "Casas de un piso", "Nueve casas chicas de 1 chunk para llenar los barrios. Cada plano está en bloques: un cuadrito es un bloque. Las puertas y ventanas se ponen al construir.", [1,2,5,9,13,14,15,16,19], 1880, 1660),
 ("DosPisos.dc.html", "Casas de dos pisos y azotea", "Casas de 1 chunk con planta alta, terrazas o azotea. Cada nivel se dibuja por separado; arriba, la calle.", [7,6,12,18,20], 2100, 1640),
 ("Grandes.dc.html", "Casas grandes: 2 y 4 chunks", "Casas que ocupan 2×1 o 2×2 chunks: patios, portales y alas. Salen menos y tienen más botín.", [3,8,10,11,4,17], 1900, 1640),
]
if __name__ == "__main__":
    for b in BOARDS:
        board(*b)
    canvas = {"v":3,"createdOnFiles":{"v":1,"at":"2026-11-27T03:45:00Z"},"title":"ImCraft: 20 casas no rectangulares","launch":{"view":"canvas"},"pages":[],
      "boards":{}, "order":[], "notes":{}, "designSystems":[]}
    y = 0
    for f, t, s, ids, W, Hh in BOARDS:
        canvas["boards"][f] = {"x":0,"y":y,"w":W,"h":Hh,"title":t}
        canvas["order"].append(f)
        y += Hh + 120
    json.dump(canvas, open("root/project/canvas.json","w"), indent=1, ensure_ascii=False)
    for f in os.listdir("root/project"): print(f, os.path.getsize("root/project/"+f))

"""Estilos de ciudad de Lost Cities y de Modern Tweaks con SOLO nuestros edificios.

Se conservan calles, parques, puentes, fuentes y túneles de cada estilo; los edificios y multiedificios
se reemplazan por los de ImCraft (OURS y OURS_MULTI los escribe tools/edificios.py).
Uso: python3 tools/gen_citystyles.py (lee y reescribe los archivos ya copiados en ciudades/).
"""
import json
import os
D = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "ciudades", "data")
OURS = [
    {
        "factor": 0.06,
        "value": "imcraftprof:policia"
    },
    {
        "factor": 0.05,
        "value": "imcraftprof:hospital_chico"
    },
    {
        "factor": 0.05,
        "value": "imcraftprof:libreria"
    },
    {
        "factor": 0.05,
        "value": "imcraftprof:videoclub"
    },
    {
        "factor": 0.05,
        "value": "imcraftprof:ferreteria"
    },
    {
        "factor": 0.015,
        "value": "imcraftprof:armas"
    },
    {
        "factor": 0.08,
        "value": "imcraftprof:bar"
    },
    {
        "factor": 0.3,
        "value": "imcraftprof:casa_chica"
    },
    {
        "factor": 0.22,
        "value": "imcraftprof:casa_dos_pisos"
    },
    {
        "factor": 0.18,
        "value": "imcraftprof:casa_cochera"
    },
    {
        "factor": 0.16,
        "value": "imcraftprof:departamentos"
    },
    {
        "factor": 0.14,
        "value": "imcraftprof:tiendita"
    },
    {
        "factor": 0.08,
        "value": "imcraftprof:farmacia"
    },
    {
        "factor": 0.08,
        "value": "imcraftprof:panaderia"
    },
    {
        "factor": 0.08,
        "value": "imcraftprof:fonda"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:papeleria"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:lavanderia"
    },
    {
        "factor": 0.04,
        "value": "imcraftprof:banco"
    },
    {
        "factor": 0.08,
        "value": "imcraftprof:oficinas"
    },
    {
        "factor": 0.12,
        "value": "imcraftprof:casa01"
    },
    {
        "factor": 0.12,
        "value": "imcraftprof:casa02"
    },
    {
        "factor": 0.08,
        "value": "imcraftprof:casa05"
    },
    {
        "factor": 0.08,
        "value": "imcraftprof:casa06"
    },
    {
        "factor": 0.12,
        "value": "imcraftprof:casa07"
    },
    {
        "factor": 0.08,
        "value": "imcraftprof:casa09"
    },
    {
        "factor": 0.04,
        "value": "imcraftprof:casa12"
    },
    {
        "factor": 0.08,
        "value": "imcraftprof:casa13"
    },
    {
        "factor": 0.03,
        "value": "imcraftprof:casa14"
    },
    {
        "factor": 0.12,
        "value": "imcraftprof:casa15"
    },
    {
        "factor": 0.08,
        "value": "imcraftprof:casa16"
    },
    {
        "factor": 0.12,
        "value": "imcraftprof:casa18"
    },
    {
        "factor": 0.02,
        "value": "imcraftprof:casa19"
    },
    {
        "factor": 0.12,
        "value": "imcraftprof:casa20"
    },
]
OURS_MULTI = [{"factor": 0.04, "value": "imcraftprof:hospital_grande"}, {"factor": 0.05, "value": "imcraftprof:bomberos"}, {"factor": 0.06, "value": "imcraftprof:gasolinera"}, {"factor": 0.05, "value": "imcraftprof:supermercado"}, {"factor": 0.04, "value": "imcraftprof:escuela"}, {"factor": 0.05, "value": "imcraftprof:iglesia"}, {"factor": 0.05, "value": "imcraftprof:motel"}, {"factor": 0.015, "value": "imcraftprof:carcel"}, {"factor": 0.02, "value": "imcraftprof:reten"}, {"factor": 0.07, "value": "imcraftprof:vecindad"}, {"factor": 0.07, "value": "imcraftprof:taller"}, {"factor": 0.07, "value": "imcraftprof:bodega"}, {"factor": 0.08, "value": "imcraftprof:casa03"}, {"factor": 0.04, "value": "imcraftprof:casa04"}, {"factor": 0.12, "value": "imcraftprof:casa08"}, {"factor": 0.05, "value": "imcraftprof:casa10"}, {"factor": 0.08, "value": "imcraftprof:casa11"}, {"factor": 0.02, "value": "imcraftprof:casa17"}, {"factor": 0.04, "value": "imcraftprof:granja"}, {"factor": 0.03, "value": "imcraftprof:casa_moderna"}]

def add(style):
    style["selectors"]["buildings"] = list(OURS)
    style["selectors"]["multibuildings"] = list(OURS_MULTI)
    return style


BUILDINGS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data", "imcraftprof",
                         "lostcities", "buildings")


def one_floor(value):
    b = json.load(open(os.path.join(BUILDINGS, value.split(":")[1] + ".json")))
    return b.get("maxfloors", 1) == 1 and b.get("maxcellars", 0) == 0


# Borde de la ciudad (edificios de 1 piso). Base: el de Modern Tweaks 1.1.2 (tools/ref/citystyle_border_lcmt.json).
border = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "ref", "citystyle_border_lcmt.json")))
border["selectors"]["buildings"] = [b for b in OURS if one_floor(b["value"])]
os.makedirs(os.path.join(D, "lostcities", "lostcities", "citystyles"), exist_ok=True)
json.dump(border, open(os.path.join(D, "lostcities", "lostcities", "citystyles", "citystyle_border.json"), "w"), indent=1,
          ensure_ascii=False)

for rel in ("lostcities/lostcities/citystyles/citystyle_common.json", "lcmt/lostcities/citystyles/citystyle_common.json"):
    path = os.path.join(D, rel)
    json.dump(add(json.load(open(path))), open(path, "w"), indent=1)
print("ok")

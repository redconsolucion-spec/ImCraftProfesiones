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
    {
        "factor": 0,
        "value": "imcraftprof:campo_adobe"
    },
    {
        "factor": 0,
        "value": "imcraftprof:campo_jacal"
    },
    {
        "factor": 0,
        "value": "imcraftprof:campo_casa"
    },
    {
        "factor": 0,
        "value": "imcraftprof:campo_tienda"
    },
    {
        "factor": 0,
        "value": "imcraftprof:campo_capilla"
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

# Estilos por tamaño (los elige el mod según el radio de cada ciudad; ver world/CitySizes):
#   pueblo: casas rurales y negocios chicos; metrópoli: edificios grandes, pocas casas.
PUEBLO = [{"factor": f, "value": "imcraftprof:" + k} for k, f in (
    ("campo_adobe", 0.30), ("campo_jacal", 0.22), ("campo_casa", 0.22), ("campo_tienda", 0.10), ("campo_capilla", 0.05),
    ("casa_chica", 0.12), ("casa01", 0.06), ("casa05", 0.05), ("casa14", 0.05), ("casa20", 0.06),
    ("tiendita", 0.08), ("fonda", 0.06), ("papeleria", 0.03), ("farmacia", 0.03), ("panaderia", 0.04))]
PUEBLO_MULTI = [{"factor": 0.12, "value": "imcraftprof:granja"}, {"factor": 0.05, "value": "imcraftprof:taller"},
                {"factor": 0.04, "value": "imcraftprof:iglesia"}, {"factor": 0.05, "value": "imcraftprof:casa10"}]
METRO = [{"factor": f, "value": "imcraftprof:" + k} for k, f in (
    ("departamentos", 0.30), ("oficinas", 0.24), ("banco", 0.10), ("policia", 0.10), ("hospital_chico", 0.08),
    ("armas", 0.04), ("bar", 0.08), ("farmacia", 0.08), ("libreria", 0.06), ("videoclub", 0.05), ("ferreteria", 0.06),
    ("lavanderia", 0.05), ("tiendita", 0.06), ("casa_dos_pisos", 0.06), ("casa18", 0.04), ("casa12", 0.03))]
METRO_MULTI = [{"factor": f, "value": "imcraftprof:" + k} for k, f in (
    ("hospital_grande", 0.12), ("supermercado", 0.10), ("carcel", 0.05), ("escuela", 0.08), ("motel", 0.08), ("bodega", 0.10),
    ("vecindad", 0.12), ("bomberos", 0.07), ("gasolinera", 0.05), ("casa_moderna", 0.03), ("reten", 0.02), ("taller", 0.05),
    ("iglesia", 0.04), ("casa17", 0.03), ("casa04", 0.03))]
# Base: el común de Modern Tweaks (completo, sin "inherit", así no se mezclan listas de edificios).
# "style" es obligatorio: es la paleta de bloques (sin él Lost Cities truena en createPalette).
base = json.load(open(os.path.join(D, "lcmt", "lostcities", "citystyles", "citystyle_common.json")))
base.pop("inherit", None)
base["style"] = "lcmt:standard"
out_dir = os.path.join(D, "lostcities", "lostcities", "citystyles")
os.makedirs(out_dir, exist_ok=True)
for name, b1, bm in (("citystyle_imcraft_pueblo", PUEBLO, PUEBLO_MULTI), ("citystyle_imcraft_metropoli", METRO, METRO_MULTI)):
    st = json.loads(json.dumps(base))
    st["selectors"]["buildings"] = b1
    st["selectors"]["multibuildings"] = bm
    json.dump(st, open(os.path.join(out_dir, name + ".json"), "w"), indent=1)

for rel in ("lostcities/lostcities/citystyles/citystyle_common.json", "lcmt/lostcities/citystyles/citystyle_common.json"):
    path = os.path.join(D, rel)
    json.dump(add(json.load(open(path))), open(path, "w"), indent=1)
print("ok")

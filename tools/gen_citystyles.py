"""Copia los estilos de ciudad de Lost Cities y de Modern Tweaks agregando nuestros edificios."""
import json
D = "/home/claude/imcraftprofesiones/src/main/resources/ciudades/data"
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
]
OURS_MULTI = [{"factor": 0.04, "value": "imcraftprof:hospital_grande"}, {"factor": 0.05, "value": "imcraftprof:bomberos"}, {"factor": 0.06, "value": "imcraftprof:gasolinera"}, {"factor": 0.05, "value": "imcraftprof:supermercado"}, {"factor": 0.04, "value": "imcraftprof:escuela"}, {"factor": 0.05, "value": "imcraftprof:iglesia"}, {"factor": 0.05, "value": "imcraftprof:motel"}, {"factor": 0.015, "value": "imcraftprof:carcel"}, {"factor": 0.02, "value": "imcraftprof:reten"}, {"factor": 0.07, "value": "imcraftprof:vecindad"}, {"factor": 0.07, "value": "imcraftprof:taller"}, {"factor": 0.07, "value": "imcraftprof:bodega"}, {"factor": 0.04, "value": "imcraftprof:granja"}, {"factor": 0.03, "value": "imcraftprof:casa_moderna"}]

def add(style):
    style["selectors"]["buildings"] = [b for b in style["selectors"]["buildings"] if "imcraftprof" not in b["value"]] + OURS
    style["selectors"]["multibuildings"] = [b for b in style["selectors"]["multibuildings"] if "imcraftprof" not in b["value"]] + OURS_MULTI
    return style

lc = json.load(open("/home/claude/ref/lc/src/main/resources/data/lostcities/lostcities/citystyles/citystyle_common.json"))
json.dump(add(lc), open(f"{D}/lostcities/lostcities/citystyles/citystyle_common.json", "w"), indent=1)
lm = json.load(open("/home/claude/ref/lcmt112/data/lcmt/lostcities/citystyles/citystyle_common.json"))  # Modern Tweaks 1.1.2
json.dump(add(lm), open(f"{D}/lcmt/lostcities/citystyles/citystyle_common.json", "w"), indent=1)
print("ok")

"""Copia los estilos de ciudad de Lost Cities y de Modern Tweaks agregando nuestros edificios."""
import json
D = "/home/claude/imcraftprofesiones/src/main/resources/ciudades/data"
OURS = [
    {"factor": 0.06, "value": "imcraftprof:policia"},
    {"factor": 0.05, "value": "imcraftprof:hospital_chico"},
]
OURS_MULTI = []

def add(style):
    style["selectors"]["buildings"] = [b for b in style["selectors"]["buildings"] if "imcraftprof" not in b["value"]] + OURS
    style["selectors"]["multibuildings"] = [b for b in style["selectors"]["multibuildings"] if "imcraftprof" not in b["value"]] + OURS_MULTI
    return style

lc = json.load(open("/home/claude/ref/lc/src/main/resources/data/lostcities/lostcities/citystyles/citystyle_common.json"))
json.dump(add(lc), open(f"{D}/lostcities/lostcities/citystyles/citystyle_common.json", "w"), indent=1)
lm = json.load(open("/home/claude/ref/lcmt112/data/lcmt/lostcities/citystyles/citystyle_common.json"))  # Modern Tweaks 1.1.2
json.dump(add(lm), open(f"{D}/lcmt/lostcities/citystyles/citystyle_common.json", "w"), indent=1)
print("ok")

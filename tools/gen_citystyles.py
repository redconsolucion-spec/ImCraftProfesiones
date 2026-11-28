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
    {
        "factor": 0,
        "value": "imcraftprof:pueblo_adobe_corral"
    },
    {
        "factor": 0,
        "value": "imcraftprof:pueblo_dos_aguas"
    },
    {
        "factor": 0,
        "value": "imcraftprof:pueblo_una_caida"
    },
    {
        "factor": 0,
        "value": "imcraftprof:pueblo_casa_cura"
    },
    {
        "factor": 0,
        "value": "imcraftprof:pueblo_troje"
    },
    {
        "factor": 0,
        "value": "imcraftprof:pueblo_caballeriza"
    },
    {
        "factor": 0,
        "value": "imcraftprof:pueblo_herreria"
    },
    {
        "factor": 0,
        "value": "imcraftprof:pueblo_tortilleria"
    },
    {
        "factor": 0,
        "value": "imcraftprof:pueblo_carniceria"
    },
    {
        "factor": 0,
        "value": "imcraftprof:pueblo_miscelanea"
    },
    {
        "factor": 0,
        "value": "imcraftprof:pueblo_cantina"
    },
    {
        "factor": 0,
        "value": "imcraftprof:pueblo_presidencia"
    },
    {
        "factor": 0,
        "value": "imcraftprof:pueblo_escuelita"
    },
    {
        "factor": 0,
        "value": "imcraftprof:pueblo_centro_salud"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:ciudad_duplex"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:ciudad_esquina"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:ciudad_estetica"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:ciudad_consultorio"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:ciudad_ropa"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:ciudad_zapateria"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:ciudad_taqueria"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:ciudad_polleria"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:ciudad_ciber"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:ciudad_gimnasio"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:ciudad_correos"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:ciudad_refaccionaria"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:ciudad_lavado"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:ciudad_guarderia"
    },
    {
        "factor": 0.06,
        "value": "imcraftprof:ciudad_abarrotes"
    },
    {
        "factor": 0,
        "value": "imcraftprof:metro_torre_oficinas"
    },
    {
        "factor": 0,
        "value": "imcraftprof:metro_rascacielos"
    },
    {
        "factor": 0,
        "value": "imcraftprof:metro_hotel"
    },
    {
        "factor": 0,
        "value": "imcraftprof:metro_deptos_altos"
    },
    {
        "factor": 0,
        "value": "imcraftprof:metro_obra_negra"
    },
    {
        "factor": 0,
        "value": "imcraftprof:metro_gobierno"
    },
    {
        "factor": 0,
        "value": "imcraftprof:metro_banco"
    },
    {
        "factor": 0,
        "value": "imcraftprof:metro_radio_tv"
    },
    {
        "factor": 0,
        "value": "imcraftprof:metro_estacionamiento"
    },
    {
        "factor": 0,
        "value": "imcraftprof:metro_restaurantes"
    },
    {
        "factor": 0,
        "value": "imcraftprof:metro_consultorios"
    },
    {
        "factor": 0,
        "value": "imcraftprof:metro_entrada"
    },
    {
        "factor": 0,
        "value": "imcraftprof:esp_curandera"
    },
    {
        "factor": 0,
        "value": "imcraftprof:esp_boticario"
    },
    {
        "factor": 0,
        "value": "imcraftprof:esp_cazador"
    },
    {
        "factor": 0.012,
        "value": "imcraftprof:esp_prepper"
    },
    {
        "factor": 0.012,
        "value": "imcraftprof:esp_barricada"
    },
    {
        "factor": 0.012,
        "value": "imcraftprof:esp_veterano"
    },
    {
        "factor": 0.012,
        "value": "imcraftprof:esp_policia"
    },
    {
        "factor": 0,
        "value": "imcraftprof:esp_laboratorio"
    },
    {
        "factor": 0,
        "value": "imcraftprof:esp_francotirador"
    },
    {
        "factor": 0,
        "value": "imcraftprof:esp_penthouse"
    },
    {
        "factor": 0,
        "value": "imcraftprof:esp_hospital"
    },
]
OURS_MULTI = [{"factor": 0.04, "value": "imcraftprof:hospital_grande"}, {"factor": 0.05, "value": "imcraftprof:bomberos"}, {"factor": 0.06, "value": "imcraftprof:gasolinera"}, {"factor": 0.05, "value": "imcraftprof:supermercado"}, {"factor": 0.04, "value": "imcraftprof:escuela"}, {"factor": 0.05, "value": "imcraftprof:iglesia"}, {"factor": 0.05, "value": "imcraftprof:motel"}, {"factor": 0.015, "value": "imcraftprof:carcel"}, {"factor": 0.02, "value": "imcraftprof:reten"}, {"factor": 0.07, "value": "imcraftprof:vecindad"}, {"factor": 0.07, "value": "imcraftprof:taller"}, {"factor": 0.07, "value": "imcraftprof:bodega"}, {"factor": 0.08, "value": "imcraftprof:casa03"}, {"factor": 0.04, "value": "imcraftprof:casa04"}, {"factor": 0.12, "value": "imcraftprof:casa08"}, {"factor": 0.05, "value": "imcraftprof:casa10"}, {"factor": 0.08, "value": "imcraftprof:casa11"}, {"factor": 0.02, "value": "imcraftprof:casa17"}, {"factor": 0, "value": "imcraftprof:pueblo_mercado"}, {"factor": 0, "value": "imcraftprof:metro_departamental"}, {"factor": 0, "value": "imcraftprof:metro_plaza"}, {"factor": 0, "value": "imcraftprof:metro_universidad"}, {"factor": 0, "value": "imcraftprof:esp_narco"}, {"factor": 0.012, "value": "imcraftprof:esp_bandidos"}, {"factor": 0.04, "value": "imcraftprof:granja"}, {"factor": 0.03, "value": "imcraftprof:casa_moderna"}]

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
    # pesos parejos (ninguno pasa de ~6%) para que se vean todos; casas un poco más que negocios
    ("pueblo_dos_aguas", 0.06), ("pueblo_adobe_corral", 0.06), ("pueblo_una_caida", 0.06), ("pueblo_casa_cura", 0.04),
    ("campo_adobe", 0.05), ("campo_jacal", 0.05), ("campo_casa", 0.05), ("casa_chica", 0.04),
    ("pueblo_troje", 0.04), ("pueblo_caballeriza", 0.04), ("pueblo_herreria", 0.04), ("campo_tienda", 0.04), ("campo_capilla", 0.03),
    ("pueblo_tortilleria", 0.04), ("pueblo_carniceria", 0.04), ("pueblo_miscelanea", 0.04), ("pueblo_cantina", 0.04),
    ("tiendita", 0.04), ("fonda", 0.04), ("panaderia", 0.04),
    ("pueblo_presidencia", 0.03), ("pueblo_escuelita", 0.03), ("pueblo_centro_salud", 0.03),
    # casas especiales (raras)
    ("esp_curandera", 0.012), ("esp_boticario", 0.012), ("esp_cazador", 0.012))]
PUEBLO_MULTI = [{"factor": 0.015, "value": "imcraftprof:esp_narco"}, {"factor": 0.04, "value": "imcraftprof:granja"}, {"factor": 0.04, "value": "imcraftprof:iglesia"},
                {"factor": 0.03, "value": "imcraftprof:taller"}, {"factor": 0.05, "value": "imcraftprof:pueblo_mercado"}]
METRO = [{"factor": f, "value": "imcraftprof:" + k} for k, f in (
    ("departamentos", 0.30), ("oficinas", 0.24), ("banco", 0.10), ("policia", 0.10), ("hospital_chico", 0.08),
    ("armas", 0.04), ("bar", 0.08), ("farmacia", 0.08), ("libreria", 0.06), ("videoclub", 0.05), ("ferreteria", 0.06),
    ("lavanderia", 0.05), ("tiendita", 0.06), ("casa_dos_pisos", 0.06), ("casa18", 0.04), ("casa12", 0.03),
    # 3.2.0: torres (Parte 2)
    ("metro_torre_oficinas", 0.10), ("metro_rascacielos", 0.08), ("metro_hotel", 0.08), ("metro_deptos_altos", 0.10),
    ("metro_obra_negra", 0.05), ("metro_gobierno", 0.06), ("metro_banco", 0.05), ("metro_radio_tv", 0.04),
    ("metro_estacionamiento", 0.06), ("metro_restaurantes", 0.08), ("metro_consultorios", 0.06), ("metro_entrada", 0.04),
    # casas especiales (raras)
    ("esp_laboratorio", 0.02), ("esp_francotirador", 0.02), ("esp_penthouse", 0.02), ("esp_hospital", 0.02))]
METRO_MULTI = [{"factor": f, "value": "imcraftprof:" + k} for k, f in (
    ("hospital_grande", 0.12), ("supermercado", 0.10), ("carcel", 0.05), ("escuela", 0.08), ("motel", 0.08), ("bodega", 0.10),
    ("vecindad", 0.12), ("bomberos", 0.07), ("gasolinera", 0.05), ("casa_moderna", 0.03), ("reten", 0.02), ("taller", 0.05),
    ("iglesia", 0.04), ("casa17", 0.03), ("casa04", 0.03),
    ("metro_departamental", 0.10), ("metro_plaza", 0.08), ("metro_universidad", 0.08), ("esp_bandidos", 0.03))]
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
    if name.endswith("metropoli"):
        st["buildingsettings"] = dict(st.get("buildingsettings", {}), maxfloors=22)   # torres de hasta 20 pisos
    if name.endswith("pueblo"):
        st["buildingsettings"] = dict(st.get("buildingsettings", {}), buildingchance=0.85)   # pueblo apretado
    json.dump(st, open(os.path.join(out_dir, name + ".json"), "w"), indent=1)

for rel in ("lostcities/lostcities/citystyles/citystyle_common.json", "lcmt/lostcities/citystyles/citystyle_common.json"):
    path = os.path.join(D, rel)
    json.dump(add(json.load(open(path))), open(path, "w"), indent=1)
print("ok")

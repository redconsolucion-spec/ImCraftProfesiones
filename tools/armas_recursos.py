"""Recursos de las armas nuevas (4.24) y de arcos, ballestas, flechas y escudos (5.0): modelos provisionales (reusan texturas vanilla y modelos de moldes y piezas que ya
existen; los modelos propios van en la entrega de modelos 3D), recetas de los moldes nuevos e idiomas.
Uso: python3 tools/armas_recursos.py  (desde la raíz del repo; se puede correr varias veces)."""
import json
import os

RES = "src/main/resources"
MOD = RES + "/assets/imcraftprof"
REC = RES + "/data/imcraftprof/recipes"

METALES = {"hierro": ("iron", "Iron"), "acero": ("iron", "Steel"), "oro": ("golden", "Gold"), "netherita": ("netherite", "Netherite")}
NOM_METAL = {"hierro": "hierro", "acero": "acero", "oro": "oro", "netherita": "netherita"}

# forma nueva: (modelo existente que usa de momento, patrón del molde de barro, nombre es, nombre en)
FORMAS = {
    "machete": ("espada", ["CC", "C ", "S "], "Hoja de machete", "Machete blade"),
    "cuchillo": ("espada", ["C", "S"], "Hoja de cuchillo", "Knife blade"),
    "mazo": ("hacha", ["CCC", "CCC", " S "], "Cabeza de mazo", "Maul head"),
    "punta": ("pua", [" C ", "CSC"], "Punta de lanza", "Spearhead"),
    # 5.1
    "anzuelo": ("pua", ["C ", "CS"], "Anzuelo", "Fish hook"),
    "tijera": ("espada", ["C C", " S "], "Hoja de tijera", "Shear blade"),
    "chispero": ("placa", ["SC"], "Eslabón de chispa", "Fire steel"),
}

# arma: (textura vanilla del ícono provisional por prefijo, nombre es, género, nombre en)
ARMAS = {
    "machete": ("{p}_sword", "Machete", "m", "machete"),
    "cuchillo": ("{p}_sword", "Cuchillo", "m", "knife"),
    "mazo": ("{p}_axe", "Mazo", "m", "maul"),
    "lanza": ("trident", "Lanza", "f", "spear"),
}


def escribir(ruta, datos):
    os.makedirs(os.path.dirname(ruta), exist_ok=True)
    with open(ruta, "w", encoding="utf-8") as f:
        json.dump(datos, f, ensure_ascii=False, indent=1)


def modelo_arma(nombre, textura, chico=False):
    m = {"parent": "minecraft:item/handheld", "textures": {"layer0": "minecraft:item/" + textura}}
    if chico:
        # el cuchillo se ve más chico que el machete mientras no tenga modelo propio
        m["display"] = {"gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.7, 0.7, 0.7]}}
    escribir(f"{MOD}/models/item/{nombre}.json", m)


def main():
    lang_es, lang_en = {}, {}
    for forma, (base, patron, es, en) in FORMAS.items():
        escribir(f"{MOD}/models/item/pieza_{forma}.json", {"parent": f"imcraftprof:item/pieza_{base}"})
        for tipo in ("barro", "metal"):
            escribir(f"{MOD}/models/item/molde_{forma}_{tipo}.json", {"parent": f"imcraftprof:item/molde_{base}_{tipo}"})
        escribir(f"{REC}/molde_{forma}_barro.json", {
            "type": "minecraft:crafting_shaped", "category": "misc", "pattern": patron,
            "key": {"C": {"item": "minecraft:clay_ball"}, "S": {"item": "minecraft:stick"}},
            "result": {"item": f"imcraftprof:molde_{forma}_barro"}})
        escribir(f"{REC}/molde_{forma}_metal.json", {
            "type": "minecraft:crafting_shapeless", "category": "misc",
            "ingredients": [{"item": f"imcraftprof:molde_{forma}_barro"}] + [{"item": "minecraft:iron_ingot"}] * 4,
            "result": {"item": f"imcraftprof:molde_{forma}_metal"}})
        lang_es[f"item.imcraftprof.pieza_{forma}"] = es
        lang_en[f"item.imcraftprof.pieza_{forma}"] = en
        lang_es[f"item.imcraftprof.molde_{forma}_barro"] = f"Molde de {es[0].lower() + es[1:]} (barro)"
        lang_es[f"item.imcraftprof.molde_{forma}_metal"] = f"Molde de {es[0].lower() + es[1:]} (metal)"
        lang_en[f"item.imcraftprof.molde_{forma}_barro"] = f"{en} mold (clay)"
        lang_en[f"item.imcraftprof.molde_{forma}_metal"] = f"{en} mold (metal)"

    for arma, (tex, es, g, en) in ARMAS.items():
        for metal, (pre, en_m) in METALES.items():
            nombre = f"{arma}_{metal}"
            modelo_arma(nombre, tex.format(p=pre), chico=(arma == "cuchillo"))
            lang_es[f"item.imcraftprof.{nombre}"] = f"{es} de {NOM_METAL[metal]}"
            lang_en[f"item.imcraftprof.{nombre}"] = f"{en_m} {en}"
    modelo_arma("lanza_madera", "trident")
    modelo_arma("lanza_pedernal", "trident")
    modelo_arma("garrote", "stick")
    lang_es.update({"item.imcraftprof.lanza_madera": "Lanza de madera", "item.imcraftprof.lanza_pedernal": "Lanza de pedernal",
                    "item.imcraftprof.garrote": "Garrote"})
    lang_en.update({"item.imcraftprof.lanza_madera": "Wooden spear", "item.imcraftprof.lanza_pedernal": "Flint spear",
                    "item.imcraftprof.garrote": "Club"})

    # 5.0: piezas de tiro (íconos provisionales vanilla) y recetas vanilla desactivadas (las hace TiroRecipe)
    for nombre, tex in (("duela", "bow"), ("culata", "crossbow_standby"), ("tendon", "string")):
        escribir(f"{MOD}/models/item/{nombre}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/" + tex}})
    lang_es.update({"item.imcraftprof.duela": "Duela de arco tallada", "item.imcraftprof.culata": "Culata de ballesta tallada",
                    "item.imcraftprof.tendon": "Tendón"})
    lang_en.update({"item.imcraftprof.duela": "Carved bow stave", "item.imcraftprof.culata": "Carved crossbow stock",
                    "item.imcraftprof.tendon": "Sinew"})
    # 5.1: vara de caña, tela acolchada y recetas vanilla desactivadas (las hace UtilRecipe)
    for nombre, tex in (("vara", "fishing_rod"), ("acolchado", "paper")):
        escribir(f"{MOD}/models/item/{nombre}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/" + tex}})
    lang_es.update({"item.imcraftprof.vara": "Vara de caña tallada", "item.imcraftprof.acolchado": "Tela acolchada"})
    lang_en.update({"item.imcraftprof.vara": "Carved rod pole", "item.imcraftprof.acolchado": "Padded cloth"})
    escribir(f"{REC}/acolchado.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
             "ingredients": [{"item": "imcraftprof:trapo"}, {"item": "imcraftprof:trapo"}, {"tag": "minecraft:wool"}],
             "result": {"item": "imcraftprof:acolchado"}})
    # 5.2: mango de hueso, cuerda de fibra y piedra de afilar
    for nombre, tex in (("mango_hueso", "bone"), ("cuerda_fibra", "string"), ("piedra_afilar", "brick")):
        escribir(f"{MOD}/models/item/{nombre}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/" + tex}})
    lang_es.update({"item.imcraftprof.mango_hueso": "Mango de hueso", "item.imcraftprof.cuerda_fibra": "Cuerda de fibra",
                    "item.imcraftprof.piedra_afilar": "Piedra de afilar"})
    lang_en.update({"item.imcraftprof.mango_hueso": "Bone handle", "item.imcraftprof.cuerda_fibra": "Fiber cord",
                    "item.imcraftprof.piedra_afilar": "Whetstone"})
    # 3 de caña sería el papel: con caña van 4
    for nombre, ing, n in (("cuerda_fibra_pasto", "minecraft:grass", 3), ("cuerda_fibra_cana", "minecraft:sugar_cane", 4)):
        escribir(f"{REC}/{nombre}.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                 "ingredients": [{"item": ing}] * n, "result": {"item": "imcraftprof:cuerda_fibra"}})
    escribir(f"{REC}/piedra_afilar.json", {"type": "minecraft:crafting_shapeless", "category": "equipment",
             "ingredients": [{"item": "minecraft:smooth_stone"}, {"item": "minecraft:flint"}],
             "result": {"item": "imcraftprof:piedra_afilar"}})
    for receta in ("bow", "crossbow", "arrow", "shield", "fishing_rod", "shears", "flint_and_steel"):
        escribir(f"{RES}/data/minecraft/recipes/{receta}.json", {
            "conditions": [{"type": "forge:false"}], "type": "minecraft:crafting_shapeless",
            "ingredients": [{"item": "minecraft:stick"}], "result": {"item": "minecraft:" + receta}})

    for archivo, nuevos in (("es_mx.json", lang_es), ("es_es.json", lang_es), ("en_us.json", lang_en)):
        ruta = f"{MOD}/lang/{archivo}"
        with open(ruta, encoding="utf-8") as f:
            texto = f.read()
        actual = json.loads(texto)
        faltan = {k: v for k, v in nuevos.items() if k not in actual}
        if not faltan:
            continue
        cuerpo = texto.rstrip()
        assert cuerpo.endswith("}")
        cuerpo = cuerpo[:-1].rstrip()
        lineas = ",\n".join(f" {json.dumps(k, ensure_ascii=False)}: {json.dumps(v, ensure_ascii=False)}" for k, v in faltan.items())
        texto = cuerpo + ",\n" + lineas + "\n}\n"
        json.loads(texto)
        with open(ruta, "w", encoding="utf-8") as f:
            f.write(texto)
        print(archivo, len(faltan), "nuevas")


if __name__ == "__main__":
    main()

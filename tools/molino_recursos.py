"""Recursos del molino y la composta (5.10): el molino usa por ahora el modelo, la ventana y el botín de la mesa de trabajo
(sin mostrar sus mejoras encima); las 3 mejoras usan modelos y siluetas de mejoras que ya existen; composta con ícono vanilla.
Los gráficos propios van en la entrega de gráficos. También: recetas (molino, mejoras, moler), recetas vanilla de polvo de hueso
desactivadas, etiqueta de hacha e idiomas.
Uso: python3 tools/molino_recursos.py  (desde la raíz del repo; se puede correr varias veces)."""
import json
import os
import shutil

RES = "src/main/resources"
MOD = RES + "/assets/imcraftprof"
REC = RES + "/data/imcraftprof/recipes"

# mejora nueva: (mejora existente cuyo modelo y silueta usa de momento, ingredientes, nombre es, nombre en)
MEJORAS = {
    "motor_molino": ("sierra_electrica", ["imcraftprof:alternador", "imcraftprof:cables", "minecraft:leather", "minecraft:iron_ingot", "minecraft:iron_ingot"],
                     "Motor para molino", "Mill motor"),
    "criba": ("extractor_aserrin", ["imcraftprof:varilla_delgada"] * 4 + ["minecraft:stick"] * 4, "Criba", "Sieve"),
    # 5.10.1: alternativa a las muelas (mismo espacio)
    "cuchilla_molino": ("guarda_sierra", ["imcraftprof:pieza_tijera", "imcraftprof:pieza_tijera", "imcraftprof:pieza_varilla", "imcraftprof:remaches"],
                        "Cuchilla para molino", "Mill blade"),
    "muelas_labradas": ("juego_herramientas", ["minecraft:chiseled_stone_bricks", "minecraft:chiseled_stone_bricks", "minecraft:flint"],
                        "Muelas labradas", "Dressed millstones"),
}


def leer(ruta):
    with open(ruta, encoding="utf-8") as f:
        return json.load(f)


def escribir(ruta, datos):
    os.makedirs(os.path.dirname(ruta), exist_ok=True)
    with open(ruta, "w", encoding="utf-8") as f:
        json.dump(datos, f, ensure_ascii=False, indent=1)


def main():
    # molino: blockstate de la mesa de trabajo sin las partes de sus mejoras
    bs = leer(f"{MOD}/blockstates/mesa_trabajo.json")
    bs["multipart"] = [p for p in bs["multipart"] if not any(p.get("when", {}).get(k) == "1" for k in ("m0", "m1", "m2"))]
    escribir(f"{MOD}/blockstates/molino.json", bs)
    escribir(f"{MOD}/models/item/molino.json", leer(f"{MOD}/models/item/mesa_trabajo.json"))
    shutil.copyfile(f"{MOD}/textures/gui/mesas/mesa_trabajo.png", f"{MOD}/textures/gui/mesas/molino.png")
    lt = json.loads(json.dumps(leer(f"{RES}/data/imcraftprof/loot_tables/blocks/mesa_trabajo.json")).replace("imcraftprof:mesa_trabajo", "imcraftprof:molino"))
    escribir(f"{RES}/data/imcraftprof/loot_tables/blocks/molino.json", lt)
    ruta = f"{RES}/data/minecraft/tags/blocks/mineable/axe.json"
    tag = leer(ruta)
    if "imcraftprof:molino" not in tag["values"]:
        tag["values"].append("imcraftprof:molino")
        escribir(ruta, tag)
    # receta: 2 muelas (piedra lisa), armazón (4 tablones), manivela y eje (2 palos), 8 clavos
    escribir(f"{REC}/molino.json", {"type": "imcraftprof:con_cantidades", "ingredientes": [
             {"item": "minecraft:smooth_stone", "count": 2}, {"tag": "minecraft:planks", "count": 4},
             {"item": "minecraft:stick", "count": 2}, {"item": "imcraftprof:clavos", "count": 8}],
             "result": {"item": "imcraftprof:molino"}})
    escribir(f"{REC}/moler.json", {"type": "imcraftprof:moler", "category": "misc"})
    # polvo de hueso: ya no a mano (se tritura o se muele)
    for r, ing in (("bone_meal", "minecraft:bone"), ("bone_meal_from_bone_block", "minecraft:bone_block")):
        escribir(f"{RES}/data/minecraft/recipes/{r}.json", {"conditions": [{"type": "forge:false"}], "type": "minecraft:crafting_shapeless",
                 "ingredients": [{"item": ing}], "result": {"item": "minecraft:bone_meal"}})

    es = {"block.imcraftprof.molino": "Molino", "item.imcraftprof.composta": "Composta"}
    en = {"block.imcraftprof.molino": "Mill", "item.imcraftprof.composta": "Compost"}
    for id_, (base, ings, n_es, n_en) in MEJORAS.items():
        escribir(f"{MOD}/models/item/mejora_{id_}.json", {"parent": f"imcraftprof:item/mejora_{base}"})
        shutil.copyfile(f"{MOD}/textures/item/mejora_{base}.png", f"{MOD}/textures/item/mejora_{id_}.png")
        escribir(f"{REC}/mejora_{id_}.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                 "ingredients": [{"item": i} for i in ings], "result": {"item": f"imcraftprof:mejora_{id_}"}})
        es[f"item.imcraftprof.mejora_{id_}"] = n_es
        en[f"item.imcraftprof.mejora_{id_}"] = n_en
    escribir(f"{MOD}/models/item/composta.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/cocoa_beans"}})

    for archivo, nuevos in (("es_mx.json", es), ("es_es.json", es), ("en_us.json", en)):
        ruta = f"{MOD}/lang/{archivo}"
        with open(ruta, encoding="utf-8") as f:
            texto = f.read()
        faltan = {k: v for k, v in nuevos.items() if k not in json.loads(texto)}
        if not faltan:
            continue
        cuerpo = texto.rstrip()[:-1].rstrip()
        texto = cuerpo + ",\n" + ",\n".join(f" {json.dumps(k)}: {json.dumps(v, ensure_ascii=False)}" for k, v in faltan.items()) + "\n}\n"
        json.loads(texto)
        with open(ruta, "w", encoding="utf-8") as f:
            f.write(texto)
        print(archivo, len(faltan), "nuevas")


if __name__ == "__main__":
    main()

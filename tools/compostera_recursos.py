"""Recursos de la compostera (5.9): blockstate y modelos provisionales (reusan el compostador de vanilla, con su relleno por nivel;
el gráfico propio va en la entrega de gráficos), receta, botín del bloque, compostador de vanilla desactivado (receta y botín) e idiomas.
Uso: python3 tools/compostera_recursos.py  (desde la raíz del repo; se puede correr varias veces)."""
import json
import os

RES = "src/main/resources"
MOD = RES + "/assets/imcraftprof"


def escribir(ruta, datos):
    os.makedirs(os.path.dirname(ruta), exist_ok=True)
    with open(ruta, "w", encoding="utf-8") as f:
        json.dump(datos, f, ensure_ascii=False, indent=1)


def main():
    partes = [{"apply": {"model": "minecraft:block/composter"}}]
    for n in range(1, 8):
        partes.append({"when": {"nivel": str(n)}, "apply": {"model": f"minecraft:block/composter_contents{n}"}})
    partes.append({"when": {"nivel": "8"}, "apply": {"model": "minecraft:block/composter_contents_ready"}})
    escribir(f"{MOD}/blockstates/compostera.json", {"multipart": partes})
    escribir(f"{MOD}/models/item/compostera.json", {"parent": "minecraft:block/composter"})
    escribir(f"{RES}/data/imcraftprof/loot_tables/blocks/compostera.json", {"type": "minecraft:block", "pools": [{"rolls": 1,
             "entries": [{"type": "minecraft:item", "name": "imcraftprof:compostera"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    # 5.9.1: cajón real = 4 postes (palos) + 2 tablas por lado (8 tablones) clavadas a los postes (2 clavos por punta: 16) + tierra de arranque
    escribir(f"{RES}/data/imcraftprof/recipes/compostera.json", {"type": "imcraftprof:con_cantidades", "ingredientes": [
             {"tag": "minecraft:planks", "count": 8}, {"item": "minecraft:stick", "count": 4},
             {"item": "imcraftprof:clavos", "count": 16}, {"item": "minecraft:dirt", "count": 1}],
             "result": {"item": "imcraftprof:compostera"}})
    # compostador de vanilla: sin receta y al romperlo suelta tablones
    escribir(f"{RES}/data/minecraft/recipes/composter.json", {"conditions": [{"type": "forge:false"}], "type": "minecraft:crafting_shapeless",
             "ingredients": [{"item": "minecraft:stick"}], "result": {"item": "minecraft:composter"}})
    escribir(f"{RES}/data/minecraft/loot_tables/blocks/composter.json", {"type": "minecraft:block", "pools": [{"rolls": 1,
             "entries": [{"type": "minecraft:item", "name": "minecraft:oak_planks", "functions": [{"function": "minecraft:set_count",
                          "count": {"type": "minecraft:uniform", "min": 2, "max": 3}}]}],
             "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    # se pica con hacha
    ruta = f"{RES}/data/minecraft/tags/blocks/mineable/axe.json"
    with open(ruta, encoding="utf-8") as f:
        tag = json.load(f)
    if "imcraftprof:compostera" not in tag["values"]:
        tag["values"].append("imcraftprof:compostera")
        escribir(ruta, tag)

    for archivo, nombre in (("es_mx.json", "Compostera"), ("es_es.json", "Compostera"), ("en_us.json", "Compost bin")):
        ruta = f"{MOD}/lang/{archivo}"
        with open(ruta, encoding="utf-8") as f:
            texto = f.read()
        clave = "block.imcraftprof.compostera"
        if clave in json.loads(texto):
            continue
        cuerpo = texto.rstrip()[:-1].rstrip()
        texto = cuerpo + ",\n " + json.dumps(clave) + ": " + json.dumps(nombre, ensure_ascii=False) + "\n}\n"
        json.loads(texto)
        with open(ruta, "w", encoding="utf-8") as f:
            f.write(texto)
        print(archivo, "nueva")


if __name__ == "__main__":
    main()

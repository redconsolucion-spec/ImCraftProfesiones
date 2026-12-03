"""Recursos de enlatar (5.8 y 5.8.1: revista y librito de conservas): modelos provisionales (texturas vanilla; los gráficos propios van en la entrega de gráficos),
un modelo por estado de la lata o frasco (abollada, abombada/tapa botada, oxidada), recetas e idiomas.
Uso: python3 tools/enlatar_recursos.py  (desde la raíz del repo; se puede correr varias veces)."""
import json
import os

RES = "src/main/resources"
MOD = RES + "/assets/imcraftprof"
REC = RES + "/data/imcraftprof/recipes"
PROP = "imcraftprof:estado_lata"


def escribir(ruta, datos):
    os.makedirs(os.path.dirname(ruta), exist_ok=True)
    with open(ruta, "w", encoding="utf-8") as f:
        json.dump(datos, f, ensure_ascii=False, indent=1)


def modelo(nombre, textura, rot=None, escala=None, overrides=None):
    m = {"parent": "minecraft:item/generated", "textures": {"layer0": textura}}
    if rot or escala:
        m["display"] = {"gui": {"rotation": rot or [0, 0, 0], "translation": [0, 0, 0], "scale": escala or [1, 1, 1]}}
    if overrides:
        m["overrides"] = overrides
    escribir(f"{MOD}/models/item/{nombre}.json", m)


def main():
    # vacíos, abierta y abrelatas
    modelo("frasco", "minecraft:item/glass_bottle")
    modelo("lata_vacia", "minecraft:item/bucket", escala=[0.7, 0.7, 0.7])
    modelo("lata_abierta", "minecraft:item/bucket", rot=[0, 0, 180], escala=[0.7, 0.7, 0.7])
    modelo("abrelatas", "minecraft:item/shears", escala=[0.8, 0.8, 0.8])
    # lata llena: un modelo por estado (1 abollada, 2 abombada, 3 oxidada)
    modelo("lata_llena_abollada", "minecraft:item/bucket", rot=[0, 0, 25], escala=[0.8, 0.8, 0.8])
    modelo("lata_llena_abombada", "minecraft:item/pufferfish_bucket")
    modelo("lata_llena_oxidada", "minecraft:item/raw_iron")
    modelo("lata_llena", "minecraft:item/bucket", escala=[0.8, 0.8, 0.8], overrides=[
        {"predicate": {PROP: 1}, "model": "imcraftprof:item/lata_llena_abollada"},
        {"predicate": {PROP: 2}, "model": "imcraftprof:item/lata_llena_abombada"},
        {"predicate": {PROP: 3}, "model": "imcraftprof:item/lata_llena_oxidada"}])
    # frasco lleno: bueno o tapa botada
    modelo("frasco_lleno_botado", "minecraft:item/experience_bottle")
    modelo("frasco_lleno", "minecraft:item/honey_bottle", overrides=[
        {"predicate": {PROP: 2}, "model": "imcraftprof:item/frasco_lleno_botado"}])
    # molde de latas (de momento usa el de placa)
    for tipo in ("barro", "metal"):
        escribir(f"{MOD}/models/item/molde_lata_{tipo}.json", {"parent": f"imcraftprof:item/molde_placa_{tipo}"})

    # 5.8.1: revista y librito de conservas (de momento con la textura de la revista de cocina y del librito de pan)
    for nombre, base in (("revista_conservas", "revista_cocina"), ("diy_conservas", "diy_pan")):
        with open(f"{MOD}/models/item/{base}.json", encoding="utf-8") as f:
            m = json.load(f)
        m["textures"] = {"t": f"imcraftprof:item/{base}", "particle": f"imcraftprof:item/{base}"}
        escribir(f"{MOD}/models/item/{nombre}.json", m)

    # recetas
    escribir(f"{REC}/enlatar.json", {"type": "imcraftprof:enlatar", "category": "misc"})
    escribir(f"{REC}/abrir_lata.json", {"type": "imcraftprof:abrir_lata", "category": "misc"})
    escribir(f"{REC}/frasco.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["N", "G"],
             "key": {"N": {"item": "minecraft:iron_nugget"}, "G": {"tag": "forge:glass"}}, "result": {"item": "imcraftprof:frasco"}})
    escribir(f"{REC}/abrelatas.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": ["N ", "SN"],
             "key": {"N": {"item": "minecraft:iron_nugget"}, "S": {"item": "minecraft:stick"}}, "result": {"item": "imcraftprof:abrelatas"}})
    escribir(f"{REC}/molde_lata_barro.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["C C", "CSC"],
             "key": {"C": {"item": "minecraft:clay_ball"}, "S": {"item": "minecraft:stick"}}, "result": {"item": "imcraftprof:molde_lata_barro"}})
    escribir(f"{REC}/molde_lata_metal.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
             "ingredients": [{"item": "imcraftprof:molde_lata_barro"}] + [{"item": "minecraft:iron_ingot"}] * 4,
             "result": {"item": "imcraftprof:molde_lata_metal"}})

    es = {"item.imcraftprof.frasco": "Frasco de vidrio", "item.imcraftprof.lata_vacia": "Lata vacía",
          "item.imcraftprof.lata_abierta": "Lata abierta", "item.imcraftprof.abrelatas": "Abrelatas",
          "item.imcraftprof.frasco_lleno": "Frasco de comida", "item.imcraftprof.frasco_lleno.de": "Frasco de %s",
          "item.imcraftprof.lata_llena": "Lata de comida", "item.imcraftprof.lata_llena.de": "Lata de %s",
          "item.imcraftprof.molde_lata_barro": "Molde de latas (barro)", "item.imcraftprof.molde_lata_metal": "Molde de latas (metal)",
          "item.imcraftprof.revista_conservas": "Revista: Conservas caseras", "item.imcraftprof.diy_conservas": "Hágalo usted mismo: Conservas"}
    en = {"item.imcraftprof.frasco": "Glass jar", "item.imcraftprof.lata_vacia": "Empty can",
          "item.imcraftprof.lata_abierta": "Opened can", "item.imcraftprof.abrelatas": "Can opener",
          "item.imcraftprof.frasco_lleno": "Jar of food", "item.imcraftprof.frasco_lleno.de": "Jar of %s",
          "item.imcraftprof.lata_llena": "Can of food", "item.imcraftprof.lata_llena.de": "Can of %s",
          "item.imcraftprof.molde_lata_barro": "Can mold (clay)", "item.imcraftprof.molde_lata_metal": "Can mold (metal)",
          "item.imcraftprof.revista_conservas": "Magazine: Home canning", "item.imcraftprof.diy_conservas": "Do it yourself: Canning"}
    for archivo, nuevos in (("es_mx.json", es), ("es_es.json", es), ("en_us.json", en)):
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

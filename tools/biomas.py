"""Paquete de biomas limitados: nevado (taiga nevada, llanura nevada), templado (planicie, girasoles, bosque, abedules)
y caliente (desierto, sabana). Ríos y biomas de cuevas se quedan. Los demás se cambian por el más parecido según la
temperatura y la humedad de cada punto de la lista de climas de Minecraft 1.20.1.

Fuente: tools/ref/vanilla_overworld_dimension.json (misode/mcmeta, 1.20.1-data).
Uso:  python3 tools/biomas.py  -> src/main/resources/biomas/
Además escribe el paquete "sin mar" (src/main/resources/sin_mar/): continentalidad recorrida para que no haya océano.
"""
import collections
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "src", "main", "resources")

KEEP = {"plains", "sunflower_plains", "forest", "birch_forest", "snowy_taiga", "snowy_plains", "desert", "savanna",
        "river", "frozen_river", "dripstone_caves", "lush_caves", "deep_dark"}
NAMED = {"old_growth_birch_forest": "birch_forest", "taiga": "snowy_taiga", "old_growth_pine_taiga": "snowy_taiga",
         "old_growth_spruce_taiga": "snowy_taiga", "ice_spikes": "snowy_plains", "snowy_beach": "snowy_plains",
         "grove": "snowy_taiga", "snowy_slopes": "snowy_plains", "frozen_peaks": "snowy_plains", "jagged_peaks": "snowy_plains",
         "flower_forest": "forest", "dark_forest": "forest", "cherry_grove": "birch_forest", "meadow": "plains",
         "badlands": "desert", "eroded_badlands": "desert", "wooded_badlands": "savanna", "savanna_plateau": "savanna",
         "windswept_savanna": "savanna"}


def mid(v):
    return (v[0] + v[1]) / 2 if isinstance(v, list) else v


def by_climate(p):
    t, h = mid(p["temperature"]), mid(p["humidity"])
    if t < -0.15:
        return "snowy_plains" if h < 0 else "snowy_taiga"
    if t >= 0.55:
        return "desert" if h < 0.1 else "savanna"
    if h < -0.1:
        return "plains"
    return "forest" if h < 0.3 else "birch_forest"


def write(path, obj, compact=False):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        if compact:
            json.dump(obj, f, separators=(",", ":"))
        else:
            json.dump(obj, f, indent=1, ensure_ascii=False)


def main():
    d = json.load(open(os.path.join(HERE, "ref", "vanilla_overworld_dimension.json")))
    out = collections.Counter()
    for e in d["generator"]["biome_source"]["biomes"]:
        name = e["biome"].split(":")[1]
        if name not in KEEP:
            name = NAMED.get(name) or by_climate(e["parameters"])
        e["biome"] = "minecraft:" + name
        out[name] += 1
    base = os.path.join(RES, "biomas")
    write(os.path.join(base, "pack.mcmeta"), {"pack": {"pack_format": 15, "description": "ImCraft: biomas limitados"}})
    write(os.path.join(base, "data", "minecraft", "dimension", "overworld.json"), d, compact=True)
    print("biomas:", dict(out))

    # sin mar: la continentalidad nunca baja al rango del océano (< -0.19) ni de la costa (< -0.11)
    sm = os.path.join(RES, "sin_mar")
    write(os.path.join(sm, "pack.mcmeta"), {"pack": {"pack_format": 15, "description": "ImCraft: sin mar"}})
    noise = {"type": "minecraft:shifted_noise", "noise": "minecraft:continentalness", "shift_x": "minecraft:shift_x",
             "shift_y": 0.0, "shift_z": "minecraft:shift_z", "xz_scale": 0.25, "y_scale": 0.0}
    cont = {"type": "minecraft:flat_cache", "argument": {
        "type": "minecraft:clamp", "min": -0.05, "max": 1.0,
        "input": {"type": "minecraft:add", "argument1": 0.3, "argument2": {"type": "minecraft:mul", "argument1": 0.6, "argument2": noise}}}}
    write(os.path.join(sm, "data", "minecraft", "worldgen", "density_function", "overworld", "continents.json"), cont)


if __name__ == "__main__":
    main()

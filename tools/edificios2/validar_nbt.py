import json, glob, collections, sys
from redeco import load, nm
def check(paths):
    prob = collections.Counter()
    cache = {}
    for path in paths:
        S = load(path)
        for st in set(S["blocks"].values()):
            bid = nm(st)
            if bid.startswith("minecraft:"): continue
            if bid not in cache:
                ns, n = bid.split(":")
                f = glob.glob(f"/home/claude/jars/*/assets/{ns}/blockstates/{n}.json")
                cache[bid] = json.load(open(f[0])) if f else None
            d = cache[bid]
            if d is None:
                prob[f"NO EXISTE {bid}"] += 1; continue
            if "variants" not in d: continue
            allowed = collections.defaultdict(set)
            for k in d["variants"]:
                for kv in k.split(","):
                    if "=" in kv: a, b = kv.split("="); allowed[a].add(b)
            pr = dict(kv.split("=") for kv in st[st.index("[") + 1:-1].split(",")) if "[" in st else {}
            for a, b in pr.items():
                if a in allowed and b not in allowed[a]:
                    prob[f"{bid}: {a}={b}"] += 1
    return prob
if __name__ == "__main__":
    print(dict(check(sys.argv[1:])) or "ninguno")

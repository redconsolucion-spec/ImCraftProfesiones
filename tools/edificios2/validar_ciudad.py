import json, glob, collections, runpy, io, contextlib
with contextlib.redirect_stdout(io.StringIO()):
    ns = runpy.run_path('generar_ciudad.py')
blocks = ns['blocks']
def bsfile(bid):
    n,name = bid.split(':'); f = glob.glob(f'../jars/*/assets/{n}/blockstates/{name}.json'); return f[0] if f else None
problems=collections.Counter()
for st in set(blocks.values()):
    bid = st.split('[')[0]
    if bid.startswith('minecraft:'): continue
    f = bsfile(bid)
    if not f: problems[f'NO EXISTE {bid}']+=1; continue
    props = dict(kv.split('=') for kv in st[st.find('[')+1:-1].split(',')) if '[' in st else {}
    d = json.load(open(f))
    if 'variants' in d:
        allowed=collections.defaultdict(set)
        for k in d['variants']:
            for kv in k.split(','):
                if '=' in kv: a,b=kv.split('='); allowed[a].add(b)
        for a,b in props.items():
            if a in allowed and b not in allowed[a]: problems[f'{bid}: {a}={b}']+=1
print("Problemas:", dict(problems) or "ninguno")
print(ns['stats'], len(ns['ents']))

import sys
from redeco import load, nm
from exterior import outside, is_air, is_door, is_glass
from collections import Counter
CAT="/home/claude/jars/x_imc333/data/imcraftprof/structures/catalogo/"
def info(n):
    S=load(CAT+n+".nbt"); b=S['blocks']; W,H,L=S['size']
    O=outside(b,S['size'])
    # interior = air not outside, above ground
    inner=[p for p in [(x,y,z) for x in range(W) for y in range(1,H) for z in range(L)] if p not in O and is_air(b.get(p,'minecraft:air'))]
    ys=Counter(p[1] for p in inner)
    # floor levels: y where interior air cell has solid below
    lv=Counter(y for (x,y,z) in inner if not is_air(b.get((x,y-1,z),'minecraft:air')) and (x,y-1,z) not in O)
    levels=[y for y,c in sorted(lv.items()) if c>=12]
    xs=[p[0] for p in inner]; zs=[p[2] for p in inner]
    doors=sorted(set((x,y,z) for (x,y,z),v in b.items() if is_door(v) and 'half=lower' in v))
    st=sum(1 for v in b.values() if nm(v).endswith('_stairs') and (False))
    ext_doors=[d for d in doors if any(((d[0]+dx,d[1],d[2]+dz) in O) for dx,dz in((1,0),(-1,0),(0,1),(0,-1)))]
    return dict(size=(W,H,L), levels=levels, bbox=(min(xs),max(xs),min(zs),max(zs)) if xs else None, n_inner=len(inner), ext_doors=ext_doors, doors=len(doors))
for n in sys.argv[1:]:
    try: print(n, info(n))
    except Exception as e: print(n,'ERR',e)

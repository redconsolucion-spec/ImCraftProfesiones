import sys
from redeco import load, nm
from exterior import outside, is_air, is_door, is_glass
CAT="/home/claude/jars/x_imc333/data/imcraftprof/structures/catalogo/"
def ch(b,p,O):
    v=b.get(p,'minecraft:air'); n=nm(v)
    if is_air(v): return ' ' if p in O else '.'
    if is_door(v): return 'D'
    if is_glass(v): return 'g'
    if n.endswith('_stairs'): return 'S'
    if 'slab' in n: return '_'
    if (any((p[0]+dx,p[1],p[2]+dz) in O for dx,dz in((1,0),(-1,0),(0,1),(0,-1)))): return '#'
    return 'm'   # interior (muro interior/mueble)
n=sys.argv[1]; ys=[int(v) for v in sys.argv[2].split(',')]
S=load(CAT+n+".nbt"); b=S['blocks']; W,H,L=S['size']; O=outside(b,S['size'])
for y in ys:
    print(f"-- {n} y={y}")
    for z in range(L): print('   '+''.join(ch(b,(x,y,z),O) for x in range(W)))

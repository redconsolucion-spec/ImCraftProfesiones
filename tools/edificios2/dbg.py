import sys
from redeco import load, nm
from caminar import walk
from exterior import is_air, is_door, is_glass
import casa_auto
n=sys.argv[1]; ys=[int(v) for v in sys.argv[2].split(',')]
c,f=casa_auto.hacer(n,'out_casas',verbose=False)
starts=[(inn[0],p[1],inn[1]) for p,inn in c.sh.ext_doors]
seen=set()
for s in starts: seen|=walk(c.b,s)
print('fallas',f,'escaleras',{k:(v['a'],v['t'],v['arr'],v['e']) for k,v in c.stairs.items()})
for y in ys:
    print('-- y',y)
    for z in range(c.sh.L):
        row=''
        for x in range(c.sh.W):
            v=c.b.get((x,y,z),'minecraft:air'); n_=nm(v)
            if (x,y,z) in seen: ch='o'
            elif is_air(v): ch=' ' if (x,y,z) in c.sh.OUT else '.'
            elif is_door(v): ch='D'
            elif is_glass(v): ch='g'
            elif n_.endswith('_stairs'): ch='S'
            elif 'bed' in n_: ch='b'
            elif n_.split(':')[1] in ('white_concrete','smooth_sandstone','smooth_quartz','white_terracotta','calcite','mud_bricks','light_gray_concrete') : ch='#'
            else: ch='m' if (x,y,z) not in c.sh.shell else 'X'
            row+=ch
        print('  '+row)

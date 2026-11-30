import sys
from redeco import nm
from caminar import walk
from exterior import is_air, is_door, is_glass
import comercio
n=sys.argv[1]; ys=[int(v) for v in sys.argv[2].split(',')]
c,f=comercio.hacer(n,'out_com',verbose=False)
starts=[(inn[0],p[1],inn[1]) for p,inn in c.sh.ext_doors]
seen=set()
for s in starts: seen|=walk(c.b,s)
print('fallas',len(f),'starts',starts,'esc',{k:(v['a'],v['t'],v['arr'],v['e']) for k,v in c.stairs.items()})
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
            elif (x,y,z) in c.sh.shell: ch='X'
            elif n_==c.wall: ch='#'
            else: ch='m'
            row+=ch
        print('  '+row)

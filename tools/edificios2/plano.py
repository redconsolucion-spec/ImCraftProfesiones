import sys,matplotlib; matplotlib.use("Agg"); import matplotlib.pyplot as plt
from nbtio import load_nbt
name=sys.argv[1]; S=load_nbt(f'/home/claude/jars/x_imc333/data/imcraftprof/structures/catalogo/{name}.nbt')
W,H,L=S['size']; B=S['blocks']
SOLID=('planks','bricks','concrete','terracotta','stone','glass','log','wood','quartz','wool','andesite','deepslate','block','tiles','sandstone','plaster','concreto','muro','pared','ladrillo','adobe')
# niveles de piso: y donde hay mucho bloque sólido y aire encima
levels=[]
for y in range(H-2):
    fl=sum(1 for x in range(W) for z in range(L) if B.get((x,y,z),'minecraft:air')!='minecraft:air' and B.get((x,y+1,z),'minecraft:air') in ('minecraft:air','minecraft:cave_air'))
    if fl> W*L*0.25: levels.append(y)
levels=[int(v)-1 for v in sys.argv[2].split(',')] if len(sys.argv)>2 else levels
fig,axs=plt.subplots(1,len(levels),figsize=(6.5*len(levels),7))
if len(levels)==1: axs=[axs]
for ax,y in zip(axs,levels):
    ax.set_xlim(-.5,W-.5); ax.set_ylim(L-.5,-.5); ax.set_aspect('equal'); ax.set_title(f'{name} y={y+1}')
    for x in range(W):
        for z in range(L):
            b=B.get((x,y+1,z),'minecraft:air'); b2=B.get((x,y+2,z),'minecraft:air')
            n=b.split('[')[0].split(':')[1]; ns=b.split(':')[0]
            if n=='air':
                ax.add_patch(plt.Rectangle((x-.5,z-.5),1,1,color='#eee' if B.get((x,y,z),'minecraft:air')!='minecraft:air' else '#fcc'));continue
            solid=ns=='minecraft' and any(s in n for s in SOLID) and 'stairs' not in n and 'slab' not in n and 'pane' not in n
            ax.add_patch(plt.Rectangle((x-.5,z-.5),1,1,color='#777' if solid else ('#fc9' if ns!='minecraft' else '#9cf')))
            if not solid: ax.text(x,z,n.replace('_',' ')[:12],ha='center',va='center',fontsize=4.2,rotation=30)
    ax.set_xticks(range(0,W,2)); ax.set_yticks(range(0,L,2)); ax.grid(alpha=.2)
plt.tight_layout(); plt.savefig(f'plano_{name}.png',dpi=70)
print(levels)

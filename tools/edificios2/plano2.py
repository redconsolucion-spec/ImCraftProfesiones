import sys,matplotlib; matplotlib.use("Agg"); import matplotlib.pyplot as plt
from redeco import load, nm, AIR
SOLID=('planks','bricks','concrete','terracotta','stone','log','wood','quartz','wool','andesite','deepslate','tiles','sandstone','mud','calcite','tuff','diorite','granite','basalt','blackstone','prismarine','copper','block')
COL={'bed':'#9cf','couch':'#c9f','sofa':'#c9f','table':'#fd8','chair':'#fd8','kitchen':'#8d8','stove':'#8d8','fridge':'#8d8','freezer':'#8d8','sink':'#8d8',
     'toilet':'#8ee','basin':'#8ee','bath':'#8ee','cupboard':'#d96','drawer':'#d96','nightstand':'#d96','desk':'#fb6','bookshelf':'#a85','carpet':'#f9c',
     'potted':'#6c6','pot':'#6c6','television':'#555','lamp':'#ff6','barrel':'#b84','chest':'#b84','anaquel':'#bbb','glass':'#cef','door':'#963'}
def color(n):
    for k,v in COL.items():
        if k in n: return v
    return '#fc9'
def draw(ax,S,y,title):
    W,H,L=S['size']; Bk=S['blocks']
    ax.set_xlim(-.5,W-.5); ax.set_ylim(L-.5,-.5); ax.set_aspect('equal'); ax.set_title(title,fontsize=9)
    for x in range(W):
        for z in range(L):
            b=Bk.get((x,y,z),AIR); n=nm(b).split(':')[1]; ns=nm(b).split(':')[0]
            if n in ('air','cave_air'):
                fl=Bk.get((x,y-1,z),AIR)!=AIR
                ax.add_patch(plt.Rectangle((x-.5,z-.5),1,1,color='#f2f2f2' if fl else '#fdd')); continue
            solid=ns=='minecraft' and any(s in n for s in SOLID) and not any(k in n for k in ('stairs','slab','carpet','bookshelf','pane'))
            if solid: ax.add_patch(plt.Rectangle((x-.5,z-.5),1,1,color='#666')); continue
            ax.add_patch(plt.Rectangle((x-.5,z-.5),1,1,color=color(n)))
            ax.text(x,z,n.replace('_',' ')[:11],ha='center',va='center',fontsize=3.6,rotation=30)
name=sys.argv[1]; ys=[int(v) for v in sys.argv[2].split(',')]
A=load(f'/home/claude/jars/x_imc333/data/imcraftprof/structures/catalogo/{name}.nbt'); Bn=load(f'out/{name}.nbt')
fig,axs=plt.subplots(2,len(ys),figsize=(5.2*len(ys),10.5),squeeze=False)
for i,y in enumerate(ys):
    draw(axs[0][i],A,y,f'{name} ANTES y={y}'); draw(axs[1][i],Bn,y,f'{name} DESPUÉS y={y}')
plt.tight_layout(); plt.savefig(f'antes_despues_{name}.png',dpi=75)

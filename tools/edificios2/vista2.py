import sys,matplotlib; matplotlib.use("Agg"); import matplotlib.pyplot as plt
from matplotlib.patches import Patch
from redeco import load, nm, AIR, rooms
SOLID=('planks','bricks','concrete','terracotta','stone','log','wood','quartz','wool','andesite','deepslate','tiles','sandstone','mud','calcite','tuff','diorite','granite','basalt','blackstone','prismarine','copper','_block')
CAT=[('cama','fancy_bed','#7fb3ff'),('cama','_bed','#7fb3ff'),('sofá','couch','#c08cff'),('sofá','sofa','#c08cff'),('tele','television','#444'),
     ('mesa','_table','#ffd166'),('silla','chair','#ffe39a'),('cocina','kitchen','#6fcf6f'),('estufa','stove','#3fa83f'),('refri','fridge','#3fa83f'),('refri','freezer','#3fa83f'),
     ('micro','microwave','#6fcf6f'),('campana','range_hood','#6fcf6f'),('baño','toilet','#5fd7d7'),('baño','basin','#5fd7d7'),('baño','_bath','#5fd7d7'),
     ('ropero','cupboard','#c47a45'),('cajonera','drawer','#d89060'),('buró','nightstand','#d89060'),('mesita','side_table','#e0a070'),('escritorio','desk','#ffb347'),
     ('librero','bookshelf','#9b6b3d'),('tapete','carpet','#ff9ec4'),('planta','potted','#57b857'),('planta','_pot','#57b857'),('lámpara','lamp','#fff06a'),
     ('luz','illuminant','#fff06a'),('luz','ceiling_light','#fff06a'),('vela','candle','#fff06a'),('barril/cofre','barrel','#a0703a'),('barril/cofre','chest','#a0703a'),
     ('anaquel','anaquel','#bdbdbd'),('caja','caja','#bdbdbd'),('puerta','_door','#7a4a1f'),('escalera','_stairs','#999'),('vidrio','glass','#cfefff')]
def cat(n):
    for lab,k,c in CAT:
        if k in n: return lab,c
    return n.split(':')[-1][:8],'#f6c48f'
def draw(ax,S,y,title):
    W,H,L=S['size']; Bk=S['blocks']
    ax.set_xlim(-.5,W-.5); ax.set_ylim(L-.5,-.5); ax.set_aspect('equal'); ax.set_title(title,fontsize=11); ax.set_xticks([]); ax.set_yticks([])
    for x in range(W):
        for z in range(L):
            b=Bk.get((x,y,z),AIR); up=Bk.get((x,y+1,z),AIR); n=nm(b)
            if n in (AIR,'minecraft:cave_air'):
                if nm(up) not in (AIR,'minecraft:cave_air') and not any(s in nm(up) for s in SOLID):
                    n=nm(up)
                else:
                    ax.add_patch(plt.Rectangle((x-.5,z-.5),1,1,color='#f4f4f4' if Bk.get((x,y-1,z),AIR)!=AIR else '#e8f4e0')); continue
            s=n.split(':')[1]
            if n.startswith('minecraft:') and any(k in s for k in SOLID) and not any(k in s for k in ('stairs','slab','carpet','bookshelf','pane')):
                ax.add_patch(plt.Rectangle((x-.5,z-.5),1,1,color='#555')); continue
            lab,c=cat(n)
            ax.add_patch(plt.Rectangle((x-.5,z-.5),1,1,color=c,ec='white',lw=.4))
            ax.text(x,z,lab,ha='center',va='center',fontsize=4.6)
name=sys.argv[1]; OUTD=sys.argv[3] if len(sys.argv)>3 else 'out'
A=load(f'/home/claude/jars/x_imc333/data/imcraftprof/structures/catalogo/{name}.nbt'); Bn=load(f'{OUTD}/{name}.nbt')
ys=[int(v) for v in sys.argv[2].split(',')] if len(sys.argv)>2 and ',' in sys.argv[2] else sorted({R['y'] for R in rooms(Bn)})[:int(sys.argv[2]) if len(sys.argv)>2 else 3]
fig,axs=plt.subplots(2,len(ys),figsize=(5.6*len(ys),11.5),squeeze=False)
for i,y in enumerate(ys):
    draw(axs[0][i],A,y,f'ANTES — y={y}'); draw(axs[1][i],Bn,y,f'DESPUÉS — y={y}')
seen={}
for lab,k,c in CAT: seen.setdefault(lab,c)
fig.legend(handles=[Patch(color=c,label=l) for l,c in seen.items()],loc='lower center',ncol=9,fontsize=8)
fig.suptitle(name,fontsize=14)
plt.tight_layout(rect=(0,.05,1,.97)); plt.savefig(f'{OUTD}/vista_{name}.png',dpi=70)

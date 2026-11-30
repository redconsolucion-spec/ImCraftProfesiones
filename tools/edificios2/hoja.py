import sys, matplotlib; matplotlib.use("Agg"); import matplotlib.pyplot as plt
from plib import draw
from redeco import load
from casa_auto import Shell
names=sys.argv[2:]; out=sys.argv[1]; import os; D=os.environ.get('D','out_casas')
items=[]; SH={}
for n in names:
    sh=Shell(n); SH[n]=sh; S=load(f'{D}/{n}.nbt')
    for y in sh.levels[:int(os.environ.get('MAXL','99'))]: items.append((n,y,S))
cols=4; rows=(len(items)+cols-1)//cols
fig,axs=plt.subplots(rows,cols,figsize=(5*cols,5*rows),squeeze=False)
for k,(n,y,S) in enumerate(items):
    ax=axs[k//cols][k%cols]; draw(ax,S,y,f'{n} y={y}')
    sh=SH[n]
    for (x,yy,z) in sh.OUT:
        if yy==y and S['blocks'].get((x,y,z),'minecraft:air').endswith('air'):
            ax.add_patch(plt.Rectangle((x-.5,z-.5),1,1,color='#cfe8c0'))
for k in range(len(items),rows*cols): axs[k//cols][k%cols].axis('off')
plt.tight_layout(); plt.savefig(out,dpi=55)

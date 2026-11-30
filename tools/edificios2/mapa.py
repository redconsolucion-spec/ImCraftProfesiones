import runpy,io,contextlib,hashlib,math,matplotlib; matplotlib.use("Agg"); import matplotlib.pyplot as plt, numpy as np
with contextlib.redirect_stdout(io.StringIO()): ns=runpy.run_path('generar_ciudad.py')
Bk=ns['blocks']
C={'gray_concrete':(.33,.35,.38),'black_concrete':(.1,.1,.12),'white_concrete':(.95,.95,.95),'smooth_stone':(.72,.72,.72),
'polished_andesite':(.6,.6,.6),'grass':(.42,.62,.3),'leaves':(.2,.45,.15),'water':(.25,.45,.85),'dirt_path':(.6,.5,.3),'sand':(.9,.85,.6),
'bricks':(.6,.3,.25),'log':(.4,.3,.2),'planks':(.55,.4,.25),'quartz':(.92,.9,.88),'concrete':(.75,.75,.75),'terracotta':(.6,.4,.3),
'deepslate':(.25,.25,.28),'stone':(.5,.5,.5),'glass':(.6,.75,.85),'slab':(.68,.68,.68),'copper':(.32,.64,.52),'prismarine':(.2,.35,.3)}
cache={}
def col(b):
    if b in cache: return cache[b]
    if 'texture_variant=ohae' in b: return (.95,.95,.95)
    if 'linie_yellow' in b: return (.95,.75,.1)
    if 'texture_variant=straight' in b: return (.8,.8,.8)
    if ':asphalt' in b: return (.17,.16,.15)
    if ':sidewalk' in b: return (.7,.7,.68)
    if 'trafficlight' in b: return (1,.85,0)
    if 'street_light' in b: return (.3,.3,.3)
    n=b.split('[')[0].split(':')[-1]; best=None
    for k,v in C.items():
        if k in n and (best is None or len(k)>len(best[0])): best=(k,v)
    if not best:
        h=hashlib.md5(n.encode()).digest(); v=(h[0]/600+.35,h[1]/600+.35,h[2]/600+.35)
    else: v=best[1]
    cache[b]=v; return v
X,Z=ns['XMAX']+1,ns['ZMAX']+1
top=np.full((Z,X),-99); img=np.zeros((Z,X,3))
for (x,y,z),b in Bk.items():
    if 0<=x<X and 0<=z<Z and y>top[z,x] and not b.endswith(':air'):
        top[z,x]=y; img[z,x]=col(b)
shade=np.clip(0.75+top/120,0.6,1.3)[...,None]
img=np.clip(img*shade,0,1)
fig,ax=plt.subplots(figsize=(22,18))
ax.imshow(img,interpolation='nearest')
cc={'funcional':'lime','reparable':'orange','inservible':'red'}
for e in ns['ents']:
    x,_,z=e['Pos']; h=float(e['Health']); st='funcional' if h>=100 and 'EngineStack' in e and 'WheelStack' in e and float(e['CurrentFuel'])>0 else ('inservible' if h<5 else 'reparable')
    ax.plot(x,z,'s',ms=4,color=cc[st],mec='k',mew=.4)
names={'H':'','CENTRO':'CENTRO','URBANA':'CASAS URBANAS','PARQUE_FUENTE':'PARQUE (fuente)','PARQUE_LAGO':'PARQUE (lago)','PARQUE_LAGO2':'PARQUE (lago)','ESTAC':'ESTACIONAMIENTO','MANSION':'CASA MODERNA'}
for r,row in enumerate(ns['GRID']):
    for c,k in enumerate(row):
        cx,cz=ns['cell_origin'](c,r)
        if names[k]: ax.text(cx+36,cz+36,names[k],ha='center',va='center',fontsize=9,color='w',weight='bold',bbox=dict(fc='k',alpha=.5))
for (name,side,c,r) in ns['legend']:
    cx,cz=ns['cell_origin'](c,r)
    p={'S':(cx+50,cz+66),'N':(cx+22,cz+6),'E':(cx+66,cz+22),'W':(cx+6,cz+50),'todas':(cx+36,cz+46)}[side]
    ax.text(*p,name.replace('_',' '),ha='center',va='center',fontsize=5.5,color='k',bbox=dict(fc='w',alpha=.7,lw=0,pad=.5))
ax.set_title('Mini ciudad — vista de arriba (cuadros: autos  verde=funcional, naranja=reparable, rojo=inservible)')
ax.set_xticks(range(0,X,44)); ax.set_yticks(range(0,Z,44))
plt.tight_layout(); plt.savefig('/home/claude/out/mini_ciudad_mapa.png',dpi=70)

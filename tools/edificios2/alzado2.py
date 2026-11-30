import sys
from PIL import Image
from redeco import load
import alzado
out=sys.argv[1]; ims=[]
for p in sys.argv[2:]:
    S=load(p); S['size']=tuple(int(v) for v in S['f']['size']); ims.append(alzado.elev(S,"N"))
W=sum(i.width+12 for i in ims); H=max(i.height for i in ims)
o=Image.new("RGB",(W,H),(255,255,255)); x=0
for i in ims: o.paste(i,(x,H-i.height)); x+=i.width+12
o.save(out); print(o.size)

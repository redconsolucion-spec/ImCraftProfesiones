import sys, casa_auto, collections
from redeco import STEP, nm
target=sys.argv[2]
orig=casa_auto.Casa.furnish
def fur(self,y,cells,prog,doors,stairs,height,label):
    got=orig(self,y,cells,prog,doors,stairs,height,label)
    if target=='*' or (label.startswith(target) and not got):
        R=dict(y=y,cells=set(cells),doors=set(doors),stairs=set(stairs),names=collections.Counter(),height=height)
        F=casa_auto.Cuarto(self.S,R,self.rng,self.style(),self)
        xs=[c[0] for c in cells]; zs=[c[1] for c in cells]
        print(label,len(cells),'h',height,'doors',doors)
        for z in range(min(zs)-1,max(zs)+2):
            row=''
            for x in range(min(xs)-1,max(xs)+2):
                b=self.get(x,y,z); b1=self.get(x,y+1,z)
                if (x,z) in cells: row+= 'r' if (x,z) in F.reserved else ('u' if (x,z) in F.used else '.')
                elif 'door' in b: row+='D'
                elif 'glass' in b1 or 'pane' in b1: row+='g'
                elif b.endswith('air'): row+=' '
                else: row+='#'
            print('   '+row)
    return got
casa_auto.Casa.furnish=fur
casa_auto.hacer(sys.argv[1],'out_casas',verbose=False)

"""Modelos realistas de las piezas y kits de energía (cajas en px 0-16, frente al norte; cilindros con 4 barras y rotación 45°). Vista: python3 tools/energia_piezas3d.py vista salida.html"""
import os, sys, json
import math
def B(a,b,c,rot=None): return {'a':list(a),'b':list(b),'c':'#%02x%02x%02x'%c,**({'r':rot} if rot else {})}
def cyl(axis,c,r,t0,t1,col):
    a=0.924*r; s=0.765*r; out=[]
    m=(t0+t1)/2
    for ang in (0,45):
        for (hu,hv) in ((a,s/2),(s/2,a)):
            if axis=='z':
                x,y=c; box=([x-hu,y-hv,t0],[x+hu,y+hv,t1]); org=[x,y,m]
            elif axis=='x':
                y,z=c; box=([t0,y-hu,z-hv],[t1,y+hu,z+hv]); org=[m,y,z]
            else:
                x,z=c; box=([x-hu,t0,z-hv],[x+hu,t1,z+hv]); org=[x,m,z]
            if ang==0 and (hu,hv)==(s/2,a) : pass
            out.append(B(*box,col,[axis,ang,org] if ang else None))
    return out
ACERO=(150,154,160);ACERO_O=(96,100,106);NEGRO=(30,32,36);GRIS=(70,74,80);ROJO=(200,40,36);VERDE=(60,200,80);AMAR=(230,190,40);LATON=(200,160,70);AZUL=(40,70,130);AZUL2=(60,100,170);PLATA=(205,208,214);BLANCO=(226,226,220)

def bateria():
    p=[]
    p+= [B((1,1,4),(15,9,12),(44,46,52)), B((0.6,1,3.6),(15.4,2.2,12.4),(30,32,36)), B((1,9,4),(15,9.8,12),(58,60,66)), B((1,9.8,7),(15,10.4,9),(50,52,58))]
    for x in (3.0,7.2,11.4):
        for z in (5.0,9.2): p.append(B((x,9.8,z),(x+1.8,10.5,z+1.8),(96,98,104)))
    # bornes
    p+= [B((2,9.8,4.3),(4.4,10.8,6.7),(176,178,184)), B((2.5,10.8,4.8),(3.9,12.2,6.2),(176,178,184)), B((1.9,11.0,4.2),(4.5,11.7,6.8),ROJO)]
    p+= [B((11.8,9.8,4.5),(13.8,10.8,6.5),(176,178,184)), B((12.3,10.8,4.9),(13.3,12.0,5.9),(176,178,184)), B((11.7,11.0,4.4),(13.9,11.6,6.6),NEGRO)]
    # etiqueta al frente (norte)
    p+= [B((3.5,3,3.8),(12.5,8,4),BLANCO), B((3.5,5.2,3.6),(12.5,6.4,4),ROJO), B((7,3.4,3.5),(9,4.8,4),AMAR), B((4.5,6.8,3.6),(11.5,7.2,4),(40,40,44))]
    # asas de los costados
    for x0,x1 in ((0,1),(15,16)):
        p+= [B((x0,6.8,5.5),(x1,7.5,10.5),NEGRO),B((x0,4,5.5),(x1,4.7,10.5),NEGRO),B((x0,4,5.5),(x1,7.5,6.2),NEGRO),B((x0,4,9.8),(x1,7.5,10.5),NEGRO)]
    return p

def alternador():
    p=[]; cx,cy=8,7.5
    p+=cyl('z',(cx,cy),5.2,6,12,ACERO)
    p+=cyl('z',(cx,cy),4.9,4.9,6,(126,130,136))
    for k in range(8):
        a=k*math.pi/4; x=cx+4.6*math.cos(a); y=cy+4.6*math.sin(a)
        p.append(B((x-0.6,y-0.6,5.0),(x+0.6,y+0.6,6.2),(34,36,40)))
    p+=cyl('z',(cx,cy),0.9,3.3,5,(120,124,130))
    p+=cyl('z',(cx,cy),2.8,2.6,3.2,ACERO_O)+cyl('z',(cx,cy),2.1,3.2,4.4,(60,62,68))+cyl('z',(cx,cy),2.8,4.4,5.0,ACERO_O)
    p+=cyl('z',(cx,cy),1.1,2.0,2.6,(80,84,90))
    p+=cyl('z',(cx,cy),3.9,12,13.6,(70,74,80))
    p+=[B((6,12.3,6.5),(10,13.4,11.5),ACERO),B((7.5,13.4,8.3),(8.5,13.5,9.7),NEGRO),B((6,1.0,6.5),(10,2.2,10.5),ACERO),B((7.5,2.2,8),(8.5,2.3,9),NEGRO)]
    p+=[B((10.4,9.2,12),(11.6,10.4,15),(190,120,50)),B((10.2,9.0,14.4),(11.8,10.6,15.2),ROJO),B((4.6,9.5,13),(6.6,11,14.6),NEGRO)]
    return p

def celda():
    p=[]
    p+=[B((2.8,0,2),(13.2,1,14),AZUL),B((2,0,2.8),(14,1,13.2),AZUL)]
    for z in (3.2,5.0,6.8,8.6,10.4,12.2): p.append(B((2.2,1,z),(13.8,1.12,z+0.5),AZUL2))
    for x in (4.4,7.7,11.0): p.append(B((x,1.1,2),(x+0.7,1.3,14),PLATA))
    p+=[B((4.4,0.5,0.8),(5.1,0.9,2),PLATA),B((7.7,0.5,0.8),(8.4,0.9,2),PLATA),B((11,0.5,0.8),(11.7,0.9,2),PLATA)]
    p+=[B((4.4,0.5,14),(5.1,0.9,15.2),PLATA),B((7.7,0.5,14),(8.4,0.9,15.2),PLATA),B((11,0.5,14),(11.7,0.9,15.2),PLATA)]
    return p

def regulador():
    p=[]
    p+=[B((2,1,4),(14,13,10),(78,82,90)),B((0.6,2,5),(2,3.2,9),(60,62,68)),B((14,2,5),(15.4,3.2,9),(60,62,68))]
    p+=[B((3,2,3.7),(13,12,4),(52,56,62)),B((4.2,8,3.4),(11.8,11.2,3.8),(18,24,20))]
    for x in (5,7.4,9.8): p+= [B((x,8.8,3.3),(x+1.6,9.0,3.5),(90,230,120)),B((x,10.2,3.3),(x+1.6,10.4,3.5),(90,230,120)),B((x,9.4,3.3),(x+0.25,10.2,3.5),(90,230,120)),B((x+1.35,8.8,3.3),(x+1.6,10.2,3.5),(90,230,120))]
    for i,c in enumerate(((60,220,90),AMAR,ROJO)): p.append(B((4.6+i*2.2,6.0,3.3),(5.6+i*2.2,7.0,3.7),c))
    p.append(B((11.0,5.9,3.3),(12.4,7.1,3.8),(30,32,36)))
    for i in range(6): p+= [B((3.4+i*1.5,2.2,3.2),(4.6+i*1.5,4.6,3.7),LATON),B((3.9+i*1.5,3.8,3.1),(4.1+i*1.5,4.5,3.3),NEGRO)]
    for i in range(6): p.append(B((3.2+i*1.5,13,4.6),(3.9+i*1.5,15,9.4),(130,134,140)))
    return p

def inversor():
    p=[]
    p+=[B((1,1,3),(15,9,13),(160,164,170))]
    for i in range(7): p.append(B((1.4+i*2.0,9,3),(2.4+i*2.0,10.4,13),(140,144,150)))
    p+=[B((2,2,2.6),(14,8,3),(40,42,46))]
    for x in (3.0,6.6):
        p+= [B((x,3,2.3),(x+3,6.4,2.7),(24,24,26)),B((x+0.7,5,2.2),(x+1.0,5.8,2.4),(200,200,200)),B((x+2.0,5,2.2),(x+2.3,5.8,2.4),(200,200,200)),B((x+1.2,3.4,2.2),(x+1.8,4.0,2.4),(200,200,200))]
    p+=[B((10.6,6.4,2.2),(11.6,7.4,2.7),VERDE),B((10.4,3.2,2.2),(12.2,5.4,2.8),ROJO),B((12.6,3.2,2.2),(13.6,5.4,2.6),(30,30,34))]
    p+=[B((1,1,3),(15,1.6,13),(110,114,120)),B((0.4,1,4),(1,3,5.2),ROJO),B((15,1,4),(15.6,3,5.2),NEGRO)]
    return p

def maletin(color, interior):
    p=[]
    GR=(60,64,72)
    p+=[B((1,1,3),(15,2.5,13),GR),B((1,2.5,3),(2,6.2,13),GR),B((14,2.5,3),(15,6.2,13),GR),B((2,2.5,3),(14,6.2,4),GR),B((2,2.5,12),(14,6.2,13),GR),B((2,2.5,4),(14,4.6,12),(28,30,34))]
    p+=[B((1,3.4,2.8),(15,4.4,3),color)]
    for x in (4,10.6): p+=[B((x,4.8,2.6),(x+1.4,6.4,3),PLATA),B((x+0.4,5.2,2.4),(x+1.0,5.8,2.6),(120,124,130))]
    p+=[B((1,6.2,12.4),(15,14,13.4),GR),B((1.8,6.8,12.2),(14.2,13.2,12.4),(40,42,48)),B((3,10,12.0),(13,12.4,12.2),color)]
    p+=[B((0.8,1,2.8),(1.6,6.4,3.4),(90,94,100)),B((14.4,1,2.8),(15.2,6.4,3.4),(90,94,100)),B((0.8,1,12.6),(1.6,13.4,13.6),(90,94,100)),B((14.4,1,12.6),(15.2,13.4,13.6),(90,94,100))]
    return p+interior

def panelplate(x0,z0,x1,z1,y):
    p=[B((x0,y,z0),(x1,y+0.6,z1),AZUL)]
    for i in range(1,4): xx=x0+(x1-x0)*i/4; p.append(B((xx-0.1,y+0.6,z0),(xx+0.1,y+0.7,z1),PLATA))
    zz=(z0+z1)/2; p.append(B((x0,y+0.6,zz-0.1),(x1,y+0.7,zz+0.1),PLATA))
    return p
def kit_panel():
    i=panelplate(2.5,5,8.5,11,4.6)+panelplate(3,5.5,9,11.5,5.4)
    i+=[B((10,4.6,5),(13,6.6,8),(30,70,160)),B((10.6,6.6,5.6),(12.4,7,7.4),NEGRO)]
    i+=cyl('y',(11.5,9.8),1.6,4.6,5.8,ROJO)+cyl('y',(11.5,9.8),0.7,5.8,6.0,NEGRO)
    return maletin((230,150,40),i)
def kit_molino():
    i=cyl('x',(5.6,7.6),1.6,3,11,GRIS)+cyl('x',(5.6,7.6),0.5,11,13.2,ACERO)
    i+=[B((3,4.6,9.6),(6,4.9,11.8),(190,100,50),['y',22.5,[4.5,4.6,10.7]]),B((6.5,4.6,9.4),(9.5,4.9,11.6),(166,104,60),['y',-22.5,[8,4.6,10.5]]),B((10,4.6,9.2),(13,4.9,11.4),(190,100,50),['y',22.5,[11.5,4.6,10.3]])]
    i+=[B((9.5,4.6,5),(13,6,7),(30,30,34)),B((10.3,6,5.6),(12.2,6.5,6.4),VERDE)]
    return maletin((60,160,200),i)
def kit_pedal():
    i=cyl('z',(5.6,6.9),2.6,6.4,7.6,ACERO)+cyl('z',(5.6,6.9),0.8,5.8,8.2,ACERO_O)
    i+=[B((5.2,4.6,6.9),(6.0,4.9,10.4),ACERO_O),B((7.6,4.6,9.5),(11.6,5.2,11.6),NEGRO),B((8.2,5.2,9.7),(11,5.5,11.4),(80,84,90))]
    i+=[B((9.4,4.6,4.8),(13,6.8,7.2),(44,46,52)),B((9.8,6.8,5.2),(11,7.4,6.4),(176,178,184)),B((11.6,6.8,5.2),(12.6,7.4,6.2),ROJO)]
    return maletin((70,170,80),i)
def kit_baterias():
    def bat(x0):
        return [B((x0,4.6,5),(x0+3.8,7.6,8.8),(44,46,52)),B((x0+0.6,7.6,5.5),(x0+1.4,8.4,6.3),(176,178,184)),B((x0+2.4,7.6,5.5),(x0+3.2,8.4,6.3),(176,178,184)),B((x0+0.5,8.0,5.4),(x0+1.5,8.4,6.4),ROJO),B((x0+0.4,5.4,4.8),(x0+3.4,6.6,5.0),BLANCO)]
    i=bat(2.4)+bat(6.4)
    i+=[B((10.4,4.6,5),(13.4,6.4,11),(160,164,170)),B((10.7,6.4,5.2),(13.1,6.9,10.8),(40,42,46)),B((11.2,6.9,5.4),(11.8,7.3,6),VERDE)]
    i+=[B((2.4,4.6,9.4),(10,5.2,11.4),NEGRO)]
    return maletin((200,50,46),i)

MODELOS=[('Batería de auto',bateria),('Alternador',alternador),('Celda solar',celda),('Regulador de carga',regulador),('Inversor',inversor),
         ('Kit panel solar',kit_panel),('Kit molino',kit_molino),('Kit generador de pedal',kit_pedal),('Kit banco de baterías',kit_baterias)]


PLANTILLA = r'''<!DOCTYPE html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Piezas y kits de energía en 3D (realistas)</title>
<style>html,body{margin:0;height:100%;background:#e6eaee;font-family:system-ui,sans-serif;color:#1d2125;overflow:hidden}
#ui{position:absolute;top:0;left:0;right:0;padding:10px 12px;display:flex;flex-wrap:wrap;gap:10px;align-items:center;z-index:2}
h1{font-size:16px;margin:0 6px 0 0}select,button{font-size:15px;padding:7px 9px;border-radius:6px;border:1px solid #9aa3ab;background:#fff}
label{font-size:14px;display:flex;align-items:center;gap:6px;background:#ffffffaa;padding:5px 8px;border-radius:6px}canvas{display:block}</style></head><body>
<div id="ui"><h1>Energía: piezas y kits</h1><select id="sel"></select><button id="vi">Vista de inventario</button><label><input type="checkbox" id="giro"> Girar</label></div>
<script src="https://cdn.jsdelivr.net/npm/three@0.147.0/build/three.min.js"></script>
<script src="https://cdn.jsdelivr.net/npm/three@0.147.0/examples/js/controls/OrbitControls.js"></script>
<script>
const D=/*DATOS*/;
const sel=document.getElementById('sel');D.forEach((d,i)=>{const o=document.createElement('option');o.value=i;o.textContent=d.t;sel.appendChild(o)});
const R=new THREE.WebGLRenderer({antialias:true});R.setPixelRatio(devicePixelRatio);R.setSize(innerWidth,innerHeight);R.setClearColor(0xe6eaee);document.body.appendChild(R.domElement);
const esc=new THREE.Scene(),cam=new THREE.PerspectiveCamera(32,innerWidth/innerHeight,0.1,500);
const ctl=new THREE.OrbitControls(cam,R.domElement);ctl.enableDamping=true;ctl.autoRotateSpeed=2.4;
esc.add(new THREE.AmbientLight(0xffffff,0.6));const L1=new THREE.DirectionalLight(0xffffff,0.8);L1.position.set(-20,30,-26);esc.add(L1);
const L2=new THREE.DirectionalLight(0xffffff,0.35);L2.position.set(26,10,18);esc.add(L2);
let grupo=null;const mats={};
function mat(c){return mats[c]||(mats[c]=new THREE.MeshLambertMaterial({color:c}))}
function construir(i){if(grupo){esc.remove(grupo);grupo.traverse(o=>{if(o.geometry)o.geometry.dispose()})}
grupo=new THREE.Group();
D[i].p.forEach(e=>{const w=e.b[0]-e.a[0],h=e.b[1]-e.a[1],d=e.b[2]-e.a[2];const m=new THREE.Mesh(new THREE.BoxGeometry(w,h,d),mat(e.c));
const cx=(e.a[0]+e.b[0])/2-8,cy=(e.a[1]+e.b[1])/2-8,cz=(e.a[2]+e.b[2])/2-8;
if(e.r){const g=new THREE.Group();g.position.set(e.r[2][0]-8,e.r[2][1]-8,e.r[2][2]-8);m.position.set(cx-g.position.x,cy-g.position.y,cz-g.position.z);g.rotation[e.r[0]]=e.r[1]*Math.PI/180;g.add(m);grupo.add(g)}
else{m.position.set(cx,cy,cz);grupo.add(m)}
const ed=new THREE.LineSegments(new THREE.EdgesGeometry(m.geometry),new THREE.LineBasicMaterial({color:0x000000,transparent:true,opacity:0.18}));m.add(ed)});
esc.add(grupo);inv()}
function inv(){cam.position.set(-24,22,-34);ctl.target.set(0,-1,0);ctl.update()}
sel.onchange=()=>construir(+sel.value);document.getElementById('vi').onclick=inv;
document.getElementById('giro').onchange=e=>ctl.autoRotate=e.target.checked;
addEventListener('resize',()=>{R.setSize(innerWidth,innerHeight);cam.aspect=innerWidth/innerHeight;cam.updateProjectionMatrix()});
(function a(){requestAnimationFrame(a);ctl.update();R.render(esc,cam)})();construir(0);
window.__ir=i=>{sel.value=i;construir(i)};
</script></body></html>'''


def vista(salida):
    datos = [{'t': t, 'p': f()} for t, f in MODELOS]
    open(salida, 'w', encoding='utf-8').write(PLANTILLA.replace('/*DATOS*/', json.dumps(datos, separators=(',', ':'))))
    print(salida, len(datos))


if __name__ == '__main__':
    vista(sys.argv[2] if len(sys.argv) > 2 else 'energia_piezas3d.html')

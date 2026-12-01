"""Vista 3D interactiva (three.js) de libros, revistas, libritos DIY y VHS con sus texturas.
Uso: python3 tools/iconos/vista3d.py salida.html"""
import os, sys, json, base64, io
AQUI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, AQUI)
import modelos3d

NOMBRES = {}
for l in open(os.path.join(AQUI, '..', 'categorias.txt')).read().split('\n'):
    if l: NOMBRES['diy_' + l.split('|')[0]] = 'Hágalo usted mismo: ' + l.split('|')[1]
TEMAS = {'huerto': 'Huerto y abono', 'carbon': 'Carbón y fuego', 'carpinteria': 'Carpintería', 'costura': 'Costura', 'pesca_caza': 'Pesca y caza',
         'cocina': 'Cocina', 'cocina_elaborada': 'Cocina elaborada', 'albanileria': 'Albañilería', 'herreria': 'Herrería',
         'herreria_avanzada': 'Herrería avanzada', 'mecanica': 'Mecánica', 'quimica': 'Química casera', 'electronica': 'Electrónica',
         'medicina': 'Medicina', 'explosivos': 'Explosivos', 'armas': 'Armas'}
HAB = {'combate': 'Combate', 'punteria': 'Puntería', 'mineria': 'Minería', 'tala': 'Tala', 'agricultura': 'Agricultura', 'pesca': 'Pesca',
       'cocina': 'Cocina', 'primeros_auxilios': 'Primeros auxilios', 'atletismo': 'Atletismo', 'costura': 'Costura', 'herreria': 'Herrería',
       'mecanica': 'Mecánica', 'carpinteria': 'Carpintería', 'albanileria': 'Albañilería', 'electronica': 'Electrónica', 'quimica': 'Química'}
R = {1: 'I', 2: 'II', 3: 'III', 4: 'IV', 5: 'V'}
import re
REV = dict(re.findall(r'new Magazine\("([a-z_0-9]+)", "([^"]+)"', open(os.path.join(AQUI, '..', '..', 'src', 'main', 'java', 'com', 'imcraft',
                                                                                     'profesiones', 'data', 'Magazines.java')).read()))


def nombre(k):
    if k in NOMBRES: return NOMBRES[k]
    if k.startswith('vhs_'): return 'Video VHS: ' + TEMAS[k[4:]]
    if k.startswith('revista_'): return 'Revista: ' + REV.get(k[8:], k[8:])
    if k.startswith('libro_'):
        h, v = k[6:].rsplit('_', 1)
        return f'Libro: {HAB[h]} Vol. {R[int(v)]}'
    return k


def grupo(k):
    return {'libro': 'Libros de habilidad', 'revista': 'Revistas', 'vhs': 'Videos VHS', 'diy': 'Libritos DIY'}[k.split('_')[0]]


HTML = r'''<!DOCTYPE html>
<html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Libros, revistas, libritos y VHS en 3D</title>
<style>
 html,body{margin:0;height:100%;background:#e6eaee;font-family:system-ui,sans-serif;color:#1d2125;overflow:hidden}
 #ui{position:absolute;top:0;left:0;right:0;padding:10px 12px;display:flex;flex-wrap:wrap;gap:8px;align-items:center;z-index:2}
 h1{font-size:16px;margin:0 6px 0 0}
 select{font-size:15px;padding:7px 8px;border-radius:6px;border:1px solid #9aa3ab;background:#fff;max-width:70vw}
 button{border:1px solid #9aa3ab;background:#fff;border-radius:6px;padding:6px 10px;font-size:13px;cursor:pointer;min-height:34px}
 button.on{background:#2d3a45;color:#fff;border-color:#2d3a45}
 #info{position:absolute;left:12px;bottom:34px;background:rgba(255,255,255,.92);border-radius:8px;padding:8px 12px;font-size:15px;font-weight:600}
 #ayuda{position:absolute;bottom:10px;left:12px;font-size:12px;color:#55606a}
 #icono{position:absolute;right:14px;bottom:34px;background:#8b8b8b;border:3px solid #555;border-radius:4px;padding:6px;image-rendering:pixelated}
 #icono img{width:96px;height:96px;image-rendering:pixelated;display:block}
 canvas{display:block}
</style></head><body>
<div id="ui"><h1>Conocimiento</h1>
 <select id="grp"></select>
 <button id="ant" aria-label="Anterior">◀</button><select id="sel"></select><button id="sig" aria-label="Siguiente">▶</button>
 <button id="todos">Ver todos juntos</button>
 <button id="giro" class="on">Girar solo</button></div>
<div id="info"></div>
<div id="icono" title="Textura"><img id="img" alt="Textura"></div>
<div id="ayuda">Arrastra para girar · rueda o pellizco para acercar · cada cuadro del piso = 1 bloque</div>
<script src="https://cdn.jsdelivr.net/npm/three@0.147.0/build/three.min.js"></script>
<script src="https://cdn.jsdelivr.net/npm/three@0.147.0/examples/js/controls/OrbitControls.js"></script>
<script>
{
const D=/*DATOS*/;
const esc=new THREE.Scene();
const cam=new THREE.PerspectiveCamera(35,innerWidth/innerHeight,0.1,800);
const ren=new THREE.WebGLRenderer({antialias:true});
ren.setPixelRatio(Math.min(devicePixelRatio,2));ren.setSize(innerWidth,innerHeight);ren.setClearColor(0xe6eaee);
document.body.appendChild(ren.domElement);
esc.add(new THREE.HemisphereLight(0xffffff,0x8a8f96,0.75));
const sol=new THREE.DirectionalLight(0xffffff,0.5);sol.position.set(-20,40,40);esc.add(sol);
const grid=new THREE.GridHelper(64,4,0x9aa3ab,0xb9c1c8);esc.add(grid);
const TEX={};
function tex(k){if(!TEX[k]){const t=new THREE.TextureLoader().load('data:image/png;base64,'+D.tex[k]);t.magFilter=THREE.NearestFilter;t.minFilter=THREE.NearestFilter;TEX[k]=t;}return TEX[k];}
// orden de caras de BoxGeometry: +x este, -x oeste, +y arriba, -y abajo, +z sur, -z norte
const ORDEN=['east','west','up','down','south','north'];
function malla(k,els){
  const g=new THREE.Group();const mat=new THREE.MeshLambertMaterial({map:tex(k),alphaTest:0.5});
  for(const e of els){
    const w=e.to[0]-e.from[0],h=e.to[1]-e.from[1],d=e.to[2]-e.from[2];
    const geo=new THREE.BoxGeometry(w,h,d);const uv=geo.attributes.uv;
    ORDEN.forEach((f,i)=>{const fc=e.faces[f];if(!fc)return;const [u1,v1,u2,v2]=fc.uv;
      for(let j=0;j<4;j++){const a=uv.getX(i*4+j),b=uv.getY(i*4+j);
        uv.setXY(i*4+j,(u1+a*(u2-u1))/16,1-(v1+(1-b)*(v2-v1))/16);}});
    uv.needsUpdate=true;
    const m=new THREE.Mesh(geo,mat);m.position.set(e.from[0]+w/2,e.from[1]+h/2,e.from[2]+d/2);g.add(m);
  }
  return g;
}
let obj=null;
const grp=document.getElementById('grp'),sel=document.getElementById('sel');
const grupos=[...new Set(D.items.map(x=>x.g))];
grupos.forEach(x=>{const o=document.createElement('option');o.value=x;o.textContent=x;grp.appendChild(o);});
let lista=[],actual=0;
function llenar(){lista=D.items.filter(x=>x.g===grp.value);sel.innerHTML='';lista.forEach((x,i)=>{const o=document.createElement('option');o.value=i;o.textContent=x.n;sel.appendChild(o);});}
function poner(i){actual=i;sel.value=i;if(obj)esc.remove(obj);const x=lista[i];
  obj=malla(x.k,x.e);obj.position.set(-8,0,-8);obj.scale.set(1,1,1);esc.add(obj);
  document.getElementById('info').textContent=x.n;document.getElementById('img').src='data:image/png;base64,'+D.tex[x.k];
  ctl.target.set(0,8,0);}
function todos(){if(obj)esc.remove(obj);obj=new THREE.Group();const cols=Math.ceil(Math.sqrt(lista.length));
  lista.forEach((x,i)=>{const m=malla(x.k,x.e);m.position.set((i%cols)*18-cols*9,0,Math.floor(i/cols)*18-cols*9);obj.add(m);});
  esc.add(obj);document.getElementById('info').textContent=grp.value+' ('+lista.length+')';ctl.target.set(0,8,0);
  cam.position.set(cols*16,cols*14,cols*22);}
grp.onchange=()=>{llenar();poner(0);};sel.onchange=()=>poner(+sel.value);
document.getElementById('ant').onclick=()=>poner((actual+lista.length-1)%lista.length);
document.getElementById('sig').onclick=()=>poner((actual+1)%lista.length);
document.getElementById('todos').onclick=todos;
addEventListener('keydown',e=>{if(e.key==='ArrowLeft')document.getElementById('ant').click();if(e.key==='ArrowRight')document.getElementById('sig').click();});
cam.position.set(14,16,30);
const ctl=new THREE.OrbitControls(cam,ren.domElement);ctl.target.set(0,8,0);ctl.enableDamping=true;ctl.autoRotate=true;ctl.autoRotateSpeed=1.5;ctl.minDistance=8;ctl.maxDistance=300;
const giro=document.getElementById('giro');giro.onclick=()=>{ctl.autoRotate=!ctl.autoRotate;giro.classList.toggle('on',ctl.autoRotate);};
addEventListener('resize',()=>{cam.aspect=innerWidth/innerHeight;cam.updateProjectionMatrix();ren.setSize(innerWidth,innerHeight);});
llenar();poner(0);
(function loop(){requestAnimationFrame(loop);ctl.update();ren.render(esc,cam);})();
}
</script></body></html>'''

if __name__ == '__main__':
    todo = modelos3d.todos()
    texs, items = {}, []
    orden = sorted(todo, key=lambda k: (['libro', 'revista', 'vhs', 'diy'].index(k.split('_')[0]), k))
    for k in orden:
        tex, els = todo[k]
        b = io.BytesIO(); tex.save(b, 'PNG'); texs[k] = base64.b64encode(b.getvalue()).decode()
        items.append({'k': k, 'n': nombre(k), 'g': grupo(k), 'e': els})
    html = HTML.replace('/*DATOS*/', json.dumps({'tex': texs, 'items': items}, ensure_ascii=False, separators=(',', ':')))
    open(sys.argv[1], 'w', encoding='utf-8').write(html)
    print(len(items), len(html) // 1024, 'KB')

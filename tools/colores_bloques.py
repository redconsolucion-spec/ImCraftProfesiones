DYE={'white':(233,236,236),'light_gray':(142,142,134),'gray':(62,68,71),'black':(20,21,25),'brown':(114,71,40),'red':(160,39,34),
 'orange':(240,118,19),'yellow':(248,197,39),'lime':(112,185,25),'green':(84,109,27),'cyan':(21,137,145),'light_blue':(58,175,217),
 'blue':(53,57,157),'purple':(121,42,172),'magenta':(189,68,179),'pink':(237,141,172)}
TERRA={'white':(209,178,161),'red':(143,61,46),'orange':(161,83,37),'brown':(77,51,35),'cyan':(86,91,91),'light_blue':(113,108,137),
 'magenta':(149,88,108),'':(152,94,67),'yellow':(186,133,35),'gray':(57,42,35),'light_gray':(135,106,97),'green':(76,83,42),'black':(37,22,16)}
BASE=[('water',(52,95,218)),('lily_pad',(40,120,40)),('leaves',(60,120,45)),('azalea',(80,130,50)),('grass_block',(110,160,70)),('moss',(90,130,50)),
 ('tall_grass',(100,150,60)),('grass',(110,160,70)),('dirt_path',(150,125,75)),('coarse_dirt',(119,85,59)),('dirt',(134,96,67)),('farmland',(110,75,50)),
 ('wheat',(200,180,80)),('potatoes',(90,140,50)),('carrots',(90,140,50)),('beetroots',(90,140,50)),('hay',(180,150,40)),
 ('sand',(219,207,163)),('gravel',(131,127,126)),('teja',(170,80,50)),('lamina_oxidada',(140,80,45)),('lamina_roja',(150,40,40)),
 ('lamina_azul',(50,70,140)),('lamina_verde',(50,110,60)),('lamina_galvanizada',(170,175,180)),('malla',(150,150,150)),
 ('deepslate',(70,70,75)),('blackstone',(40,36,42)),('andesite',(132,134,133)),('granite',(154,106,89)),('diorite',(188,188,188)),
 ('mud_brick',(137,103,79)),('nether_brick',(60,20,25)),('brick',(150,74,58)),('stone_brick',(122,121,122)),('smooth_stone',(160,160,160)),
 ('cobble',(110,110,110)),('red_sandstone',(181,97,31)),('sandstone',(216,203,155)),('quartz',(235,229,222)),('calcite',(223,224,220)),
 ('copper',(82,162,132)),('iron',(200,200,200)),('gold',(246,208,61)),('glass',(190,220,230)),('lantern',(230,180,80)),('sea_lantern',(220,230,220)),
 ('spruce',(114,84,48)),('dark_oak',(66,43,20)),('oak',(162,130,78)),('birch',(192,175,121)),('jungle',(160,115,80)),('acacia',(168,90,50)),
 ('mangrove',(117,54,48)),('cherry',(226,178,172)),('crimson',(101,48,70)),('warped',(43,104,99)),('bamboo',(190,170,80)),
 ('stone',(125,125,125)),('chain',(60,60,70)),('bars',(110,110,110))]
FLOWERS=('poppy','dandelion','tulip','daisy','cornflower','allium','bluet','rose','peony','lilac','petals','torchflower','potted','berry')
def color(n):
    b=n.split(':')[-1]
    for c in sorted(DYE,key=len,reverse=True):
        if b.startswith(c+'_'):
            rest=b[len(c)+1:]
            if 'terracotta' in rest: return TERRA.get(c,TERRA[''])
            if 'glass' in rest: return tuple(int(v*.6+255*.4) for v in DYE[c])
            if any(k in rest for k in ('concrete','wool','carpet','bed','shulker','candle','banner')): return DYE[c]
    if b=='terracotta': return TERRA['']
    if any(f in b for f in FLOWERS): return (120,165,70)
    for k,v in BASE:
        if k in b: return v
    return (150,140,130)

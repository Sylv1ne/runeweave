# Текстуры в духе ванильных: 16x16, короткие палитры, свет сверху слева, тёмный цветной контур.
# Выполняется из gen_resources.py (пользуется A, write, struct, zlib, os).
import random

def png(path, rows):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw=b''.join(b'\x00'+b''.join(bytes(p) for p in r) for r in rows)
    def chunk(t,d): return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d))
    open(path,'wb').write(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',len(rows[0]),len(rows),8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw,9))+chunk(b'IEND',b''))

def rgb(h): return (int(h[0:2],16),int(h[2:4],16),int(h[4:6],16),255)
CLEAR=(0,0,0,0)
PAL={k:rgb(v) for k,v in {
 # аметист
 '1':'fbdcff','2':'cfa0f3','3':'a678f1','4':'7a5bb5','5':'54398a','6':'2f1c52',
 # эфир
 'a':'e4ffff','b':'9ff0f5','c':'57cbe0','d':'2f8fb0','e':'1c5673','f':'0e2f45',
 # золото
 'G':'ffffb5','H':'fdf55f','I':'e9b115','J':'b26411','K':'5e2a05',
 # железо
 'V':'ffffff','W':'d8d8d8','X':'a8a8a8','Y':'6e6e6e','Z':'353535',
 # дерево
 'm':'896727','n':'684e1e','o':'493615','p':'281e0b',
 # пергамент
 't':'fff6d5','u':'ecd9a3','v':'c8aa6e','w':'93733f','x':'574122',
 # камень и красный
 'q':'a6a6a6','r':'8c8c8c','s':'737373','k':'4f4f4f','R':'e0434f','S':'8f1f2d'}.items()}

def art(text, pal=PAL):
    rows=text.split()
    assert len(rows)==16 and all(len(r)==16 for r in rows),(len(rows),[len(r) for r in rows],text)
    return [[CLEAR if ch=='.' else pal[ch] for ch in r] for r in rows]
def item(name, text, pal=PAL): png(f'{A}/textures/item/{name}.png', art(text,pal))

# ---------- предметы: по правилам ванили ----------
# Предметы лежат по диагонали или в 3/4, свет сверху слева; контур сверху слева мягче (1),
# снизу справа темнее (0). У каждого материала своя рампа из 6 тонов: 0..5.
RAMPS={
 'am':'2e1a4a 4f3a80 6f55a8 8d6acc b38ef3 f3d9ff','ae':'12404f 1f6a7a 3a9db0 63c9d3 a6eef0 eaffff',
 'au':'5e2a05 a85a0c d68a12 eab82a fbe24e fffbc0','wd':'281e0b 3d2f12 54401a 6b5020 896727 a07c35',
 'pa':'6b5a3a 9a8660 c4b288 e0d3ac f2ead0 ffffff','st':'2f2f2f 4a4a4a 6a6a6a 8a8a8a a8a8a8 c6c6c6',
 'bl':'1b1f3f 2e356b 3f4a8f 5563ad 7583c8 9aa8e0','pu':'24123a 40225e 5a3282 74459f 9260bd b68ada',
 'rd':'3f0a12 6e1520 9a2230 c23440 e25a5a ff9a8a'}
def draw(name, rows, *ramps):
    """Цифры - первая рампа, a..f - вторая, A..F - третья."""
    pal={}
    for letters,ramp in zip(('012345','abcdef','ABCDEF'),ramps):
        for ch,h in zip(letters,RAMPS[ramp].split()): pal[ch]=rgb(h)
    assert len(rows)==16 and all(len(r)==16 for r in rows),(name,[len(r) for r in rows])
    png(f'{A}/textures/item/{name}.png',[[CLEAR if ch=='.' else pal[ch] for ch in r] for r in rows])
def grid(text): return text.split()

draw('aether_crystal',grid('''
................ ..........111... .........15541.. ........154431..
.......1544320.. ......15443220.. .....15433220... ....15433220....
...14433220..... ..1443d220...... ..14dcb20....... ..1dcbb0........
..1cbba0........ ...0000......... ................ ................'''),'ae','am')

draw('amethyst_dust',grid('''
................ ................ ................ .......11.......
......1541...... .....143431..... ....14534321.... ....134243410...
...14342534320.. ..1453432424320. ..1342534342320. .14324243253210.
.12232423232210. ..001222222100.. ....00000000.... ................'''),'am')

draw('aether_thread',grid('''
................ .........1111... ........15..430. .......14....30.
.......13...430. ....11113.430... ...154444430.... ..14...1443.....
..13..1431.30... ..132431....30.. ...0330.....30.. ....00.....430..
.......111430... ......15430..... ......000....... ................'''),'ae')

draw('rune_cloth',grid('''
................ ................ ......1111...... ...1114554111...
..155444444431.. ..144443344320.. ...1443ee4320... ...143effe320...
...1433ee3320... ..143333333220.. ..133322233220.. ..022200022210..
...000...000.... ................ ................ ................'''),'pu','ae')

draw('rune_ink',grid('''
................ ................ ..........11.... .........1dc0...
.........1c0.... ........1320.... ......113320.... ....11443320....
...1454333320... ..14543332220... ..15433322210... ..14333222110...
..13322221100... ...022111100.... ....000000...... ................'''),'am','pa')

draw('aether_ingot',grid('''
................ ................ ................ ................
..........1111.. .......11155541. ....111555444430 .115554444443320
.144444444333210 .13333333322210. .1222222222110.. .012222111100...
..0000000000.... ................ ................ ................'''),'ae')

draw('aether_core',grid('''
................ ................ ......1111...... ....11dddc11....
...1de5443ddb... ...1e544332cb... ..1d54433221cb.. ..dbcccddcccba..
..cdeeeeeeeedb.. ..1b33221100ba.. ...b32211000a... ...abb1100bba...
....aabbbbaa.... ......aaaa...... ................ ................'''),'ae','au')

draw('amethyst_amulet',grid('''
................ ....bbbbbbb..... ...b.......bb... ..b..........b..
..b..........b.. ..b..........b.. ...b........b... ...ba......ab...
....bb....bb.... ......bbbb...... .....bef1ba..... .....e1541a.....
.....d1432a..... ......c221...... .......aa....... ................'''),'am','au')

draw('thrift_ring',grid('''
................ ................ ................ .........111....
........15431... .......ce4320... .....ccfe3210... ....cfeddc00....
...cfd....cb.... ...ed......ba... ...ec......ba... ...dc.....cba...
...bcc...cbaa... ....abccbbaa.... .....aaaaaa..... ................'''),'am','au')

draw('stylus',grid('''
................ ............111. ...........15420 ...........14320
..........fe220. .........edcb00. ........edcb.... .......edcb.....
......edcb...... .....edcb....... ....edcb........ ...edcb.........
..edcb.......... .edcb........... .ccb............ ................'''),'ae','wd')

draw('rune_staff',grid('''
................ .........FE..... ........F11.D... .......E1541.D..
.......D15432C.. ........14322C.. ........D321CB.. ........fECCB...
.......fdbBB.... ......fdb....... .....fdb........ ....EDb.........
...fCB.......... ..fdb........... .fdb............ .bb.............'''),'ae','wd','au')

def book(name, cover, gem):
    # книга в три четверти: ромб обложки, под ним торец со страницами
    c=[CLEAR]*0
    img=[[CLEAR]*16 for _ in range(16)]
    cov=[rgb(h) for h in RAMPS[cover].split()]; pg=[rgb(h) for h in RAMPS['pa'].split()]
    spans=[(8,9),(6,11),(4,13),(2,14),(1,15),(1,14),(1,12),(2,10),(4,8),(6,7)]
    for i,(l,r) in enumerate(spans):
        y=i+1
        for x in range(l,r+1):
            edge = x in(l,r) or i==0 or (i>0 and not spans[i-1][0]<=x<=spans[i-1][1])
            img[y][x]=cov[1] if edge else cov[3 if (x+y)<17 else 2]
    for x in range(1,16):
        col=[y for y in range(16) if img[y][x]!=CLEAR]
        if not col: continue
        b=max(col)
        for k,colr in enumerate([pg[4],pg[2],cov[1],cov[0]]):
            if b+1+k<16 and x<15: img[b+1+k][x]=colr if x>1 else cov[0]
    for y in range(16):
        x=[x for x in range(16) if img[y][x]!=CLEAR]
        if x: img[y][max(x)]=cov[0]
    g=[rgb(h) for h in RAMPS[gem].split()]
    for x,y,k in [(8,4,4),(7,5,4),(8,5,5),(9,5,3),(6,6,3),(7,6,4),(8,6,3),(9,6,2),(10,6,2),(7,7,2),(8,7,2),(9,7,1),(8,8,1)]:
        img[y][x]=g[k]
    for x,y in [(3,6),(4,7),(5,8)]: img[y][x]=cov[4]
    png(f'{A}/textures/item/{name}.png',img)
book('codex','pu','ae')
book('creative_codex','au','rd')

SCROLL=grid('''
................ .........bbb.... ........bedcb... .......1543cba..
......15443ba... .....154de3a.... ....154dcd3..... ...154ed433.....
..154433320..... ..bbb43320...... .bedcb320....... .bdccba0........
.bccbaa......... ..baaa.......... ................ ................''')
draw('rune_scroll',SCROLL,'pa','wd')
draw('ancient_scroll',SCROLL,'am','au')

draw('spell_note',grid('''
................ .......11....... ......1551...... .....155551.....
....15cc55551... ...1555cc55551.. ..15cc55cc55531. .15555cc55c55320
..1555555cc5532. ...14cc555555320 ....1555cc5ee20. .....1455eedfe0.
......1443edde0. .......13320ee0. ........000..... ................'''.replace('e','a').replace('d','b').replace('f','c')),'pa','am')

draw('rune_tablet',grid('''
................ ....111111111... ...15555554430.. ...154444443320.
..154443bb43320. ..1544b4443b3220 ..154b44bb43b220 ..14b443cb33b220
..14b43cb333b220 ..14b444bb33b220 ..1444b3333b2220 ..13333bbb322210
..1222222222111. ...01111111110.. ....000000000... ................'''),'st','am')

# ---------- талисманы: силуэт задаётся маской, объём и контур наносятся по общим правилам ----------
def shade(mask, ramp):
    """Контур: сверху слева мягче, снизу справа темнее; внутри свет идёт сверху слева."""
    tones=[rgb(h) for h in RAMPS[ramp].split()]
    pts={(x,y) for y,r in enumerate(mask) for x,ch in enumerate(r) if ch!='.'}
    if not pts: return {}
    lo=min(x+y for x,y in pts); hi=max(x+y for x,y in pts)
    out={}
    for x,y in pts:
        up=(x-1,y) not in pts or (x,y-1) not in pts
        down=(x+1,y) not in pts or (x,y+1) not in pts
        t=(x+y-lo)/max(1,hi-lo)
        if down: k=0 if t>0.45 else 1
        elif up: k=1
        else: k=5 if t<0.3 else 4 if t<0.45 else 3 if t<0.65 else 2
        out[(x,y)]=tones[k]
    return out
def compose(name, layers, dots=()):
    img=[[CLEAR]*16 for _ in range(16)]
    for mask,ramp in layers:
        assert len(mask)==16 and all(len(r)==16 for r in mask),(name,[len(r) for r in mask])
        for (x,y),c in shade(mask,ramp).items(): img[y][x]=c
    for x,y,ramp,k in dots: img[y][x]=rgb(RAMPS[ramp].split()[k])
    png(f'{A}/textures/item/{name}.png',img)
def mask(rows, top=0):
    rows=['.'*16]*top+[r.center(16,'.') if len(r)<16 else r for r in rows.split()]
    return (rows+['.'*16]*16)[:16]
# колечко для шнурка
LOOP=grid('''
......####...... .....##..##..... .....##..##..... ......####......''')+['.'*16]*12
def dotsmask_(points):
    return [''.join('#' if (x,y) in points else '.' for x in range(16)) for y in range(16)]
def charm(name, body, ramp, detail=()):
    compose('trigger_'+name, [(LOOP,'au'),(body,ramp)], detail)

# падение - перо
charm('fall', grid('''
................ ................ ................ ........#####...
......########.. .....#########.. ....#########... ...#########....
...########..... ..########...... ..#######....... ..######........
..#####......... .###............ .##............. ................'''), 'pa',
    [(x,y,'wd',k) for x,y,k in [(12,4,4),(11,5,4),(10,6,3),(9,7,3),(8,8,3),(7,9,2),(6,10,2),(5,11,2),(4,12,2),(3,13,2)]]
    +[(9,5,'pa',1),(6,8,'pa',1),(10,8,'pa',1),(8,10,'pa',1)])
# боль - щит
charm('hurt', grid('''
................ ................ ................ ..############..
..############.. ..############.. ..############.. ..############..
..############.. ...##########... ...##########... ....########....
.....######..... ......####...... .......##....... ................'''), 'st',
    [(x,y,'rd',k) for x,y,k in [(7,5,4),(8,5,4),(7,6,4),(8,6,3),(5,7,4),(6,7,4),(7,7,4),(8,7,3),(9,7,3),(10,7,2),
        (5,8,3),(6,8,3),(7,8,3),(8,8,2),(9,8,2),(10,8,1),(7,9,3),(8,9,2),(7,10,2),(8,10,1),(7,11,2),(8,11,1)]])
# присед - сапожок
charm('sneak', grid('''
................ ................ ................ ....########....
....########.... ....#######..... .....######..... .....######.....
.....######..... .....#######.... .....#########.. ....###########.
....###########. ....###########. ....###########. ................'''), 'wd',
    [(x,y,'au',3) for x,y in [(6,5),(7,5),(8,5),(9,5),(10,5)]]
    +[(x,13,'wd',1) for x in range(5,14)]+[(8,8,'pa',3),(9,9,'pa',2)])
# огонь - пламя
charm('fire', grid('''
................ ................ ................ .......#........
.......##....... ......###..#.... ..#..####.##.... ..##.########...
..############.. .#############.. .#############.. .#############..
..###########... ...#########.... .....#####...... ................'''), 'au',
    [(x,y,'rd',k) for x,y,k in [(7,8,3),(7,9,4),(8,9,3),(6,10,3),(9,10,2),(6,11,3),(9,11,2),(7,12,2),(8,12,2)]]
    +[(x,y,'au',5) for x,y in [(7,10),(8,10),(7,11),(8,11)]])
# грань - треснувшее сердце
charm('low_health', grid('''
................ ................ ................ ..####....####..
.######..######. .##############. .##############. .##############.
..############.. ...##########... ....########.... .....######.....
......####...... .......##....... ................ ................'''), 'rd',
    [(x,y,'rd',0) for x,y in [(8,5),(7,6),(7,7),(8,8),(9,9),(8,10),(7,11)]]
    +[(3,5,'rd',5),(4,5,'rd',5),(3,6,'rd',5)])
# удар - кинжал остриём вниз
compose('trigger_attack', [(LOOP,'au'),
    (dotsmask_({(x,y) for x in (6,7,8,9) for y in range(8,13)}|{(7,13),(8,13),(7,14),(8,14)}),'ae'),
    (dotsmask_({(x,7) for x in range(3,13)}|{(x,6) for x in range(4,12)}),'au'),
    (dotsmask_({(x,y) for x in (7,8) for y in (4,5)}),'wd')],
    [(7,y,'ae',5) for y in range(8,13)]+[(8,y,'ae',3) for y in range(8,13)])

# талисманы осколков: круглая оправа на цепочке, камень в центре
def disc(cx,cy,r):
    return [''.join('#' if (x-cx)**2+(y-cy)**2<=r*r else '.' for x in range(16)) for y in range(16)]
def dotsmask(points):
    return [''.join('#' if (x,y) in points else '.' for x in range(16)) for y in range(16)]
CHAIN=[(3,0),(4,1),(4,2),(5,3),(12,0),(11,1),(11,2),(10,3)]
def pendant(name, metal, gem, extra=(), empty=False):
    links=[(x,y,'au' if metal=='au' else metal,3 if i%2 else 4) for i,(x,y) in enumerate(CHAIN)]
    layers=[(disc(7.5,9.5,5.6),metal)]
    if extra: layers.insert(0,(dotsmask(set(extra)),metal))
    layers.append((disc(7.5,9.5,3.4),'st' if empty else gem))
    shine=[] if empty else [(6,8,gem,5),(7,7,gem,5)]
    compose(name,layers,links+shine)
pendant('talisman','au','am')
pendant('talisman_2','au','ae',[(1,9),(1,10),(14,9),(14,10),(7,15),(8,15)])
pendant('talisman_3','au','rd',[(1,8),(1,9),(1,10),(1,11),(0,9),(0,10),(14,8),(14,9),(14,10),(14,11),(15,9),(15,10),(7,15),(8,15),(2,5),(13,5),(2,14),(13,14)])
pendant('talisman_4','pu','ae',[(0,9),(1,9),(0,10),(1,10),(14,9),(15,9),(14,10),(15,10),(7,15),(8,15),(2,4),(3,5),(13,4),(12,5),(2,15),(3,14),(13,15),(12,14)])
pendant('unfinished_talisman','au','am',empty=True)

# ---------- мантии: значки в пропорциях ванильной брони ----------
ICONS={'hood':grid('''
................ ................ .......11....... .....115411.....
....15444431.... ...1544443320... ...144eeee320... ...14e0000e20...
...14e0..0e20... ...13e0..0e20... ...120....020... ...00......00...
................ ................ ................ ................'''),
'robe':grid('''
................ .111........111. 15441e....e14420 154444eeee444320
14444443e3333320 0001444e33320000 ...1444e3320.... ...1443e3320....
...1eeefeee0.... ...1443e3320.... ..14443e33320... ..14443e33320...
..1eeeeeeeee0... ..00000000000... ................ ................'''),
'leggings':grid('''
................ ...1111111111... ...1eeeefeeee0.. ...15444443320..
...15443333220.. ...14432003320.. ...14320..1320.. ...14320..1320..
...14320..1320.. ...14320..1320.. ...13320..1220.. ...1eee0..1ee0..
...0000...0000.. ................ ................ ................'''),
'boots':grid('''
................ ................ ................ ................
................ ...1111..1111... ...1ee0..1ee0... ...1540..1540...
...1430..1430... ..15430..15430.. .154430..154430. .144320..144320.
.000000..000000. ................ ................ ................''')}
def fit(rows): return [(r+'.'*16)[:16] for r in rows]
for tier,ramp,trim in [('apprentice','bl','st'),('archmage','pu','au')]:
    for part,rows in ICONS.items():
        draw(f'{tier}_{part}',fit(rows),ramp,trim)

# ---------- мантии: слои на модели (64x32) ----------
SETS={'apprentice':dict(A='7583c8',B='5563ad',C='3f4a8f',D='2e356b',T='a8a8a8',G='63c9d3'),
      'archmage':dict(A='9260bd',B='74459f',C='5a3282',D='40225e',T='eab82a',G='a6eef0')}
def layer(tier, number):
    c={k:rgb(v) for k,v in SETS[tier].items()}
    img=[[CLEAR]*64 for _ in range(32)]
    rnd=random.Random(len(tier)*31+number)
    def put(x,y,k): img[y][x]=c[k]
    def cloth(x0,y0,w,h,base='B'):
        for y in range(h):
            for x in range(w):
                k=base
                if y==0 or x==0: k='A' if base=='B' else 'B'
                elif x==w-1 or y==h-1: k='C'
                elif rnd.random()<0.12: k='C' if x%2 else 'A'
                put(x0+x,y0+y,k)
    def line(x0,y0,w,k='T'):
        for x in range(w): put(x0+x,y0,k)
    if number==1:
        # капюшон: верх, бока и затылок; спереди только обрамление лица
        cloth(8,0,8,8); cloth(0,8,8,8); cloth(16,8,8,8); cloth(24,8,8,8,'C')
        cloth(8,8,8,2); line(8,10,8)
        for y in range(10,16): put(8,y,'T'); put(15,y,'T')
        if tier=='archmage':
            put(11,8,'G'); put(12,8,'G'); put(11,9,'G'); put(12,9,'G')
        # мантия: туловище и рукава
        cloth(20,16,8,4); cloth(28,16,8,4,'C')
        cloth(16,20,4,12); cloth(20,20,8,12); cloth(28,20,4,12); cloth(32,20,8,12)
        for y in range(20,31): put(23,y,'T'); put(24,y,'T')
        for x,y in [(23,23),(24,23),(23,24),(24,24)]: put(x,y,'G')
        line(16,29,24); line(16,31,24,'D')
        for x,y in [(35,23),(36,22),(36,24),(37,23)]: put(x,y,'G')
        cloth(44,16,4,4); cloth(48,16,4,4,'C'); cloth(40,20,16,10)
        line(40,28,16); line(40,29,16,'D')
        # сапоги
        cloth(0,27,16,5,'C'); cloth(8,16,4,4,'C'); line(0,27,16)
    else:
        # пояс и штанины
        cloth(16,27,24,5); line(16,27,24); put(23,27,'G'); put(24,27,'G')
        cloth(4,16,4,4); cloth(0,20,16,9)
        line(0,28,16)
        if tier=='archmage':
            for x in (5,6): put(x,24,'G')
    png(f'{A}/textures/models/armor/{tier}_layer_{number}.png',img)
for tier in SETS:
    layer(tier,1); layer(tier,2)

# ---------- блоки ----------
# Руда и алтарь берут настоящие ванильные камни из игры и кладут поверх прозрачный слой,
# поэтому совпадают с миром и с ресурспаками.
def overlay(name, rows, pal):
    png(f'{A}/textures/block/{name}.png',[[CLEAR if ch=='.' else rgb(pal[ch]) for ch in r] for r in rows])
ORE=grid('''
................ ..344....122.... .34551..13441... ..2321...23310..
....0.....100... ................ ......1344...... .....134551..bb.
.......2332..bef .bcc....10...dec befdb.........a. .cdba.....344...
..a......34551.. .........23321.. ..344.....100... ..121...........''')
ORE=fit(ORE)
pal=dict(zip('012345',RAMPS['ae'].split()))
pal.update(dict(zip('abcdef',['4f3a80','6f55a8','8d6acc','b38ef3','cfa9ff','f3d9ff'])))
overlay('ore_overlay',ORE,pal)
for old in ('crystal_ore','deepslate_crystal_ore'):
    p=f'{A}/textures/block/{old}.png'
    if os.path.exists(p): os.remove(p)

rnd=random.Random(5)
BT=['5d6fa8','6f8fc4','7fb0d4','93cfe0','b8ecf0','f0ffff']
# пятнистый кристалл, как аметистовый блок
low=[[rnd.random() for _ in range(8)] for _ in range(8)]
def val(x,y):
    fx,fy=x/2,y/2; x0,y0=int(fx),int(fy); tx,ty=fx-x0,fy-y0
    g=lambda a,b: low[b%8][a%8]
    return (g(x0,y0)*(1-tx)+g(x0+1,y0)*tx)*(1-ty)+(g(x0,y0+1)*(1-tx)+g(x0+1,y0+1)*tx)*ty+rnd.random()*0.3
vals=sorted(((val(x,y),x,y) for y in range(16) for x in range(16)))
img=[[None]*16 for _ in range(16)]
for i,(_,x,y) in enumerate(vals):
    img[y][x]=rgb(BT[0 if i<24 else 1 if i<80 else 2 if i<160 else 3 if i<222 else 4 if i<250 else 5])
png(A+'/textures/block/crystal_block.png',img)

png(A+'/textures/block/arcane_light.png',[[rgb(RAMPS['ae'].split()[5] if (x+y+f)%8<2 else RAMPS['ae'].split()[4] if (x-y+f)%4<2 else 'cfa9ff') for x in range(16)] for f in range(8) for y in range(16)])
write(A+'/textures/block/arcane_light.png.mcmeta',{"animation":{"frametime":3,"interpolate":True}})

apal=dict(zip('012345',RAMPS['au'].split()))
apal.update(dict(zip('abcdef',RAMPS['am'].split())))
side=['................']*16
side[4]='3454344345434434'; side[5]='1212121212121212'
side[8]='.......ee.......'; side[9]='......efdc......'; side[10]='......dccb......'; side[11]='.......bb.......'
overlay('charger_side_overlay',side,apal)
top=[['.']*16 for _ in range(16)]
for y in range(16):
    for x in range(16):
        r=((x-7.5)**2+(y-7.5)**2)**0.5
        if r<4.6: top[y][x]='a' if r>2.8 else 'b'
        elif r<5.8: top[y][x]='e' if x+y<15 else 'c'
for x,y,k in [(7,6,'f'),(8,6,'e'),(6,7,'e'),(7,7,'f'),(8,7,'d'),(9,7,'d'),(6,8,'e'),(7,8,'d'),(8,8,'d'),(9,8,'c'),(7,9,'c'),(8,9,'c')]: top[y][x]=k
for cx,cy in [(0,0),(13,0),(0,13),(13,13)]:
    for dx,dy,k in [(0,0,'5'),(1,0,'4'),(2,0,'3'),(0,1,'4'),(1,1,'3'),(2,1,'1'),(0,2,'3'),(1,2,'1')]:
        x=cx+(dx if cx==0 else 2-dx); y=cy+(dy if cy==0 else 2-dy); top[y][x]=k
overlay('charger_top_overlay',[''.join(r) for r in top],apal)
for old in ('charger_side','charger_top','charger_bottom'):
    p=f'{A}/textures/block/{old}.png'
    if os.path.exists(p): os.remove(p)

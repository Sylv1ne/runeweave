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

item('aether_crystal','''
................ .........ff..... ........fabf.... .......fabcf....
......fabbcf.... .....fabbccdf... ....fabbccddf... ....fbabcd3df...
....fbbacc33f... ....fbccc324f... ....fccd3244f... .....fcd3245f...
.....fd33456f... ......f34566.... .......f566..... ........66......''')

item('amethyst_dust','''
................ ................ ................ ................
.......2........ .............3.. ...3....21...... .......2314.....
......213342.... ....2.3342434... .....32334453... ...213442344542.
..233244354455.. .5344554455456.. ..5665566566.... ................''')

item('aether_thread','''
................ ................ .....mm......... ......nm........
.....abbbcd..... ....abcbcbcd.... ....cdcdcdcde... ....abcbcbcde...
....cdcdcdcde... ....abcbcbcde... .....cdcdcde.... ......cdddee....
........nm...d.. .........nm..c.. ..........ood... ................''')

item('rune_cloth','''
................ ................ ................ ....666666666... ...62222222236.. ..622222222346.. .6222222223446.. .6666666664546.. .633333333464... .63b333b33464... .6bcb3bcb3446... .63b333b33456... .6444444444566.. .655555555556... ..66666666666... ................''')

item('rune_ink','''
................ ................ ......pppp...... ......pmnp......
.......WY....... .......WY....... .....XX..YY..... ....XV....YY....
...XV555555.Y... ...X35252355Y... ...X55535555Y... ...X56555565Y...
....Y666666Y.... .....YYYYYY..... ................ ................''')

item('aether_ingot','''
................ ................ ................ ................
..........ffff.. .......fffaacf.. ....fffaabbccf.. .fffaabbbbccdf..
.faabbbbcccdd3f. .fcccccccdd334f. .fdcccccd33345f. .fdddd33345ff...
.fe34445fff..... .ffffff......... ................ ................''')

item('aether_core','''
................ ................ .....KKKKKK..... ....KGHHHIIK....
...KGffffffIK... ..KGfbaabcdfJK.. ..KHfaabccdfJK.. ..KHfabcc33fJK..
..KHfbcc332fJK.. ..KIfcd3345fJK.. ..KIfdd3455fJK.. ...KIffffffJK...
....KIJJJJJK.... .....KKKKKK..... ................ ................''')

item('talisman','''
......KKKK...... .....KI..JK..... .....KH..JK..... ......KIJK......
.....KGHHIK..... ....KGH66IIK.... ...KGH6226IIK... ..KGH622346IIK..
..KH62213346IK.. ..KI62333446JK.. ..KIJ633446JJK.. ...KIJ6446JJK...
....KIJ66JJK.... .....KIJJJK..... ......KKKK...... ................''')

item('amethyst_amulet','''
................ ...KK......KK... ..K..K....K..K.. ..K...K..K...K..
...K...KK...K... ....K......K.... .....KK..KK..... ......KHIK......
.....KG66IK..... ....KH6226JK.... ....KI6234JK.... ....KI6345JK....
.....KI66JK..... ......KJJK...... .......KK....... ................''')

item('thrift_ring','''
................ ................ ......6666...... .....621336.....
.....633456..... ....KKK66KKK.... ...KGHKKKKIJK... ..KGIK....KIJK..
..KHK......KJK.. ..KHK......KJK.. ..KIK......KJK.. ..KIJK....KJJK..
...KIJKKKKJJK... ....KJJJJJJK.... .....KKKKKK..... ................''')

item('stylus','''
................ .............ff. ............fabf ...........fabcf
..........fbccf. .........KHccf.. ........KHIJf... .......pmIJK....
......pmnpK..... .....pmnp....... ....p34p........ ...p35p.........
..pmnp.......... .pmnp........... .pop............ ..p.............''')

item('rune_staff','''
.........KK..... ........KHIKff.. ........KIKfabf. .........KfaaccK
..........fbc3fK ..........fc345K .........pKf45JK ........pmnKKKK.
.......pmnp..... ......pmnp...... .....KHIK....... ....pmKK........
...pmnp......... ..pmnp.......... .KHIp........... .KJK............''')

item('rune_tablet','''
................ ...kkkkkkkkkk... ..kqqqqqqqqqrk.. ..kqrrrrrrrrsk..
..kqrr5555rrsk.. ..kqr5rrrr5rsk.. ..kq5rr22rr5sk.. ..kq5r2rr2r5sk..
..kq5r2rr2r5sk.. ..kq5rr22rr5sk.. ..kqr5rrrr5rsk.. ..kqrr5555rrsk..
..kqrrrrrrrrsk.. ..krsssssssssk.. ...kkkkkkkkkk... ................''')

BOOK='''
................ ...xxxxxxxxxx... ..DABBBBBBBBBx.. ..DABgBBBBBgBx..
..DABBBBhBBBBx.. ..DABBBhihBBBx.. ..DABBhijihBBx.. ..DABhij1jihBx..
..DABBhijihBBx.. ..DABBBhihBBBx.. ..DABgBBhBBgBx.. ..DACCCCCCCCCx..
..Dtttttttttux.. ..Duvvvvvvvvvx.. ...xxxxxxxxxx... ................'''
def book(name, cover, light, dark, edge, gem):
    pal=dict(PAL); pal.update({'D':rgb(edge),'A':rgb(light),'B':rgb(cover),'C':rgb(dark),'x':rgb(edge),
        'g':PAL['I'],'h':rgb(gem[0]),'i':rgb(gem[1]),'j':rgb(gem[2])})
    item(name,BOOK,pal)
book('codex','6f4fab','8d6acc','54398a','251540',('2f8fb0','57cbe0','9ff0f5'))
book('creative_codex','c8871a','e9b115','9a5a10','4a2204',('8f1f2d','e0434f','fbdcff'))

SCROLL='''
................ ..xxxxxxxxxxxx.. .xwvvvvvvvvvvwx. .xwwwwwwwwwwwwx.
..xxxxxxxxxxxx.. ...xttttttttux.. ...xt11tt1tuux.. ...xtt1t1t1tux..
...xt1tt1tttux.. ...xtt111t11ux.. ...xttttttttux.. ..xxxxxxxxxxxx..
.xwvvvvvvvvvvwx. .xwwwwwwwwwwwwx. ..xxxxxxxxxxxx.. ................'''
pal=dict(PAL); pal['1']=rgb('54398a'); item('rune_scroll',SCROLL,pal)
pal=dict(PAL); pal.update({'t':rgb('e9d3ff'),'u':rgb('cfa0f3'),'v':PAL['I'],'w':PAL['J'],'x':rgb('2f1c52'),'1':rgb('1c5673')})
item('ancient_scroll',SCROLL,pal)

item('spell_note','''
................ ...xxxxxxxx..... ...xttttttux.... ...xt555ttuux...
...xtttttttuux.. ...xt55555tttx.. ...xttttttttux.. ...xt555t55tux..
...xttttttttux.. ...xt55555ttux.. ...xttttttttux.. ...xt555ttRRux..
...xtttttttRSux. ...xuuuuuuuuvx.. ....xxxxxxxxx... ................''')

# ---------- мантии: значки ----------
ICONS={'hood':'''
................ .......DD....... ......DABD...... .....DAABBD.....
....DAABBBBD.... ...DAABBBBBCD... ..DAABTTTTBBCD.. ..DABTDDDDTBCD..
..DABTD..DTBCD.. ..DABTD..DTCCD.. ..DBBTD..DTCCD.. ..DDDD....DDDD..
................ ................ ................ ................''',
'robe':'''
................ ..DDDD....DDDD.. .DAABTD..DTBBCD. DAABBBTDDTBBBBCD
DABBBBBTTBBBBCCD DABDABBTGBBCDCCD DBCDABBTGBBCDCCD DDDDABBTGBBCDDDD
...DTTTGGTTTD... ...DABBTBBBCD... ...DABBTBBBCD... ..DAABBTBBBCCD..
..DABBBTBBBCCD.. ..DTTTTTTTTTTD.. ..DDDDDDDDDDDD.. ................''',
'leggings':'''
................ ...DDDDDDDDDD... ...DTTTTGTTTTD.. ...DAABBBBBCCD..
...DAABBDBBCCD.. ...DABBD.DBBCD.. ...DABBD.DBBCD.. ...DABBD.DBBCD..
...DABBD.DBBCD.. ...DABBD.DBBCD.. ...DABBD.DBBCD.. ...DBCCD.DBCCD..
...DTTTD.DTTTD.. ...DDDDD.DDDDD.. ................ ................''',
'boots':'''
................ ................ ................ ................
................ ..DDDD....DDDD.. ..DTTD....DTTD.. ..DABD....DABD..
..DABD....DABD.. ..DABD....DABD.. .DAABD....DABCD. DAABBD....DABBCD
DBCCCD....DBCCCD DDDDDD....DDDDDD ................ ................'''}
SETS={'apprentice':dict(A='6d7fd0',B='4a58a8',C='343d7e',D='1a1d43',T='a8a8b8',G='57cbe0'),
      'archmage':dict(A='9062c4',B='68409c',C='482a72',D='210f38',T='e9b115',G='9ff0f5')}
for tier,colors in SETS.items():
    pal={k:rgb(v) for k,v in colors.items()}
    for part,text in ICONS.items():
        item(f'{tier}_{part}',text.replace('...DTTTTGTTTTD..','...DTTTTGTTTTD..'),pal)

# ---------- мантии: слои на модели (64x32) ----------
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
def stone(shades, seed):
    """Камень горизонтальными пятнами, как у ванильного."""
    rnd=random.Random(seed)
    img=[[shades[1]]*16 for _ in range(16)]
    for k,count,maxlen in [(2,16,5),(0,12,4),(3,5,3)]:
        for _ in range(count):
            x,y,n=rnd.randrange(16),rnd.randrange(16),rnd.randrange(2,maxlen+1)
            for i in range(n): img[y][(x+i)%16]=shades[k]
    return [[rgb(h) for h in r] for r in img]
STONE=['8f8f8f','7f7f7f','747474','686868']
DEEP=['646469','505055','46464b','37373c']
def ore(shades, seed):
    img=stone(shades,seed)
    shapes=[(2,2,['.ab','abc','cd.']),(10,1,['ab.','bcd','.d.']),(7,6,['.a.','a3c','.45']),
            (2,10,['ab.','.34','..5']),(10,10,['.ab','a34','c5.']),(13,6,['a','3'])]
    for x0,y0,shape in shapes:
        for dy,row in enumerate(shape):
            for dx,ch in enumerate(row):
                if ch!='.':
                    img[y0+dy][x0+dx]=PAL[ch]
                    # тень под самородком
                    if y0+dy+1<16 and (dy+1>=len(shape) or shape[dy+1][dx]=='.'):
                        img[y0+dy+1][x0+dx]=rgb(shades[3])
    return img
png(A+'/textures/block/crystal_ore.png',ore(STONE,11))
png(A+'/textures/block/deepslate_crystal_ore.png',ore(DEEP,12))

def facets(tones, seed, points):
    """Грани кристаллов: каждая точка - своя грань со светом сверху слева."""
    img=[]
    for y in range(16):
        row=[]
        for x in range(16):
            d=sorted((min(abs(x-px),16-abs(x-px))+min(abs(y-py),16-abs(y-py)),i) for i,(px,py) in enumerate(points))
            i=d[0][1]; px,py=points[i]
            k=1+i%3
            if d[1][0]-d[0][0]<=0: k=4
            elif (x-px)+(y-py)<-1: k=max(0,k-1)
            elif (x-px)+(y-py)>1: k=min(4,k+1)
            row.append(rgb(tones[k]))
        img.append(row)
    return img
PTS=[(2,2),(8,3),(13,1),(4,8),(11,8),(1,13),(8,13),(14,12)]
block=facets(['d6fbff','a6d9f2','8fb0ea','8d7ed0','6a55a8'],1,PTS)
for x,y in [(3,1),(12,6),(7,12)]: block[y][x]=rgb('ffffff')
png(A+'/textures/block/crystal_block.png',block)
mc=A+'/textures/block/crystal_block.png.mcmeta'
if os.path.exists(mc): os.remove(mc)

png(A+'/textures/block/arcane_light.png',[[PAL['a' if (x+y+f)%8<2 else ('b' if (x-y+f)%4<2 else '2')] for x in range(16)] for f in range(8) for y in range(16)])
write(A+'/textures/block/arcane_light.png.mcmeta',{"animation":{"frametime":3,"interpolate":True}})

# зарядный алтарь: глубинный сланец, золотые углы, аметистовый круг
def side():
    img=stone(DEEP,21)
    for x in range(16):
        img[4][x]=PAL['I'] if x%5 else PAL['H']; img[5][x]=PAL['K']
        img[6][x]=rgb('37373c'); img[13][x]=rgb('2b2b30'); img[14][x]=rgb('646469'); img[15][x]=rgb('2b2b30')
    for y,row in enumerate(['..b..','.b3c.','b314c','.c45.','..5..']):
        for x,ch in enumerate(row):
            if ch!='.': img[8+y][5+x+1]=PAL[ch]
    return img
def top():
    img=stone(DEEP,22)
    for y in range(16):
        for x in range(16):
            r=((x-7.5)**2+(y-7.5)**2)**0.5
            if x in(0,15) or y in(0,15): img[y][x]=rgb('2b2b30')
            elif 5.0<=r<6.0: img[y][x]=PAL['3' if (x+y)%3 else '2']
            elif r<5.0: img[y][x]=rgb('211634')
            if 2.0<=r<3.0: img[y][x]=PAL['5']
    for x,y in [(7,7),(8,8),(8,7),(7,8)]: img[y][x]=PAL['b']
    for cx,cy in [(1,1),(13,1),(1,13),(13,13)]:
        img[cy][cx]=PAL['G']; img[cy][cx+1]=PAL['I']; img[cy+1][cx]=PAL['I']; img[cy+1][cx+1]=PAL['J']
    return img
png(A+'/textures/block/charger_side.png',side())
png(A+'/textures/block/charger_top.png',top())
png(A+'/textures/block/charger_bottom.png',stone(DEEP,23))

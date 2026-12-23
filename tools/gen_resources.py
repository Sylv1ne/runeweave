import json, os, struct, zlib
R='src/main/resources'; A=R+'/assets/runeweave'; D=R+'/data/runeweave'; M=R+'/data/minecraft'
def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path,'w',encoding='utf-8') as f:
        f.write(obj if isinstance(obj,str) else json.dumps(obj,ensure_ascii=False,indent=2))
# приглушение: чуть меньше насыщенности и яркости, рисунок тот же
def dim(p):
    l=0.3*p[0]+0.59*p[1]+0.11*p[2]
    return tuple(int(round((l+(c-l)*0.82)*0.64)) for c in p[:3])+tuple(p[3:])
def png(path, rows):
    rows=[[dim(p) for p in r] for r in rows]
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw=b''.join(b'\x00'+b''.join(bytes(p) for p in r) for r in rows)
    def chunk(t,d): return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d))
    open(path,'wb').write(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',len(rows[0]),len(rows),8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b''))
def noise(x,y,s): return ((x*374761393+y*668265263+s*1442695041)>>7)%17-8
def shade(c,d): return (max(0,min(255,c[0]+d)),max(0,min(255,c[1]+d)),max(0,min(255,c[2]+d)),255)
CLEAR=(0,0,0,0)
C=(120,240,255); P=(206,150,255); W=(255,255,255)
def stone(base,s): return [[shade(base,noise(x//2,y//2,s)) for x in range(16)] for y in range(16)]
def ore(base,s):
    t=stone(base,s)
    for cx,cy in [(4,4),(11,3),(7,9),(12,12),(3,12)]:
        for dx,dy,c in [(0,-1,W),(-1,0,C),(0,0,W),(1,0,P),(0,1,P)]: t[cy+dy][cx+dx]=shade(c,0)
    return t
png(A+'/textures/block/crystal_ore.png',ore((150,150,152),1))
png(A+'/textures/block/deepslate_crystal_ore.png',ore((98,98,108),2))
png(A+'/textures/block/arcane_light.png',[[shade(W if (x+y+f)%5<2 else (C if (x-y+f)%4 else P),0) for x in range(16)] for f in range(8) for y in range(16)])
write(A+'/textures/block/arcane_light.png.mcmeta',{"animation":{"frametime":3,"interpolate":True}})
# переливающийся блок: полоса из 8 кадров
png(A+'/textures/block/crystal_block.png',[[shade((150,245,255) if (x+y+f*2)//4%2 else (220,175,255), noise(x,y,3)+(35 if x in(0,15) or y in(0,15) else 0)+(60 if (x-y-f*4)%32<2 else 0)) for x in range(16)] for f in range(8) for y in range(16)])
write(A+'/textures/block/crystal_block.png.mcmeta',{"animation":{"frametime":4,"interpolate":True}})

# Предметы: пиксель-арт по символам, контур дорисовывается сам
PAL={'w':(255,255,255),'c':(140,245,255),'C':(60,200,245),'p':(226,178,255),'P':(178,110,245),'v':(138,78,212),
 'm':(255,150,220),'y':(255,240,130),'g':(255,200,60),'o':(235,150,40),'b':(214,150,92),'B':(164,104,62),
 's':(224,226,240),'S':(184,188,212),'t':(255,244,212),'T':(236,212,160),'r':(255,100,120),'l':(150,255,170),'L':(70,210,130)}
def item(name,art,edge):
    rows=art.split()
    assert len(rows)==16 and all(len(r)==16 for r in rows),name
    t=[[CLEAR if ch=='.' else PAL[ch]+(255,) for ch in r] for r in rows]
    for x,y in [(x,y) for y in range(16) for x in range(16) if t[y][x]==CLEAR and any(0<=x+a<16 and 0<=y+b<16 and rows[y+b][x+a]!='.' for a,b in ((1,0),(-1,0),(0,1),(0,-1)))]:
        t[y][x]=edge+(255,)
    png(A+'/textures/item/'+name+'.png',t)
item('aether_crystal','''
................ .......w........ ......wcp....... ......wcp.......
.....wccpP...... .....wccpP...... ....wcccppP..... ....wcCcpPP.....
....cccCpPP..... ....cCCCpPP..y.. ....cCCCPPv.yyy. .....CCCPv...y..
.....CCCPv...... ......CPv....... .......v........ ................''',(96,88,190))
item('stylus','''
............ww.. ...........wccw. ..........wccpp. .........ywcppP.
..........gypP.. .........bbgg... ........bbBg.... .......bbB......
......ppP....... .....bbP........ ....bbB......... ...bbB..........
..ggB........... .ygo............ .go............. ................''',(122,76,96))
item('rune_tablet','''
................ ...ssssssssss... ..sssssssssssS.. ..ss...ss...sS..
..sssssPPssssS.. ..sssPPssPvssS.. ..ssPssssssvsS.. ..ssPssmmssvsS..
..ssPssmmssvsS.. ..ssPssssssvsS.. ..sssPPssPvssS.. ..sssssvvssssS..
..ssssssssssSS.. ..sSSSSSSSSSSS.. ...SSSSSSSSSS... ................'''.replace('..ss...ss...sS..','..ssssssssssSS..'),(110,112,164))
book='''
................ ...PPPPPPPPPP... ..vPPPPPPPPPPP.. ..vPgPPPPPPgPP..
..vPPPPyyPPPPP.. ..vPPPyccyPPPP.. ..vPPyccwcyPPP.. ..vPyccwwccyPP..
..vPPyccccyPPP.. ..vPPPyccyPPPP.. ..vPPPPyyPPPPP.. ..vPgPPPPPPgPP..
..vPPPPPPPPPPP.. ..vttttttttttt.. ...TTTTTTTTTTT.. ................'''
item('codex',book,(92,54,150))
item('creative_codex',book.replace('v','o').replace('P','g').replace('y','w').replace('c','m'),(176,92,60))
scroll='''
................ ..bbbbbbbbbbbb.. .bttttttttttttb. ..bbbbbbbbbbbb..
...tttttttttt... ...ttPPttttTt... ...tPttPttttt... ...tttPttPPtt...
...ttPttPttPt... ...tttttttPtt... ...ttCCCttttt... ...tttttttCTt...
..bbbbbbbbbbbb.. .bttttttttttttb. ..bbbbbbbbbbbb.. ................'''
item('rune_scroll',scroll,(150,100,80))
item('ancient_scroll',scroll.replace('t','p').replace('b','g').replace('P','w').replace('C','y').replace('T','P'),(124,62,170))
item('spell_note','''
................ ...ttttttttt.... ...tttttttttT... ...tPPtPPPtttT..
...tttttttttttt. ...tCCCCtCCtttt. ...tttttttttttt. ...tPPPtPPPPttt.
...tttttttttttt. ...tCCtCCCttttt. ...tttttttttttt. ...tPPPPttttrrt.
...ttttttttrrrr. ...tttttttttrrt. ...TTTTTTTTTTTT. ................''',(160,124,96))
item('amethyst_amulet','''
....gg....gg.... ...g........g... ...g........g... ....g......g....
.....g....g..... ......gggg...... .......yy....... ......gwpg......
.....gwppPg..... ....gwppPPPg.... ....gppcCPPg.... ....gpPCCPvg....
.....gPPPvg..... ......gPvg...... .......gg....... ................''',(160,96,60))

item('rune_staff','''
..........ggg... .........gwcpg.. .........gccPg.. .........gpPvg..
..........gggg.. .........bB.g... ........bB...... .......bB.......
......bB........ .....ygB........ .....bg......... ....bB..........
...bB........... ..bB............ .go............. ................''',(112,80,70))
item('thrift_ring','''
................ ................ ......cw........ .....cCCc.......
....ggccggg..... ...gg.....gg.... ..gg.......gg... ..g.........g...
..g.........g... ..gg.......gg... ..ogg.....gg.... ...oggggggg.....
....ooooooo..... ................ ................ ................''',(150,100,60))
item('mana_vial','''
................ ......bbbb...... ......BBBB...... .......ss.......
.......ss....... ......s..s...... .....s....s..... ....swccccCs....
....scwccCCs.... ....sccccCCs.... ....scCCCCCs.... .....sCCCCs.....
......ssss...... ................ ................ ................''',(96,104,160))
blocks=['crystal_ore','deepslate_crystal_ore','crystal_block']
for b in blocks+['arcane_light']:
    write(f'{A}/blockstates/{b}.json',{"variants":{"":{"model":f"runeweave:block/{b}"}}})
for b in blocks:
    write(f'{A}/models/block/{b}.json',{"parent":"minecraft:block/cube_all","textures":{"all":f"runeweave:block/{b}"}})
    write(f'{A}/models/item/{b}.json',{"parent":f"runeweave:block/{b}"})
tex="runeweave:block/arcane_light"
write(A+'/models/block/arcane_light.json',{"render_type":"minecraft:solid","textures":{"all":tex,"particle":tex},"elements":[{"from":[6,6,6],"to":[10,10,10],"shade":False,"faces":{f:{"texture":"#all"} for f in ["up","down","north","south","east","west"]}}]})
for i in ['aether_crystal','stylus','rune_tablet','codex','creative_codex','rune_scroll','ancient_scroll','spell_note','amethyst_amulet','rune_staff','thrift_ring','mana_vial']:
    write(f'{A}/models/item/{i}.json',{"parent":"minecraft:item/handheld" if i in ('stylus','rune_staff') else "minecraft:item/generated","textures":{"layer0":f"runeweave:item/{i}"}})

errs={"underflow":("на стеке не хватает значений","not enough values"),"type":("не тот тип значения","wrong value type"),
"unknown":("неизвестная руна","unknown rune"),"mana":("не хватает аметиста","not enough amethyst"),"too_long":("слишком длинное заклинание","spell ran too long"),
"overflow":("переполнение","overflow"),"recursion":("слишком глубокая вложенность","nested too deep"),"unclosed":("скобка не закрыта","unclosed bracket"),
"unopened":("лишняя закрывающая скобка","unmatched bracket"),"zero":("деление на ноль","division by zero"),"math":("число вышло за пределы","number out of range"),
"range":("слишком далеко","too far away"),"target":("неподходящая цель","bad target"),"protected":("здесь это запрещено","not allowed here"),
"blocked":("место занято или не подходит","space is blocked or unsuitable"),"no_block":("в левой руке нет блока","no block in off hand"),"no_aim":("перед вами нет блока в пределах 32","no block in sight")}
for i,(lang,ru) in enumerate([('ru_ru',True),('en_us',False)]):
    names=[("item.runeweave.aether_crystal","Эфирный кристалл","Aether Crystal"),("item.runeweave.stylus","Рунное стило","Rune Stylus"),
    ("item.runeweave.rune_tablet","Рунная табличка","Rune Tablet"),("item.runeweave.codex","Гримуар рун","Rune Codex"),
    ("item.runeweave.creative_codex","Гримуар творца","Creator's Codex"),("item.runeweave.rune_scroll","Свиток рун","Rune Scroll"),
    ("item.runeweave.ancient_scroll","Древний свиток","Ancient Scroll"),("item.runeweave.spell_note","Записка мага","Mage's Note"),
    ("item.runeweave.amethyst_amulet","Аметистовый амулет","Amethyst Amulet"),
    ("runeweave.note.named","Записка: %s","Note: %s"),("runeweave.unknown_rune","Руна №%s ещё не изучена","Rune #%s is not learned yet"),
    ("runeweave.scroll.learned","Изучена руна: %s","Learned rune: %s"),("runeweave.scroll.nothing","Здесь для вас нет ничего нового","Nothing new for you here"),
    ("runeweave.scroll.hint","ПКМ: изучить 3 руны","Use: learn 3 runes"),("runeweave.scroll.ancient_hint","ПКМ: изучить 2 редкие руны","Use: learn 2 rare runes"),
    ("block.runeweave.crystal_ore","Эфирная руда","Aether Ore"),("block.runeweave.deepslate_crystal_ore","Глубинная эфирная руда","Deepslate Aether Ore"),
    ("block.runeweave.crystal_block","Эфирный блок","Aether Block"),("block.runeweave.arcane_light","Колдовской огонёк","Arcane Light"),
    ("itemGroup.runeweave","Рунное плетение","Runeweave"),("runeweave.canvas","Холст","Canvas"),("runeweave.codex","Гримуар","Codex"),
    ("runeweave.tablet.empty","Табличка пуста: Shift+ПКМ, чтобы начертить","Empty tablet: sneak-use to draw"),
    ("runeweave.tablet.saved","Заклинание записано","Spell saved"),("runeweave.tablet.missing","Возьмите табличку или посох в другую руку","Hold a tablet or staff in your other hand"),
    ("runeweave.error","Сбой на руне «%s»: %s","Spell failed at '%s': %s"),
    ("item.runeweave.rune_staff","Посох плетения","Weaving Staff"),("item.runeweave.thrift_ring","Кольцо бережливости","Ring of Thrift"),
    ("item.runeweave.mana_vial","Фляга эфира","Ether Vial"),
    ("runeweave.staff.slot","Ячейка %s/%s (рун: %s)","Slot %s/%s (runes: %s)"),
    ("runeweave.vial.stored","Запас: %s/%s осколков","Stored: %s/%s shards"),
    ("item.runeweave.stylus.hint","Открывает холст для рисования рун","Opens the rune canvas"),
    ("item.runeweave.rune_tablet.hint","Хранит заклинание. ПКМ: сотворить, Shift+ПКМ: править","Holds a spell. Use: cast, sneak-use: edit"),
    ("item.runeweave.codex.hint","Описания рун и готовые заклинания","Rune reference and example spells"),
    ("item.runeweave.creative_codex.hint","Открывает все руны, пока лежит в инвентаре","Unlocks every rune while carried"),
    ("item.runeweave.rune_staff.hint","4 заклинания, чары на 10%% дешевле. ПКМ: сотворить, Shift+ПКМ: ячейка","4 spells, 10%% cheaper. Use: cast, sneak-use: slot"),
    ("item.runeweave.amethyst_amulet.hint","В инвентаре: каждый аметист даёт на 25%% больше","Carried: 25%% more from every amethyst"),
    ("item.runeweave.thrift_ring.hint","В инвентаре: чары дешевле на 20%%","Carried: spells cost 20%% less"),
    ("item.runeweave.mana_vial.hint","Тратится первой. Shift+ПКМ: пересыпать в неё аметист","Used first. Sneak-use: pour amethyst in"),
    ("item.runeweave.aether_crystal.hint","Топливо для чар: как 2 осколка","Spell fuel: worth 2 shards"),
    ("runeweave.level_up","Мастерство возросло: уровень %s","Mastery increased: level %s"),
    ("runeweave.stopped","Ожидающие чары прерваны","Waiting spells stopped")]
    d={k:(a if ru else b) for k,a,b in names}
    d.update({"runeweave.error."+k:v[0 if ru else 1] for k,v in errs.items()})
    write(f'{A}/lang/{lang}.json',d)

def item(i): return {"item":i}
def shaped(name,pattern,key,result,n=1): write(f'{D}/recipe/{name}.json',{"type":"minecraft:crafting_shaped","category":"misc","pattern":pattern,"key":key,"result":{"id":result,"count":n}})
def shapeless(name,ings,result,n=1): write(f'{D}/recipe/{name}.json',{"type":"minecraft:crafting_shapeless","category":"misc","ingredients":[item(x) for x in ings],"result":{"id":result,"count":n}})
cr="runeweave:aether_crystal"
sh="minecraft:amethyst_shard"; ab="minecraft:amethyst_block"
shaped('stylus',["  c"," a ","s  "],{"c":item(cr),"a":item(sh),"s":item("minecraft:stick")},"runeweave:stylus")
shaped('rune_tablet',["sas","scs","sss"],{"s":item("minecraft:smooth_stone"),"a":item(sh),"c":item(cr)},"runeweave:rune_tablet")
shapeless('codex',["minecraft:book",cr,sh],"runeweave:codex")
shapeless('rune_scroll',["minecraft:paper",sh,sh,"minecraft:lapis_lazuli","minecraft:ink_sac"],"runeweave:rune_scroll")
shaped('ancient_scroll',[" d ","asa"," e "],{"d":item("minecraft:diamond"),"a":item(ab),"s":item("runeweave:rune_scroll"),"e":item("minecraft:ender_pearl")},"runeweave:ancient_scroll")
shaped('amethyst_amulet',[" g ","gag"," c "],{"g":item("minecraft:gold_ingot"),"a":item(ab),"c":item(cr)},"runeweave:amethyst_amulet")
for preset,extra in [('night_vision','golden_carrot'),('dig','flint'),('lantern','torch'),('jump','slime_ball'),('lightning','lightning_rod'),
        ('blink','ender_pearl'),('tunnel','iron_pickaxe'),('farmer','wheat_seeds'),('magnet','iron_ingot'),('bulwark','shield'),('nova','iron_sword'),('sparks','glowstone_dust'),('heal','glistering_melon_slice'),('feather','feather'),('speed','sugar')]:
    write(f'{D}/recipe/note_{preset}.json',{"type":"minecraft:crafting_shapeless","category":"misc","ingredients":[item("minecraft:paper"),item(sh),item("minecraft:"+extra)],
        "result":{"id":"runeweave:spell_note","count":1,"components":{"runeweave:preset":preset}}})
shaped('crystal_block',["ccc","ccc","ccc"],{"c":item(cr)},"runeweave:crystal_block")
shapeless('crystal_from_block',["runeweave:crystal_block"],cr,9)
shaped('rune_staff',["gcg"," s "," s "],{"g":item("minecraft:gold_ingot"),"c":item(cr),"s":item("minecraft:stick")},"runeweave:rune_staff")
shaped('thrift_ring',[" g ","gcg"," g "],{"g":item("minecraft:gold_nugget"),"c":item(cr)},"runeweave:thrift_ring")
shaped('mana_vial',[" i ","gcg"," g "],{"i":item("minecraft:iron_ingot"),"g":item("minecraft:glass"),"c":item(cr)},"runeweave:mana_vial")
# запасной путь без руды
shaped('aether_crystal',[" r ","rar"," r "],{"r":item("minecraft:redstone"),"a":item("minecraft:amethyst_shard")},cr)

def survives(entry): return {"rolls":1,"entries":[entry],"conditions":[{"condition":"minecraft:survives_explosion"}]}
for b in ['crystal_ore','deepslate_crystal_ore']:
    write(f'{D}/loot_table/blocks/{b}.json',{"type":"minecraft:block","pools":[{"rolls":1,"entries":[{"type":"minecraft:alternatives","children":[
      {"type":"minecraft:item","name":f"runeweave:{b}","conditions":[{"condition":"minecraft:match_tool","predicate":{"predicates":{"minecraft:enchantments":[{"enchantments":"minecraft:silk_touch","levels":{"min":1}}]}}}]},
      {"type":"minecraft:item","name":cr,"functions":[{"function":"minecraft:apply_bonus","enchantment":"minecraft:fortune","formula":"minecraft:ore_drops"},{"function":"minecraft:explosion_decay"}]}]}]}]})
write(D+'/loot_table/blocks/crystal_block.json',{"type":"minecraft:block","pools":[survives({"type":"minecraft:item","name":"runeweave:crystal_block"})]})
ids=["runeweave:"+b for b in blocks]
write(M+'/tags/block/mineable/pickaxe.json',{"values":ids})
write(M+'/tags/block/needs_stone_tool.json',{"values":ids[:2]})
write(D+'/worldgen/configured_feature/crystal_ore.json',{"type":"minecraft:ore","config":{"size":6,"discard_chance_on_air_exposure":0.0,"targets":[
 {"target":{"predicate_type":"minecraft:tag_match","tag":"minecraft:stone_ore_replaceables"},"state":{"Name":"runeweave:crystal_ore"}},
 {"target":{"predicate_type":"minecraft:tag_match","tag":"minecraft:deepslate_ore_replaceables"},"state":{"Name":"runeweave:deepslate_crystal_ore"}}]}})
write(D+'/worldgen/placed_feature/crystal_ore.json',{"feature":"runeweave:crystal_ore","placement":[{"type":"minecraft:count","count":7},{"type":"minecraft:in_square"},
 {"type":"minecraft:height_range","height":{"type":"minecraft:trapezoid","min_inclusive":{"absolute":-48},"max_inclusive":{"absolute":64}}},{"type":"minecraft:biome"}]})
write(D+'/neoforge/biome_modifier/crystal_ore.json',{"type":"neoforge:add_features","biomes":"#minecraft:is_overworld","features":"runeweave:crystal_ore","step":"underground_ores"})
write(R+'/pack.mcmeta',{"pack":{"description":"Runeweave","pack_format":34}})
write(R+'/META-INF/neoforge.mods.toml','''modLoader="javafml"
loaderVersion="[4,)"
license="MIT"

[[mods]]
modId="runeweave"
version="1.5.0"
displayName="Runeweave"
description="Draw runes on a hex grid and chain them into spells."

[[dependencies.runeweave]]
modId="neoforge"
type="required"
versionRange="[21.1,)"
ordering="NONE"
side="BOTH"

[[dependencies.runeweave]]
modId="minecraft"
type="required"
versionRange="[1.21.1,1.22)"
ordering="NONE"
side="BOTH"
''')

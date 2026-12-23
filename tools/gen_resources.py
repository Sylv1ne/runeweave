import json, os, struct, zlib
R='src/main/resources'; A=R+'/assets/runeweave'; D=R+'/data/runeweave'; M=R+'/data/minecraft'
def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path,'w',encoding='utf-8') as f:
        f.write(obj if isinstance(obj,str) else json.dumps(obj,ensure_ascii=False,indent=2))
def png(path, rows):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw=b''.join(b'\x00'+b''.join(bytes(p) for p in r) for r in rows)
    def chunk(t,d): return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d))
    open(path,'wb').write(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',len(rows[0]),len(rows),8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b''))
def noise(x,y,s): return ((x*374761393+y*668265263+s*1442695041)>>7)%17-8
def shade(c,d): return (max(0,min(255,c[0]+d)),max(0,min(255,c[1]+d)),max(0,min(255,c[2]+d)),255)
CLEAR=(0,0,0,0)
C=(110,215,240); P=(170,120,235); W=(240,250,255); BR=(120,80,50); G=(225,190,80)
def stone(base,s): return [[shade(base,noise(x//2,y//2,s)) for x in range(16)] for y in range(16)]
def ore(base,s):
    t=stone(base,s)
    for cx,cy in [(4,4),(11,3),(7,9),(12,12),(3,12)]:
        for dx,dy,c in [(0,-1,W),(-1,0,C),(0,0,C),(1,0,P),(0,1,P)]: t[cy+dy][cx+dx]=shade(c,0)
    return t
png(A+'/textures/block/crystal_ore.png',ore((125,125,125),1))
png(A+'/textures/block/deepslate_crystal_ore.png',ore((75,75,82),2))
png(A+'/textures/block/arcane_light.png',[[shade(W if (x+y+f)%5<2 else (C if (x-y+f)%4 else P),0) for x in range(16)] for f in range(8) for y in range(16)])
write(A+'/textures/block/arcane_light.png.mcmeta',{"animation":{"frametime":3,"interpolate":True}})
# переливающийся блок: полоса из 8 кадров
png(A+'/textures/block/crystal_block.png',[[shade(C if (x+y+f*2)//4%2 else P, noise(x,y,3)*2+(45 if x in(0,15) or y in(0,15) else 0)+(70 if (x-y-f*4)%32<2 else 0)) for x in range(16)] for f in range(8) for y in range(16)])
write(A+'/textures/block/crystal_block.png.mcmeta',{"animation":{"frametime":4,"interpolate":True}})
def blank(): return [[CLEAR]*16 for _ in range(16)]
def outline(t):
    edge=[(x,y) for y in range(16) for x in range(16) if t[y][x]==CLEAR and any(0<=x+a<16 and 0<=y+b<16 and t[y+b][x+a]!=CLEAR for a,b in ((1,0),(-1,0),(0,1),(0,-1)))]
    for x,y in edge: t[y][x]=(35,22,55,255)
    return t
t=blank()
for y in range(2,14):
    half=min(y-1,14-y,4)
    for x in range(8-half,8+half): t[y][x]=shade(C if x<8 else P, 45 if y<6 else 0)
png(A+'/textures/item/aether_crystal.png',outline(t))
t=blank()
for i in range(3,14):
    x,y=i,15-i
    t[y][x]=shade(BR,0); t[y][x-1]=shade(BR,-25)
for x,y in [(12,2),(13,1),(13,2),(14,1),(12,1)]: t[y][x]=shade(C,20)
for x,y in [(11,3),(10,4)]: t[y][x]=shade(G,0)
png(A+'/textures/item/stylus.png',outline(t))
t=blank()
for y in range(1,15):
    for x in range(3,13): t[y][x]=shade((150,150,160) if 3<x<12 and 1<y<14 else (90,90,100), noise(x,y,4))
for x,y in [(5,4),(6,4),(7,5),(8,6),(9,6),(10,5),(6,9),(7,9),(8,10),(7,11),(9,9)]: t[y][x]=shade(C,0)
png(A+'/textures/item/rune_tablet.png',outline(t))
t=blank()
for y in range(1,15):
    for x in range(3,14): t[y][x]=shade((240,230,200) if x==13 or y==14 else (90,50,130), noise(x,y,5))
for x,y in [(8,4),(6,6),(10,6),(6,9),(10,9),(8,11),(8,7),(8,8),(7,5),(9,5),(7,10),(9,10)]: t[y][x]=shade(G,0)
png(A+'/textures/item/codex.png',outline(t))

blocks=['crystal_ore','deepslate_crystal_ore','crystal_block']
for b in blocks+['arcane_light']:
    write(f'{A}/blockstates/{b}.json',{"variants":{"":{"model":f"runeweave:block/{b}"}}})
for b in blocks:
    write(f'{A}/models/block/{b}.json',{"parent":"minecraft:block/cube_all","textures":{"all":f"runeweave:block/{b}"}})
    write(f'{A}/models/item/{b}.json',{"parent":f"runeweave:block/{b}"})
tex="runeweave:block/arcane_light"
write(A+'/models/block/arcane_light.json',{"render_type":"minecraft:solid","textures":{"all":tex,"particle":tex},"elements":[{"from":[6,6,6],"to":[10,10,10],"shade":False,"faces":{f:{"texture":"#all"} for f in ["up","down","north","south","east","west"]}}]})
for i in ['aether_crystal','stylus','rune_tablet','codex']:
    write(f'{A}/models/item/{i}.json',{"parent":"minecraft:item/handheld" if i=='stylus' else "minecraft:item/generated","textures":{"layer0":f"runeweave:item/{i}"}})

errs={"underflow":("на стеке не хватает значений","not enough values"),"type":("не тот тип значения","wrong value type"),
"unknown":("неизвестная руна","unknown rune"),"mana":("не хватает маны","not enough mana"),"too_long":("слишком длинное заклинание","spell ran too long"),
"overflow":("переполнение","overflow"),"recursion":("слишком глубокая вложенность","nested too deep"),"unclosed":("скобка не закрыта","unclosed bracket"),
"unopened":("лишняя закрывающая скобка","unmatched bracket"),"zero":("деление на ноль","division by zero"),"math":("число вышло за пределы","number out of range"),
"range":("слишком далеко","too far away"),"target":("неподходящая цель","bad target"),"protected":("здесь это запрещено","not allowed here"),
"blocked":("место занято или не подходит","space is blocked or unsuitable"),"no_block":("в левой руке нет блока","no block in off hand"),"no_aim":("перед вами нет блока в пределах 32","no block in sight")}
for i,(lang,ru) in enumerate([('ru_ru',True),('en_us',False)]):
    names=[("item.runeweave.aether_crystal","Эфирный кристалл","Aether Crystal"),("item.runeweave.stylus","Рунное стило","Rune Stylus"),
    ("item.runeweave.rune_tablet","Рунная табличка","Rune Tablet"),("item.runeweave.codex","Гримуар рун","Rune Codex"),
    ("block.runeweave.crystal_ore","Эфирная руда","Aether Ore"),("block.runeweave.deepslate_crystal_ore","Глубинная эфирная руда","Deepslate Aether Ore"),
    ("block.runeweave.crystal_block","Эфирный блок","Aether Block"),("block.runeweave.arcane_light","Колдовской огонёк","Arcane Light"),
    ("itemGroup.runeweave","Рунное плетение","Runeweave"),("runeweave.canvas","Холст","Canvas"),("runeweave.codex","Гримуар","Codex"),
    ("runeweave.tablet.empty","Табличка пуста: Shift+ПКМ, чтобы начертить","Empty tablet: sneak-use to draw"),
    ("runeweave.tablet.saved","Заклинание записано","Spell saved"),("runeweave.tablet.missing","Возьмите табличку во вторую руку","Hold a tablet in your other hand"),
    ("runeweave.error","Сбой на руне «%s»: %s","Spell failed at '%s': %s")]
    d={k:(a if ru else b) for k,a,b in names}
    d.update({"runeweave.error."+k:v[0 if ru else 1] for k,v in errs.items()})
    write(f'{A}/lang/{lang}.json',d)

def item(i): return {"item":i}
def shaped(name,pattern,key,result,n=1): write(f'{D}/recipe/{name}.json',{"type":"minecraft:crafting_shaped","category":"misc","pattern":pattern,"key":key,"result":{"id":result,"count":n}})
def shapeless(name,ings,result,n=1): write(f'{D}/recipe/{name}.json',{"type":"minecraft:crafting_shapeless","category":"misc","ingredients":[item(x) for x in ings],"result":{"id":result,"count":n}})
cr="runeweave:aether_crystal"
shaped('stylus',["  c"," g ","s  "],{"c":item(cr),"g":item("minecraft:gold_ingot"),"s":item("minecraft:stick")},"runeweave:stylus")
shaped('rune_tablet',["sss","scs","sss"],{"s":item("minecraft:smooth_stone"),"c":item(cr)},"runeweave:rune_tablet")
shapeless('codex',["minecraft:book",cr],"runeweave:codex")
shaped('crystal_block',["ccc","ccc","ccc"],{"c":item(cr)},"runeweave:crystal_block")
shapeless('crystal_from_block',["runeweave:crystal_block"],cr,9)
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
version="1.1.0"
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

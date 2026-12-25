import json, os, struct, zlib
R='src/main/resources'; A=R+'/assets/runeweave'; D=R+'/data/runeweave'; M=R+'/data/minecraft'
def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path,'w',encoding='utf-8') as f:
        f.write(obj if isinstance(obj,str) else json.dumps(obj,ensure_ascii=False,indent=2))
exec(open('tools/textures.py',encoding='utf-8').read())

blocks=['crystal_ore','deepslate_crystal_ore','crystal_block']
for b in blocks+['arcane_light']:
    write(f'{A}/blockstates/{b}.json',{"variants":{"":{"model":f"runeweave:block/{b}"}}})
ALL=["up","down","north","south","east","west"]
def cube(tex):
    return {"from":[0,0,0],"to":[16,16,16],"faces":{f:{"texture":"#"+tex(f),"cullface":f} for f in ALL}}
def overlaid(textures):
    return {"parent":"minecraft:block/block","render_type":"minecraft:cutout","textures":textures}
for b,base,top in [('crystal_ore','stone','stone'),('deepslate_crystal_ore','deepslate','deepslate_top')]:
    model=overlaid({"side":f"minecraft:block/{base}","top":f"minecraft:block/{top}","over":"runeweave:block/ore_overlay","particle":f"minecraft:block/{base}"})
    model["elements"]=[cube(lambda f:"top" if f in('up','down') else "side"),cube(lambda f:"over")]
    write(f'{A}/models/block/{b}.json',model)
write(A+'/models/block/crystal_block.json',{"parent":"minecraft:block/cube_all","textures":{"all":"runeweave:block/crystal_block"}})
for b in blocks:
    write(f'{A}/models/item/{b}.json',{"parent":f"runeweave:block/{b}"})
tex="runeweave:block/arcane_light"
write(A+'/models/block/arcane_light.json',{"render_type":"minecraft:solid","textures":{"all":tex,"particle":tex},"elements":[{"from":[6,6,6],"to":[10,10,10],"shade":False,"faces":{f:{"texture":"#all"} for f in ["up","down","north","south","east","west"]}}]})
armor=[f'{t}_{p}' for t in ('apprentice','archmage') for p in ('hood','robe','leggings','boots')]
materials=['amethyst_dust','aether_thread','rune_cloth','rune_ink','aether_ingot','aether_core']
for i in ['aether_crystal','stylus','rune_tablet','codex','creative_codex','rune_scroll','ancient_scroll','spell_note','amethyst_amulet','rune_staff','thrift_ring','talisman','talisman_2','talisman_3','talisman_4','unfinished_talisman']+materials+armor+['trigger_'+t for t in ('fall','hurt','sneak','fire','low_health','attack')]:
    write(f'{A}/models/item/{i}.json',{"parent":"minecraft:item/handheld" if i in ('stylus','rune_staff') else "minecraft:item/generated","textures":{"layer0":f"runeweave:item/{i}"}})

# зарядный алтарь: плита, колонна и чаша из полированного сланца со слоями поверх
def part(a,b,top=None,side=None):
    faces={f:{"texture":"#top" if f=='up' and top else "#side" if f!='up' and side else "#base"} for f in ALL}
    if top: faces={"up":{"texture":"#top"}}
    elif side: faces={f:{"texture":"#side"} for f in ALL[2:]}
    return {"from":a,"to":b,"faces":faces}
boxes=[([1,0,1],[15,3,15]),([4,3,4],[12,8,12]),([0,8,0],[16,12,16])]
charger=overlaid({"base":"minecraft:block/polished_deepslate","top":"runeweave:block/charger_top_overlay","side":"runeweave:block/charger_side_overlay","particle":"minecraft:block/polished_deepslate"})
charger["elements"]=[part(a,b) for a,b in boxes]+[part(*boxes[2],top=True),part(boxes[1][0],boxes[1][1],side=True),part(boxes[2][0],boxes[2][1],side=True)]
write(A+'/blockstates/charger.json',{"variants":{"":{"model":"runeweave:block/charger"}}})
write(A+'/models/block/charger.json',charger)
write(A+'/models/item/charger.json',{"parent":"runeweave:block/charger"})

errs={"underflow":("на стеке не хватает значений","not enough values"),"type":("не тот тип значения","wrong value type"),
"unknown":("неизвестная руна","unknown rune"),"mana":("не хватает осколков","not enough shards"),"no_amethyst":("на исцеление нужен аметист, здоровьем не оплатить","healing needs amethyst, health cannot pay for it"),"too_long":("слишком длинное заклинание","spell ran too long"),
"overflow":("переполнение","overflow"),"recursion":("слишком глубокая вложенность","nested too deep"),"unclosed":("скобка не закрыта","unclosed bracket"),
"unopened":("лишняя закрывающая скобка","unmatched bracket"),"zero":("деление на ноль","division by zero"),"math":("число вышло за пределы","number out of range"),
"range":("слишком далеко","too far away"),"target":("неподходящая цель","bad target"),"protected":("здесь это запрещено","not allowed here"),
"blocked":("место занято или не подходит","space is blocked or unsuitable"),"no_block":("в левой руке нет блока","no block in off hand"),"no_aim":("перед вами нет блока в пределах 32","no block in sight"),
"recipe":("из этой кучи ничего не собрать","nothing can be crafted from this pile"),"no_storage":("здесь нет хранилищ","no storage there")}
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
    ("runeweave.tablet.empty","Пусто: заклинание записывается рунами","Empty: inscribe a spell with runes"),
    ("runeweave.tablet.saved","Заклинание записано","Spell saved"),("runeweave.tablet.missing","Возьмите табличку или посох в другую руку","Hold a tablet or staff in your other hand"),
    ("runeweave.error","Сбой на руне «%s»: %s","Spell failed at '%s': %s"),
    ("item.runeweave.rune_staff","Посох плетения","Weaving Staff"),("item.runeweave.thrift_ring","Кольцо бережливости","Ring of Thrift"),
    ("item.runeweave.talisman","Талисман осколков","Shard Talisman"),
    ("block.runeweave.charger","Зарядный алтарь","Charging Altar"),
    ("item.runeweave.amethyst_dust","Аметистовая пыль","Amethyst Dust"),("item.runeweave.aether_thread","Эфирная нить","Aether Thread"),
    ("item.runeweave.rune_cloth","Рунная ткань","Rune Cloth"),("item.runeweave.rune_ink","Рунные чернила","Rune Ink"),
    ("item.runeweave.aether_ingot","Эфирный слиток","Aether Ingot"),("item.runeweave.aether_core","Эфирное ядро","Aether Core"),
    ("item.runeweave.apprentice_hood","Капюшон ученика","Apprentice Hood"),("item.runeweave.apprentice_robe","Мантия ученика","Apprentice Robe"),
    ("item.runeweave.apprentice_leggings","Поножи ученика","Apprentice Leggings"),("item.runeweave.apprentice_boots","Сапоги ученика","Apprentice Boots"),
    ("item.runeweave.archmage_hood","Капюшон архимага","Archmage Hood"),("item.runeweave.archmage_robe","Мантия архимага","Archmage Robe"),
    ("item.runeweave.archmage_leggings","Поножи архимага","Archmage Leggings"),("item.runeweave.archmage_boots","Сапоги архимага","Archmage Boots"),
    ("runeweave.armor.discount","Чары дешевле на %s%%","Spells cost %s%% less"),
    ("runeweave.armor.set","Весь комплект: дальность чар +%s","Full set: spell range +%s"),
    ("enchantment.runeweave.thrift","Бережливое плетение","Thrifty Weaving"),
    ("item.runeweave.talisman_2","Талисман осколков II","Shard Talisman II"),
    ("item.runeweave.talisman_3","Талисман осколков III","Shard Talisman III"),
    ("item.runeweave.talisman_4","Талисман осколков IV","Shard Talisman IV"),
    ("item.runeweave.unfinished_talisman","Незаконченный талисман","Unfinished Talisman"),
    ("item.runeweave.unfinished_talisman.hint","Бросьте на землю и примените руну Создание (II: 32, III: 96, IV: 256 осколков)","Drop it and use the Craft rune (II: 32, III: 96, IV: 256 shards)"),
    ("item.runeweave.trigger_fall","Талисман падения","Falling Charm"),
    ("item.runeweave.trigger_hurt","Талисман боли","Pain Charm"),
    ("item.runeweave.trigger_sneak","Талисман приседа","Sneaking Charm"),
    ("item.runeweave.trigger_fire","Талисман огня","Flame Charm"),
    ("item.runeweave.trigger_low_health","Талисман грани","Last Breath Charm"),
    ("item.runeweave.trigger_attack","Талисман удара","Strike Charm"),
    ("item.runeweave.trigger_fall.hint","Срабатывает при падении дальше 3 блоков","Triggers when you fall more than 3 blocks"),
    ("item.runeweave.trigger_hurt.hint","Срабатывает при получении урона","Triggers when you take damage"),
    ("item.runeweave.trigger_sneak.hint","Срабатывает, когда вы приседаете","Triggers when you sneak"),
    ("item.runeweave.trigger_fire.hint","Срабатывает, когда вы загораетесь","Triggers when you catch fire"),
    ("item.runeweave.trigger_low_health.hint","Срабатывает, когда здоровья меньше 30%%","Triggers below 30%% health"),
    ("item.runeweave.trigger_attack.hint","Срабатывает при вашем ударе","Triggers when you hit"),
    ("runeweave.trigger.empty","Талисману нечем питаться: нет осколков","The charm has no shards to draw on"),
    ("runeweave.unfolded","Заклинание развёрнуто на холсте","Spell unfolded onto the canvas"),
    ("runeweave.charger.empty","Сначала положите талисман на алтарь","Put a talisman on the altar first"),
    ("runeweave.charger.full","Талисман полон","The talisman is full"),
    ("runeweave.staff.slot","Ячейка %s/%s (рун: %s)","Slot %s/%s (runes: %s)"),
    ("runeweave.talisman.stored","Талисман: %s/%s осколков","Talisman: %s/%s shards"),
    ("item.runeweave.stylus.hint","Открывает холст для рисования рун","Opens the rune canvas"),
    ("item.runeweave.rune_tablet.hint","Хранит заклинание, записанное рунами. ПКМ: сотворить","Holds a spell inscribed with runes. Use: cast"),
    ("item.runeweave.codex.hint","Описания рун и готовые заклинания","Rune reference and example spells"),
    ("item.runeweave.creative_codex.hint","Открывает все руны, пока лежит в инвентаре","Unlocks every rune while carried"),
    ("item.runeweave.rune_staff.hint","4 заклинания, чары на 5%% дешевле. ПКМ: сотворить, Shift+ПКМ: ячейка","4 spells, 5%% cheaper. Use: cast, sneak-use: slot"),
    ("item.runeweave.amethyst_amulet.hint","В инвентаре: каждый аметист даёт на 10%% больше","Carried: 10%% more from every amethyst"),
    ("item.runeweave.thrift_ring.hint","В инвентаре: чары дешевле на 10%%","Carried: spells cost 10%% less"),
    ("item.runeweave.talisman.hint","В левой руке питает чары, в правой творит записанное","Off hand: fuels spells. Main hand: casts its spell"),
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
dust="runeweave:amethyst_dust"; thread="runeweave:aether_thread"; cloth="runeweave:rune_cloth"
ink="runeweave:rune_ink"; ingot="runeweave:aether_ingot"; core="runeweave:aether_core"
shapeless('amethyst_dust',[sh],dust,2)
shapeless('aether_thread',["minecraft:string",dust],thread)
shaped('rune_cloth',["tt","tt"],{"t":item(thread)},cloth)
shapeless('rune_ink',["minecraft:ink_sac",dust,dust],ink)
shapeless('aether_ingot',["minecraft:iron_ingot",cr,dust,dust],ingot)
shaped('aether_core',["gdg","dcd","gdg"],{"g":item("minecraft:gold_nugget"),"d":item(dust),"c":item(cr)},core)
shaped('stylus',["  c"," i ","s  "],{"c":item(cr),"i":item(dust),"s":item("minecraft:stick")},"runeweave:stylus")
shaped('rune_tablet',["sds","dcd","sds"],{"s":item("minecraft:smooth_stone"),"d":item(dust),"c":item(cr)},"runeweave:rune_tablet")
shapeless('codex',["minecraft:book",cr,ink],"runeweave:codex")
shapeless('rune_scroll',["minecraft:paper",ink,"minecraft:lapis_lazuli",dust],"runeweave:rune_scroll")
shaped('ancient_scroll',[" d ","asa"," e "],{"d":item("minecraft:diamond"),"a":item(core),"s":item("runeweave:rune_scroll"),"e":item("minecraft:ender_pearl")},"runeweave:ancient_scroll")
shaped('amethyst_amulet',[" g ","gag"," c "],{"g":item("minecraft:gold_ingot"),"a":item(ab),"c":item(core)},"runeweave:amethyst_amulet")
for t,x in [('fall','feather'),('hurt','iron_ingot'),('sneak','leather'),('fire','magma_cream'),('low_health','golden_apple'),('attack','flint')]:
    shaped(f'trigger_{t}',[" t ","ixi"," c "],{"t":item(thread),"i":item(ingot),"x":item("minecraft:"+x),"c":item(core)},f"runeweave:trigger_{t}")
shaped('talisman',[" t ","gcg"," i "],{"t":item(thread),"g":item("minecraft:gold_ingot"),"c":item(core),"i":item(ingot)},"runeweave:talisman")
shaped('charger',["dad","ici","sss"],{"d":item(dust),"a":item(sh),"i":item(ingot),"c":item(cr),"s":item("minecraft:polished_deepslate")},"runeweave:charger")
for tier,base,extra in [('apprentice',cloth,None),('archmage',cloth,ingot)]:
    for part_name,pattern in [('hood',["xxx","x x"]),('robe',["x x","xxx","xxx"]),('leggings',["xxx","x x","x x"]),('boots',["x x","x x"])]:
        if tier=='apprentice':
            shaped(f'{tier}_{part_name}',pattern,{"x":item(base)},f"runeweave:{tier}_{part_name}")
        else:
            shapeless(f'{tier}_{part_name}',[f"runeweave:apprentice_{part_name}",ingot,ingot,core],f"runeweave:{tier}_{part_name}")
for preset,extra in [('night_vision','golden_carrot'),('dig','flint'),('lantern','torch'),('jump','slime_ball'),('lightning','lightning_rod'),
        ('blink','ender_pearl'),('tunnel','iron_pickaxe'),('farmer','wheat_seeds'),('magnet','iron_ingot'),('bulwark','shield'),('nova','iron_sword'),('sparks','glowstone_dust'),('heal','glistering_melon_slice'),('feather','feather'),('speed','sugar')]:
    write(f'{D}/recipe/note_{preset}.json',{"type":"minecraft:crafting_shapeless","category":"misc","ingredients":[item("minecraft:paper"),item(sh),item("minecraft:"+extra)],
        "result":{"id":"runeweave:spell_note","count":1,"components":{"runeweave:preset":preset}}})
shaped('crystal_block',["ccc","ccc","ccc"],{"c":item(cr)},"runeweave:crystal_block")
shapeless('crystal_from_block',["runeweave:crystal_block"],cr,9)
shaped('rune_staff',["ici"," s "," s "],{"i":item(ingot),"c":item(core),"s":item("minecraft:stick")},"runeweave:rune_staff")
shaped('thrift_ring',[" i ","g g"," g "],{"g":item("minecraft:gold_ingot"),"i":item(ingot)},"runeweave:thrift_ring")
# запасной путь без руды
shaped('aether_crystal',[" r ","rar"," r "],{"r":item("minecraft:redstone"),"a":item("minecraft:amethyst_shard")},cr)

def survives(entry): return {"rolls":1,"entries":[entry],"conditions":[{"condition":"minecraft:survives_explosion"}]}
for b in ['crystal_ore','deepslate_crystal_ore']:
    write(f'{D}/loot_table/blocks/{b}.json',{"type":"minecraft:block","pools":[{"rolls":1,"entries":[{"type":"minecraft:alternatives","children":[
      {"type":"minecraft:item","name":f"runeweave:{b}","conditions":[{"condition":"minecraft:match_tool","predicate":{"predicates":{"minecraft:enchantments":[{"enchantments":"minecraft:silk_touch","levels":{"min":1}}]}}}]},
      {"type":"minecraft:item","name":cr,"functions":[{"function":"minecraft:apply_bonus","enchantment":"minecraft:fortune","formula":"minecraft:ore_drops"},{"function":"minecraft:explosion_decay"}]}]}]}]})
write(D+'/loot_table/blocks/crystal_block.json',{"type":"minecraft:block","pools":[survives({"type":"minecraft:item","name":"runeweave:crystal_block"})]})
write(D+'/loot_table/blocks/charger.json',{"type":"minecraft:block","pools":[survives({"type":"minecraft:item","name":"runeweave:charger"})]})
write(f'{D}/recipe/dye_magic.json',{"type":"runeweave:dye_magic","category":"misc"})
if os.path.exists(f'{D}/recipe/talisman_upgrade.json'): os.remove(f'{D}/recipe/talisman_upgrade.json')
for tier in (2,3,4):
    write(f'{D}/recipe/talisman_upgrade_{tier}.json',{"type":"runeweave:talisman_upgrade","tier":tier})

# достижения
adv_lang={'ru_ru':{},'en_us':{}}
def adv(name,parent,icon,ru,ru_d,en,en_d,items=None,frame="task"):
    for lang,t,d in (('ru_ru',ru,ru_d),('en_us',en,en_d)):
        adv_lang[lang][f'advancement.runeweave.{name}']=t; adv_lang[lang][f'advancement.runeweave.{name}.desc']=d
    display={"icon":{"id":icon},"title":{"translate":f"advancement.runeweave.{name}"},"description":{"translate":f"advancement.runeweave.{name}.desc"},"frame":frame}
    if parent is None: display["background"]="minecraft:textures/block/amethyst_block.png"
    criteria={"done":{"trigger":"minecraft:impossible"}} if items is None else {
        f"has_{i}":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":x}]}} for i,x in enumerate(items)}
    out={"display":display,"criteria":criteria}
    if parent: out["parent"]=f"runeweave:{parent}"
    write(f'{D}/advancement/{name}.json',out)
adv('root',None,'runeweave:stylus','Рунное плетение','Изготовьте рунное стило','Runeweave','Craft a rune stylus',['runeweave:stylus'])
adv('first_cast','root','runeweave:codex','Первое слово','Сотворите заклинание','First word','Cast a spell')
adv('inscribe','first_cast','runeweave:rune_tablet','Чёрным по камню','Запишите заклинание в вещь','Set in stone','Inscribe a spell')
adv('craft','inscribe','minecraft:crafting_table','Верстак не нужен','Создайте предмет руной','No table needed','Craft with a rune')
adv('talisman','first_cast','runeweave:talisman','Карман аметиста','Изготовьте талисман','Pocket amethyst','Craft a talisman',['runeweave:talisman'])
adv('talisman_upgrade','talisman','runeweave:talisman_2','Больше места','Завершите талисман высшей ступени','More room','Finish an upgraded talisman')
adv('talisman_max','talisman_upgrade','runeweave:talisman_4','Бездонный','Талисман на 1024 осколка','Bottomless','A 1024 shard talisman',frame="challenge")
adv('lightning','first_cast','minecraft:lightning_rod','Гроза по заказу','Вызовите молнию','Storm on demand','Call lightning')
adv('price_in_blood','first_cast','minecraft:redstone','Плата кровью','Заплатите здоровьем и выживите','Paid in blood','Pay with health and live')
adv('archmage','talisman','runeweave:archmage_hood','Архимаг','Соберите комплект архимага','Archmage','Gather the archmage set',
    [f'runeweave:archmage_{p}' for p in ('hood','robe','leggings','boots')],frame="goal")
adv('mastery','first_cast','runeweave:aether_crystal','Мастер плетения','Достигните 10 уровня мастерства','Master weaver','Reach mastery 10',frame="challenge")
for lang,extra in adv_lang.items():
    p=f'{A}/lang/{lang}.json'
    d=json.load(open(p,encoding='utf-8')); d.update(extra); write(p,d)

# зачарование посоха: стол, книги в луте и у библиотекарей
write(D+'/enchantment/thrift.json',{"description":{"translate":"enchantment.runeweave.thrift"},"supported_items":"#runeweave:thrift_enchantable",
    "weight":5,"max_level":3,"min_cost":{"base":8,"per_level_above_first":10},"max_cost":{"base":40,"per_level_above_first":10},"anvil_cost":2,"slots":["hand"]})
write(D+'/tags/item/thrift_enchantable.json',{"values":["runeweave:rune_staff"]})
write(M+'/tags/enchantment/non_treasure.json',{"values":["runeweave:thrift"]})
ids=["runeweave:"+b for b in blocks]
write(M+'/tags/block/mineable/pickaxe.json',{"values":ids+["runeweave:charger"]})
for tag,part_name in [('head_armor','hood'),('chest_armor','robe'),('leg_armor','leggings'),('foot_armor','boots')]:
    write(f'{M}/tags/item/{tag}.json',{"values":[f"runeweave:{t}_{part_name}" for t in ('apprentice','archmage')]})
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
version="2.1.0"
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

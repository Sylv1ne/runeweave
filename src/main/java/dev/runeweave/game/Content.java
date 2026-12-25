package dev.runeweave.game;

import com.mojang.serialization.Codec;
import dev.runeweave.RuneWeave;
import dev.runeweave.core.Examples;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;

public final class Content {
    private Content() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RuneWeave.ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RuneWeave.ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RuneWeave.ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, RuneWeave.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, RuneWeave.ID);

    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, RuneWeave.ID);
    private static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, RuneWeave.ID);

    private static final DeferredRegister<RecipeSerializer<?>> RECIPES =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, RuneWeave.ID);
    public static final Supplier<RecipeSerializer<TalismanUpgradeRecipe>> UPGRADE_RECIPE = RECIPES.register(
            "talisman_upgrade", () -> new SimpleCraftingRecipeSerializer<>(TalismanUpgradeRecipe::new));
    public static final Supplier<RecipeSerializer<DyeMagicRecipe>> DYE_RECIPE = RECIPES.register(
            "dye_magic", () -> new SimpleCraftingRecipeSerializer<>(DyeMagicRecipe::new));

    public static final Supplier<DataComponentType<Integer>> COLOR = COMPONENTS.register("color",
            () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    public static final Supplier<DataComponentType<Integer>> TIER = COMPONENTS.register("tier",
            () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    public static final Supplier<DataComponentType<List<String>>> SPELL = COMPONENTS.register("spell",
            () -> DataComponentType.<List<String>>builder()
                    .persistent(Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()))
                    .build());

    public static final Supplier<DataComponentType<String>> PRESET = COMPONENTS.register("preset",
            () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .build());

    public static final Supplier<DataComponentType<List<String>>> LAYOUT = COMPONENTS.register("layout",
            () -> DataComponentType.<List<String>>builder()
                    .persistent(Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()))
                    .build());

    public static final Supplier<DataComponentType<List<SpellData>>> BOOK = COMPONENTS.register("book",
            () -> DataComponentType.<List<SpellData>>builder()
                    .persistent(SpellData.CODEC.listOf())
                    .networkSynchronized(SpellData.STREAM_CODEC.apply(ByteBufCodecs.list()))
                    .build());

    public static final Supplier<DataComponentType<Integer>> SLOT = COMPONENTS.register("slot",
            () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    public static final Supplier<DataComponentType<Integer>> STORED = COMPONENTS.register("stored_mana",
            () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    public static final Supplier<AttachmentType<Double>> SPENT = ATTACHMENTS.register("spent_mana",
            () -> AttachmentType.builder(() -> 0.0).serialize(Codec.DOUBLE).copyOnDeath().build());

    public static final Supplier<AttachmentType<List<String>>> KNOWN = ATTACHMENTS.register("known_runes",
            () -> AttachmentType.builder(() -> List.<String>of())
                    .serialize(Codec.STRING.listOf()).copyOnDeath().build());

    /** Остаток от начатого аметиста, 100 = осколок. */
    public static final Supplier<AttachmentType<Double>> CHARGE = ATTACHMENTS.register("charge",
            () -> AttachmentType.builder(() -> 0.0).serialize(Codec.DOUBLE).copyOnDeath().build());

    public static final DeferredBlock<Block> CRYSTAL_ORE = BLOCKS.register("crystal_ore",
            () -> new DropExperienceBlock(UniformInt.of(2, 5),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE)));
    public static final DeferredBlock<Block> DEEPSLATE_CRYSTAL_ORE = BLOCKS.register("deepslate_crystal_ore",
            () -> new DropExperienceBlock(UniformInt.of(2, 5),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE)));
    public static final DeferredBlock<Block> CRYSTAL_BLOCK = BLOCKS.register("crystal_block",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK).lightLevel(s -> 10)));
    public static final DeferredBlock<Block> ARCANE_LIGHT = BLOCKS.register("arcane_light",
            () -> new ArcaneLightBlock(BlockBehaviour.Properties.of()
                    .noCollission().instabreak().noLootTable().noOcclusion()
                    .sound(SoundType.AMETHYST).lightLevel(s -> 15)));

    public static final DeferredBlock<Block> CHARGER = BLOCKS.register("charger",
            () -> new ChargerBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ENCHANTING_TABLE)
                    .strength(3.5f, 6).lightLevel(s -> 7).noOcclusion()));
    public static final Supplier<BlockEntityType<ChargerBlockEntity>> CHARGER_ENTITY = BLOCK_ENTITIES.register(
            "charger", () -> BlockEntityType.Builder.of(ChargerBlockEntity::new, CHARGER.get()).build(null));

    public static final DeferredItem<Item> DUST = material("amethyst_dust");
    public static final DeferredItem<Item> THREAD = material("aether_thread");
    public static final DeferredItem<Item> CLOTH = material("rune_cloth");
    public static final DeferredItem<Item> INK = material("rune_ink");
    public static final DeferredItem<Item> INGOT = material("aether_ingot");
    public static final DeferredItem<Item> CORE = material("aether_core");

    private static final DeferredHolder<ArmorMaterial, ArmorMaterial> APPRENTICE = armorMaterial("apprentice",
            1, 4, 3, 1, 18, 0, () -> Ingredient.of(CLOTH.get()));
    private static final DeferredHolder<ArmorMaterial, ArmorMaterial> ARCHMAGE = armorMaterial("archmage",
            2, 6, 5, 2, 25, 1, () -> Ingredient.of(INGOT.get()));

    public static final DeferredItem<Item> APPRENTICE_HOOD = armor("apprentice_hood", false, ArmorItem.Type.HELMET);
    public static final DeferredItem<Item> APPRENTICE_ROBE = armor("apprentice_robe", false, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<Item> APPRENTICE_PANTS = armor("apprentice_leggings", false, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<Item> APPRENTICE_BOOTS = armor("apprentice_boots", false, ArmorItem.Type.BOOTS);
    public static final DeferredItem<Item> ARCHMAGE_HOOD = armor("archmage_hood", true, ArmorItem.Type.HELMET);
    public static final DeferredItem<Item> ARCHMAGE_ROBE = armor("archmage_robe", true, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<Item> ARCHMAGE_PANTS = armor("archmage_leggings", true, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<Item> ARCHMAGE_BOOTS = armor("archmage_boots", true, ArmorItem.Type.BOOTS);

    public static final DeferredItem<Item> CRYSTAL = ITEMS.register("aether_crystal",
            () -> new HintItem(new Item.Properties()));
    public static final DeferredItem<Item> STYLUS = ITEMS.register("stylus",
            () -> new StylusItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> TABLET = ITEMS.register("rune_tablet",
            () -> new TabletItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> CODEX = ITEMS.register("codex",
            () -> new CodexItem(new Item.Properties().stacksTo(1), false));
    public static final DeferredItem<Item> CREATIVE_CODEX = ITEMS.register("creative_codex",
            () -> new CodexItem(new Item.Properties().stacksTo(1), true));
    public static final DeferredItem<Item> SCROLL = ITEMS.register("rune_scroll",
            () -> new ScrollItem(new Item.Properties().stacksTo(16), false));
    public static final DeferredItem<Item> ANCIENT_SCROLL = ITEMS.register("ancient_scroll",
            () -> new ScrollItem(new Item.Properties().stacksTo(16), true));
    public static final DeferredItem<Item> NOTE = ITEMS.register("spell_note",
            () -> new SpellNoteItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> AMULET = ITEMS.register("amethyst_amulet",
            () -> new HintItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> STAFF = ITEMS.register("rune_staff",
            () -> new StaffItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> RING = ITEMS.register("thrift_ring",
            () -> new HintItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> TALISMAN = ITEMS.register("talisman",
            () -> new TalismanItem(new Item.Properties().stacksTo(1), 1));
    public static final DeferredItem<Item> TALISMAN_2 = ITEMS.register("talisman_2",
            () -> new TalismanItem(new Item.Properties().stacksTo(1), 2));
    public static final DeferredItem<Item> TALISMAN_3 = ITEMS.register("talisman_3",
            () -> new TalismanItem(new Item.Properties().stacksTo(1), 3));
    public static final DeferredItem<Item> TALISMAN_4 = ITEMS.register("talisman_4",
            () -> new TalismanItem(new Item.Properties().stacksTo(1).fireResistant(), 4));
    public static final DeferredItem<Item> UNFINISHED = ITEMS.register("unfinished_talisman",
            () -> new HintItem(new Item.Properties().stacksTo(1)));

    static {
        for (TriggerTalismanItem.Trigger trigger : TriggerTalismanItem.Trigger.values()) {
            ITEMS.register("trigger_" + trigger.name().toLowerCase(java.util.Locale.ROOT),
                    () -> new TriggerTalismanItem(new Item.Properties().stacksTo(1), trigger));
        }
    }

    public static Item talisman(int tier) {
        return (tier >= 4 ? TALISMAN_4 : tier == 3 ? TALISMAN_3 : tier == 2 ? TALISMAN_2 : TALISMAN).get();
    }
    static {
        ITEMS.registerSimpleBlockItem(CRYSTAL_ORE);
        ITEMS.registerSimpleBlockItem(DEEPSLATE_CRYSTAL_ORE);
        ITEMS.registerSimpleBlockItem(CRYSTAL_BLOCK);
        ITEMS.registerSimpleBlockItem(CHARGER);
        // старые фляги из мира 1.5 превращаются в талисманы, запас сохраняется
        ITEMS.addAlias(RuneWeave.id("mana_vial"), RuneWeave.id("talisman"));
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.runeweave"))
                .icon(() -> new ItemStack(STYLUS.get()))
                .displayItems((params, out) -> {
                    ITEMS.getEntries().forEach(entry -> {
                        if (entry.get() != NOTE.get()) out.accept(entry.get());
                    });
                    for (Examples.Example e : Examples.ALL) {
                        ItemStack note = new ItemStack(NOTE.get());
                        note.set(PRESET.get(), e.id());
                        out.accept(note);
                    }
                })
                .build());
    }

    private static DeferredItem<Item> material(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties()));
    }

    private static DeferredHolder<ArmorMaterial, ArmorMaterial> armorMaterial(String name, int boots, int chest, int legs, int helmet,
                                                         int enchantability, float toughness,
                                                         Supplier<Ingredient> repair) {
        return ARMOR_MATERIALS.register(name, () -> {
            EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
            defense.put(ArmorItem.Type.BOOTS, boots);
            defense.put(ArmorItem.Type.CHESTPLATE, chest);
            defense.put(ArmorItem.Type.LEGGINGS, legs);
            defense.put(ArmorItem.Type.HELMET, helmet);
            return new ArmorMaterial(defense, enchantability, SoundEvents.ARMOR_EQUIP_LEATHER, repair,
                    List.of(new ArmorMaterial.Layer(RuneWeave.id(name))), toughness, 0);
        });
    }

    private static DeferredItem<Item> armor(String name, boolean archmage, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new MageArmorItem(
                archmage ? ARCHMAGE : APPRENTICE, type,
                new Item.Properties().durability(type.getDurability(archmage ? 25 : 10)), archmage));
    }

    public static void register(IEventBus bus) {
        ARMOR_MATERIALS.register(bus);
        BLOCK_ENTITIES.register(bus);
        RECIPES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        COMPONENTS.register(bus);
        ATTACHMENTS.register(bus);
    }
}

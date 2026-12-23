package dev.runeweave.game;

import com.mojang.serialization.Codec;
import dev.runeweave.RuneWeave;
import dev.runeweave.core.Examples;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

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

    public static final Supplier<DataComponentType<GlobalPos>> ANCHOR = COMPONENTS.register("anchor",
            () -> DataComponentType.<GlobalPos>builder()
                    .persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC).build());

    public static final Supplier<AttachmentType<Double>> SPENT = ATTACHMENTS.register("spent_mana",
            () -> AttachmentType.builder(() -> 0.0).serialize(Codec.DOUBLE).copyOnDeath().build());

    public static final Supplier<AttachmentType<List<String>>> KNOWN = ATTACHMENTS.register("known_runes",
            () -> AttachmentType.builder(() -> List.<String>of())
                    .serialize(Codec.STRING.listOf()).copyOnDeath().build());

    public static final Supplier<AttachmentType<Double>> MANA = ATTACHMENTS.register("mana",
            () -> AttachmentType.builder(() -> 100.0).serialize(Codec.DOUBLE).build());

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

    public static final DeferredItem<Item> CRYSTAL = ITEMS.register("aether_crystal",
            () -> new CrystalItem(new Item.Properties()));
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
            () -> new Item(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> STAFF = ITEMS.register("rune_staff",
            () -> new StaffItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> RING = ITEMS.register("thrift_ring",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> VIAL = ITEMS.register("mana_vial",
            () -> new VialItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> RECALL = ITEMS.register("recall_stone",
            () -> new RecallStoneItem(new Item.Properties().stacksTo(1)));

    static {
        ITEMS.registerSimpleBlockItem(CRYSTAL_ORE);
        ITEMS.registerSimpleBlockItem(DEEPSLATE_CRYSTAL_ORE);
        ITEMS.registerSimpleBlockItem(CRYSTAL_BLOCK);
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

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        COMPONENTS.register(bus);
        ATTACHMENTS.register(bus);
    }
}

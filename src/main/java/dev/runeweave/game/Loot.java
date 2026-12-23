package dev.runeweave.game;

import dev.runeweave.core.Examples;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.neoforge.event.LootTableLoadEvent;

import java.util.Set;

/** Свитки и записки в сундуках обычных структур. */
public final class Loot {
    private Loot() {}

    private static final Set<String> COMMON = Set.of("simple_dungeon", "abandoned_mineshaft", "desert_pyramid",
            "jungle_temple", "pillager_outpost", "ruined_portal", "shipwreck_treasure", "shipwreck_supply",
            "buried_treasure", "igloo_chest", "underwater_ruin_big", "underwater_ruin_small",
            "village/village_temple", "village/village_cartographer", "nether_bridge", "stronghold_corridor",
            "stronghold_crossing");
    private static final Set<String> RARE = Set.of("stronghold_library", "woodland_mansion", "ancient_city",
            "end_city_treasure", "bastion_treasure", "bastion_other", "trial_chambers/reward",
            "trial_chambers/reward_ominous");

    public static void onLoad(LootTableLoadEvent event) {
        if (!event.getName().getNamespace().equals("minecraft")) return;
        String path = event.getName().getPath();
        if (!path.startsWith("chests/")) return;
        String chest = path.substring("chests/".length());
        boolean rare = RARE.contains(chest);
        if (!rare && !COMMON.contains(chest)) return;

        event.getTable().addPool(LootPool.lootPool().name("runeweave_scroll")
                .setRolls(ConstantValue.exactly(1))
                .when(LootItemRandomChanceCondition.randomChance(rare ? 0.6f : 0.35f))
                .add(LootItem.lootTableItem(Content.SCROLL.get()))
                .build());
        if (rare) {
            event.getTable().addPool(LootPool.lootPool().name("runeweave_ancient")
                    .setRolls(ConstantValue.exactly(1))
                    .when(LootItemRandomChanceCondition.randomChance(0.3f))
                    .add(LootItem.lootTableItem(Content.ANCIENT_SCROLL.get()))
                    .build());
        }
        LootPool.Builder notes = LootPool.lootPool().name("runeweave_note")
                .setRolls(ConstantValue.exactly(1))
                .when(LootItemRandomChanceCondition.randomChance(0.05f));
        for (Examples.Example e : Examples.ALL) {
            notes.add(LootItem.lootTableItem(Content.NOTE.get())
                    .apply(SetComponentsFunction.setComponent(Content.PRESET.get(), e.id())));
        }
        event.getTable().addPool(notes.build());
    }
}

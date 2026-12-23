package dev.runeweave.game;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Настройки мира: <мир>/serverconfig/runeweave-server.toml */
public final class Config {
    private Config() {}

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue MAX_MANA;
    public static final ModConfigSpec.IntValue REGEN;
    public static final ModConfigSpec.DoubleValue COST;
    public static final ModConfigSpec.IntValue RANGE;
    public static final ModConfigSpec.IntValue WAITING;
    public static final ModConfigSpec.BooleanValue BREAKING_EXPLOSIONS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        MAX_MANA = b.comment("Базовый предел маны").defineInRange("maxMana", 100, 20, 10000);
        REGEN = b.comment("Сколько маны восстанавливается за секунду").defineInRange("manaRegen", 1, 0, 100);
        COST = b.comment("Множитель цены всех чар (0 - бесплатно)").defineInRange("costMultiplier", 1.0, 0.0, 10.0);
        RANGE = b.comment("Дальность чар в блоках").defineInRange("range", 32, 8, 64);
        WAITING = b.comment("Сколько заклинаний с Ожиданием может работать одновременно")
                .defineInRange("waitingSpells", 3, 1, 10);
        BREAKING_EXPLOSIONS = b.comment("Ломает ли руна Взрыв блоки").define("explosionsBreakBlocks", false);
        SPEC = b.build();
    }
}

package dev.runeweave.game;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Настройки мира: <мир>/serverconfig/runeweave-server.toml */
public final class Config {
    private Config() {}

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue COST;
    public static final ModConfigSpec.DoubleValue HEALTH_PRICE;
    public static final ModConfigSpec.BooleanValue BACKFIRE;
    public static final ModConfigSpec.IntValue RANGE;
    public static final ModConfigSpec.IntValue WAITING;
    public static final ModConfigSpec.BooleanValue BREAKING_EXPLOSIONS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        COST = b.comment("Множитель цены всех чар (0 - бесплатно)").defineInRange("costMultiplier", 1.0, 0.0, 10.0);
        HEALTH_PRICE = b.comment("Урон за каждый недостающий осколок, 2 = одно сердце (0 - бесплатно)")
                .defineInRange("healthPerShard", 2.0, 0.0, 100.0);
        BACKFIRE = b.comment("Взрывается ли ошибочно составленное заклинание").define("backfire", true);
        RANGE = b.comment("Дальность чар в блоках").defineInRange("range", 32, 8, 64);
        WAITING = b.comment("Сколько заклинаний с Ожиданием может работать одновременно")
                .defineInRange("waitingSpells", 3, 1, 10);
        BREAKING_EXPLOSIONS = b.comment("Ломает ли руна Взрыв блоки").define("explosionsBreakBlocks", false);
        SPEC = b.build();
    }
}

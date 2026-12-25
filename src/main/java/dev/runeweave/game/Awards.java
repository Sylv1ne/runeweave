package dev.runeweave.game;

import dev.runeweave.RuneWeave;
import net.minecraft.server.level.ServerPlayer;

/** Достижения, которые выдаются из кода (триггер impossible). */
final class Awards {
    private Awards() {}

    static void give(ServerPlayer player, String name) {
        var advancement = player.server.getAdvancements().get(RuneWeave.id(name));
        if (advancement != null) player.getAdvancements().award(advancement, "done");
    }
}

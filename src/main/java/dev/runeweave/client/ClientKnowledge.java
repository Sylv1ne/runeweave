package dev.runeweave.client;

import dev.runeweave.core.Knowledge;
import dev.runeweave.core.Rune;
import dev.runeweave.game.Config;
import dev.runeweave.game.Content;
import net.minecraft.client.Minecraft;

final class ClientKnowledge {
    private ClientKnowledge() {}

    static boolean unlockedAll() {
        var player = Minecraft.getInstance().player;
        return player != null && (player.isCreative()
                || player.getInventory().countItem(Content.CREATIVE_CODEX.get()) > 0);
    }

    /** Во сколько раз цена отличается от базовой: настройка мира и кольцо. */
    static double costFactor() {
        var player = Minecraft.getInstance().player;
        if (player == null || player.isCreative()) return 1;
        double factor = Config.SPEC.isLoaded() ? Config.COST.get() : 1;
        return player.getInventory().countItem(Content.RING.get()) > 0 ? factor * 0.8 : factor;
    }

    static boolean knows(Rune rune) {
        return unlockedAll() || Knowledge.knows(rune, ClientState.known);
    }

    /** Название элемента заклинания: неизученные руны не называются. */
    static String name(String token) {
        Rune rune = Rune.find(token);
        return rune != null && !knows(rune) ? "Неизученная руна" : Rune.describe(token);
    }
}

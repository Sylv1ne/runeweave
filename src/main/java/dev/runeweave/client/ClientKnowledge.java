package dev.runeweave.client;

import dev.runeweave.core.Knowledge;
import dev.runeweave.core.Rune;
import dev.runeweave.game.Content;
import net.minecraft.client.Minecraft;

final class ClientKnowledge {
    private ClientKnowledge() {}

    static boolean unlockedAll() {
        var player = Minecraft.getInstance().player;
        return player != null && (player.isCreative()
                || player.getInventory().countItem(Content.CREATIVE_CODEX.get()) > 0);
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

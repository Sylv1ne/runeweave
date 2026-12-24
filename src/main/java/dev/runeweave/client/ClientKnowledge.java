package dev.runeweave.client;

import dev.runeweave.core.Knowledge;
import dev.runeweave.core.Rune;
import dev.runeweave.game.Content;
import dev.runeweave.game.Ether;
import net.minecraft.client.Minecraft;

final class ClientKnowledge {
    private ClientKnowledge() {}

    static boolean unlockedAll() {
        var player = Minecraft.getInstance().player;
        return player != null && (player.isCreative()
                || player.getInventory().countItem(Content.CREATIVE_CODEX.get()) > 0);
    }

    /** Во сколько раз цена отличается от базовой. */
    static double costFactor() {
        var player = Minecraft.getInstance().player;
        if (player == null || player.isCreative()) return 1;
        return Ether.costFactor(player, ClientState.level);
    }

    /** Всё доступное топливо во внутренних единицах. */
    static double available() {
        var player = Minecraft.getInstance().player;
        return player == null ? 0 : Ether.total(player, ClientState.charge);
    }

    /** Подпись запаса: откуда сейчас берётся топливо. */
    static String stock() {
        var player = Minecraft.getInstance().player;
        boolean talisman = player != null && !Ether.talisman(player).isEmpty();
        return (talisman ? "Талисман: " : "Аметист: ") + Ether.shards(available());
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

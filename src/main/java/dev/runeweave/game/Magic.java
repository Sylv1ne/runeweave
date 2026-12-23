package dev.runeweave.game;

import dev.runeweave.core.Knowledge;
import dev.runeweave.core.Rune;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** Изученные руны. */
public final class Magic {
    private Magic() {}

    public static List<String> known(ServerPlayer player) {
        return player.getData(Content.KNOWN.get());
    }

    public static boolean unlockedAll(ServerPlayer player) {
        return player.isCreative() || player.getInventory().countItem(Content.CREATIVE_CODEX.get()) > 0;
    }

    public static void learn(ServerPlayer player, List<Rune> runes) {
        List<String> next = new ArrayList<>(known(player));
        for (Rune rune : runes) if (!Knowledge.knows(rune, next)) next.add(rune.name());
        player.setData(Content.KNOWN.get(), List.copyOf(next));
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new Net.Known(known(player)));
    }
}

package dev.runeweave.game;

import dev.runeweave.core.Knowledge;
import dev.runeweave.core.Rune;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** Изученные руны, предел маны и питание аметистом. */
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

    static boolean hasAmulet(ServerPlayer player) {
        return player.getInventory().countItem(Content.AMULET.get()) > 0;
    }

    public static double maxMana(ServerPlayer player) {
        return Config.MAX_MANA.get() + Casting.level(player) * 10 + (hasAmulet(player) ? 100 : 0);
    }

    /** Тратит один аметист из инвентаря и возвращает полученную ману, 0 если аметиста нет. */
    static double feed(ServerPlayer player) {
        Item[] fuel = {Items.AMETHYST_SHARD, Content.CRYSTAL.get(), Items.AMETHYST_BLOCK};
        double[] value = {25, 50, 100};
        Inventory inventory = player.getInventory();
        for (int f = 0; f < fuel.length; f++) {
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                if (stack.is(fuel[f])) {
                    stack.shrink(1);
                    return value[f];
                }
            }
        }
        return 0;
    }
}

package dev.runeweave.game;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;

/**
 * Топливо чар - аметист. Внутри счёт идёт в сотых долях осколка.
 * Неизрасходованная часть предмета остаётся в "заряде" игрока и не пропадает.
 */
public final class Ether {
    private Ether() {}

    public static final int SHARD = 100;
    public static final int CRYSTAL = 200;
    public static final int BLOCK = 400;
    /** Общее удорожание всех чар относительно базовых цен рун. */
    public static final int BASE_PRICE = 5;

    private static boolean has(Player player, Item item) {
        return player.getInventory().countItem(item) > 0;
    }

    static boolean isFuel(ItemStack stack) {
        return stack.is(Items.AMETHYST_SHARD) || stack.is(Content.CRYSTAL.get()) || stack.is(Items.AMETHYST_BLOCK);
    }

    /** Талисман в левой руке или пустой стак. */
    public static ItemStack talisman(Player player) {
        ItemStack stack = player.getOffhandItem();
        return stack.getItem() instanceof TalismanItem ? stack : ItemStack.EMPTY;
    }

    /** Сколько даст один предмет; амулет добавляет десятую часть. 0 - это не топливо. */
    static double gain(Player player, ItemStack stack) {
        int value = stack.is(Items.AMETHYST_SHARD) ? SHARD
                : stack.is(Content.CRYSTAL.get()) ? CRYSTAL
                : stack.is(Items.AMETHYST_BLOCK) ? BLOCK : 0;
        return has(player, Content.AMULET.get()) ? value * 1.1 : value;
    }

    /** Доступное чарам: талисман в левой руке, иначе заряд и аметист из инвентаря. */
    public static double total(Player player, double charge) {
        ItemStack talisman = talisman(player);
        if (!talisman.isEmpty()) return TalismanItem.stored(talisman);
        Inventory inventory = player.getInventory();
        double sum = charge;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            sum += gain(player, stack) * stack.getCount();
        }
        return sum;
    }

    /** Множитель цены: настройка мира, кольцо (-10%), мантии и мастерство (-2% за уровень). */
    public static double costFactor(Player player, int level) {
        double factor = Config.SPEC.isLoaded() ? Config.COST.get() : 1;
        factor *= BASE_PRICE;
        if (has(player, Content.RING.get())) factor *= 0.9;
        return factor * Armor.costFactor(player) * (1 - 0.02 * level);
    }

    /** Берёт один предмет: сначала осколки, потом кристаллы и блоки. Возвращает полученное или 0. */
    static double consumeOne(Player player) {
        Item[] order = {Items.AMETHYST_SHARD, Content.CRYSTAL.get(), Items.AMETHYST_BLOCK};
        Inventory inventory = player.getInventory();
        for (Item item : order) {
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                if (stack.is(item)) {
                    double gain = gain(player, stack);
                    stack.shrink(1);
                    return gain;
                }
            }
        }
        return 0;
    }

    /** "1.25" осколка из внутренних единиц. */
    public static String shards(double units) {
        String text = String.format(Locale.ROOT, "%.2f", units / SHARD);
        return text.replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}

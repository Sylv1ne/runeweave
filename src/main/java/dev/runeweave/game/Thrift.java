package dev.runeweave.game;

import dev.runeweave.RuneWeave;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Зачарование «Бережливое плетение» на посох: -2/4/7% цены чар из посоха. */
public final class Thrift {
    private Thrift() {}

    public static final ResourceKey<Enchantment> KEY =
            ResourceKey.create(Registries.ENCHANTMENT, RuneWeave.id("thrift"));

    private static final double[] DISCOUNT = {0, 0.02, 0.04, 0.07};

    public static double costFactor(ItemStack stack) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (var entry : enchantments.entrySet()) {
            if (entry.getKey().is(KEY)) {
                return 1 - DISCOUNT[Math.max(0, Math.min(DISCOUNT.length - 1, entry.getIntValue()))];
            }
        }
        return 1;
    }
}

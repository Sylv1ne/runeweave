package dev.runeweave.game;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Бонусы мантий: каждая часть удешевляет чары, полный комплект архимага даёт дальность. */
public final class Armor {
    private Armor() {}

    public static final double APPRENTICE_DISCOUNT = 0.01;
    public static final double ARCHMAGE_DISCOUNT = 0.025;
    public static final int ARCHMAGE_RANGE = 8;

    private static final EquipmentSlot[] SLOTS =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Множитель цены от надетых мантий. */
    public static double costFactor(Player player) {
        double discount = 0;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof MageArmorItem armor) {
                discount += armor.archmage() ? ARCHMAGE_DISCOUNT : APPRENTICE_DISCOUNT;
            }
        }
        return 1 - discount;
    }

    public static boolean fullArchmage(Player player) {
        for (EquipmentSlot slot : SLOTS) {
            if (!(player.getItemBySlot(slot).getItem() instanceof MageArmorItem armor) || !armor.archmage()) {
                return false;
            }
        }
        return true;
    }
}

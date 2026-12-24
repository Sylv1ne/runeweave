package dev.runeweave.game;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class MageArmorItem extends ArmorItem {
    private final boolean archmage;

    public MageArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties, boolean archmage) {
        super(material, type, properties);
        this.archmage = archmage;
    }

    public boolean archmage() {
        return archmage;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        double discount = archmage ? Armor.ARCHMAGE_DISCOUNT : Armor.APPRENTICE_DISCOUNT;
        lines.add(Component.translatable("runeweave.armor.discount", String.valueOf(Math.round(discount * 1000) / 10.0).replace(".0", ""))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        if (archmage) {
            lines.add(Component.translatable("runeweave.armor.set", Armor.ARCHMAGE_RANGE)
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}

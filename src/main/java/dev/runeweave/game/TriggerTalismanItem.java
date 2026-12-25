package dev.runeweave.game;

import dev.runeweave.core.Rune;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Активный талисман: записанное заклинание срабатывает само, пока вещь лежит в инвентаре. */
public class TriggerTalismanItem extends Item {
    public enum Trigger { FALL, HURT, SNEAK, FIRE, LOW_HEALTH, ATTACK }

    private final Trigger trigger;

    public TriggerTalismanItem(Properties properties, Trigger trigger) {
        super(properties);
        this.trigger = trigger;
    }

    public Trigger trigger() {
        return trigger;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        List<String> spell = stack.getOrDefault(Content.SPELL.get(), List.of());
        for (int i = 0; i < Math.min(spell.size(), 8); i++) {
            lines.add(Component.literal((i + 1) + ". " + Rune.describe(spell.get(i))).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (spell.size() > 8) lines.add(Component.literal("… +" + (spell.size() - 8)).withStyle(ChatFormatting.DARK_GRAY));
    }
}

package dev.runeweave.game;

import dev.runeweave.client.ClientHooks;
import dev.runeweave.core.Examples;
import dev.runeweave.core.Rune;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Бумага с готовым заклинанием: названия рун по порядку и их узоры. */
public class SpellNoteItem extends Item {
    public SpellNoteItem(Properties properties) {
        super(properties);
    }

    private static Examples.Example preset(ItemStack stack) {
        return Examples.byId(stack.getOrDefault(Content.PRESET.get(), ""));
    }

    @Override
    public Component getName(ItemStack stack) {
        Examples.Example e = preset(stack);
        if (e == null) return super.getName(stack);
        return Component.translatable("runeweave.note.named", e.title());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Examples.Example e = preset(stack);
        if (level.isClientSide && e != null) ClientHooks.openNote(e.id());
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Examples.Example e = preset(stack);
        if (e == null) return;
        for (int i = 0; i < e.program().size(); i++) {
            lines.add(Component.literal((i + 1) + ". " + Rune.describe(e.program().get(i)))
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}

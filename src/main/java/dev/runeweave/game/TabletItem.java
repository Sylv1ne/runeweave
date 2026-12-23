package dev.runeweave.game;

import dev.runeweave.client.ClientHooks;
import dev.runeweave.core.Rune;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Хранит заклинание: ПКМ творит, Shift+ПКМ открывает холст. */
public class TabletItem extends Item {
    public TabletItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (level.isClientSide) {
                ClientHooks.openCanvasWith(stack.getOrDefault(Content.SPELL.get(), List.of()),
                        stack.getOrDefault(Content.LAYOUT.get(), List.of()));
            }
        } else if (player instanceof ServerPlayer server) {
            List<String> spell = stack.getOrDefault(Content.SPELL.get(), List.of());
            if (spell.isEmpty()) {
                server.displayClientMessage(Component.translatable("runeweave.tablet.empty"), true);
            } else {
                Casting.cast(server, spell);
                player.getCooldowns().addCooldown(this, 10);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        List<String> spell = stack.getOrDefault(Content.SPELL.get(), List.of());
        for (int i = 0; i < Math.min(spell.size(), 8); i++) {
            lines.add(Component.literal((i + 1) + ". " + Rune.describe(spell.get(i))).withStyle(ChatFormatting.GRAY));
        }
        if (spell.size() > 8) lines.add(Component.literal("… +" + (spell.size() - 8)).withStyle(ChatFormatting.DARK_GRAY));
    }
}

package dev.runeweave.game;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Талисман: в левой руке чары берут осколки из него. Заряжается на зарядном алтаре. */
public class TalismanItem extends Item {
    public static final int CAPACITY = 128 * Ether.SHARD;

    public TalismanItem(Properties properties) {
        super(properties);
    }

    public static int stored(ItemStack stack) {
        return stack.getOrDefault(Content.STORED.get(), 0);
    }

    public static void setStored(ItemStack stack, int value) {
        stack.set(Content.STORED.get(), Math.max(0, Math.min(CAPACITY, value)));
    }

    /** Талисман с записанным заклинанием творит его из правой руки; в левой он только топливо. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        List<String> spell = stack.getOrDefault(Content.SPELL.get(), List.of());
        if (hand != InteractionHand.MAIN_HAND || spell.isEmpty()) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer server) {
            Casting.cast(server, spell);
            player.getCooldowns().addCooldown(this, 10);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.min(13, Math.round(13f * stored(stack) / CAPACITY));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xB38EF3;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("runeweave.talisman.stored", Ether.shards(stored(stack)),
                Ether.shards(CAPACITY)).withStyle(ChatFormatting.LIGHT_PURPLE));
        lines.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}

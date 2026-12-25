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
    private final int tier;

    public TalismanItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    /** Ступень 1..4. */
    public int tier() {
        return tier;
    }

    /** 128, 256, 512 или 1024 осколка. */
    public int capacity() {
        return (128 << (tier - 1)) * Ether.SHARD;
    }

    public static int capacity(ItemStack stack) {
        return stack.getItem() instanceof TalismanItem talisman ? talisman.capacity() : 0;
    }

    /** Переносит запас, заклинание и цвет на новую вещь. */
    static void carry(ItemStack from, ItemStack to) {
        if (from.has(Content.STORED.get())) to.set(Content.STORED.get(), stored(from));
        if (from.has(Content.SPELL.get())) to.set(Content.SPELL.get(), from.get(Content.SPELL.get()));
        if (from.has(Content.COLOR.get())) to.set(Content.COLOR.get(), from.get(Content.COLOR.get()));
    }

    public static int stored(ItemStack stack) {
        return stack.getOrDefault(Content.STORED.get(), 0);
    }

    public static void setStored(ItemStack stack, int value) {
        stack.set(Content.STORED.get(), Math.max(0, Math.min(capacity(stack), value)));
    }

    /** Талисман с записанным заклинанием творит его из правой руки; в левой он только топливо. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        List<String> spell = stack.getOrDefault(Content.SPELL.get(), List.of());
        if (hand != InteractionHand.MAIN_HAND || spell.isEmpty()) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer server) {
            Casting.cast(server, spell, 1, Casting.tint(stack));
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
        return Math.min(13, Math.round(13f * stored(stack) / capacity()));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return stack.getOrDefault(Content.COLOR.get(), 0xB38EF3);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("runeweave.talisman.stored", Ether.shards(stored(stack)),
                Ether.shards(capacity())).withStyle(ChatFormatting.LIGHT_PURPLE));
        lines.add(Component.translatable("item.runeweave.talisman.hint").withStyle(ChatFormatting.GRAY));
    }
}

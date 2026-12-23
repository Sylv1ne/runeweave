package dev.runeweave.game;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Фляга эфира: Shift+ПКМ пересыпает в неё аметист. Чары тратят сначала её. */
public class VialItem extends Item {
    public static final int CAPACITY = 32 * Ether.SHARD;
    private static final int PER_USE = 8;

    public VialItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server && player.isShiftKeyDown()) {
            int stored = stack.getOrDefault(Content.STORED.get(), 0);
            int before = stored;
            // предмет берётся, только если поместится даже самый крупный (блок с амулетом)
            for (int i = 0; i < PER_USE && stored + Ether.BLOCK * 5 / 4 <= CAPACITY; i++) {
                double gain = Ether.consumeOne(server);
                if (gain == 0) break;
                stored += (int) gain;
            }
            if (stored == before) return InteractionResultHolder.fail(stack);
            stack.set(Content.STORED.get(), stored);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 1.0f, 1.2f);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("runeweave.vial.stored", Ether.shards(stack.getOrDefault(Content.STORED.get(), 0)),
                Ether.shards(CAPACITY)).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}

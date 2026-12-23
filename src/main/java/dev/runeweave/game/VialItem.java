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

/** Запас маны: Shift+ПКМ наполняет из своей, ПКМ выпивает. */
public class VialItem extends Item {
    public static final int CAPACITY = 300;

    public VialItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            int stored = stack.getOrDefault(Content.STORED.get(), 0);
            double mana = Casting.mana(server);
            int moved = player.isShiftKeyDown()
                    ? -Math.min((int) mana, CAPACITY - stored)
                    : Math.min(stored, (int) Math.max(0, Magic.maxMana(server) - mana));
            if (moved == 0) return InteractionResultHolder.fail(stack);
            stack.set(Content.STORED.get(), stored - moved);
            Casting.setMana(server, mana + moved);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 1.0f, moved > 0 ? 1.6f : 0.8f);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("runeweave.vial.stored", stack.getOrDefault(Content.STORED.get(), 0),
                CAPACITY).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("runeweave.vial.hint").withStyle(ChatFormatting.GRAY));
    }
}

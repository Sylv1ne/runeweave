package dev.runeweave.game;

import dev.runeweave.core.Knowledge;
import dev.runeweave.core.Rune;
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
import java.util.Random;

/** Открывает две случайные неизученные руны. */
public class ScrollItem extends Item {
    private final boolean ancient;

    public ScrollItem(Properties properties, boolean ancient) {
        super(properties);
        this.ancient = ancient;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            List<Rune> found = Knowledge.pick(Magic.known(server), ancient, 2, new Random());
            if (found.isEmpty()) {
                server.displayClientMessage(Component.translatable("runeweave.scroll.nothing"), true);
                return InteractionResultHolder.fail(stack);
            }
            Magic.learn(server, found);
            for (Rune rune : found) {
                server.displayClientMessage(Component.translatable("runeweave.scroll.learned", rune.ru)
                        .withStyle(ChatFormatting.LIGHT_PURPLE), false);
            }
            stack.consume(1, player);
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 0.6f, 1.5f);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(ancient ? "runeweave.scroll.ancient_hint" : "runeweave.scroll.hint")
                .withStyle(ChatFormatting.GRAY));
    }
}

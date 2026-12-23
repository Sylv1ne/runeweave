package dev.runeweave.game;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Камень возврата: Shift+ПКМ запоминает место, ПКМ переносит туда за 30 маны. */
public class RecallStoneItem extends Item {
    private static final int COST = 30;

    public RecallStoneItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            GlobalPos anchor = stack.get(Content.ANCHOR.get());
            if (player.isShiftKeyDown()) {
                stack.set(Content.ANCHOR.get(), GlobalPos.of(level.dimension(), player.blockPosition()));
                player.displayClientMessage(Component.translatable("runeweave.recall.bound"), true);
            } else if (anchor == null) {
                player.displayClientMessage(Component.translatable("runeweave.recall.empty"), true);
            } else if (!anchor.dimension().equals(level.dimension())) {
                player.displayClientMessage(Component.translatable("runeweave.recall.dimension"), true);
            } else {
                BlockPos pos = anchor.pos();
                Vec3 to = new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                if (!level.noCollision(player, player.getBoundingBox().move(to.subtract(player.position())))) {
                    player.displayClientMessage(Component.translatable("runeweave.error.blocked"), true);
                } else if (!Casting.spend(server, COST, 1)) {
                    player.displayClientMessage(Component.translatable("runeweave.error.mana"), true);
                } else {
                    server.serverLevel().sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1,
                            player.getZ(), 40, 0.3, 0.6, 0.3, 0.4);
                    server.teleportTo(to.x, to.y, to.z);
                    server.fallDistance = 0;
                    level.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.0f);
                    player.getCooldowns().addCooldown(this, 200);
                    Casting.sync(server);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        GlobalPos anchor = stack.get(Content.ANCHOR.get());
        if (anchor != null) {
            BlockPos p = anchor.pos();
            lines.add(Component.literal(p.getX() + " " + p.getY() + " " + p.getZ()).withStyle(ChatFormatting.AQUA));
        }
        lines.add(Component.translatable("runeweave.recall.hint").withStyle(ChatFormatting.GRAY));
    }
}

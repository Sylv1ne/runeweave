package dev.runeweave.game;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Зарядный алтарь. ПКМ талисманом кладёт его, ПКМ аметистом переливает в талисман,
 * ПКМ пустой рукой забирает.
 */
public class ChargerBlock extends Block implements EntityBlock {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 12, 16);

    public ChargerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChargerBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ChargerBlockEntity charger)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (held.getItem() instanceof TalismanItem) {
            if (!charger.talisman().isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!level.isClientSide) {
                charger.setTalisman(held.split(1));
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!Ether.isFuel(held)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        // аметист всегда "съедает" клик, чтобы блок аметиста не ставился поверх алтаря
        if (player instanceof ServerPlayer server) pour(server, charger, held, (ServerLevel) level, pos);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void pour(ServerPlayer player, ChargerBlockEntity charger, ItemStack held,
                             ServerLevel level, BlockPos pos) {
        ItemStack talisman = charger.talisman();
        if (talisman.isEmpty()) {
            player.displayClientMessage(Component.translatable("runeweave.charger.empty"), true);
            return;
        }
        int stored = TalismanItem.stored(talisman);
        int capacity = TalismanItem.capacity(talisman);
        int room = capacity - stored;
        if (room <= 0) {
            player.displayClientMessage(Component.translatable("runeweave.charger.full"), true);
            return;
        }
        int gain = (int) Ether.gain(player, held);
        int added = Math.min(room, gain);
        TalismanItem.setStored(talisman, stored + added);
        if (!player.hasInfiniteMaterials()) {
            held.shrink(1);
            // то, что не поместилось, не пропадает
            if (gain > added) Casting.setCharge(player, Casting.charge(player) + gain - added);
        }
        charger.changed();
        level.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                8, 0.2, 0.15, 0.2, 0);
        float pitch = 0.6f + 1.2f * (stored + added) / capacity;
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, pitch);
        player.displayClientMessage(Component.translatable("runeweave.talisman.stored",
                Ether.shards(stored + added), Ether.shards(capacity)), true);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ChargerBlockEntity charger) || charger.talisman().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemStack talisman = charger.talisman();
            charger.setTalisman(ItemStack.EMPTY);
            if (!player.getInventory().add(talisman)) player.drop(talisman, false);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 1.0f, 1.2f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ChargerBlockEntity charger
                && !charger.talisman().isEmpty()) {
            Block.popResource(level, pos, charger.talisman());
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Компаратор показывает, насколько заряжен талисман. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof ChargerBlockEntity charger) || charger.talisman().isEmpty()) return 0;
        return 1 + 14 * TalismanItem.stored(charger.talisman()) / TalismanItem.capacity(charger.talisman());
    }
}

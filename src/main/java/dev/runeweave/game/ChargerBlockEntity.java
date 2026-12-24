package dev.runeweave.game;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Хранит лежащий на алтаре талисман. */
public class ChargerBlockEntity extends BlockEntity {
    private ItemStack talisman = ItemStack.EMPTY;

    public ChargerBlockEntity(BlockPos pos, BlockState state) {
        super(Content.CHARGER_ENTITY.get(), pos, state);
    }

    public ItemStack talisman() {
        return talisman;
    }

    void setTalisman(ItemStack stack) {
        talisman = stack;
        changed();
    }

    /** Сохранить и отправить клиентам. */
    void changed() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        // ключ пишется всегда: пустой пакет клиент бы проигнорировал
        tag.put("talisman", talisman.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        talisman = ItemStack.parseOptional(registries, tag.getCompound("talisman"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}

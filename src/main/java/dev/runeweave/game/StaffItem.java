package dev.runeweave.game;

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

import java.util.ArrayList;
import java.util.List;

/** Посох: четыре заклинания и скидка 5%. Shift+ПКМ меняет ячейку, ПКМ творит. */
public class StaffItem extends Item {
    public static final int SLOTS = 4;
    private static final double DISCOUNT = 0.95;

    public StaffItem(Properties properties) {
        super(properties);
    }

    /** У посоха нет прочности, поэтому стол зачарований надо разрешить явно. */
    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public int getEnchantmentValue() {
        return 15;
    }

    public static int slot(ItemStack stack) {
        return Math.floorMod(stack.getOrDefault(Content.SLOT.get(), 0), SLOTS);
    }

    public static SpellData active(ItemStack stack) {
        List<SpellData> book = stack.getOrDefault(Content.BOOK.get(), List.of());
        int slot = slot(stack);
        return slot < book.size() ? book.get(slot) : SpellData.EMPTY;
    }

    public static void write(ItemStack stack, SpellData data) {
        List<SpellData> book = new ArrayList<>(stack.getOrDefault(Content.BOOK.get(), List.of()));
        while (book.size() < SLOTS) book.add(SpellData.EMPTY);
        book.set(slot(stack), data);
        stack.set(Content.BOOK.get(), List.copyOf(book));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                stack.set(Content.SLOT.get(), (slot(stack) + 1) % SLOTS);
                SpellData data = active(stack);
                player.displayClientMessage(Component.translatable("runeweave.staff.slot",
                        slot(stack) + 1, SLOTS, data.program().size()), true);
            }
        } else if (active(stack).program().isEmpty()) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("runeweave.tablet.empty"), true);
        } else if (player instanceof ServerPlayer server) {
            Casting.cast(server, active(stack).program(), DISCOUNT * Thrift.costFactor(stack),
                    Casting.tint(stack));
            player.getCooldowns().addCooldown(this, 10);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        List<SpellData> book = stack.getOrDefault(Content.BOOK.get(), List.of());
        for (int i = 0; i < SLOTS; i++) {
            List<String> program = i < book.size() ? book.get(i).program() : List.of();
            String text = (i == slot(stack) ? "▶ " : "  ") + (i + 1) + ": " + (program.isEmpty() ? "—"
                    : Rune.describe(program.get(program.size() - 1)) + " (" + program.size() + ")");
            lines.add(Component.literal(text).withStyle(i == slot(stack)
                    ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_GRAY));
        }
    }
}

package dev.runeweave.client;

import dev.runeweave.RuneWeave;
import dev.runeweave.game.Content;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Полоска маны в левом нижнем углу, пока в руках вещь мага или мана неполная. */
@EventBusSubscriber(modid = RuneWeave.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HudLayer {
    private HudLayer() {}

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, RuneWeave.id("mana"), HudLayer::render);
    }

    private static boolean magical(ItemStack stack) {
        return stack.is(Content.STYLUS.get()) || stack.is(Content.TABLET.get()) || stack.is(Content.STAFF.get())
                || stack.is(Content.VIAL.get()) || stack.is(Content.RECALL.get());
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isSpectator() || player.isCreative()) return;
        if (!magical(player.getMainHandItem()) && !magical(player.getOffhandItem())
                && ClientState.mana >= ClientState.maxMana) return;
        int y = g.guiHeight() - 12;
        int filled = (int) (60 * Math.max(0, Math.min(1, ClientState.mana / ClientState.maxMana)));
        g.fill(5, y - 1, 67, y + 7, 0xC0100C20);
        g.fillGradient(6, y, 6 + filled, y + 6, 0xFF6AB8C8, 0xFF2C54A8);
        g.drawString(minecraft.font, (int) ClientState.mana + "/" + (int) ClientState.maxMana
                + " · " + ClientState.level, 71, y - 1, 0xFF9CD8EC);
    }
}

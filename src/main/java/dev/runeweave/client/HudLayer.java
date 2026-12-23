package dev.runeweave.client;

import dev.runeweave.RuneWeave;
import dev.runeweave.game.Content;
import dev.runeweave.game.Ether;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Запас аметиста в левом нижнем углу, пока в руках вещь мага. */
@EventBusSubscriber(modid = RuneWeave.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HudLayer {
    private HudLayer() {}

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, RuneWeave.id("mana"), HudLayer::render);
    }

    private static boolean magical(ItemStack stack) {
        return stack.is(Content.STYLUS.get()) || stack.is(Content.TABLET.get()) || stack.is(Content.STAFF.get())
                || stack.is(Content.VIAL.get());
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isSpectator() || player.isCreative()) return;
        if (!magical(player.getMainHandItem()) && !magical(player.getOffhandItem())) return;
        g.drawString(minecraft.font, "Аметист: " + Ether.shards(ClientKnowledge.available()),
                6, g.guiHeight() - 12, 0xFFC8A0F0);
    }
}

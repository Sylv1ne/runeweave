package dev.runeweave.client;

import dev.runeweave.RuneWeave;
import dev.runeweave.game.Content;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = RuneWeave.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Renderers {
    private Renderers() {}

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Content.CHARGER_ENTITY.get(), ChargerRenderer::new);
    }
}

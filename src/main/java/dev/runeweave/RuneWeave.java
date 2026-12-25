package dev.runeweave;

import dev.runeweave.game.Casting;
import dev.runeweave.game.Config;
import dev.runeweave.game.Content;
import dev.runeweave.game.Loot;
import dev.runeweave.game.Net;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(RuneWeave.ID)
public class RuneWeave {
    public static final String ID = "runeweave";

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    public RuneWeave(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        Content.register(modBus);
        modBus.addListener(Net::register);
        NeoForge.EVENT_BUS.addListener(Casting::onServerTick);
        NeoForge.EVENT_BUS.addListener(Casting::onDamage);
        NeoForge.EVENT_BUS.addListener(Casting::onDeath);
        NeoForge.EVENT_BUS.addListener(dev.runeweave.game.Triggers::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(Casting::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(Casting::onLogout);
        NeoForge.EVENT_BUS.addListener(Casting::onCommands);
        NeoForge.EVENT_BUS.addListener(Casting::onLogin);
        NeoForge.EVENT_BUS.addListener(Loot::onLoad);
    }
}

package dev.runeweave.client;

import net.minecraft.client.Minecraft;

import java.util.List;

public final class ClientHooks {
    private ClientHooks() {}

    public static void openCanvas() {
        Minecraft.getInstance().setScreen(new CanvasScreen());
    }

    public static void openCanvasWith(List<String> spell) {
        ClientState.draft.clear();
        spell.forEach(ClientState::add);
        openCanvas();
    }

    public static void openCodex(boolean creative) {
        Minecraft.getInstance().setScreen(new CodexScreen(null, creative));
    }

    public static void openNote(String preset) {
        var example = dev.runeweave.core.Examples.byId(preset);
        if (example != null) Minecraft.getInstance().setScreen(new NoteScreen(example));
    }
}

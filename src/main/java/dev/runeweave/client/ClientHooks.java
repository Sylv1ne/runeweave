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
        for (String s : spell) ClientState.draft.add(new ClientState.Drawn(s, null));
        openCanvas();
    }

    public static void openCodex() {
        Minecraft.getInstance().setScreen(new CodexScreen(null));
    }
}

package dev.runeweave.client;

import dev.runeweave.core.Hex;

import java.util.ArrayList;
import java.util.List;

/** Данные клиента без классов Minecraft, чтобы класс можно было загрузить где угодно. */
public final class ClientState {
    private ClientState() {}

    public static volatile double mana = 100;

    /** Руна в черновике. path == null, если руны нет на холсте (загружена из таблички). */
    public record Drawn(String signature, List<Hex.Point> path) {}

    /** Черновик переживает закрытие холста. */
    public static final List<Drawn> draft = new ArrayList<>();
}

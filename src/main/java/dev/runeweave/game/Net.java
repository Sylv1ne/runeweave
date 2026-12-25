package dev.runeweave.game;

import dev.runeweave.RuneWeave;
import dev.runeweave.client.ClientState;
import dev.runeweave.core.Layout;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.List;

public final class Net {
    private Net() {}

    private static final StreamCodec<ByteBuf, List<String>> PROGRAM =
            ByteBufCodecs.stringUtf8(128).apply(ByteBufCodecs.list(Casting.MAX_PROGRAM));

    /** Пакет от клиента не должен превышать 32 КБ, поэтому длинные рисунки не пересылаются. */
    public static final int LAYOUT_BUDGET = 16000;

    public record Submit(List<String> program) implements CustomPacketPayload {
        public static final Type<Submit> TYPE = new Type<>(RuneWeave.id("submit"));
        public static final StreamCodec<ByteBuf, Submit> CODEC = StreamCodec.composite(
                PROGRAM, Submit::program, Submit::new);

        @Override
        public Type<Submit> type() {
            return TYPE;
        }
    }

    /** Сервер выкладывает заклинание на холст игрока. */
    public record Unfold(List<String> program) implements CustomPacketPayload {
        public static final Type<Unfold> TYPE = new Type<>(RuneWeave.id("unfold"));
        public static final StreamCodec<ByteBuf, Unfold> CODEC = StreamCodec.composite(
                PROGRAM, Unfold::program, Unfold::new);

        @Override
        public Type<Unfold> type() {
            return TYPE;
        }
    }

    public record Charge(double value, int level) implements CustomPacketPayload {
        public static final Type<Charge> TYPE = new Type<>(RuneWeave.id("charge"));
        public static final StreamCodec<ByteBuf, Charge> CODEC = StreamCodec.composite(
                ByteBufCodecs.DOUBLE, Charge::value, ByteBufCodecs.VAR_INT, Charge::level, Charge::new);

        @Override
        public Type<Charge> type() {
            return TYPE;
        }
    }

    public record Known(List<String> runes) implements CustomPacketPayload {
        public static final Type<Known> TYPE = new Type<>(RuneWeave.id("known"));
        public static final StreamCodec<ByteBuf, Known> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Known::runes, Known::new);

        @Override
        public Type<Known> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("6");
        registrar.playToServer(Submit.TYPE, Submit.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) handle(player, payload);
        });
        registrar.playToClient(Unfold.TYPE, Unfold.CODEC,
                (payload, context) -> ClientState.load(payload.program(), List.of()));
        registrar.playToClient(Charge.TYPE, Charge.CODEC, (payload, context) -> {
            ClientState.charge = payload.value();
            ClientState.level = payload.level();
        });
        registrar.playToClient(Known.TYPE, Known.CODEC,
                (payload, context) -> ClientState.known = java.util.Set.copyOf(payload.runes()));
    }

    private static void handle(ServerPlayer player, Submit payload) {
        // Холст открывается только стилом, без вещи мага заклинание не принимается.
        if ((focus(player.getMainHandItem()) || focus(player.getOffhandItem()))
                && !player.getCooldowns().isOnCooldown(Content.STYLUS.get())) {
            player.getCooldowns().addCooldown(Content.STYLUS.get(), 10);
            // цвет берётся у вещи в руках, окрашенной красителем
            int tint = Casting.tint(player.getMainHandItem());
            if (tint < 0) tint = Casting.tint(player.getOffhandItem());
            Casting.cast(player, payload.program(), 1, tint);
        }
    }

    private static boolean focus(ItemStack stack) {
        return stack.is(Content.STYLUS.get()) || stack.is(Content.TABLET.get()) || stack.is(Content.STAFF.get());
    }
}

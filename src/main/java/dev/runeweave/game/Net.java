package dev.runeweave.game;

import dev.runeweave.RuneWeave;
import dev.runeweave.client.ClientState;
import dev.runeweave.core.Layout;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.List;

public final class Net {
    private Net() {}

    private static final StreamCodec<ByteBuf, List<String>> PROGRAM =
            ByteBufCodecs.stringUtf8(128).apply(ByteBufCodecs.list(Casting.MAX_PROGRAM));

    private static final StreamCodec<ByteBuf, List<String>> LAYOUT =
            ByteBufCodecs.stringUtf8(Layout.MAX_LENGTH).apply(ByteBufCodecs.list(Casting.MAX_PROGRAM));

    public static final int CAST = 0, SAVE = 1, STOP = 2;
    /** Пакет от клиента не должен превышать 32 КБ, поэтому длинные рисунки не пересылаются. */
    public static final int LAYOUT_BUDGET = 16000;

    public record Submit(List<String> program, List<String> layout, int mode) implements CustomPacketPayload {
        public static final Type<Submit> TYPE = new Type<>(RuneWeave.id("submit"));
        public static final StreamCodec<ByteBuf, Submit> CODEC = StreamCodec.composite(
                PROGRAM, Submit::program,
                LAYOUT, Submit::layout,
                ByteBufCodecs.VAR_INT, Submit::mode,
                Submit::new);

        @Override
        public Type<Submit> type() {
            return TYPE;
        }
    }

    public record Mana(double value, double max, int level) implements CustomPacketPayload {
        public static final Type<Mana> TYPE = new Type<>(RuneWeave.id("mana"));
        public static final StreamCodec<ByteBuf, Mana> CODEC = StreamCodec.composite(
                ByteBufCodecs.DOUBLE, Mana::value, ByteBufCodecs.DOUBLE, Mana::max,
                ByteBufCodecs.VAR_INT, Mana::level, Mana::new);

        @Override
        public Type<Mana> type() {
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
        PayloadRegistrar registrar = event.registrar("3");
        registrar.playToServer(Submit.TYPE, Submit.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) handle(player, payload);
        });
        registrar.playToClient(Mana.TYPE, Mana.CODEC, (payload, context) -> {
            ClientState.mana = payload.value();
            ClientState.maxMana = payload.max();
            ClientState.level = payload.level();
        });
        registrar.playToClient(Known.TYPE, Known.CODEC,
                (payload, context) -> ClientState.known = java.util.Set.copyOf(payload.runes()));
    }

    private static void handle(ServerPlayer player, Submit payload) {
        if (payload.mode() == STOP) {
            Casting.stop(player);
            return;
        }
        if (payload.mode() == SAVE) {
            save(player, payload);
            return;
        }
        // Холст открывается стилом, табличкой или посохом, без них заклинание не принимается.
        if ((focus(player.getMainHandItem()) || focus(player.getOffhandItem()))
                && !player.getCooldowns().isOnCooldown(Content.STYLUS.get())) {
            player.getCooldowns().addCooldown(Content.STYLUS.get(), 10);
            Casting.cast(player, payload.program());
        }
    }

    private static boolean focus(ItemStack stack) {
        return stack.is(Content.STYLUS.get()) || stack.is(Content.TABLET.get()) || stack.is(Content.STAFF.get());
    }

    private static void save(ServerPlayer player, Submit payload) {
        SpellData data = new SpellData(List.copyOf(payload.program()), List.copyOf(payload.layout()));
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.is(Content.TABLET.get())) {
                stack.set(Content.SPELL.get(), data.program());
                stack.set(Content.LAYOUT.get(), data.layout());
            } else if (stack.is(Content.STAFF.get())) {
                StaffItem.write(stack, data);
            } else {
                continue;
            }
            player.displayClientMessage(Component.translatable("runeweave.tablet.saved"), true);
            return;
        }
        player.displayClientMessage(Component.translatable("runeweave.tablet.missing"), true);
    }
}

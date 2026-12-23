package dev.runeweave.game;

import dev.runeweave.RuneWeave;
import dev.runeweave.client.ClientState;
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

    /** save=false - сотворить, save=true - записать в табличку. */
    public record Submit(List<String> program, boolean save) implements CustomPacketPayload {
        public static final Type<Submit> TYPE = new Type<>(RuneWeave.id("submit"));
        public static final StreamCodec<ByteBuf, Submit> CODEC = StreamCodec.composite(
                PROGRAM, Submit::program,
                ByteBufCodecs.BOOL, Submit::save,
                Submit::new);

        @Override
        public Type<Submit> type() {
            return TYPE;
        }
    }

    public record Mana(double value, double max) implements CustomPacketPayload {
        public static final Type<Mana> TYPE = new Type<>(RuneWeave.id("mana"));
        public static final StreamCodec<ByteBuf, Mana> CODEC =
                StreamCodec.composite(
                ByteBufCodecs.DOUBLE, Mana::value, ByteBufCodecs.DOUBLE, Mana::max, Mana::new);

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
        PayloadRegistrar registrar = event.registrar("2");
        registrar.playToServer(Submit.TYPE, Submit.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) handle(player, payload);
        });
        registrar.playToClient(Mana.TYPE, Mana.CODEC, (payload, context) -> {
            ClientState.mana = payload.value();
            ClientState.maxMana = payload.max();
        });
        registrar.playToClient(Known.TYPE, Known.CODEC,
                (payload, context) -> ClientState.known = java.util.Set.copyOf(payload.runes()));
    }

    private static void handle(ServerPlayer player, Submit payload) {
        if (payload.save()) {
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = player.getItemInHand(hand);
                if (stack.is(Content.TABLET.get())) {
                    stack.set(Content.SPELL.get(), List.copyOf(payload.program()));
                    player.displayClientMessage(Component.translatable("runeweave.tablet.saved"), true);
                    return;
                }
            }
            player.displayClientMessage(Component.translatable("runeweave.tablet.missing"), true);
            return;
        }
        // Холст открывается стилом или табличкой, без них заклинание не принимается.
        ItemStack held = player.getMainHandItem();
        ItemStack other = player.getOffhandItem();
        boolean focus = held.is(Content.STYLUS.get()) || held.is(Content.TABLET.get())
                || other.is(Content.STYLUS.get()) || other.is(Content.TABLET.get());
        if (focus && !player.getCooldowns().isOnCooldown(Content.STYLUS.get())) {
            player.getCooldowns().addCooldown(Content.STYLUS.get(), 10);
            Casting.cast(player, payload.program());
        }
    }
}

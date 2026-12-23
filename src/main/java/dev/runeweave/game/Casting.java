package dev.runeweave.game;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.runeweave.core.Knowledge;
import dev.runeweave.core.Spell;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Запуск заклинаний на сервере, ожидающие заклинания и мана. */
public final class Casting {
    private Casting() {}

    public static final double MAX_MANA = 100;
    public static final int MAX_PROGRAM = 256;

    private static final class Pending {
        final Spell spell;
        final ResourceKey<Level> dimension;
        int ticks;

        Pending(Spell spell, ResourceKey<Level> dimension, int ticks) {
            this.spell = spell;
            this.dimension = dimension;
            this.ticks = ticks;
        }
    }

    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final Map<UUID, Object> MEMORY = new HashMap<>();

    public static double mana(ServerPlayer player) {
        return player.getData(Content.MANA.get());
    }

    public static void setMana(ServerPlayer player, double value) {
        player.setData(Content.MANA.get(), Math.max(0, Math.min(Magic.maxMana(player), value)));
        sync(player);
    }

    private static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new Net.Mana(mana(player), Magic.maxMana(player)));
    }

    /** Новое заклинание отменяет то, что ещё ждёт. */
    public static void cast(ServerPlayer player, List<String> program) {
        if (program.isEmpty() || program.size() > MAX_PROGRAM || player.isSpectator() || !player.isAlive()) return;
        if (!Magic.unlockedAll(player)) {
            int unknown = Knowledge.firstUnknown(program, Magic.known(player));
            if (unknown >= 0) {
                player.displayClientMessage(Component.translatable("runeweave.unknown_rune", unknown + 1)
                        .withStyle(ChatFormatting.RED), false);
                return;
            }
        }
        PENDING.remove(player.getUUID());
        Spell spell = new Spell(program);
        Object remembered = MEMORY.get(player.getUUID());
        if (remembered != null) spell.memory(remembered);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE,
                SoundSource.PLAYERS, 0.8f, 1.3f);
        circle(player);
        resume(player, spell);
    }

    /** Магический круг у ног: два кольца и шестиугольник. */
    private static void circle(ServerPlayer player) {
        var level = player.serverLevel();
        double x = player.getX(), y = player.getY() + 0.1, z = player.getZ();
        for (int i = 0; i < 36; i++) {
            double a = i * Math.PI / 18;
            level.sendParticles(ParticleTypes.WITCH, x + Math.cos(a) * 1.3, y, z + Math.sin(a) * 1.3, 1, 0, 0, 0, 0);
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3, b = a + Math.PI / 3;
            for (int j = 0; j < 6; j++) {
                double t = j / 6.0;
                level.sendParticles(ParticleTypes.END_ROD,
                        x + (Math.cos(a) * (1 - t) + Math.cos(b) * t), y,
                        z + (Math.sin(a) * (1 - t) + Math.sin(b) * t), 1, 0, 0, 0, 0);
            }
        }
    }

    private static void resume(ServerPlayer player, Spell spell) {
        Spell.Result result = spell.run(new MinecraftHost(player));
        MEMORY.put(player.getUUID(), spell.memory());
        sync(player);
        switch (result.status()) {
            case WAITING -> PENDING.put(player.getUUID(),
                    new Pending(spell, player.level().dimension(), result.waitTicks()));
            case FAILED -> player.displayClientMessage(Component.translatable("runeweave.error",
                    result.failedRune(), Component.translatable("runeweave.error." + result.error()))
                    .withStyle(ChatFormatting.RED), false);
            case DONE -> { }
        }
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        for (UUID id : List.copyOf(PENDING.keySet())) {
            Pending pending = PENDING.get(id);
            if (pending == null || --pending.ticks > 0) continue;
            PENDING.remove(id);
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(id);
            if (player != null && player.isAlive() && player.level().dimension().equals(pending.dimension)) {
                resume(player, pending.spell);
            }
        }
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        double mana = mana(player), max = Magic.maxMana(player);
        // сама по себе мана копится медленно, основной источник - аметист
        if (mana < max && player.tickCount % 20 == 0) setMana(player, mana + (max > MAX_MANA ? 2 : 1));
        else if (mana > max) setMana(player, max);
        if (player.tickCount % 100 == 0) {
            sync(player);
            Magic.sync(player);
        }
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
            Magic.sync(player);
        }
    }

    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING.remove(event.getEntity().getUUID());
        MEMORY.remove(event.getEntity().getUUID());
    }

    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("runeweave")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("mana").executes(Casting::fill)));
    }

    private static int fill(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        setMana(context.getSource().getPlayerOrException(), MAX_MANA);
        return 1;
    }
}

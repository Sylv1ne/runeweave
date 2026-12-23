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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Запуск заклинаний на сервере, ожидающие заклинания и мана. */
public final class Casting {
    private Casting() {}

    public static final int MAX_PROGRAM = 512;
    public static final int MAX_LEVEL = 10;

    private static final class Pending {
        final Spell spell;
        final ResourceKey<Level> dimension;
        final double discount;
        int ticks;

        Pending(Spell spell, ResourceKey<Level> dimension, double discount, int ticks) {
            this.spell = spell;
            this.dimension = dimension;
            this.discount = discount;
            this.ticks = ticks;
        }
    }

    private static final Map<UUID, List<Pending>> PENDING = new HashMap<>();
    private static final Map<UUID, Object> MEMORY = new HashMap<>();
    private static final Map<UUID, Map<Integer, Object>> SLOTS = new HashMap<>();

    public static double mana(ServerPlayer player) {
        return player.getData(Content.MANA.get());
    }

    public static void setMana(ServerPlayer player, double value) {
        player.setData(Content.MANA.get(), Math.max(0, Math.min(Magic.maxMana(player), value)));
        sync(player);
    }

    static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player,
                new Net.Mana(mana(player), Magic.maxMana(player), level(player)));
    }

    /** Уровень мастерства растёт вместе с потраченной маной: 1 при 200, 10 при 20000. */
    public static int level(ServerPlayer player) {
        return Math.min(MAX_LEVEL, (int) Math.sqrt(player.getData(Content.SPENT.get()) / 200));
    }

    /** Списывает ману, при нехватке берёт аметист. false - маны не хватило. */
    static boolean spend(ServerPlayer player, double amount, double discount) {
        if (player.isCreative()) return true;
        amount *= discount * Config.COST.get();
        if (player.getInventory().countItem(Content.RING.get()) > 0) amount *= 0.8;
        double have = mana(player);
        while (have < amount) {
            double gain = Magic.feed(player);
            if (gain == 0) break;
            have = Math.min(Magic.maxMana(player), have + gain);
        }
        if (have < amount) {
            player.setData(Content.MANA.get(), have);
            return false;
        }
        player.setData(Content.MANA.get(), have - amount);
        int before = level(player);
        player.setData(Content.SPENT.get(), player.getData(Content.SPENT.get()) + amount);
        if (level(player) > before) {
            player.displayClientMessage(Component.translatable("runeweave.level_up", level(player))
                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
        return true;
    }

    public static void cast(ServerPlayer player, List<String> program) {
        cast(player, program, 1);
    }

    public static void cast(ServerPlayer player, List<String> program, double discount) {
        if (program.isEmpty() || program.size() > MAX_PROGRAM || player.isSpectator() || !player.isAlive()) return;
        if (!Magic.unlockedAll(player)) {
            int unknown = Knowledge.firstUnknown(program, Magic.known(player));
            if (unknown >= 0) {
                player.displayClientMessage(Component.translatable("runeweave.unknown_rune", unknown + 1)
                        .withStyle(ChatFormatting.RED), false);
                return;
            }
        }
        Spell spell = new Spell(program);
        spell.slots(SLOTS.computeIfAbsent(player.getUUID(), id -> new HashMap<>()));
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE,
                SoundSource.PLAYERS, 0.8f, 1.3f);
        circle(player);
        resume(player, spell, discount);
    }

    /** Прерывает все ожидающие заклинания игрока. */
    public static void stop(ServerPlayer player) {
        if (PENDING.remove(player.getUUID()) != null) {
            player.displayClientMessage(Component.translatable("runeweave.stopped"), true);
        }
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

    private static void resume(ServerPlayer player, Spell spell, double discount) {
        Object remembered = MEMORY.get(player.getUUID());
        if (remembered != null) spell.memory(remembered);
        Spell.Result result = spell.run(new MinecraftHost(player, discount));
        MEMORY.put(player.getUUID(), spell.memory());
        sync(player);
        switch (result.status()) {
            case WAITING -> {
                List<Pending> queue = PENDING.computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
                // самое старое уступает место новому
                while (queue.size() >= Config.WAITING.get()) queue.remove(0);
                queue.add(new Pending(spell, player.level().dimension(), discount, result.waitTicks()));
            }
            case FAILED -> player.displayClientMessage(Component.translatable("runeweave.error",
                    result.failedRune(), Component.translatable("runeweave.error." + result.error()))
                    .withStyle(ChatFormatting.RED), false);
            case DONE -> { }
        }
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        for (UUID id : List.copyOf(PENDING.keySet())) {
            List<Pending> queue = PENDING.get(id);
            if (queue == null) continue;
            List<Pending> due = new ArrayList<>();
            queue.removeIf(p -> --p.ticks <= 0 && due.add(p));
            if (queue.isEmpty()) PENDING.remove(id);
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(id);
            if (player == null || !player.isAlive()) continue;
            for (Pending p : due) {
                if (player.level().dimension().equals(p.dimension)) resume(player, p.spell, p.discount);
            }
        }
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        double mana = mana(player), max = Magic.maxMana(player);
        // основной источник - аметист, само копится медленно; мастерство и амулет ускоряют
        if (mana < max && player.tickCount % 20 == 0) {
            int regen = Config.REGEN.get();
            if (regen > 0) regen += level(player) / 5 + (Magic.hasAmulet(player) ? 1 : 0);
            setMana(player, mana + regen);
        } else if (mana > max) {
            setMana(player, max);
        }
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
        UUID id = event.getEntity().getUUID();
        PENDING.remove(id);
        MEMORY.remove(id);
        SLOTS.remove(id);
    }

    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("runeweave")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("mana").executes(Casting::fill)));
    }

    private static int fill(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        setMana(player, Magic.maxMana(player));
        return 1;
    }
}

package dev.runeweave.game;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.runeweave.core.Knowledge;
import dev.runeweave.core.Spell;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Запуск заклинаний на сервере, ожидающие заклинания и расход аметиста. */
public final class Casting {
    private Casting() {}

    public static final int MAX_PROGRAM = 512;
    public static final int MAX_LEVEL = 10;

    private static final class Pending {
        final Spell spell;
        final ResourceKey<Level> dimension;
        final double discount;
        final int tint;
        int ticks;

        Pending(Spell spell, ResourceKey<Level> dimension, double discount, int tint, int ticks) {
            this.tint = tint;
            this.spell = spell;
            this.dimension = dimension;
            this.discount = discount;
            this.ticks = ticks;
        }
    }

    private static final Map<UUID, List<Pending>> PENDING = new HashMap<>();
    private static final Map<UUID, Object> MEMORY = new HashMap<>();
    private static final Map<UUID, Map<Integer, Object>> SLOTS = new HashMap<>();

    public static double charge(ServerPlayer player) {
        return player.getData(Content.CHARGE.get());
    }

    static void setCharge(ServerPlayer player, double value) {
        player.setData(Content.CHARGE.get(), Math.max(0, value));
        sync(player);
    }

    static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new Net.Charge(charge(player), level(player)));
    }

    /** Уровень мастерства растёт с расходом: 1 после 10 осколков, 10 после 1000. */
    public static int level(ServerPlayer player) {
        return Math.min(MAX_LEVEL, (int) Math.sqrt(player.getData(Content.SPENT.get()) / 1000));
    }

    /**
     * С талисманом в левой руке тратится только он. Иначе расходуется заряд, затем аметист
     * из инвентаря, остаток предмета уходит в заряд. Если не хватает, забирается всё,
     * а недостающее оплачивается здоровьем. false - игрок этого не пережил.
     */
    /** Хватит ли аметиста на эту трату без доплаты здоровьем. */
    static boolean affords(ServerPlayer player, double amount, double discount) {
        if (player.isCreative()) return true;
        double price = amount * discount * Ether.costFactor(player, level(player));
        if (!Ether.talisman(player).isEmpty()) price = Math.ceil(price - 1e-6);
        return Ether.total(player, charge(player)) >= price - 1e-6;
    }

    static boolean spend(ServerPlayer player, double amount, double discount) {
        if (player.isCreative()) return true;
        int before = level(player);
        amount *= discount * Ether.costFactor(player, before);
        double charge = charge(player);
        double missing = 0;
        var talisman = Ether.talisman(player);
        if (!talisman.isEmpty()) {
            int price = (int) Math.ceil(amount - 1e-6);
            int stored = TalismanItem.stored(talisman);
            TalismanItem.setStored(talisman, stored - price);
            missing = Math.max(0, price - stored);
        } else {
            double need = amount - charge;
            while (need > 1e-6) {
                double gain = Ether.consumeOne(player);
                if (gain == 0) break;
                need -= gain;
            }
            player.setData(Content.CHARGE.get(), Math.max(0, -need));
            missing = Math.max(0, need);
        }
        if (missing > 1e-6) {
            amount -= missing; // мастерство растёт только от аметиста
            if (!payWithHealth(player, missing)) return false;
        }
        player.setData(Content.SPENT.get(), player.getData(Content.SPENT.get()) + amount);
        if (level(player) >= MAX_LEVEL) Awards.give(player, "mastery");
        if (level(player) > before) {
            player.displayClientMessage(Component.translatable("runeweave.level_up", level(player))
                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
        return true;
    }

    private static boolean payWithHealth(ServerPlayer player, double missing) {
        float damage = (float) (missing / Ether.SHARD * Config.HEALTH_PRICE.get());
        if (damage <= 0) return true;
        player.serverLevel().sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY() + 1,
                player.getZ(), 1 + (int) damage, 0.3, 0.4, 0.3, 0.1);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT,
                SoundSource.PLAYERS, 0.7f, 0.8f);
        if (damage < player.getHealth()) {
            player.setHealth(player.getHealth() - damage);
            Awards.give(player, "price_in_blood");
            return true;
        }
        player.hurt(player.damageSources().genericKill(), Float.MAX_VALUE);
        return false;
    }

    public static void cast(ServerPlayer player, List<String> program) {
        cast(player, program, 1, -1);
    }

    /** Цвет магии вещи или -1. */
    static int tint(ItemStack stack) {
        return stack.getOrDefault(Content.COLOR.get(), -1);
    }

    public static void cast(ServerPlayer player, List<String> program, double discount, int tint) {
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
        circle(player, tint);
        Awards.give(player, "first_cast");
        resume(player, spell, discount, tint);
    }

    /** Прерывает все ожидающие заклинания игрока. */
    public static void stop(ServerPlayer player) {
        if (PENDING.remove(player.getUUID()) != null) {
            player.displayClientMessage(Component.translatable("runeweave.stopped"), true);
        }
    }

    /** Магический круг у ног: два кольца и шестиугольник. */
    private static void circle(ServerPlayer player, int tint) {
        ParticleOptions ring = tint < 0 ? ParticleTypes.WITCH : MinecraftHost.dust(tint);
        ParticleOptions star = tint < 0 ? ParticleTypes.END_ROD : MinecraftHost.dust(tint);
        var level = player.serverLevel();
        double x = player.getX(), y = player.getY() + 0.1, z = player.getZ();
        for (int i = 0; i < 36; i++) {
            double a = i * Math.PI / 18;
            level.sendParticles(ring, x + Math.cos(a) * 1.3, y, z + Math.sin(a) * 1.3, 1, 0, 0, 0, 0);
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3, b = a + Math.PI / 3;
            for (int j = 0; j < 6; j++) {
                double t = j / 6.0;
                level.sendParticles(star,
                        x + (Math.cos(a) * (1 - t) + Math.cos(b) * t), y,
                        z + (Math.sin(a) * (1 - t) + Math.sin(b) * t), 1, 0, 0, 0, 0);
            }
        }
    }

    /** Ошибки самого составления, их заранее показывает холст. Промах прицела и т.п. не наказываются. */
    private static final Set<String> BROKEN = Set.of("underflow", "type", "unknown", "unclosed", "unopened",
            "zero", "math", "overflow", "recursion", "too_long");

    /** Взрыв сорвавшегося заклинания: ранит живых рядом, но не ломает блоки и лежащие вещи. */
    private static void backfire(ServerPlayer player) {
        var level = player.serverLevel();
        double x = player.getX(), y = player.getY() + 1, z = player.getZ();
        level.sendParticles(ParticleTypes.EXPLOSION, x, y, z, 6, 0.8, 0.5, 0.8, 0);
        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST,
                SoundSource.PLAYERS, 2, 0.6f);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(2.5))) {
            near.hurt(level.damageSources().explosion(null, null), near == player ? 6 : 4);
            near.push((near.getX() - x) * 0.3, 0.35, (near.getZ() - z) * 0.3);
            near.hurtMarked = true;
        }
    }

    private static void resume(ServerPlayer player, Spell spell, double discount, int tint) {
        Object remembered = MEMORY.get(player.getUUID());
        if (remembered != null) spell.memory(remembered);
        Spell.Result result = spell.run(new MinecraftHost(player, discount, tint));
        MEMORY.put(player.getUUID(), spell.memory());
        sync(player);
        switch (result.status()) {
            case WAITING -> {
                List<Pending> queue = PENDING.computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
                // самое старое уступает место новому
                while (queue.size() >= Config.WAITING.get()) queue.remove(0);
                queue.add(new Pending(spell, player.level().dimension(), discount, tint, result.waitTicks()));
            }
            case FAILED -> {
                player.displayClientMessage(Component.translatable("runeweave.error",
                        result.failedRune(), Component.translatable("runeweave.error." + result.error()))
                        .withStyle(ChatFormatting.RED), false);
                if (BROKEN.contains(result.error()) && Config.BACKFIRE.get()) backfire(player);
            }
            case DONE -> { }
        }
    }

    /** Урон, полученный игроками и мобами: нужен руне «Боль». */
    private record Wound(long time, float amount) {}

    private static final Map<UUID, Wound> WOUNDS = new HashMap<>();
    private static final int WOUND_TICKS = 20;

    public static void onDamage(LivingDamageEvent.Post event) {
        Triggers.damaged(event);
        var entity = event.getEntity();
        if (entity.level().isClientSide || event.getNewDamage() <= 0) return;
        long now = entity.level().getGameTime();
        Wound old = WOUNDS.get(entity.getUUID());
        float sum = event.getNewDamage() + (old != null && now - old.time() < WOUND_TICKS ? old.amount() : 0);
        WOUNDS.put(entity.getUUID(), new Wound(now, sum));
        if (WOUNDS.size() > 512) WOUNDS.values().removeIf(w -> now - w.time() >= WOUND_TICKS);
    }

    static double recentDamage(net.minecraft.world.entity.Entity entity) {
        Wound wound = WOUNDS.get(entity.getUUID());
        long age = wound == null ? WOUND_TICKS : entity.level().getGameTime() - wound.time();
        return age >= 0 && age < WOUND_TICKS ? wound.amount() : 0;
    }

    /** Смерть развеивает все чары, чтобы вечные заклинания не продолжались после возрождения. */
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) PENDING.remove(player.getUUID());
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
                if (player.level().dimension().equals(p.dimension)) resume(player, p.spell, p.discount, p.tint);
            }
        }
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 100 != 0) return;
        sync(player);
        Magic.sync(player);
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
        WOUNDS.remove(id);
        Triggers.forget(id);
    }

    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("runeweave")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("charge").executes(Casting::fill)));
    }

    private static int fill(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        setCharge(player, 10 * Ether.SHARD);
        return 1;
    }
}

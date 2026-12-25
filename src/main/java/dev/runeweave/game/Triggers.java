package dev.runeweave.game;

import dev.runeweave.game.TriggerTalismanItem.Trigger;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Следит за условиями активных талисманов. Срабатывание - только в момент, когда условие наступило. */
public final class Triggers {
    private Triggers() {}

    private static final class State {
        final EnumSet<Trigger> active = EnumSet.noneOf(Trigger.class);
        /** События урона копятся и разбираются на следующем тике, чтобы не колдовать внутри удара. */
        final EnumSet<Trigger> events = EnumSet.noneOf(Trigger.class);
        final EnumMap<Trigger, Long> ready = new EnumMap<>(Trigger.class);
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    static void damaged(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0) return;
        if (event.getEntity() instanceof ServerPlayer victim) state(victim).events.add(Trigger.HURT);
        // только удар оружием или рукой: урон от чар не считается, иначе они вызывали бы сами себя
        if (event.getSource().is(DamageTypes.PLAYER_ATTACK)
                && event.getSource().getEntity() instanceof ServerPlayer attacker) {
            state(attacker).events.add(Trigger.ATTACK);
        }
    }

    static void forget(UUID id) {
        STATES.remove(id);
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) return;
        State state = state(player);
        check(player, state, Trigger.FALL, player.fallDistance > 3 && !player.onGround()
                && !player.getAbilities().flying && !player.isFallFlying());
        check(player, state, Trigger.SNEAK, player.isShiftKeyDown());
        check(player, state, Trigger.FIRE, player.isOnFire());
        check(player, state, Trigger.LOW_HEALTH, player.getHealth() <= player.getMaxHealth() * 0.3f);
        if (!state.events.isEmpty()) {
            for (Trigger trigger : List.copyOf(state.events)) fire(player, state, trigger);
            state.events.clear();
        }
    }

    private static void check(ServerPlayer player, State state, Trigger trigger, boolean now) {
        if (!now) state.active.remove(trigger);
        else if (state.active.add(trigger)) fire(player, state, trigger);
    }

    private static void fire(ServerPlayer player, State state, Trigger trigger) {
        long time = player.level().getGameTime();
        if (time < state.ready.getOrDefault(trigger, 0L)) return;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!(stack.getItem() instanceof TriggerTalismanItem talisman) || talisman.trigger() != trigger) continue;
            List<String> spell = stack.getOrDefault(Content.SPELL.get(), List.of());
            if (spell.isEmpty()) continue;
            state.ready.put(trigger, time + (trigger == Trigger.SNEAK ? 20 : 40));
            // совсем без осколков талисман молчит, чтобы не убить хозяина незаметно
            if (!player.isCreative() && Ether.total(player, Casting.charge(player)) <= 0) {
                player.displayClientMessage(Component.translatable("runeweave.trigger.empty"), true);
            } else {
                Casting.cast(player, spell, 1, Casting.tint(stack));
            }
            return;
        }
    }
}

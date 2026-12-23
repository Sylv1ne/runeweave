package dev.runeweave.game;

import dev.runeweave.core.SpellError;
import dev.runeweave.core.SpellHost;
import dev.runeweave.core.Vec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Связь заклинания с миром. Здесь проверяются дальность и права. */
final class MinecraftHost implements SpellHost {
    private static final double RANGE = 32;

    private final ServerPlayer player;
    private final ServerLevel level;

    MinecraftHost(ServerPlayer player) {
        this.player = player;
        this.level = player.serverLevel();
    }

    private static Vec vec(Vec3 v) {
        return new Vec(v.x, v.y, v.z);
    }

    private static Vec3 mc(Vec v) {
        return new Vec3(v.x(), v.y(), v.z());
    }

    private void inRange(Vec3 at) {
        if (at.distanceToSqr(player.position()) > RANGE * RANGE) throw new SpellError("range");
        if (!level.isLoaded(BlockPos.containing(at))) throw new SpellError("range");
    }

    private Entity entity(Object value) {
        if (!(value instanceof Entity e) || !e.isAlive() || e.level() != level) throw new SpellError("target");
        inRange(e.position());
        return e;
    }

    /** Для действий, меняющих цель: уважает настройки PvP и неуязвимых игроков. */
    private Entity affect(Object value) {
        Entity e = entity(value);
        if (e != player && e instanceof Player other
                && (other.isCreative() || other.isSpectator() || !player.canHarmPlayer(other))) {
            throw new SpellError("protected");
        }
        return e;
    }

    private LivingEntity living(Object value) {
        if (affect(value) instanceof LivingEntity e) return e;
        throw new SpellError("target");
    }

    private BlockPos pos(Vec v) {
        inRange(mc(v));
        BlockPos pos = BlockPos.containing(mc(v));
        if (!level.isInWorldBounds(pos)) throw new SpellError("range");
        return pos;
    }

    /** Позиция, в которой игроку разрешено менять мир. */
    private BlockPos editable(Vec v) {
        BlockPos pos = pos(v);
        if (!player.mayBuild() || !level.mayInteract(player, pos)) throw new SpellError("protected");
        BlockEvent.BreakEvent check = new BlockEvent.BreakEvent(level, pos, level.getBlockState(pos), player);
        if (NeoForge.EVENT_BUS.post(check).isCanceled()) throw new SpellError("protected");
        return pos;
    }

    private static final int PURPLE = 0xB070FF;
    private static final int CYAN = 0x70E0FF;
    private static final int GREEN = 0x80FF80;
    private static final int RED = 0xFF6050;
    /** Ограничение частиц на один прогон, чтобы повторы не заваливали клиента. */
    private int visuals = 64;

    private static DustParticleOptions dust(int rgb) {
        return new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255f,
                (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), 0.8f);
    }

    /** Луч от заклинателя к цели и вспышка на ней. */
    private void show(Vec3 to, int rgb) {
        if (visuals-- <= 0) return;
        DustParticleOptions particle = dust(rgb);
        Vec3 from = player.getEyePosition().add(player.getLookAngle().scale(0.8)).subtract(0, 0.3, 0);
        Vec3 step = to.subtract(from);
        int count = (int) Math.min(48, step.length() * 3);
        for (int i = 0; i < count; i++) {
            Vec3 p = from.add(step.scale(i / (double) count));
            level.sendParticles(particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        level.sendParticles(particle, to.x, to.y, to.z, 18, 0.35, 0.35, 0.35, 0);
        level.sendParticles(ParticleTypes.ENCHANT, to.x, to.y + 0.4, to.z, 14, 0.2, 0.2, 0.2, 0.6);
    }

    private void show(BlockPos pos, int rgb) {
        show(Vec3.atCenterOf(pos), rgb);
    }

    private void show(Entity e, int rgb) {
        if (e != player) {
            show(e.position().add(0, e.getBbHeight() / 2, 0), rgb);
            return;
        }
        if (visuals-- <= 0) return;
        for (int i = 0; i < 24; i++) { // спираль вокруг заклинателя
            double angle = i * Math.PI / 6;
            level.sendParticles(dust(rgb), e.getX() + Math.cos(angle) * 0.7, e.getY() + i * 0.08,
                    e.getZ() + Math.sin(angle) * 0.7, 1, 0, 0, 0, 0);
        }
    }

    @Override public Object caster() { return player; }
    @Override public Vec position(Object e) { return vec(entity(e).position()); }
    @Override public Vec eyes(Object e) { return vec(entity(e).getEyePosition()); }
    @Override public Vec look(Object e) { return vec(entity(e).getLookAngle()); }
    @Override public Vec velocity(Object e) { return vec(entity(e).getDeltaMovement()); }

    @Override
    public double health(Object e) {
        if (entity(e) instanceof LivingEntity living) return living.getHealth();
        throw new SpellError("target");
    }

    private BlockHitResult clip(Vec from, Vec dir) {
        inRange(mc(from));
        Vec3 start = mc(from);
        Vec3 end = start.add(mc(dir.normalize().scale(RANGE)));
        return level.clip(new ClipContext(start, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    }

    @Override
    public Vec raycastBlock(Vec from, Vec dir) {
        BlockHitResult hit = clip(from, dir);
        if (hit.getType() == HitResult.Type.MISS) return null;
        BlockPos p = hit.getBlockPos();
        return new Vec(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
    }

    @Override
    public Vec raycastFace(Vec from, Vec dir) {
        BlockHitResult hit = clip(from, dir);
        if (hit.getType() == HitResult.Type.MISS) return null;
        Direction face = hit.getDirection();
        return new Vec(face.getStepX(), face.getStepY(), face.getStepZ());
    }

    @Override
    public Object raycastEntity(Vec from, Vec dir) {
        BlockHitResult wall = clip(from, dir);
        Vec3 start = mc(from);
        Vec3 end = wall.getType() == HitResult.Type.MISS
                ? start.add(mc(dir.normalize().scale(RANGE)))
                : wall.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, start, end,
                new AABB(start, end).inflate(1), e -> e.isPickable() && !e.isSpectator(), RANGE * RANGE);
        return hit == null ? null : hit.getEntity();
    }

    @Override
    public List<Object> entitiesAround(Vec center, double radius) {
        inRange(mc(center));
        Vec3 c = mc(center);
        List<Entity> found = level.getEntities((Entity) null, new AABB(c, c).inflate(radius),
                e -> !e.isSpectator() && e.position().distanceToSqr(c) <= radius * radius
                        && e.position().distanceToSqr(player.position()) <= RANGE * RANGE);
        found.sort(Comparator.comparingDouble(e -> e.position().distanceToSqr(c)));
        return new ArrayList<>(found);
    }

    @Override
    public boolean isAir(Vec v) {
        return level.getBlockState(pos(v)).isAir();
    }

    @Override
    public double mana() {
        return Casting.mana(player);
    }

    @Override
    public void spend(double amount) {
        if (player.isCreative()) return;
        double have = Casting.mana(player);
        while (have < amount) {
            double gain = Magic.feed(player);
            if (gain == 0) break;
            have = Math.min(Magic.maxMana(player), have + gain);
        }
        if (have < amount) {
            player.setData(Content.MANA.get(), have);
            throw new SpellError("mana");
        }
        player.setData(Content.MANA.get(), have - amount);
    }

    @Override
    public void push(Object target, Vec impulse) {
        Entity e = affect(target);
        show(e, CYAN);
        e.push(impulse.x(), impulse.y(), impulse.z());
        e.hurtMarked = true;
    }

    @Override
    public void blink(Object target, double distance) {
        Entity e = affect(target);
        Vec3 delta = e.getLookAngle().scale(distance);
        Vec3 to = e.position().add(delta);
        inRange(to);
        if (!level.noCollision(e, e.getBoundingBox().move(delta))) throw new SpellError("blocked");
        level.sendParticles(ParticleTypes.PORTAL, e.getX(), e.getY() + 1, e.getZ(), 30, 0.3, 0.6, 0.3, 0.4);
        e.teleportTo(to.x, to.y, to.z);
        level.sendParticles(ParticleTypes.PORTAL, to.x, to.y + 1, to.z, 30, 0.3, 0.6, 0.3, 0.4);
        e.fallDistance = 0;
    }

    @Override
    public void breakBlock(Vec v) {
        BlockPos pos = editable(v);
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        if (state.getDestroySpeed(level, pos) < 0 || state.is(BlockTags.INCORRECT_FOR_DIAMOND_TOOL)) {
            throw new SpellError("protected");
        }
        show(pos, PURPLE);
        level.destroyBlock(pos, true, player);
    }

    @Override
    public void placeBlock(Vec v) {
        BlockPos pos = editable(v);
        ItemStack stack = player.getOffhandItem();
        if (!(stack.getItem() instanceof BlockItem)) throw new SpellError("no_block");
        if (!level.getBlockState(pos).canBeReplaced()) throw new SpellError("blocked");
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        show(pos, PURPLE);
        stack.useOn(new UseOnContext(player, InteractionHand.OFF_HAND, hit));
    }

    @Override
    public void light(Vec v) {
        BlockPos pos = editable(v);
        if (!level.getBlockState(pos).isAir()) throw new SpellError("blocked");
        show(pos, 0xFFF0A0);
        level.setBlockAndUpdate(pos, Content.ARCANE_LIGHT.get().defaultBlockState());
    }

    @Override
    public void ignite(Vec v) {
        BlockPos pos = editable(v);
        if (!BaseFireBlock.canBePlacedAt(level, pos, Direction.UP)) throw new SpellError("blocked");
        show(pos, RED);
        level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
    }

    @Override
    public void extinguish(Vec v) {
        BlockPos pos = editable(v);
        if (level.getBlockState(pos).is(BlockTags.FIRE)) level.removeBlock(pos, false);
    }

    @Override
    public void water(Vec v) {
        BlockPos pos = editable(v);
        if (level.dimensionType().ultraWarm()) throw new SpellError("blocked");
        if (!level.getBlockState(pos).isAir()) throw new SpellError("blocked");
        show(pos, CYAN);
        level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
    }

    @Override
    public void freeze(Vec v) {
        BlockPos pos = editable(v);
        show(pos, 0xD0F0FF);
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.WATER)) {
            level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
        } else if (state.is(Blocks.LAVA)) {
            boolean source = state.getFluidState().isSource() && state.getFluidState().is(FluidTags.LAVA);
            level.setBlockAndUpdate(pos, (source ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).defaultBlockState());
        }
    }

    @Override
    public void grow(Vec v) {
        BlockPos pos = editable(v);
        show(pos, GREEN);
        BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, pos, player);
    }

    @Override
    public void explode(Vec v, double power) {
        BlockPos pos = pos(v);
        level.explode(player, v.x(), v.y(), v.z(), (float) power, Level.ExplosionInteraction.NONE);
        spark(new Vec(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
    }

    @Override
    public void lightning(Vec v) {
        editable(v);
        show(mc(v), 0xE0E0FF);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) return;
        bolt.moveTo(mc(v));
        bolt.setCause(player);
        level.addFreshEntity(bolt);
    }

    @Override
    public void heal(Object target, double amount) {
        LivingEntity e = living(target);
        show(e, GREEN);
        e.heal((float) amount);
    }

    @Override
    public void harm(Object target, double amount) {
        LivingEntity e = living(target);
        show(e, RED);
        e.hurt(level.damageSources().indirectMagic(player, player), (float) amount);
    }

    @Override
    public void effect(Object target, Effect effect, double seconds) {
        Holder<MobEffect> kind = switch (effect) {
            case SPEED -> MobEffects.MOVEMENT_SPEED;
            case JUMP -> MobEffects.JUMP;
            case SLOW_FALL -> MobEffects.SLOW_FALLING;
            case LEVITATE -> MobEffects.LEVITATION;
            case GLOW -> MobEffects.GLOWING;
            case NIGHT_VISION -> MobEffects.NIGHT_VISION;
            case SLOWNESS -> MobEffects.MOVEMENT_SLOWDOWN;
        };
        LivingEntity e = living(target);
        show(e, kind.value().getColor());
        e.addEffect(new MobEffectInstance(kind, (int) (seconds * 20), 0), player);
    }

    @Override
    public void spark(Vec v) {
        inRange(mc(v));
        level.sendParticles(ParticleTypes.END_ROD, v.x(), v.y(), v.z(), 12, 0.15, 0.15, 0.15, 0.02);
    }

    @Override
    public void say(String text) {
        player.displayClientMessage(Component.literal(text), false);
    }
}

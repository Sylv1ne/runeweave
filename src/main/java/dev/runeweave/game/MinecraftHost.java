package dev.runeweave.game;

import dev.runeweave.core.SpellError;
import dev.runeweave.core.SpellHost;
import dev.runeweave.core.Vec;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.Container;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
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
import net.minecraft.world.item.context.BlockPlaceContext;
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
    private final ServerPlayer player;
    private final ServerLevel level;

    private final double range;
    private final double discount;

    private final int tint;

    MinecraftHost(ServerPlayer player, double discount, int tint) {
        this.tint = tint;
        this.player = player;
        this.level = player.serverLevel();
        this.range = Config.RANGE.get() + (Armor.fullArchmage(player) ? Armor.ARCHMAGE_RANGE : 0);
        this.discount = discount;
    }

    private static Vec vec(Vec3 v) {
        return new Vec(v.x, v.y, v.z);
    }

    private static Vec3 mc(Vec v) {
        return new Vec3(v.x(), v.y(), v.z());
    }

    private void inRange(Vec3 at) {
        if (at.distanceToSqr(player.position()) > range * range) throw new SpellError("range");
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

    static DustParticleOptions dust(int rgb) {
        return new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255f,
                (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), 0.8f);
    }

    /** Луч от заклинателя к цели и вспышка на ней. */
    private void show(Vec3 to, int rgb) {
        if (visuals-- <= 0) return;
        DustParticleOptions particle = dust(tint < 0 ? rgb : tint);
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
            level.sendParticles(dust(tint < 0 ? rgb : tint), e.getX() + Math.cos(angle) * 0.7, e.getY() + i * 0.08,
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
        Vec3 end = start.add(mc(dir.normalize().scale(range)));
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
                ? start.add(mc(dir.normalize().scale(range)))
                : wall.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, start, end,
                new AABB(start, end).inflate(1), e -> e.isPickable() && !e.isSpectator(), range * range);
        return hit == null ? null : hit.getEntity();
    }

    @Override
    public List<Object> entitiesAround(Vec center, double radius) {
        inRange(mc(center));
        Vec3 c = mc(center);
        List<Entity> found = level.getEntities((Entity) null, new AABB(c, c).inflate(radius),
                e -> !e.isSpectator() && e.position().distanceToSqr(c) <= radius * radius
                        && e.position().distanceToSqr(player.position()) <= range * range);
        found.sort(Comparator.comparingDouble(e -> e.position().distanceToSqr(c)));
        return new ArrayList<>(found);
    }

    @Override
    public boolean isAir(Vec v) {
        return level.getBlockState(pos(v)).isAir();
    }

    @Override
    public double recentDamage(Object e) {
        return Casting.recentDamage(entity(e));
    }

    @Override
    public double fallDistance(Object e) {
        return entity(e).fallDistance;
    }

    @Override
    public boolean sneaking(Object e) {
        return entity(e).isShiftKeyDown();
    }

    @Override
    public Object lookedItem() {
        Vec3 start = player.getEyePosition();
        BlockHitResult wall = clip(vec(start), vec(player.getLookAngle()));
        double reach = wall.getType() == HitResult.Type.MISS ? range : wall.getLocation().distanceTo(start) + 0.5;
        Vec3 end = start.add(player.getLookAngle().scale(reach));
        ItemEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(start, end).inflate(1))) {
            // предмет маленький, поэтому прицел прощает небольшой промах
            var hit = item.getBoundingBox().inflate(0.35).clip(start, end);
            if (hit.isPresent() && hit.get().distanceToSqr(start) < bestDistance) {
                bestDistance = hit.get().distanceToSqr(start);
                best = item;
            }
        }
        return best;
    }

    private ItemEntity writable(Object target) {
        if (entity(target) instanceof ItemEntity item) {
            ItemStack stack = item.getItem();
            if (stack.is(Content.TABLET.get()) || stack.is(Content.STAFF.get())
                    || stack.getItem() instanceof TalismanItem
                    || stack.getItem() instanceof TriggerTalismanItem || Workshop.isBook(stack)) {
                return item;
            }
        }
        throw new SpellError("target");
    }

    @Override
    public void write(Object target, List<String> code) {
        ItemEntity item = writable(target);
        ItemStack stack = item.getItem().copy(); // новый стак, чтобы клиенты увидели изменение
        Awards.give(player, "inscribe");
        if (Workshop.isBook(stack)) {
            ItemStack book = Workshop.book(player, code);
            if (stack.getCount() > 1) { // из стопки берётся одна книга
                stack.shrink(1);
                item.setItem(stack);
                Workshop.drop(level, item.position(), book);
            } else {
                item.setItem(book);
            }
            show(item, PURPLE);
            return;
        }
        if (stack.is(Content.STAFF.get())) {
            StaffItem.write(stack, new SpellData(List.copyOf(code), List.of()));
        } else {
            stack.set(Content.SPELL.get(), List.copyOf(code));
            stack.remove(Content.LAYOUT.get());
        }
        item.setItem(stack);
        show(item, PURPLE);
        level.playSound(null, item.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 0.8f);
        player.displayClientMessage(Component.translatable("runeweave.tablet.saved"), true);
    }

    @Override
    public List<String> read(Object target) {
        ItemStack stack = writable(target).getItem();
        return stack.is(Content.STAFF.get()) ? StaffItem.active(stack).program()
                : stack.getOrDefault(Content.SPELL.get(), List.of());
    }

    @Override
    public void unfold(List<String> code) {
        if (code.size() > Casting.MAX_PROGRAM) throw new SpellError("overflow");
        PacketDistributor.sendToPlayer(player, new Net.Unfold(List.copyOf(code)));
        player.displayClientMessage(Component.translatable("runeweave.unfolded"), true);
    }

    @Override
    public Object craft(Object target) {
        Vec3 point = target instanceof Vec v ? mc(v) : entity(target).position();
        inRange(point);
        editable(vec(point));
        ItemEntity made = Workshop.craft(player, level, point, this::spend);
        show(made, PURPLE);
        Awards.give(player, "craft");
        return made;
    }

    private static final int STORAGE_SIDE = 16;

    /** Сундуки, бочки и шалкеры в области между двумя точками. */
    private List<Container> storages(Vec from, Vec to) {
        BlockPos a = pos(from), b = pos(to);
        if (Math.abs(a.getX() - b.getX()) >= STORAGE_SIDE || Math.abs(a.getY() - b.getY()) >= STORAGE_SIDE
                || Math.abs(a.getZ() - b.getZ()) >= STORAGE_SIDE) throw new SpellError("range");
        List<Container> found = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(a, b)) {
            if (level.getBlockEntity(at) instanceof BaseContainerBlockEntity box
                    && (box instanceof ChestBlockEntity || box instanceof BarrelBlockEntity
                    || box instanceof ShulkerBoxBlockEntity)
                    && box.canOpen(player)) {
                editable(vec(Vec3.atCenterOf(at)));
                found.add(box);
            }
        }
        if (found.isEmpty()) throw new SpellError("no_storage");
        return found;
    }

    @Override
    public void store(Object items, Vec from, Vec to) {
        List<ItemEntity> loose = new ArrayList<>();
        for (Object o : items instanceof List<?> list ? list : List.of(items)) {
            if (!(entity(o) instanceof ItemEntity item)) throw new SpellError("target");
            loose.add(item);
        }
        List<Container> boxes = storages(from, to);
        boolean moved = false;
        for (ItemEntity item : loose) {
            ItemStack stack = item.getItem().copy();
            int before = stack.getCount();
            // сначала в начатые стопки по всей области, потом в пустые ячейки
            for (int pass = 0; pass < 2; pass++) {
                for (Container box : boxes) insert(box, stack, pass == 1);
            }
            if (stack.getCount() == before) continue;
            moved = true;
            show(item, GREEN);
            if (stack.isEmpty()) item.discard();
            else item.setItem(stack);
        }
        if (!moved && !loose.isEmpty()) throw new SpellError("blocked");
    }

    private static void insert(Container box, ItemStack stack, boolean intoEmpty) {
        if (box instanceof ShulkerBoxBlockEntity && !stack.getItem().canFitInsideContainerItems()) return;
        for (int i = 0; i < box.getContainerSize() && !stack.isEmpty(); i++) {
            ItemStack in = box.getItem(i);
            if (intoEmpty && in.isEmpty()) {
                box.setItem(i, stack.split(Math.min(stack.getCount(), box.getMaxStackSize(stack))));
                box.setChanged();
            } else if (!intoEmpty && !in.isEmpty() && ItemStack.isSameItemSameComponents(in, stack)) {
                int room = box.getMaxStackSize(in) - in.getCount();
                if (room <= 0) continue;
                int amount = Math.min(room, stack.getCount());
                in.grow(amount);
                stack.shrink(amount);
                box.setChanged();
            }
        }
    }

    @Override
    public Object take(Object sample, int count, Vec from, Vec to) {
        ItemStack like = ItemStack.EMPTY;
        if (sample != null) {
            if (!(entity(sample) instanceof ItemEntity item)) throw new SpellError("target");
            like = item.getItem().copy();
        }
        ItemEntity first = null;
        int left = count;
        ItemStack out = ItemStack.EMPTY;
        for (Container box : storages(from, to)) {
            for (int i = 0; i < box.getContainerSize() && left > 0; i++) {
                ItemStack in = box.getItem(i);
                if (in.isEmpty()) continue;
                // без образца берётся первый попавшийся вид предметов
                if (like.isEmpty()) like = in.copy();
                if (!ItemStack.isSameItemSameComponents(in, like)) continue;
                int amount = Math.min(left, in.getCount());
                left -= amount;
                if (!out.isEmpty() && out.getCount() + amount > out.getMaxStackSize()) {
                    ItemEntity dropped = Workshop.drop(level, player.position(), out);
                    if (first == null) first = dropped;
                    out = ItemStack.EMPTY;
                }
                ItemStack taken = box.removeItem(i, amount);
                if (out.isEmpty()) out = taken;
                else out.grow(taken.getCount());
                box.setChanged();
            }
        }
        if (!out.isEmpty()) {
            ItemEntity dropped = Workshop.drop(level, player.position(), out);
            if (first == null) first = dropped;
        }
        return first;
    }

    @Override
    public void dispel() {
        Casting.stop(player);
    }

    @Override
    public double mana() {
        return Ether.total(player, Casting.charge(player));
    }

    private boolean shardsOnly;

    @Override
    public void shardsOnly(boolean value) {
        shardsOnly = value;
    }

    @Override
    public void spend(double amount) {
        if (shardsOnly && !Casting.affords(player, amount, discount)) throw new SpellError("no_amethyst");
        if (!Casting.spend(player, amount, discount)) throw new SpellError("mana");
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
        // левая рука занята талисманом - блок берётся с панели быстрого доступа
        boolean fromHotbar = stack.getItem() instanceof TalismanItem;
        for (int i = 0; fromHotbar && i < 9 && !(stack.getItem() instanceof BlockItem); i++) {
            stack = player.getInventory().getItem(i);
        }
        if (!(stack.getItem() instanceof BlockItem item)) throw new SpellError("no_block");
        if (!level.getBlockState(pos).canBeReplaced()) throw new SpellError("blocked");
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        show(pos, PURPLE);
        if (fromHotbar) item.place(new BlockPlaceContext(level, player, InteractionHand.OFF_HAND, stack, hit));
        else stack.useOn(new UseOnContext(player, InteractionHand.OFF_HAND, hit));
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
        boolean breaking = Config.BREAKING_EXPLOSIONS.get();
        BlockPos pos = breaking ? editable(v) : pos(v);
        level.explode(player, v.x(), v.y(), v.z(), (float) power,
                breaking ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
        spark(new Vec(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
    }

    @Override
    public void lightning(Vec v) {
        Awards.give(player, "lightning");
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
    public void effect(Object target, Effect effect, double seconds, int amplifier) {
        Holder<MobEffect> kind = switch (effect) {
            case SPEED -> MobEffects.MOVEMENT_SPEED;
            case JUMP -> MobEffects.JUMP;
            case SLOW_FALL -> MobEffects.SLOW_FALLING;
            case LEVITATE -> MobEffects.LEVITATION;
            case GLOW -> MobEffects.GLOWING;
            case NIGHT_VISION -> MobEffects.NIGHT_VISION;
            case SLOWNESS -> MobEffects.MOVEMENT_SLOWDOWN;
            case REGEN -> MobEffects.REGENERATION;
            case STRENGTH -> MobEffects.DAMAGE_BOOST;
            case RESISTANCE -> MobEffects.DAMAGE_RESISTANCE;
            case FIRE_WARD -> MobEffects.FIRE_RESISTANCE;
            case BREATHING -> MobEffects.WATER_BREATHING;
            case INVISIBILITY -> MobEffects.INVISIBILITY;
            case HASTE -> MobEffects.DIG_SPEED;
            case POISON -> MobEffects.POISON;
            case WEAKNESS -> MobEffects.WEAKNESS;
        };
        LivingEntity e = living(target);
        show(e, kind.value().getColor());
        e.addEffect(new MobEffectInstance(kind, (int) (seconds * 20), amplifier), player);
    }

    @Override
    public void spark(Vec v) {
        inRange(mc(v));
        if (visuals-- <= 0) return;
        level.sendParticles(ParticleTypes.END_ROD, v.x(), v.y(), v.z(), 12, 0.15, 0.15, 0.15, 0.02);
    }

    private boolean fits(Entity e, Vec3 to) {
        return level.noCollision(e, e.getBoundingBox().move(to.subtract(e.position())));
    }

    private void move(Entity e, Vec3 to) {
        level.sendParticles(ParticleTypes.PORTAL, e.getX(), e.getY() + 1, e.getZ(), 20, 0.3, 0.6, 0.3, 0.4);
        e.teleportTo(to.x, to.y, to.z);
        e.fallDistance = 0;
        level.sendParticles(ParticleTypes.PORTAL, to.x, to.y + 1, to.z, 20, 0.3, 0.6, 0.3, 0.4);
    }

    @Override
    public double travel(Object target, Vec v) {
        Entity e = affect(target);
        Vec3 to = mc(v);
        inRange(to);
        if (!fits(e, to)) throw new SpellError("blocked");
        return e.position().distanceTo(to);
    }

    @Override
    public void teleport(Object target, Vec v) {
        move(affect(target), mc(v));
    }

    @Override
    public void exchange(Object first, Object second) {
        Entity a = affect(first);
        Entity b = affect(second);
        Vec3 atA = a.position();
        Vec3 atB = b.position();
        if (!fits(a, atB) || !fits(b, atA)) throw new SpellError("blocked");
        move(a, atB);
        move(b, atA);
    }

    @Override
    public void bolt(double damage, int ricochets) {
        Vec3 from = player.getEyePosition();
        Vec3 dir = player.getLookAngle();
        for (int bounce = 0; bounce <= ricochets; bounce++) {
            BlockHitResult wall = level.clip(new ClipContext(from, from.add(dir.scale(range)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 end = wall.getLocation();
            // после отскока стрела может задеть и самого заклинателя
            boolean bounced = bounce > 0;
            EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, from, end,
                    new AABB(from, end).inflate(1),
                    e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && (bounced || e != player));
            Vec3 stop = hit == null ? end : hit.getEntity().position().add(0, hit.getEntity().getBbHeight() / 2, 0);
            trail(from, stop);
            if (hit != null) {
                LivingEntity target = living(hit.getEntity());
                target.hurt(level.damageSources().indirectMagic(player, player), (float) damage);
                return;
            }
            if (wall.getType() == HitResult.Type.MISS) return;
            Vec3 normal = Vec3.atLowerCornerOf(wall.getDirection().getNormal());
            dir = dir.subtract(normal.scale(2 * dir.dot(normal))).normalize();
            from = end.add(normal.scale(0.05));
        }
    }

    private void trail(Vec3 from, Vec3 to) {
        if (visuals-- <= 0) return;
        DustParticleOptions particle = dust(tint < 0 ? PURPLE : tint);
        Vec3 step = to.subtract(from);
        int count = (int) Math.min(64, step.length() * 3);
        for (int i = 2; i < count; i++) {
            Vec3 p = from.add(step.scale(i / (double) count));
            level.sendParticles(particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.ENCHANT, to.x, to.y, to.z, 10, 0.2, 0.2, 0.2, 0.5);
    }

    @Override
    public void cleanse(Object target) {
        LivingEntity e = living(target);
        show(e, 0xFFFFFF);
        for (MobEffectInstance active : List.copyOf(e.getActiveEffects())) {
            if (active.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                e.removeEffect(active.getEffect());
            }
        }
        e.clearFire();
    }

    @Override
    public void collect(Vec center, double radius) {
        inRange(mc(center));
        Vec3 c = mc(center);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(c, c).inflate(radius))) {
            if (!level.mayInteract(player, item.blockPosition())) continue;
            level.sendParticles(ParticleTypes.PORTAL, item.getX(), item.getY(), item.getZ(), 4, 0.1, 0.1, 0.1, 0.1);
            item.teleportTo(player.getX(), player.getY() + 0.3, player.getZ());
        }
    }

    @Override
    public void harvest(Vec v) {
        BlockPos pos = editable(v);
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) {
            throw new SpellError("blocked");
        }
        boolean replanted = false; // одно семя из урожая уходит на посадку
        for (ItemStack drop : Block.getDrops(state, level, pos, null)) {
            if (!replanted && drop.is(state.getBlock().asItem())) {
                drop.shrink(1);
                replanted = true;
            }
            if (!drop.isEmpty()) Block.popResource(level, pos, drop);
        }
        show(pos, GREEN);
        level.setBlockAndUpdate(pos, crop.getStateForAge(0));
    }

    @Override
    public void smelt(Vec v) {
        BlockPos pos = editable(v);
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0
                || state.is(BlockTags.INCORRECT_FOR_DIAMOND_TOOL)) {
            throw new SpellError("blocked");
        }
        SingleRecipeInput input = new SingleRecipeInput(new ItemStack(state.getBlock().asItem()));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level);
        if (input.item().isEmpty() || recipe.isEmpty()) throw new SpellError("blocked");
        ItemStack result = recipe.get().value().assemble(input, level.registryAccess());
        show(pos, RED);
        if (result.getItem() instanceof BlockItem block) {
            level.setBlockAndUpdate(pos, block.getBlock().defaultBlockState());
        } else {
            level.removeBlock(pos, false);
            Block.popResource(level, pos, result);
        }
    }

    @Override
    public void chime(Vec v) {
        BlockPos pos = pos(v);
        if (visuals-- <= 0) return;
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    @Override
    public boolean is(Object value, Kind kind) {
        return switch (kind) {
            case MONSTERS -> value instanceof Enemy;
            case ANIMALS -> value instanceof Animal;
            case PLAYERS -> value instanceof Player;
            case ITEMS -> value instanceof ItemEntity;
        };
    }

    @Override
    public void say(String text) {
        player.displayClientMessage(Component.literal(text), false);
    }
}

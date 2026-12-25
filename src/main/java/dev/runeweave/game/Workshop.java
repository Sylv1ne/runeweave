package dev.runeweave.game;

import dev.runeweave.core.SpellError;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.DoubleConsumer;

/** Крафт из кучи предметов на земле, завершение талисманов и запись в книги. */
final class Workshop {
    private Workshop() {}

    /** Осколки за завершение ступеней 2, 3 и 4. */
    private static final int[] FINISH = {0, 0, 32, 96, 256};

    static ItemEntity drop(ServerLevel level, Vec3 at, ItemStack stack) {
        ItemEntity entity = new ItemEntity(level, at.x, at.y, at.z, stack, 0, 0, 0);
        entity.setDefaultPickUpDelay();
        level.addFreshEntity(entity);
        return entity;
    }

    static ItemEntity craft(ServerPlayer player, ServerLevel level, Vec3 point, DoubleConsumer spend) {
        List<ItemEntity> pile = level.getEntitiesOfClass(ItemEntity.class, new AABB(point, point).inflate(1.25),
                e -> e.isAlive() && !e.getItem().isEmpty());
        for (ItemEntity entity : pile) {
            if (entity.getItem().is(Content.UNFINISHED.get())) return finish(player, level, entity, spend);
        }
        return assemble(level, point, pile);
    }

    private static ItemEntity finish(ServerPlayer player, ServerLevel level, ItemEntity entity, DoubleConsumer spend) {
        ItemStack unfinished = entity.getItem();
        int tier = Math.max(2, Math.min(4, unfinished.getOrDefault(Content.TIER.get(), 2)));
        // цена в осколках без учёта общего множителя чар; скидки мага действуют
        spend.accept(FINISH[tier] * (double) Ether.SHARD / Ether.BASE_PRICE);
        if (!player.isAlive()) throw new SpellError("mana");
        ItemStack done = new ItemStack(Content.talisman(tier));
        TalismanItem.carry(unfinished, done);
        Vec3 at = entity.position();
        entity.discard();
        level.playSound(null, BlockPos.containing(at), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1, 1.4f);
        if (tier == 4) Awards.give(player, "talisman_max");
        Awards.give(player, "talisman_upgrade");
        return drop(level, at, done);
    }

    /** Одна позиция кучи: одинаковые предметы вместе. */
    private static final class Kind {
        final ItemStack sample;
        int count;

        Kind(ItemStack sample) {
            this.sample = sample;
        }
    }

    private static ItemEntity assemble(ServerLevel level, Vec3 point, List<ItemEntity> pile) {
        List<Kind> kinds = new ArrayList<>();
        int total = 0;
        for (ItemEntity entity : pile) {
            ItemStack stack = entity.getItem();
            if (stack.getItem() instanceof TalismanItem) continue;
            Kind kind = kinds.stream().filter(k -> ItemStack.isSameItemSameComponents(k.sample, stack))
                    .findFirst().orElse(null);
            if (kind == null) {
                kind = new Kind(stack.copyWithCount(1));
                kinds.add(kind);
            }
            kind.count += stack.getCount();
            total += stack.getCount();
        }
        if (total == 0) throw new SpellError("recipe");

        // в куче должно лежать ровно нужное или кратное ему
        RecipeHolder<CraftingRecipe> best = null;
        ItemStack bestResult = ItemStack.EMPTY;
        List<ItemStack> bestUnits = List.of();
        int bestTimes = 0;
        for (RecipeHolder<CraftingRecipe> holder : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            CraftingRecipe recipe = holder.value();
            // улучшение талисмана руной потеряло бы его заряд, оно только на верстаке
            if (recipe.isSpecial() || recipe instanceof TalismanUpgradeRecipe) continue;
            List<Ingredient> needed = recipe.getIngredients().stream().filter(i -> !i.isEmpty()).toList();
            int size = needed.size();
            if (size == 0 || total % size != 0) continue;
            int times = total / size;
            List<ItemStack> units = new ArrayList<>(size);
            boolean divisible = true;
            for (Kind kind : kinds) {
                if (kind.count % times != 0) {
                    divisible = false;
                    break;
                }
                for (int i = 0; i < kind.count / times; i++) units.add(kind.sample);
            }
            if (!divisible || units.size() != size || !fits(needed, units)) continue;
            ItemStack result = recipe.getResultItem(level.registryAccess());
            if (result.isEmpty()) continue;
            // из равных: самый крупный рецепт, потом тот, что даёт больше, потом по имени
            int order = best == null ? 1 : Integer.compare(size, bestUnits.size());
            if (order == 0) order = Integer.compare(result.getCount(), bestResult.getCount());
            if (order == 0) order = best.id().compareTo(holder.id()) > 0 ? 1 : -1;
            if (order > 0) {
                best = holder;
                bestResult = result.copy();
                bestUnits = units;
                bestTimes = times;
            }
        }
        if (best == null) throw new SpellError("recipe");

        for (ItemEntity entity : pile) {
            if (!(entity.getItem().getItem() instanceof TalismanItem)) entity.discard();
        }
        for (ItemStack unit : bestUnits) {
            if (unit.hasCraftingRemainingItem()) {
                ItemStack rest = unit.getCraftingRemainingItem();
                for (int i = 0; i < bestTimes; i++) drop(level, point, rest.copy());
            }
        }
        int left = bestResult.getCount() * bestTimes;
        ItemEntity first = null;
        while (left > 0) {
            int part = Math.min(left, bestResult.getMaxStackSize());
            ItemEntity entity = drop(level, point, bestResult.copyWithCount(part));
            if (first == null) first = entity;
            left -= part;
        }
        level.playSound(null, BlockPos.containing(point), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.4f, 1.8f);
        return first;
    }

    /** Можно ли раздать предметы по ингредиентам один к одному. */
    private static boolean fits(List<Ingredient> needed, List<ItemStack> units) {
        int[] owner = new int[units.size()];
        Arrays.fill(owner, -1);
        for (int i = 0; i < needed.size(); i++) {
            if (!place(i, needed, units, owner, new boolean[units.size()])) return false;
        }
        return true;
    }

    private static boolean place(int ingredient, List<Ingredient> needed, List<ItemStack> units, int[] owner,
                                 boolean[] seen) {
        for (int u = 0; u < units.size(); u++) {
            if (seen[u] || !needed.get(ingredient).test(units.get(u))) continue;
            seen[u] = true;
            if (owner[u] < 0 || place(owner[u], needed, units, owner, seen)) {
                owner[u] = ingredient;
                return true;
            }
        }
        return false;
    }

    static boolean isBook(ItemStack stack) {
        return stack.is(Items.BOOK) || stack.is(Items.WRITABLE_BOOK) || stack.is(Items.WRITTEN_BOOK);
    }

    /** Подписанная книга с заклинанием: текстом для глаз и данными для рун. */
    static ItemStack book(ServerPlayer player, List<String> code) {
        List<Filterable<Component>> pages = new ArrayList<>();
        StringBuilder page = new StringBuilder();
        for (int i = 0; i < code.size(); i++) {
            page.append(i + 1).append(". ").append(dev.runeweave.core.Rune.describe(code.get(i))).append('\n');
            if (i % 12 == 11 || i == code.size() - 1) {
                pages.add(Filterable.passThrough(Component.literal(page.toString())));
                page.setLength(0);
            }
        }
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough("Свиток обмена"), player.getGameProfile().getName(), 0, pages, true));
        book.set(Content.SPELL.get(), List.copyOf(code));
        return book;
    }
}

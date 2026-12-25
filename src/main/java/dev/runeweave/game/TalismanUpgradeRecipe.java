package dev.runeweave.game;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Талисман в центре и дорогая оправа вокруг: незаконченный талисман следующей ступени. */
public class TalismanUpgradeRecipe extends CustomRecipe {
    public TalismanUpgradeRecipe(CraftingBookCategory category) {
        super(category);
    }

    /** Ступень результата 2..4 или 0, если сетка не подходит. */
    private static int target(CraftingInput input) {
        if (input.width() != 3 || input.height() != 3) return 0;
        ItemStack center = input.getItem(1, 1);
        if (!(center.getItem() instanceof TalismanItem talisman) || talisman.tier() >= 4) return 0;
        int next = talisman.tier() + 1;
        Item ingot = Content.INGOT.get(), core = Content.CORE.get();
        Item corner = next == 4 ? Content.CRYSTAL_BLOCK.get().asItem() : ingot;
        Item top = next == 4 ? Items.NETHER_STAR : core;
        Item bottom = next == 4 ? Items.NETHERITE_INGOT : core;
        Item side = next == 2 ? Items.GOLD_INGOT : next == 3 ? Items.DIAMOND : core;
        boolean ok = input.getItem(0, 0).is(corner) && input.getItem(2, 0).is(corner)
                && input.getItem(0, 2).is(corner) && input.getItem(2, 2).is(corner)
                && input.getItem(1, 0).is(top) && input.getItem(1, 2).is(bottom)
                && input.getItem(0, 1).is(side) && input.getItem(2, 1).is(side);
        return ok ? next : 0;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return target(input) != 0;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        int next = target(input);
        if (next == 0) return ItemStack.EMPTY;
        ItemStack out = new ItemStack(Content.UNFINISHED.get());
        TalismanItem.carry(input.getItem(1, 1), out);
        out.set(Content.TIER.get(), next);
        return out;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Content.UPGRADE_RECIPE.get();
    }
}

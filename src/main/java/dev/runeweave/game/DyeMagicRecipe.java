package dev.runeweave.game;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Табличка, посох или талисман и краситель: цвет магии из этой вещи. */
public class DyeMagicRecipe extends CustomRecipe {
    public DyeMagicRecipe(CraftingBookCategory category) {
        super(category);
    }

    private static boolean dyeable(ItemStack stack) {
        return stack.is(Content.TABLET.get()) || stack.is(Content.STAFF.get())
                || stack.getItem() instanceof TalismanItem
                || stack.getItem() instanceof TriggerTalismanItem;
    }

    private static ItemStack result(CraftingInput input) {
        ItemStack item = ItemStack.EMPTY;
        DyeItem dye = null;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof DyeItem d && dye == null) dye = d;
            else if (dyeable(stack) && item.isEmpty()) item = stack;
            else return ItemStack.EMPTY;
        }
        if (item.isEmpty() || dye == null) return ItemStack.EMPTY;
        ItemStack out = item.copyWithCount(1);
        out.set(Content.COLOR.get(), dye.getDyeColor().getTextureDiffuseColor() & 0xFFFFFF);
        return out;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !result(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return result(input);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Content.DYE_RECIPE.get();
    }
}

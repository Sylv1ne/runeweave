package dev.runeweave.game;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

import java.util.Map;

/**
 * Талисман в центре и дорогая оправа вокруг: незаконченный талисман следующей ступени.
 * Это обычный фигурный рецепт, поэтому его видно в JEI, но осколки, заклинание и цвет переносятся.
 */
public class TalismanUpgradeRecipe extends ShapedRecipe {
    /** Ступень результата 2..4. */
    private final int tier;

    public TalismanUpgradeRecipe(int tier) {
        super("", CraftingBookCategory.MISC, pattern(tier), result(tier), true);
        this.tier = tier;
    }

    private static ShapedRecipePattern pattern(int tier) {
        Item ingot = Content.INGOT.get(), core = Content.CORE.get();
        Item corner = tier == 4 ? Content.CRYSTAL_BLOCK.get().asItem() : ingot;
        Item top = tier == 4 ? Items.NETHER_STAR : core;
        Item bottom = tier == 4 ? Items.NETHERITE_INGOT : core;
        Item side = tier == 2 ? Items.GOLD_INGOT : tier == 3 ? Items.DIAMOND : core;
        return ShapedRecipePattern.of(Map.of(
                'c', Ingredient.of(corner), 't', Ingredient.of(top), 'b', Ingredient.of(bottom),
                's', Ingredient.of(side), 'x', Ingredient.of(Content.talisman(tier - 1))),
                "ctc", "sxs", "cbc");
    }

    private static ItemStack result(int tier) {
        ItemStack out = new ItemStack(Content.UNFINISHED.get());
        out.set(Content.TIER.get(), tier);
        return out;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack out = result(tier);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.getItem() instanceof TalismanItem) TalismanItem.carry(stack, out);
        }
        return out;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Content.UPGRADE_RECIPE.get();
    }

    public static final class Serializer implements RecipeSerializer<TalismanUpgradeRecipe> {
        private static final MapCodec<TalismanUpgradeRecipe> CODEC = Codec.intRange(2, 4).fieldOf("tier")
                .xmap(TalismanUpgradeRecipe::new, recipe -> recipe.tier);
        private static final StreamCodec<RegistryFriendlyByteBuf, TalismanUpgradeRecipe> STREAM_CODEC =
                StreamCodec.of((buf, recipe) -> buf.writeVarInt(recipe.tier),
                        buf -> new TalismanUpgradeRecipe(buf.readVarInt()));

        @Override
        public MapCodec<TalismanUpgradeRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, TalismanUpgradeRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}

package net.bobofraggins.mobfarmingsupplies.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

/**
 * Every crafting, cooking and stonecutting recipe of the mod, filled in with the first item of each
 * of its own ingredients, matches and makes something. Catches ingredients that resolve to nothing
 * (an empty tag on this loader), patterns that can't be filled, and results that come out empty.
 * The mod's own machine recipes are covered by those machines' tests.
 */
final class RecipeTests {

    private RecipeTests() {}

    static List<GameTestKit.Spec> all() {
        return List.of(GameTestKit.test("recipes", "craftable", 20, RecipeTests::run));
    }

    private static void run(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GameTestKit.Problems problems = new GameTestKit.Problems();
        int checked = 0;
        for (RecipeHolder<?> holder : level.getServer().getRecipeManager().getRecipes()) {
            if (!GameTestKit.isOurs(holder.id().identifier())) continue;
            Recipe<?> recipe = holder.value();
            String problem;
            if (recipe instanceof CraftingRecipe crafting) {
                if (crafting.isSpecial()) continue;
                problem = crafting(crafting, level);
            } else if (recipe instanceof AbstractCookingRecipe cooking) {
                problem = single(cooking, cooking.input(), level);
            } else if (recipe instanceof SingleItemRecipe single) {
                problem = single(single, single.input(), level);
            } else {
                continue;
            }
            checked++;
            if (problem != null) problems.add(holder.id().identifier() + ": " + problem);
        }
        if (checked == 0) problems.add("found none of the mod's recipes");
        problems.finish(helper);
    }

    /**
     * Fills a 3x3 grid the way the recipe book shows the recipe ({@link Recipe#display()}): that
     * covers every shaped recipe type, and ingredients come with the components they need (a
     * Warden's head, say).
     */
    private static String crafting(CraftingRecipe recipe, ServerLevel level) {
        ContextMap context = SlotDisplayContext.fromLevel(level);
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        RecipeDisplay display = recipe.display().isEmpty() ? null : recipe.display().getFirst();
        if (display instanceof ShapedCraftingRecipeDisplay shaped) {
            for (int y = 0; y < shaped.height(); y++) {
                for (int x = 0; x < shaped.width(); x++) {
                    SlotDisplay slot = shaped.ingredients().get(y * shaped.width() + x);
                    if (slot instanceof SlotDisplay.Empty) continue; // a blank square
                    ItemStack first = slot.resolveForFirstStack(context);
                    if (first.isEmpty()) return "an ingredient matches no items on this loader";
                    grid.set(y * 3 + x, first);
                }
            }
        } else if (display instanceof ShapelessCraftingRecipeDisplay shapeless) {
            if (shapeless.ingredients().size() > 9) return "has " + shapeless.ingredients().size() + " ingredients";
            for (int i = 0; i < shapeless.ingredients().size(); i++) {
                ItemStack first = shapeless.ingredients().get(i).resolveForFirstStack(context);
                if (first.isEmpty()) return "an ingredient matches no items on this loader";
                grid.set(i, first);
            }
        } else {
            return "the recipe book can't show it (" + display + ")";
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        if (!recipe.matches(input, level)) return "doesn't match a grid of its own ingredients " + grid;
        if (recipe.assemble(input).isEmpty()) return "makes nothing from its own ingredients";
        return null;
    }

    private static <R extends Recipe<SingleRecipeInput>> String single(R recipe, Ingredient ingredient, ServerLevel level) {
        ItemStack first = first(ingredient);
        if (first.isEmpty()) return "its ingredient matches no items on this loader";
        SingleRecipeInput input = new SingleRecipeInput(first);
        if (!recipe.matches(input, level)) return "doesn't match its own ingredient";
        if (recipe.assemble(input).isEmpty()) return "makes nothing";
        return null;
    }

    /** One of the ingredient's first item, or empty if it lists none (an empty tag). */
    static ItemStack first(Ingredient ingredient) {
        return ingredient.items().findFirst().map(item -> new ItemStack(item)).orElse(ItemStack.EMPTY);
    }
}

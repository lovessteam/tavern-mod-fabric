package ru.tavernmod;

import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class TavernJeiPlugin implements IModPlugin {
    public static final RecipeType<FermentationRecipe> FERMENTATION =
        RecipeType.create("tavern", "fermentation", FermentationRecipe.class);

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath("tavern", "jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new FermentationCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(FERMENTATION, List.of(
            new FermentationRecipe(ModItems.GRAPES, ModItems.RED_WINE),
            new FermentationRecipe(net.minecraft.world.item.Items.GLOW_BERRIES, ModItems.BERRY_WINE),
            new FermentationRecipe(net.minecraft.world.item.Items.APPLE, ModItems.CIDER),
            new FermentationRecipe(net.minecraft.world.item.Items.HONEYCOMB, ModItems.MEAD)
        ));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(FERMENTATION, new ItemStack(TavernBlocks.FERMENTING_BARREL));
    }

    public record FermentationRecipe(Item ingredient, Item result) {
    }

    private static final class FermentationCategory extends AbstractRecipeCategory<FermentationRecipe> {
        private FermentationCategory(IGuiHelper guiHelper) {
            super(
                FERMENTATION,
                Component.translatable("jei.tavern.fermentation"),
                guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK,
                    new ItemStack(TavernBlocks.FERMENTING_BARREL)),
                116,
                54
            );
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, FermentationRecipe recipe, IFocusGroup focuses) {
            builder.addInputSlot(1, 19)
                .setStandardSlotBackground()
                .addItemStack(new ItemStack(recipe.ingredient(), 3));
            builder.addOutputSlot(95, 19)
                .setOutputSlotBackground()
                .addItemStack(new ItemStack(recipe.result()));
        }
    }
}

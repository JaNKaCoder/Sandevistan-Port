package com.smi7i.sandevistan.client.compat;

import com.smi7i.sandevistan.ModBlocks;
import com.smi7i.sandevistan.RipperdocRecipes;
import com.smi7i.sandevistan.Sandevistan;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * JEI integration for the Ripperdoc crafting recipes. Also annotated with {@link JeiPlugin} so the
 * NeoForge JEI build running through Sinytra Connector discovers it via FML annotation scan; on
 * Fabric JEI the {@code jei_mod_plugin} entrypoint loads the same class.
 */
@JeiPlugin
public final class RipperdocJeiPlugin implements IModPlugin {
   private static final ResourceLocation UID = Sandevistan.id("jei_ripperdoc");

   @Override
   public ResourceLocation getPluginUid() {
      return UID;
   }

   @Override
   public void registerCategories(IRecipeCategoryRegistration registration) {
      registration.addRecipeCategories(new RipperdocCategory(registration.getJeiHelpers().getGuiHelper()));
   }

   @Override
   public void registerRecipes(IRecipeRegistration registration) {
      registration.addRecipes(RipperdocCategory.RECIPE_TYPE, RipperdocRecipes.ALL);
   }

   @Override
   public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
      registration.addRecipeCatalysts(RipperdocCategory.RECIPE_TYPE, ModBlocks.RIPPERDOC_TABLE_ITEM);
   }

   public static final class RipperdocCategory implements IRecipeCategory<RipperdocRecipes.Recipe> {
      public static final RecipeType<RipperdocRecipes.Recipe> RECIPE_TYPE =
         RecipeType.create("sandevistan", "ripperdoc", RipperdocRecipes.Recipe.class);
      private static final int WIDTH = 176;
      private static final int HEIGHT = 78;

      private final IDrawable icon;
      private final IDrawable arrow;
      private final IDrawable background;

      public RipperdocCategory(IGuiHelper guiHelper) {
         this.icon = guiHelper.createDrawableItemLike(ModBlocks.RIPPERDOC_TABLE_ITEM);
         this.arrow = guiHelper.getRecipeArrow();
         this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
      }

      @Override
      public RecipeType<RipperdocRecipes.Recipe> getRecipeType() {
         return RECIPE_TYPE;
      }

      @Override
      public Component getTitle() {
         return Component.translatable("block.sandevistan.ripperdoc_table");
      }

      @Override
      public IDrawable getBackground() {
         return this.background;
      }

      @Override
      public int getWidth() {
         return WIDTH;
      }

      @Override
      public int getHeight() {
         return HEIGHT;
      }

      @Override
      public IDrawable getIcon() {
         return this.icon;
      }

      @Override
      public void setRecipe(IRecipeLayoutBuilder builder, RipperdocRecipes.Recipe recipe, IFocusGroup focuses) {
         for (int i = 0; i < recipe.ingredients().size() && i < 4; i++) {
            RipperdocRecipes.Ingredient ingredient = recipe.ingredients().get(i);
            int col = i % 2;
            int row = i / 2;
            int count = Math.max(1, Math.min(64, ingredient.count()));
            builder.addSlot(RecipeIngredientRole.INPUT, 14 + col * 24, 10 + row * 24)
               .setStandardSlotBackground()
               .addItemStack(new ItemStack(ingredient.item(), count));
         }

         builder.addSlot(RecipeIngredientRole.OUTPUT, 132, 22)
            .setOutputSlotBackground()
            .addItemStack(recipe.createTier1Result());
      }

      @Override
      public void draw(
         RipperdocRecipes.Recipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY
      ) {
         this.arrow.draw(guiGraphics, 86, 26);
         if (recipe.requiredReputation() > 0) {
            Minecraft mc = Minecraft.getInstance();
            Component text = Component.translatable("gui.sandevistan.jei.reputation", recipe.requiredReputation());
            guiGraphics.drawString(mc.font, text, 14, 62, 0xE0C040, false);
         }
      }
   }
}

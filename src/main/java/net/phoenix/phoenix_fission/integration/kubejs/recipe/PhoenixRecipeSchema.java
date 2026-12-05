package net.phoenix.phoenix_fission.integration.kubejs.recipe;

import com.gregtechceu.gtceu.integration.kjs.recipe.GTRecipeSchema;
import com.gregtechceu.gtceu.integration.kjs.recipe.GTRecipeSchema.GTRecipeJS;
import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import net.minecraft.resources.ResourceLocation;

public interface PhoenixRecipeSchema {
   RecipeSchema SCHEMA = new RecipeSchema(
         PhoenixRecipeSchema.PhoenixRecipeJS.class,
         PhoenixRecipeSchema.PhoenixRecipeJS::new,
         new RecipeKey[]{
            GTRecipeSchema.DURATION,
            GTRecipeSchema.DATA,
            GTRecipeSchema.CONDITIONS,
            GTRecipeSchema.ALL_INPUTS,
            GTRecipeSchema.ALL_TICK_INPUTS,
            GTRecipeSchema.ALL_OUTPUTS,
            GTRecipeSchema.ALL_TICK_OUTPUTS,
            GTRecipeSchema.INPUT_CHANCE_LOGICS,
            GTRecipeSchema.OUTPUT_CHANCE_LOGICS,
            GTRecipeSchema.TICK_INPUT_CHANCE_LOGICS,
            GTRecipeSchema.TICK_OUTPUT_CHANCE_LOGICS,
            GTRecipeSchema.CATEGORY
         }
      )
      .constructor(
         (recipe, schemaType, keys, from) -> recipe.id((ResourceLocation)from.getValue(recipe, GTRecipeSchema.ID)), new RecipeKey[]{GTRecipeSchema.ID}
      )
      .constructor(
         new RecipeKey[]{
            GTRecipeSchema.DURATION,
            GTRecipeSchema.CONDITIONS,
            GTRecipeSchema.ALL_INPUTS,
            GTRecipeSchema.ALL_OUTPUTS,
            GTRecipeSchema.ALL_TICK_INPUTS,
            GTRecipeSchema.ALL_TICK_OUTPUTS
         }
      );

   class PhoenixRecipeJS extends GTRecipeJS {
   }
}

package net.phoenix.phoenix_fission.common.data;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.data.GTSoundEntries;
import com.lowdragmc.lowdraglib.gui.texture.ProgressTexture.FillDirection;
import com.lowdragmc.lowdraglib.utils.LocalizationUtils;
import net.minecraft.world.item.crafting.RecipeType;
import net.phoenix.phoenix_fission.api.gui.PhoenixGuiTextures;

public class PhoenixRecipeTypes {
   public static GTRecipeType HIGH_PERFORMANCE_BREEDER_REACTOR_RECIPES;
   public static GTRecipeType ADVANCED_PRESSURIZED_FISSION_REACTOR_RECIPES;
   public static GTRecipeType PRESSURIZED_FISSION_REACTOR_RECIPES;
   public static GTRecipeType THERMOELECTRIC_GENERATOR_RECIPES;
   public static GTRecipeType RBMK_REACTOR_RECIPES;
   public static GTRecipeType VVER_REACTOR_RECIPES;
    public static final GTRecipeType DRUM_SEPARATOR_RECIPES = GTRecipeTypes.register("steam_drum_separator", GTRecipeTypes.MULTIBLOCK);
    public static final GTRecipeType SPENT_FUEL_POOL_RECIPES = GTRecipeTypes.register("spent_fuel_pool", GTRecipeTypes.MULTIBLOCK);

   public static void init() {
      HIGH_PERFORMANCE_BREEDER_REACTOR_RECIPES = GTRecipeTypes.register("high_performance_breeder_reactor", "multiblock", new RecipeType[0])
         .setMaxIOSize(2, 2, 2, 2)
         .setSlotOverlay(false, false, GuiTextures.BOX_OVERLAY)
         .setProgressBar(PhoenixGuiTextures.PROGRESS_BAR_FISSION, FillDirection.LEFT_TO_RIGHT)
         .setSound(GTSoundEntries.CHEMICAL)
         .setEUIO(IO.OUT)
         .addDataInfo(data -> {
            int cooling = data.getInt("required_cooling");
            return cooling > 0 ? LocalizationUtils.format("emi_info.phoenix_fission.required_cooling", new Object[]{cooling}) : "";
         });
      PRESSURIZED_FISSION_REACTOR_RECIPES = GTRecipeTypes.register("pressurized_fission_reactor", "multiblock", new RecipeType[0])
         .setMaxIOSize(1, 1, 0, 0)
         .setSlotOverlay(false, false, GuiTextures.BOX_OVERLAY)
         .setProgressBar(PhoenixGuiTextures.PROGRESS_BAR_FISSION, FillDirection.LEFT_TO_RIGHT)
         .setSound(GTSoundEntries.CHEMICAL)
         .setEUIO(IO.OUT)
         .addDataInfo(data -> {
            int cooling = data.getInt("required_cooling");
            return cooling > 0 ? LocalizationUtils.format("emi_info.phoenix_fission.required_cooling", new Object[]{cooling}) : "";
         });
      ADVANCED_PRESSURIZED_FISSION_REACTOR_RECIPES = GTRecipeTypes.register("advanced_pressurized_fission_reactor", "multiblock", new RecipeType[0])
         .setMaxIOSize(1, 1, 1, 1)
         .setSlotOverlay(false, false, GuiTextures.BOX_OVERLAY)
         .setProgressBar(PhoenixGuiTextures.PROGRESS_BAR_FISSION, FillDirection.LEFT_TO_RIGHT)
         .setSound(GTSoundEntries.CHEMICAL)
         .addDataInfo(data -> {
            int cooling = data.getInt("required_cooling");
            return cooling > 0 ? LocalizationUtils.format("emi_info.phoenix_fission.required_cooling", new Object[]{cooling}) : "";
         });
      THERMOELECTRIC_GENERATOR_RECIPES = GTRecipeTypes.register("thermoelectric_generating", "multiblock", new RecipeType[0])
         .setMaxIOSize(1, 0, 1, 1)
         .setSlotOverlay(false, true, GuiTextures.BOX_OVERLAY)
         .setProgressBar(PhoenixGuiTextures.PROGRESS_BAR_FISSION, FillDirection.LEFT_TO_RIGHT)
         .setSound(GTSoundEntries.MIXER)
         .setEUIO(IO.OUT);
      RBMK_REACTOR_RECIPES = GTRecipeTypes.register("rbmk_reactor", "multiblock", new RecipeType[0])
              .setMaxIOSize(0, 0, 2, 2)   // 2 fluid in, 2 fluid out (вода/пар)
              .setEUIO(IO.NONE)
              .setProgressBar(GuiTextures.PROGRESS_BAR_FUSION, FillDirection.LEFT_TO_RIGHT)
              .setSound(GTSoundEntries.ARC);
      VVER_REACTOR_RECIPES = GTRecipeTypes.register("vver_reactor", "multiblock", new RecipeType[0])
              .setMaxIOSize(0, 0, 3, 3)
              .setEUIO(IO.NONE)
              .setProgressBar(GuiTextures.PROGRESS_BAR_FUSION, FillDirection.LEFT_TO_RIGHT)
              .setSound(GTSoundEntries.ARC);
   }
}

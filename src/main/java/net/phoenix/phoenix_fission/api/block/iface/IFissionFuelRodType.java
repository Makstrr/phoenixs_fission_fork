package net.phoenix.phoenix_fission.api.block.iface;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

public interface IFissionFuelRodType extends StringRepresentable {
   @NotNull
   String getName();

   default int getTintColor() {
      return -1;
   }

   default int getNeutronBias() {
      return 0;
   }

   int getBaseHeatProduction();

   @NotNull
   String getFuelKey();

   @NotNull
   String getOutputKey();

   int getDurationTicks();

   int getAmountPerCycle();

   ResourceLocation getTexture();

   /** Предмет полностью остывшего ОЯТ (готового к регенерации). */
   default String getCooledSpentFuelKey() {
      return "phoenix_fission:cooled_spent_fuel_assembly";
   }

   @NotNull
   default String getSerializedName() {
      return this.getName();
   }

   default String getSpentFuelKey() { return "phoenix_fission:spent_fuel_assembly"; }
   default long getSpentFuelDecayTicks() { return 72000L; }
   default double getDecayHeatFraction() { return 0.1; }
}

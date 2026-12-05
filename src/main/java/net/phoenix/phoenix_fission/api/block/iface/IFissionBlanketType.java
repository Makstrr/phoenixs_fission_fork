package net.phoenix.phoenix_fission.api.block.iface;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

public interface IFissionBlanketType extends StringRepresentable {
   @NotNull
   String getName();

   int getDurationTicks();

   int getAmountPerCycle();

   @NotNull
   String getInputKey();

   @NotNull
   String getRequiredFuelKey();

   default int getTintColor() {
      return -1;
   }

   List<IFissionBlanketType.BlanketOutput> getOutputs();

   @NotNull
   ResourceLocation getTexture();

   @NotNull
   default String getSerializedName() {
      return this.getName();
   }

   record BlanketOutput(String key, int weight, int instability) {
   }
}

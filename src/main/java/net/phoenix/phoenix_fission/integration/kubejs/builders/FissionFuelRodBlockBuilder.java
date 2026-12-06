package net.phoenix.phoenix_fission.integration.kubejs.builders;

import dev.latvian.mods.kubejs.block.BlockBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.api.PhoenixAPI;
import net.phoenix.phoenix_fission.api.block.FissionFuelRodBlock;
import net.phoenix.phoenix_fission.api.block.iface.IFissionFuelRodType;
import org.jetbrains.annotations.NotNull;

public class FissionFuelRodBlockBuilder extends BlockBuilder {
   public transient int baseHeatProduction = 50;
   public transient int tier = 1;
   public transient int durationTicks = 20;
   public transient int amountPerCycle = 1;
   public transient int neutronBias = 0;
   public transient int tintColor = -1;
   @NotNull
   public transient String fuelKey = "";
   @NotNull
   public transient String outputKey = "";
   @NotNull
   public transient String spentFuelKey = "phoenix_fission:spent_fuel_assembly";
   @NotNull
   public transient String cooledSpentFuelKey = "phoenix_fission:cooled_spent_fuel_assembly";
   public transient long spentFuelDecayTicks = 72000L;
   public transient double decayHeatFraction = 0.1;
   public transient String texture = "phoenix_fission:block/fission/fuel_rod_base";

   public FissionFuelRodBlockBuilder(ResourceLocation i) {
      super(i);
      this.noValidSpawns(true);
   }

   @Override
   public Block createObject() {
      KjsFuelRodType type = new KjsFuelRodType();
      FissionFuelRodBlock result = new FissionFuelRodBlock(this.createProperties(), type);
      PhoenixAPI.FISSION_FUEL_RODS.put(type, () -> result);
      return result;
   }

   public FissionFuelRodBlockBuilder baseHeatProduction(int baseHeatProduction) {
      this.baseHeatProduction = baseHeatProduction;
      return this;
   }

   public FissionFuelRodBlockBuilder tier(int tier) {
      this.tier = tier;
      return this;
   }

   public FissionFuelRodBlockBuilder durationTicks(int durationTicks) {
      this.durationTicks = durationTicks;
      return this;
   }

   public FissionFuelRodBlockBuilder amountPerCycle(int amountPerCycle) {
      this.amountPerCycle = amountPerCycle;
      return this;
   }

   public FissionFuelRodBlockBuilder neutronBias(int neutronBias) {
      this.neutronBias = neutronBias;
      return this;
   }

   public FissionFuelRodBlockBuilder tintColor(int tintColor) {
      this.tintColor = tintColor;
      return this;
   }

   public FissionFuelRodBlockBuilder fuelKey(@NotNull String fuelKey) {
      this.fuelKey = fuelKey == null ? "" : fuelKey;
      return this;
   }

   public FissionFuelRodBlockBuilder outputKey(@NotNull String outputKey) {
      this.outputKey = outputKey == null ? "" : outputKey;
      return this;
   }

   public FissionFuelRodBlockBuilder spentFuelKey(@NotNull String spentFuelKey) {
      this.spentFuelKey = spentFuelKey == null ? "" : spentFuelKey;
      return this;
   }

   public FissionFuelRodBlockBuilder cooledSpentFuelKey(@NotNull String cooledSpentFuelKey) {
      this.cooledSpentFuelKey = cooledSpentFuelKey == null ? "" : cooledSpentFuelKey;
      return this;
   }

   public FissionFuelRodBlockBuilder spentFuelDecayTicks(long spentFuelDecayTicks) {
      this.spentFuelDecayTicks = spentFuelDecayTicks;
      return this;
   }

   public FissionFuelRodBlockBuilder decayHeatFraction(double decayHeatFraction) {
      this.decayHeatFraction = decayHeatFraction;
      return this;
   }

   public FissionFuelRodBlockBuilder texture(String texture) {
      this.texture = texture;
      return this;
   }

   public class KjsFuelRodType implements IFissionFuelRodType {
      @NotNull
      @Override
      public String getName() {
         return FissionFuelRodBlockBuilder.this.id.getPath();
      }

      @Override
      public int getTintColor() {
         return FissionFuelRodBlockBuilder.this.tintColor;
      }

      @Override
      public int getBaseHeatProduction() {
         return Math.max(0, FissionFuelRodBlockBuilder.this.baseHeatProduction);
      }

      @Override
      public int getDurationTicks() {
         return Math.max(1, FissionFuelRodBlockBuilder.this.durationTicks);
      }

      @Override
      public int getAmountPerCycle() {
         return Math.max(1, FissionFuelRodBlockBuilder.this.amountPerCycle);
      }

      @Override
      public int getNeutronBias() {
         return FissionFuelRodBlockBuilder.this.neutronBias;
      }

      @NotNull
      @Override
      public String getFuelKey() {
         return FissionFuelRodBlockBuilder.this.fuelKey;
      }

      @NotNull
      @Override
      public String getOutputKey() {
         return FissionFuelRodBlockBuilder.this.outputKey;
      }

      @Override
      public String getSpentFuelKey() {
         return FissionFuelRodBlockBuilder.this.spentFuelKey;
      }

      @Override
      public String getCooledSpentFuelKey() {
         return FissionFuelRodBlockBuilder.this.cooledSpentFuelKey;
      }

      @Override
      public long getSpentFuelDecayTicks() {
         return Math.max(1L, FissionFuelRodBlockBuilder.this.spentFuelDecayTicks);
      }

      @Override
      public double getDecayHeatFraction() {
         return Math.max(0.0, FissionFuelRodBlockBuilder.this.decayHeatFraction);
      }

      @NotNull
      @Override
      public ResourceLocation getTexture() {
         ResourceLocation rl = ResourceLocation.tryParse(FissionFuelRodBlockBuilder.this.texture);
         return rl != null ? rl : PhoenixFission.id("block/fission/fuel_rod_base");
      }

      @NotNull
      @Override
      public String getSerializedName() {
         return this.getName();
      }
   }
}

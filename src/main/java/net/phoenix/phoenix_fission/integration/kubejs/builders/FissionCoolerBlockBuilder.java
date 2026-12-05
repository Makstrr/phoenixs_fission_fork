package net.phoenix.phoenix_fission.integration.kubejs.builders;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import dev.latvian.mods.kubejs.block.BlockBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.phoenix.phoenix_fission.api.PhoenixAPI;
import net.phoenix.phoenix_fission.api.block.FissionCoolerBlock;
import net.phoenix.phoenix_fission.api.block.iface.IFissionCoolerType;
import org.jetbrains.annotations.NotNull;

public class FissionCoolerBlockBuilder extends BlockBuilder {
   public transient int coolerTemperature = 1000;
   public transient int coolantUsagePerTick = 10;
   public transient int outputCoolantAmountPerTick = -1;
   public transient double flatCoolingHUt = 0.0;
   public transient boolean isPassive = false;
   public transient double conductivity = -1.0;
   @NotNull
   public transient String requiredCoolantMaterialId = "gtceu:distilled_water";
   @NotNull
   public transient String outputCoolantFluidId = "gtceu:steam";
   public transient String texture = "phoenix_fission:block/fission/cooler_base";

   public FissionCoolerBlockBuilder(ResourceLocation i) {
      super(i);
      this.noValidSpawns(true);
   }

   public Block createObject() {
      IFissionCoolerType type = new FissionCoolerBlockBuilder.KjsCoolerType();
      FissionCoolerBlock result = new FissionCoolerBlock(this.createProperties(), type);
      PhoenixAPI.FISSION_COOLERS.put(type, () -> result);
      return result;
   }

   public FissionCoolerBlockBuilder coolerTemperature(int coolerTemperature) {
      this.coolerTemperature = coolerTemperature;
      return this;
   }

   public FissionCoolerBlockBuilder coolantUsagePerTick(int coolantUsagePerTick) {
      this.coolantUsagePerTick = coolantUsagePerTick;
      return this;
   }

   public FissionCoolerBlockBuilder outputCoolantAmountPerTick(int outputCoolantAmountPerTick) {
      this.outputCoolantAmountPerTick = outputCoolantAmountPerTick;
      return this;
   }

   public FissionCoolerBlockBuilder flatCoolingHUt(double flatCoolingHUt) {
      this.flatCoolingHUt = flatCoolingHUt;
      return this;
   }

   public FissionCoolerBlockBuilder isPassive(boolean isPassive) {
      this.isPassive = isPassive;
      return this;
   }

   public FissionCoolerBlockBuilder conductivity(double conductivity) {
      this.conductivity = conductivity;
      return this;
   }

   public FissionCoolerBlockBuilder requiredCoolantMaterialId(@NotNull String requiredCoolantMaterialId) {
      if (requiredCoolantMaterialId == null) {
         throw new NullPointerException("requiredCoolantMaterialId is marked non-null but is null");
      }

      this.requiredCoolantMaterialId = requiredCoolantMaterialId;
      return this;
   }

   public FissionCoolerBlockBuilder outputCoolantFluidId(@NotNull String outputCoolantFluidId) {
      if (outputCoolantFluidId == null) {
         throw new NullPointerException("outputCoolantFluidId is marked non-null but is null");
      }

      this.outputCoolantFluidId = outputCoolantFluidId;
      return this;
   }

   public FissionCoolerBlockBuilder texture(String texture) {
      this.texture = texture;
      return this;
   }

   public class KjsCoolerType implements IFissionCoolerType {
      @NotNull
      @Override
      public String getName() {
         return FissionCoolerBlockBuilder.this.id.getPath();
      }

      @Override
      public int getCoolerTemperature() {
         return Math.max(0, FissionCoolerBlockBuilder.this.coolerTemperature);
      }

      @Override
      public int getCoolantUsagePerTick() {
         return Math.max(0, FissionCoolerBlockBuilder.this.coolantUsagePerTick);
      }

      @Override
      public int getCoolantPerTick() {
         return this.getCoolantUsagePerTick();
      }

      @Override
      public int getOutputCoolantPerTick() {
         return FissionCoolerBlockBuilder.this.outputCoolantAmountPerTick >= 0
            ? FissionCoolerBlockBuilder.this.outputCoolantAmountPerTick
            : this.getCoolantUsagePerTick();
      }

      @NotNull
      @Override
      public String getRequiredCoolantMaterialId() {
         return this.isPassive() ? "none" : FissionCoolerBlockBuilder.this.requiredCoolantMaterialId;
      }

      @NotNull
      @Override
      public String getOutputCoolantFluidId() {
         return this.isPassive() ? "none" : FissionCoolerBlockBuilder.this.outputCoolantFluidId;
      }

      @Override
      public double getFlatCoolingHUt() {
         return FissionCoolerBlockBuilder.this.flatCoolingHUt;
      }

      @Override
      public double getConductivity() {
         return FissionCoolerBlockBuilder.this.conductivity;
      }

      @Override
      public boolean isPassive() {
         return FissionCoolerBlockBuilder.this.isPassive || "none".equalsIgnoreCase(FissionCoolerBlockBuilder.this.requiredCoolantMaterialId);
      }

      @NotNull
      @Override
      public ResourceLocation getTexture() {
         ResourceLocation rl = ResourceLocation.tryParse(FissionCoolerBlockBuilder.this.texture);
         return rl != null ? rl : ResourceLocation.fromNamespaceAndPath("phoenix_fission", "block/fission/cooler_base");
      }

      @NotNull
      @Override
      public String getSerializedName() {
         return this.getName();
      }

      @NotNull
      @Override
      public Material getMaterial() {
         return GTMaterials.NULL;
      }
   }
}

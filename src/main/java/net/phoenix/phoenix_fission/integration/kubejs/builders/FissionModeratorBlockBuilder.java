package net.phoenix.phoenix_fission.integration.kubejs.builders;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import dev.latvian.mods.kubejs.block.BlockBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.api.PhoenixAPI;
import net.phoenix.phoenix_fission.api.block.FissionModeratorBlock;
import net.phoenix.phoenix_fission.api.block.iface.IFissionModeratorType;
import org.jetbrains.annotations.NotNull;

public class FissionModeratorBlockBuilder extends BlockBuilder {
   public transient int euBoost = 1;
   public transient int fuelDiscount = 1;
   public transient double heatMultiplier = 1.0;
   public transient int parallelBonus = 0;
   public transient int tintColor = -1;
   public transient String texture = "phoenix_fission:block/fission/moderator_base";

   public FissionModeratorBlockBuilder(ResourceLocation i) {
      super(i);
      this.noValidSpawns(true);
   }

   @Override
   public Block createObject() {
      IFissionModeratorType type = new KjsModeratorType();
      FissionModeratorBlock result = new FissionModeratorBlock(this.createProperties(), type);
      PhoenixAPI.FISSION_MODERATORS.put(type, () -> result);
      return result;
   }

   public FissionModeratorBlockBuilder euBoost(int euBoost) {
      this.euBoost = euBoost;
      return this;
   }

   public FissionModeratorBlockBuilder fuelDiscount(int fuelDiscount) {
      this.fuelDiscount = fuelDiscount;
      return this;
   }

   public FissionModeratorBlockBuilder heatMultiplier(double heatMultiplier) {
      this.heatMultiplier = heatMultiplier;
      return this;
   }

   public FissionModeratorBlockBuilder parallelBonus(int parallelBonus) {
      this.parallelBonus = parallelBonus;
      return this;
   }

   public FissionModeratorBlockBuilder tintColor(int tintColor) {
      this.tintColor = tintColor;
      return this;
   }

   public FissionModeratorBlockBuilder texture(String texture) {
      this.texture = texture;
      return this;
   }

   public class KjsModeratorType implements IFissionModeratorType {
      @NotNull
      @Override
      public String getName() {
         return FissionModeratorBlockBuilder.this.id.getPath();
      }

      @Override
      public int getTintColor() {
         return FissionModeratorBlockBuilder.this.tintColor;
      }

      @Override
      public int getEUBoost() {
         return Math.max(0, FissionModeratorBlockBuilder.this.euBoost);
      }

      @Override
      public int getFuelDiscount() {
         return Math.max(0, FissionModeratorBlockBuilder.this.fuelDiscount);
      }

      @Override
      public double getHeatMultiplier() {
         return FissionModeratorBlockBuilder.this.heatMultiplier;
      }

      @Override
      public int getParallelBonus() {
         return Math.max(0, FissionModeratorBlockBuilder.this.parallelBonus);
      }

      @NotNull
      @Override
      public ResourceLocation getTexture() {
         ResourceLocation rl = ResourceLocation.tryParse(FissionModeratorBlockBuilder.this.texture);
         return rl != null ? rl : PhoenixFission.id("block/fission/moderator_base");
      }

      @NotNull
      @Override
      public String getSerializedName() {
         return this.getName();
      }

      @Override
      public Material getMaterial() {
         return GTMaterials.NULL;
      }
   }
}
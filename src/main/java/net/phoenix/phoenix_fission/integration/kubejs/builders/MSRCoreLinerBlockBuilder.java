package net.phoenix.phoenix_fission.integration.kubejs.builders;

import dev.latvian.mods.kubejs.block.BlockBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.phoenix.phoenix_fission.api.PhoenixAPI;
import net.phoenix.phoenix_fission.api.block.MSRCoreLinerBlock;
import net.phoenix.phoenix_fission.api.block.iface.IMSRCoreLinerType;
import org.jetbrains.annotations.NotNull;

public class MSRCoreLinerBlockBuilder extends BlockBuilder {
   public transient int tier = 1;
   public transient int fluidFlowRate = 20;
   public transient double heatPerMb = 10.0;
   @NotNull
   public transient String inputFluidId = "minecraft:empty";
   @NotNull
   public transient String outputFluidId = "minecraft:empty";
   public transient String texture = "phoenix_fission:block/fission/liner_base";

   public MSRCoreLinerBlockBuilder(ResourceLocation i) {
      super(i);
      this.noValidSpawns(true);
   }

   public Block createObject() {
      IMSRCoreLinerType type = new MSRCoreLinerBlockBuilder.KjsLinerType();
      MSRCoreLinerBlock result = new MSRCoreLinerBlock(this.createProperties(), type);
      PhoenixAPI.MSR_LINERS.put(type, () -> result);
      return result;
   }

   public MSRCoreLinerBlockBuilder tier(int tier) {
      this.tier = tier;
      return this;
   }

   public MSRCoreLinerBlockBuilder fluidFlowRate(int fluidFlowRate) {
      this.fluidFlowRate = fluidFlowRate;
      return this;
   }

   public MSRCoreLinerBlockBuilder heatPerMb(double heatPerMb) {
      this.heatPerMb = heatPerMb;
      return this;
   }

   public MSRCoreLinerBlockBuilder inputFluidId(@NotNull String inputFluidId) {
      if (inputFluidId == null) {
         throw new NullPointerException("inputFluidId is marked non-null but is null");
      }

      this.inputFluidId = inputFluidId;
      return this;
   }

   public MSRCoreLinerBlockBuilder outputFluidId(@NotNull String outputFluidId) {
      if (outputFluidId == null) {
         throw new NullPointerException("outputFluidId is marked non-null but is null");
      }

      this.outputFluidId = outputFluidId;
      return this;
   }

   public MSRCoreLinerBlockBuilder texture(String texture) {
      this.texture = texture;
      return this;
   }

   public class KjsLinerType implements IMSRCoreLinerType {
      @NotNull
      @Override
      public String getName() {
         return MSRCoreLinerBlockBuilder.this.id.getPath();
      }

      @Override
      public int getFluidFlowRate() {
         return Math.max(0, MSRCoreLinerBlockBuilder.this.fluidFlowRate);
      }

      @Override
      public double getHeatPerMb() {
         return Math.max(0.0, MSRCoreLinerBlockBuilder.this.heatPerMb);
      }

      @NotNull
      @Override
      public String getInputFluidId() {
         return MSRCoreLinerBlockBuilder.this.inputFluidId.isEmpty() ? "minecraft:empty" : MSRCoreLinerBlockBuilder.this.inputFluidId;
      }

      @NotNull
      @Override
      public String getOutputFluidId() {
         return MSRCoreLinerBlockBuilder.this.outputFluidId.isEmpty() ? "minecraft:empty" : MSRCoreLinerBlockBuilder.this.outputFluidId;
      }

      @NotNull
      @Override
      public ResourceLocation getTexture() {
         ResourceLocation rl = ResourceLocation.tryParse(MSRCoreLinerBlockBuilder.this.texture);
         return rl != null ? rl : ResourceLocation.fromNamespaceAndPath("phoenix_fission", "block/fission/liner_base");
      }

      @NotNull
      public String getSerializedName() {
         return this.getName();
      }
   }
}

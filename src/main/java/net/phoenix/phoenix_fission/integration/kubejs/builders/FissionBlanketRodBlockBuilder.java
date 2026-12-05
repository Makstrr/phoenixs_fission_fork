package net.phoenix.phoenix_fission.integration.kubejs.builders;

import dev.latvian.mods.kubejs.block.BlockBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.phoenix.phoenix_fission.api.PhoenixAPI;
import net.phoenix.phoenix_fission.api.block.FissionBlanketBlock;
import net.phoenix.phoenix_fission.api.block.iface.IFissionBlanketType;
import org.jetbrains.annotations.NotNull;

public class FissionBlanketRodBlockBuilder extends BlockBuilder {
   public transient int durationTicks = 1200;
   public transient int amountPerCycle = 1;
   @NotNull
   public transient String inputKey = "";
   public transient List<IFissionBlanketType.BlanketOutput> outputs = new ArrayList<>();
   public transient String texture = "phoenix_fission:block/fission/blanket_base";

   public FissionBlanketRodBlockBuilder(ResourceLocation i) {
      super(i);
      this.noValidSpawns(true);
   }

   public Block createObject() {
      IFissionBlanketType type = new FissionBlanketRodBlockBuilder.KjsBlanketType();
      FissionBlanketBlock result = new FissionBlanketBlock(this.createProperties(), type);
      PhoenixAPI.FISSION_BLANKETS.put(type, () -> result);
      return result;
   }

   public FissionBlanketRodBlockBuilder durationTicks(int durationTicks) {
      this.durationTicks = durationTicks;
      return this;
   }

   public FissionBlanketRodBlockBuilder amountPerCycle(int amountPerCycle) {
      this.amountPerCycle = amountPerCycle;
      return this;
   }

   public FissionBlanketRodBlockBuilder inputKey(@NotNull String inputKey) {
      if (inputKey == null) {
         throw new NullPointerException("inputKey is marked non-null but is null");
      }

      this.inputKey = inputKey;
      return this;
   }

   public FissionBlanketRodBlockBuilder texture(String texture) {
      this.texture = texture;
      return this;
   }

   public class KjsBlanketType implements IFissionBlanketType {
      @Override
      public int getDurationTicks() {
         return Math.max(1, FissionBlanketRodBlockBuilder.this.durationTicks);
      }

      @Override
      public int getAmountPerCycle() {
         return Math.max(1, FissionBlanketRodBlockBuilder.this.amountPerCycle);
      }

      @NotNull
      @Override
      public String getInputKey() {
         return FissionBlanketRodBlockBuilder.this.inputKey.isEmpty() ? "minecraft:air" : FissionBlanketRodBlockBuilder.this.inputKey;
      }

      @NotNull
      @Override
      public String getRequiredFuelKey() {
         return "";
      }

      @Override
      public List<IFissionBlanketType.BlanketOutput> getOutputs() {
         return FissionBlanketRodBlockBuilder.this.outputs;
      }

      @NotNull
      @Override
      public ResourceLocation getTexture() {
         ResourceLocation rl = ResourceLocation.tryParse(FissionBlanketRodBlockBuilder.this.texture);
         return rl != null ? rl : ResourceLocation.fromNamespaceAndPath("phoenix_fission", "block/fission/blanket_base");
      }

      @NotNull
      @Override
      public String getSerializedName() {
         return this.getName();
      }

      @NotNull
      @Override
      public String getName() {
         return FissionBlanketRodBlockBuilder.this.id.getPath();
      }
   }
}

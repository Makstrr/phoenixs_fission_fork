package net.phoenix.phoenix_fission.api.block;

import com.gregtechceu.gtceu.api.block.ActiveBlock;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.utils.GTUtil;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.ParametersAreNonnullByDefault;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.registries.ForgeRegistries;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.api.block.iface.IFissionCoolerType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@ParametersAreNonnullByDefault
public class FissionCoolerBlock extends ActiveBlock {
   private final IFissionCoolerType coolerType;

   public FissionCoolerBlock(Properties props, IFissionCoolerType type) {
      super(props);
      this.coolerType = type;
   }

   public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
      if (!GTUtil.isShiftDown()) {
         tooltip.add(Component.translatable("block.phoenix_fission.fission_moderator.shift").withStyle(ChatFormatting.GRAY));
      } else {
         tooltip.add(
            Component.translatable("block.phoenix_fission.fission_cooler.info_header")
               .withStyle(new ChatFormatting[]{ChatFormatting.AQUA, ChatFormatting.BOLD})
         );
         if (this.coolerType.isPassive()) {
            tooltip.add(Component.literal("Passive: no coolant required").withStyle(ChatFormatting.GREEN));
            tooltip.add(
               Component.literal("Flat cooling: ")
                  .append(Component.literal(String.format("%.0f HU/t", this.coolerType.getFlatCoolingHUt())).withStyle(ChatFormatting.AQUA))
            );
         } else {
            String inId = this.coolerType.getRequiredCoolantMaterialId();
            tooltip.add(Component.translatable("phoenix_fission.coolant_required", new Object[]{getFluidDisplayName(inId)}).withStyle(ChatFormatting.WHITE));
            String outId = this.coolerType.getOutputCoolantFluidId();
            if (!outId.equalsIgnoreCase(inId)) {
               tooltip.add(Component.translatable("phoenix_fission.coolant_output", new Object[]{getFluidDisplayName(outId)}).withStyle(ChatFormatting.GRAY));
            }

            tooltip.add(
               Component.translatable("phoenix_fission.coolant_usage_value", new Object[]{this.coolerType.getCoolantUsagePerTick()})
                  .withStyle(ChatFormatting.LIGHT_PURPLE)
            );
            if (this.coolerType.getOutputCoolantPerTick() != this.coolerType.getCoolantUsagePerTick() && !outId.equalsIgnoreCase(inId)) {
               tooltip.add(
                  Component.translatable("phoenix_fission.coolant_output_value", new Object[]{this.coolerType.getOutputCoolantPerTick()})
                     .withStyle(ChatFormatting.LIGHT_PURPLE)
               );
            }

            tooltip.add(
               Component.translatable(
                     "phoenix_fission.cooling_power",
                     new Object[]{Component.literal(String.valueOf(this.coolerType.getCoolerTemperature())).withStyle(ChatFormatting.BLUE)}
                  )
                  .append(Component.literal(" K threshold").withStyle(ChatFormatting.GRAY))
            );
            tooltip.add(
               Component.translatable(
                  "phoenix_fission.conductivity",
                  new Object[]{Component.literal(String.format("%.2f W/m·K", this.coolerType.getConductivity())).withStyle(ChatFormatting.GOLD)}
               )
            );
         }
      }
   }

   public static Component getFluidDisplayName(String fluidId) {
      if (!fluidId.isEmpty() && !"none".equalsIgnoreCase(fluidId)) {
         ResourceLocation rl = ResourceLocation.tryParse(fluidId);
         if (rl == null) {
            return Component.translatable(fluidId).withStyle(ChatFormatting.YELLOW);
         }

         Fluid f = (Fluid)ForgeRegistries.FLUIDS.getValue(rl);
         return f != null && f != Fluids.EMPTY
            ? Component.translatable(f.getFluidType().getDescriptionId())
            : Component.translatable(fluidId).withStyle(ChatFormatting.YELLOW);
      } else {
         return Component.literal("None").withStyle(ChatFormatting.GRAY);
      }
   }

   public IFissionCoolerType getCoolerType() {
      return this.coolerType;
   }

   public static class BindableCoolerType implements StringRepresentable, IFissionCoolerType {
      @NotNull
      private final String name;
      private final int tier;
      private final int tintColor;
      private final Supplier<Integer> tempSupplier;
      private final Supplier<Integer> usageSupplier;
      private final Supplier<Integer> outputAmountSupplier;
      private final Supplier<String> inputSupplier;
      private final Supplier<String> outputSupplier;
      private final Supplier<Double> flatSupplier;

      public BindableCoolerType(
         String name,
         int tier,
         int tintColor,
         Supplier<Integer> tempSupplier,
         Supplier<Integer> usageSupplier,
         Supplier<String> inputSupplier,
         Supplier<String> outputSupplier,
         Supplier<Double> flatSupplier
      ) {
         this(name, tier, tintColor, tempSupplier, usageSupplier, usageSupplier, inputSupplier, outputSupplier, flatSupplier);
      }

      public BindableCoolerType(
         String name,
         int tier,
         int tintColor,
         Supplier<Integer> tempSupplier,
         Supplier<Integer> usageSupplier,
         Supplier<Integer> outputAmountSupplier,
         Supplier<String> inputSupplier,
         Supplier<String> outputSupplier,
         Supplier<Double> flatSupplier
      ) {
         this.name = name;
         this.tier = tier;
         this.tintColor = tintColor;
         this.tempSupplier = tempSupplier;
         this.usageSupplier = usageSupplier;
         this.outputAmountSupplier = outputAmountSupplier;
         this.inputSupplier = inputSupplier;
         this.outputSupplier = outputSupplier;
         this.flatSupplier = flatSupplier;
      }

      @Override
      public int getCoolerTemperature() {
         return this.tempSupplier.get();
      }

      @Override
      public int getCoolantPerTick() {
         return this.usageSupplier.get();
      }

      @Override
      public int getOutputCoolantPerTick() {
         return this.outputAmountSupplier.get();
      }

      @NotNull
      @Override
      public String getRequiredCoolantMaterialId() {
         return this.inputSupplier.get();
      }

      @NotNull
      @Override
      public String getOutputCoolantFluidId() {
         return this.outputSupplier.get();
      }

      @Override
      public double getFlatCoolingHUt() {
         return this.flatSupplier.get();
      }

      @Override
      public int getCoolantUsagePerTick() {
         return this.getCoolantPerTick();
      }

      @NotNull
      @Override
      public ResourceLocation getTexture() {
         return PhoenixFission.id("block/fission/cooler_base");
      }

      @NotNull
      @Override
      public String getSerializedName() {
         return this.name;
      }

      @Override
      public Material getMaterial() {
         return GTMaterials.NULL;
      }

      @NotNull
      @Override
      public String getName() {
         return this.name;
      }

      public int getTier() {
         return this.tier;
      }

      @Override
      public int getTintColor() {
         return this.tintColor;
      }
   }
}

package net.phoenix.phoenix_fission.api.block;

import com.gregtechceu.gtceu.api.block.ActiveBlock;
import com.gregtechceu.gtceu.utils.GTUtil;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javax.annotation.ParametersAreNonnullByDefault;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.phoenix.phoenix_fission.api.block.iface.IMSRCoreLinerType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@ParametersAreNonnullByDefault
public class MSRCoreLinerBlock extends ActiveBlock {
   private final IMSRCoreLinerType linerType;

   public MSRCoreLinerBlock(Properties props, IMSRCoreLinerType type) {
      super(props);
      this.linerType = type;
   }

   public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
      if (!GTUtil.isShiftDown()) {
         tooltip.add(Component.translatable("block.phoenix_fission.fission_moderator.shift").withStyle(ChatFormatting.GRAY));
      } else {
         tooltip.add(
            Component.translatable("block.phoenix_fission.msr_liner.info_header").withStyle(new ChatFormatting[]{ChatFormatting.GREEN, ChatFormatting.BOLD})
         );
         tooltip.add(
            Component.translatable("phoenix_fission.msr_liner.flow_rate", new Object[]{this.linerType.getFluidFlowRate()}).withStyle(ChatFormatting.YELLOW)
         );
         tooltip.add(
            Component.translatable("phoenix_fission.msr_liner.thermal_dissipation", new Object[]{String.format("%.1f", this.linerType.getHeatPerMb())})
               .withStyle(ChatFormatting.RED)
         );
         String inputFluidName = this.cleanFluidName(this.linerType.getInputFluidId());
         String outputFluidName = this.cleanFluidName(this.linerType.getOutputFluidId());
         tooltip.add(Component.translatable("phoenix_fission.msr_liner.input_salt", new Object[]{inputFluidName}).withStyle(ChatFormatting.AQUA));
         tooltip.add(Component.translatable("phoenix_fission.msr_liner.output_salt", new Object[]{outputFluidName}).withStyle(ChatFormatting.DARK_AQUA));
      }
   }

   private String cleanFluidName(String fluidId) {
      if (fluidId.isEmpty()) {
         return "None";
      }

      String path = fluidId.contains(":") ? fluidId.split(":")[1] : fluidId;
      return Arrays.stream(path.split("_")).map(word -> word.substring(0, 1).toUpperCase() + word.substring(1)).collect(Collectors.joining(" "));
   }

   public IMSRCoreLinerType getLinerType() {
      return this.linerType;
   }

   public static class BindableLinerType implements IMSRCoreLinerType {
      @NotNull
      private final String name;
      private final int tier;
      private final Supplier<Integer> flowRateSupplier;
      private final Supplier<Double> heatSupplier;
      private final Supplier<String> inputFluidSupplier;
      private final Supplier<String> outputFluidSupplier;
      private final Supplier<ResourceLocation> textureSupplier;

      public BindableLinerType(
         String name,
         int tier,
         Supplier<Integer> flowRateSupplier,
         Supplier<Double> heatSupplier,
         Supplier<String> inputFluidSupplier,
         Supplier<String> outputFluidSupplier,
         Supplier<ResourceLocation> textureSupplier
      ) {
         this.name = name;
         this.tier = tier;
         this.flowRateSupplier = flowRateSupplier;
         this.heatSupplier = heatSupplier;
         this.inputFluidSupplier = inputFluidSupplier;
         this.outputFluidSupplier = outputFluidSupplier;
         this.textureSupplier = textureSupplier;
      }

      @Override
      public int getFluidFlowRate() {
         return this.flowRateSupplier.get();
      }

      @Override
      public double getHeatPerMb() {
         return this.heatSupplier.get();
      }

      @Override
      public String getInputFluidId() {
         return this.inputFluidSupplier.get();
      }

      @Override
      public String getOutputFluidId() {
         return this.outputFluidSupplier.get();
      }

      @Override
      public ResourceLocation getTexture() {
         return this.textureSupplier.get();
      }

      @NotNull
      public String getSerializedName() {
         return this.name;
      }

      @NotNull
      @Override
      public String getName() {
         return this.name;
      }

      public int getTier() {
         return this.tier;
      }
   }
}

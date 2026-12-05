package net.phoenix.phoenix_fission.api.block;

import com.gregtechceu.gtceu.api.block.ActiveBlock;
import com.gregtechceu.gtceu.utils.GTUtil;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.ParametersAreNonnullByDefault;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.api.block.iface.IFissionBlanketType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@ParametersAreNonnullByDefault
public class FissionBlanketBlock extends ActiveBlock {
   private final IFissionBlanketType blanketType;

   public FissionBlanketBlock(Properties properties, IFissionBlanketType blanketType) {
      super(properties);
      this.blanketType = blanketType;
   }

   public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
      if (!GTUtil.isShiftDown()) {
         tooltip.add(Component.translatable("block.phoenix_fission.fission_moderator.shift").withStyle(ChatFormatting.GRAY));
      } else {
         tooltip.add(
            Component.translatable("block.phoenix_fission.fission_blanket.info_header")
               .withStyle(new ChatFormatting[]{ChatFormatting.AQUA, ChatFormatting.BOLD})
         );
         tooltip.add(
            Component.literal(" - ")
               .append(Component.translatable("phoenix_fission.tooltip.required_fuel"))
               .append(Component.literal(": "))
               .append(FissionFuelRodBlock.getRegistryDisplayName(this.blanketType.getRequiredFuelKey()).copy().withStyle(ChatFormatting.DARK_RED))
         );
         double seconds = this.blanketType.getDurationTicks() / 20.0;
         tooltip.add(Component.translatable("phoenix_fission.blanket.generation_features").withStyle(ChatFormatting.GRAY));
         tooltip.add(
            Component.literal(" - ")
               .append(Component.translatable("phoenix_fission.tooltip.amount"))
               .append(Component.literal(": " + this.blanketType.getAmountPerCycle()).withStyle(ChatFormatting.WHITE))
         );
         tooltip.add(
            Component.translatable("gtceu.recipe.duration")
               .append(Component.literal(": " + String.format("%.2f", seconds) + "s").withStyle(ChatFormatting.GOLD))
         );
         tooltip.add(Component.empty());
         tooltip.add(Component.translatable("phoenix_fission.blanket.potential_outputs").withStyle(ChatFormatting.YELLOW));
         List<IFissionBlanketType.BlanketOutput> outs = this.blanketType.getOutputs();
         if (outs != null && !outs.isEmpty()) {
            for (IFissionBlanketType.BlanketOutput o : outs) {
               Component outName = FissionFuelRodBlock.getRegistryDisplayName(o.key());
               ChatFormatting instabilityColor = o.instability() > 3 ? ChatFormatting.RED : (o.instability() > 0 ? ChatFormatting.GOLD : ChatFormatting.BLUE);
               tooltip.add(
                  Component.literal(" - ")
                     .append(outName.copy().withStyle(ChatFormatting.WHITE))
                     .append(
                        Component.literal(" (")
                           .append(Component.literal("W: " + o.weight()).withStyle(ChatFormatting.GRAY))
                           .append(Component.literal(", "))
                           .append(Component.literal("Inst: " + o.instability()).withStyle(instabilityColor))
                           .append(Component.literal(")"))
                     )
               );
            }
         } else {
            tooltip.add(Component.literal(" - (none)").withStyle(ChatFormatting.DARK_GRAY));
         }

         tooltip.add(Component.empty());
         tooltip.add(
            Component.translatable("phoenix_fission.blanket.bias_hint").withStyle(new ChatFormatting[]{ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC})
         );
      }
   }

   public IFissionBlanketType getBlanketType() {
      return this.blanketType;
   }

   public static class BindableBlanketType implements IFissionBlanketType {
      @NotNull
      private final String name;
      private final int tier;
      private final int tintColor;
      @NotNull
      private final List<IFissionBlanketType.BlanketOutput> outputs;
      private final Supplier<String> requiredFuelKeySupplier;
      private final Supplier<Integer> durationSupplier;
      private final Supplier<Integer> amountSupplier;
      private final Supplier<String> inputKeySupplier;

      public BindableBlanketType(
         String name,
         int tier,
         int tintColor,
         List<IFissionBlanketType.BlanketOutput> outputs,
         Supplier<String> requiredFuelKeySupplier,
         Supplier<Integer> durationSupplier,
         Supplier<Integer> amountSupplier,
         Supplier<String> inputKeySupplier
      ) {
         this.name = name;
         this.tier = tier;
         this.tintColor = tintColor;
         this.outputs = outputs;
         this.requiredFuelKeySupplier = requiredFuelKeySupplier;
         this.durationSupplier = durationSupplier;
         this.amountSupplier = amountSupplier;
         this.inputKeySupplier = inputKeySupplier;
      }

      @NotNull
      @Override
      public String getRequiredFuelKey() {
         return this.requiredFuelKeySupplier.get();
      }

      @Override
      public int getDurationTicks() {
         return this.durationSupplier.get();
      }

      @Override
      public int getAmountPerCycle() {
         return this.amountSupplier.get();
      }

      @NotNull
      @Override
      public String getInputKey() {
         return this.inputKeySupplier.get();
      }

      @NotNull
      @Override
      public ResourceLocation getTexture() {
         return PhoenixFission.id("block/fission/blanket_base");
      }

      @NotNull
      @Override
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

      @Override
      public int getTintColor() {
         return this.tintColor;
      }

      @NotNull
      @Override
      public List<IFissionBlanketType.BlanketOutput> getOutputs() {
         return this.outputs;
      }
   }
}

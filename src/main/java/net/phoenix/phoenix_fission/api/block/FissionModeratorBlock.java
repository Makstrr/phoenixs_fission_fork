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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.api.block.iface.IFissionModeratorType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@ParametersAreNonnullByDefault
public class FissionModeratorBlock extends ActiveBlock {
   private final IFissionModeratorType moderatorType;

   public FissionModeratorBlock(Properties properties, IFissionModeratorType moderatorType) {
      super(properties);
      this.moderatorType = moderatorType;
   }

   public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
      if (!GTUtil.isShiftDown()) {
         tooltip.add(Component.translatable("block.phoenix_fission.fission_moderator.shift").withStyle(ChatFormatting.GRAY));
      } else {
         tooltip.add(Component.translatable("block.phoenix_fission.fission_moderator.info_header").withStyle(ChatFormatting.AQUA));
         tooltip.add(
            Component.translatable("block.phoenix_fission.fission_moderator.boost", new Object[]{this.moderatorType.getEUBoost()})
               .withStyle(ChatFormatting.GREEN)
         );
         tooltip.add(
            Component.translatable("block.phoenix_fission.fission_moderator.fuel_discount", new Object[]{this.moderatorType.getFuelDiscount()})
               .withStyle(ChatFormatting.YELLOW)
         );
         tooltip.add(
            Component.translatable(
                  "block.phoenix_fission.fission_moderator.multiplier", new Object[]{String.format("%.2f", this.moderatorType.getHeatMultiplier())}
               )
               .withStyle(ChatFormatting.GOLD)
         );
         tooltip.add(
            Component.translatable("block.phoenix_fission.fission_moderator.parallel", new Object[]{this.moderatorType.getParallelBonus()})
               .withStyle(ChatFormatting.LIGHT_PURPLE)
         );
      }
   }

   public IFissionModeratorType getModeratorType() {
      return this.moderatorType;
   }

   public static class BindableModeratorType implements IFissionModeratorType {
      @NotNull
      private final String name;
      private final int tintColor;
      private final Supplier<Integer> euBoostSupplier;
      private final Supplier<Integer> fuelDiscountSupplier;
      private final Supplier<Double> heatMultiplierSupplier;
      private final Supplier<Integer> parallelBonusSupplier;

      public BindableModeratorType(
         String name,
         int tintColor,
         Supplier<Integer> euBoostSupplier,
         Supplier<Integer> fuelDiscountSupplier,
         Supplier<Double> heatMultiplierSupplier,
         Supplier<Integer> parallelBonusSupplier
      ) {
         this.name = name;
         this.tintColor = tintColor;
         this.euBoostSupplier = euBoostSupplier;
         this.fuelDiscountSupplier = fuelDiscountSupplier;
         this.heatMultiplierSupplier = heatMultiplierSupplier;
         this.parallelBonusSupplier = parallelBonusSupplier;
      }

      @Override
      public int getEUBoost() {
         return this.euBoostSupplier.get();
      }

      @Override
      public int getFuelDiscount() {
         return this.fuelDiscountSupplier.get();
      }

      @Override
      public double getHeatMultiplier() {
         return this.heatMultiplierSupplier.get();
      }

      @Override
      public int getParallelBonus() {
         return this.parallelBonusSupplier.get();
      }

      @NotNull
      @Override
      public ResourceLocation getTexture() {
         return PhoenixFission.id("block/fission/moderator_base");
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

      @Override
      public int getTintColor() {
         return this.tintColor;
      }
   }
}

package net.phoenix.phoenix_fission.integration.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.api.PhoenixAPI;
import net.phoenix.phoenix_fission.api.block.FissionModeratorBlock;
import net.phoenix.phoenix_fission.api.block.iface.IFissionModeratorType;
import org.jetbrains.annotations.Nullable;

public class FissionModeratorEmiRecipe implements EmiRecipe {
   private static final int W = 200;
   private static final int H = 76;
   private final IFissionModeratorType type;
   private final ResourceLocation id;

   public FissionModeratorEmiRecipe(IFissionModeratorType type) {
      this.type = type;
      this.id = PhoenixFission.id("fission_moderator/" + type.getName().toLowerCase(Locale.ROOT).replace(' ', '_'));
   }

   public EmiRecipeCategory getCategory() {
      return PhoenixFissionEmiPlugin.MODERATOR;
   }

   @Nullable
   public ResourceLocation getId() {
      return this.id;
   }

   public List<EmiIngredient> getInputs() {
      return List.of();
   }

   public List<EmiStack> getOutputs() {
      return List.of();
   }

   public int getDisplayWidth() {
      return 200;
   }

   public int getDisplayHeight() {
      return 76;
   }

   public void addWidgets(WidgetHolder widgets) {
      Font font = Minecraft.getInstance().font;
      FissionEmiUtils.drawPanel(widgets, 200, 76);
      Supplier<FissionModeratorBlock> block = PhoenixAPI.FISSION_MODERATORS.get(this.type);
      EmiStack stack = block != null && block.get() != null ? EmiStack.of(new ItemStack(block.get().asItem())) : EmiStack.EMPTY;
      widgets.addSlot(stack, 8, 8);
      String name = FissionEmiUtils.formatName(this.type.getName());
      FissionEmiUtils.text(widgets, name, 30, 8, -1);
      String eu = "+" + this.type.getEUBoost() + "% EU output";
      String fuel = "-" + this.type.getFuelDiscount() + "% fuel usage";
      FissionEmiUtils.text(widgets, eu, 8, 40, -8875);
      FissionEmiUtils.text(widgets, fuel, 8, 51, -7798904);
      String heat = String.format(Locale.ROOT, "x%.1f heat multiplier", this.type.getHeatMultiplier());
      String par = "+" + this.type.getParallelBonus() + " parallel";
      FissionEmiUtils.text(widgets, heat, 200 - font.width(heat) - 8, 40, -26300);
      FissionEmiUtils.text(widgets, par, 200 - font.width(par) - 8, 51, -5579265);
      String note = "Passive reactor bonus while installed";
      FissionEmiUtils.text(widgets, note, 100 - font.width(note) / 2, 64, -1);
   }
}

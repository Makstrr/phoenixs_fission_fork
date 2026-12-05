package net.phoenix.phoenix_fission.integration.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.ResourceLocation;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.api.block.iface.IFissionFuelRodType;
import org.jetbrains.annotations.Nullable;

public class FissionFuelBurnEmiRecipe implements EmiRecipe {
   private static final int W = 200;
   private static final int H = 74;
   private static final int SLOT_Y = 8;
   private static final int IN_X = 12;
   private static final int OUT_X = 170;
   private final IFissionFuelRodType type;
   private final ResourceLocation id;

   public FissionFuelBurnEmiRecipe(IFissionFuelRodType type) {
      this.type = type;
      this.id = PhoenixFission.id("fission_fuel/" + type.getName().toLowerCase(Locale.ROOT).replace(' ', '_'));
   }

   public EmiRecipeCategory getCategory() {
      return PhoenixFissionEmiPlugin.FUEL_BURN;
   }

   @Nullable
   public ResourceLocation getId() {
      return this.id;
   }

   public List<EmiIngredient> getInputs() {
      EmiStack s = FissionEmiUtils.resolveItem(this.type.getFuelKey(), this.type.getAmountPerCycle());
      return s.isEmpty() ? List.of() : List.of(s);
   }

   public List<EmiStack> getOutputs() {
      EmiStack s = FissionEmiUtils.resolveItem(this.type.getOutputKey(), 1);
      return s.isEmpty() ? List.of() : List.of(s);
   }

   public int getDisplayWidth() {
      return 200;
   }

   public int getDisplayHeight() {
      return 74;
   }

   public void addWidgets(WidgetHolder widgets) {
      Font font = Minecraft.getInstance().font;
      FissionEmiUtils.drawPanel(widgets, 200, 74);
      widgets.addSlot(FissionEmiUtils.resolveItem(this.type.getFuelKey(), this.type.getAmountPerCycle()), 12, 8);
      widgets.addSlot(FissionEmiUtils.resolveItem(this.type.getOutputKey(), 1), 170, 8).recipeContext(this);
      EmiTexture arrow = EmiTexture.FULL_ARROW;
      int arrowX = 30 + (140 - arrow.width) / 2;
      widgets.addTexture(arrow, arrowX, 9);
      String name = FissionEmiUtils.formatName(this.type.getName());
      int nameX = 100 - font.width(name) / 2;
      FissionEmiUtils.text(widgets, name, nameX, 34, -1);
      String hut = this.type.getBaseHeatProduction() + " HU/t";
      double sec = this.type.getDurationTicks() / 20.0;
      String dur = String.format(Locale.ROOT, "%.0fs cycle", sec);
      FissionEmiUtils.text(widgets, hut, 8, 46, -26300);
      FissionEmiUtils.text(widgets, dur, 200 - font.width(dur) - 8, 46, -5579265);
      String amt = "x" + this.type.getAmountPerCycle() + " consumed per cycle";
      FissionEmiUtils.text(widgets, amt, 100 - font.width(amt) / 2, 58, -1);
   }
}

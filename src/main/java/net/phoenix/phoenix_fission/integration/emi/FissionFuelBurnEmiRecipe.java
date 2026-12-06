package net.phoenix.phoenix_fission.integration.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.ArrayList;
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
   private final IFissionFuelRodType type;
   private final ResourceLocation id;

   public FissionFuelBurnEmiRecipe(IFissionFuelRodType type) {
      this.type = type;
      this.id = PhoenixFission.id("fission_fuel/" + type.getName().toLowerCase(Locale.ROOT).replace(' ', '_'));
   }

   @Override
   public EmiRecipeCategory getCategory() {
      return PhoenixFissionEmiPlugin.FUEL_BURN;
   }

   @Nullable
   @Override
   public ResourceLocation getId() {
      return this.id;
   }

   private String resolveOutputId() {
      String out = this.type.getOutputKey();
      if (out.isEmpty() || "none".equalsIgnoreCase(out) || "minecraft:air".equalsIgnoreCase(out)) {
         return this.type.getSpentFuelKey();
      }
      return out;
   }

   private boolean usesSpentFuelPool() {
      String out = this.type.getOutputKey();
      return !this.type.getSpentFuelKey().isEmpty()
              && (out.isEmpty() || "none".equalsIgnoreCase(out) || "minecraft:air".equalsIgnoreCase(out) || out.equalsIgnoreCase(this.type.getSpentFuelKey()));
   }

   @Override
   public List<EmiIngredient> getInputs() {
      EmiStack s = FissionEmiUtils.resolveItem(this.type.getFuelKey(), this.type.getAmountPerCycle());
      return s.isEmpty() ? List.of() : List.of(s);
   }

   @Override
   public List<EmiStack> getOutputs() {
      List<EmiStack> outputs = new ArrayList<>();
      EmiStack primary = FissionEmiUtils.resolveItem(this.resolveOutputId(), 1);
      if (!primary.isEmpty()) {
         outputs.add(primary);
      }
      if (this.usesSpentFuelPool()) {
         EmiStack cooled = FissionEmiUtils.resolveItem(this.type.getCooledSpentFuelKey(), 1);
         if (!cooled.isEmpty() && !cooled.equals(primary)) {
            outputs.add(cooled);
         }
      }
      return outputs;
   }

   @Override
   public int getDisplayWidth() {
      return W;
   }

   @Override
   public int getDisplayHeight() {
      return H;
   }

   @Override
   public void addWidgets(WidgetHolder widgets) {
      Font font = Minecraft.getInstance().font;
      FissionEmiUtils.drawPanel(widgets, W, H);

      EmiStack inStack = FissionEmiUtils.resolveItem(this.type.getFuelKey(), this.type.getAmountPerCycle());
      EmiStack outStack = FissionEmiUtils.resolveItem(this.resolveOutputId(), 1);

      widgets.addSlot(inStack, 12, 8);

      EmiTexture arrow = EmiTexture.FULL_ARROW;
      if (this.usesSpentFuelPool()) {
         EmiStack cooledStack = FissionEmiUtils.resolveItem(this.type.getCooledSpentFuelKey(), 1);
         widgets.addTexture(arrow, 42, 9);
         widgets.addSlot(outStack, 78, 8).recipeContext(this);
         widgets.addTexture(arrow, 112, 9);
         widgets.addSlot(cooledStack, 148, 8).recipeContext(this);
      } else {
         int arrowX = 30 + (140 - arrow.width) / 2;
         widgets.addTexture(arrow, arrowX, 9);
         widgets.addSlot(outStack, 170, 8).recipeContext(this);
      }

      String name = FissionEmiUtils.formatName(this.type.getName());
      int nameX = 100 - font.width(name) / 2;
      FissionEmiUtils.text(widgets, name, nameX, 34, -1);

      String hut = this.type.getBaseHeatProduction() + " HU/t";
      double sec = this.type.getDurationTicks() / 20.0;
      String dur = String.format(Locale.ROOT, "%.0fs cycle", sec);
      FissionEmiUtils.text(widgets, hut, 8, 46, -26300);
      FissionEmiUtils.text(widgets, dur, W - font.width(dur) - 8, 46, -5579265);

      String amt = this.usesSpentFuelPool()
              ? String.format(Locale.ROOT, "x%d/cycle | Pool decay: %.0fs", this.type.getAmountPerCycle(), this.type.getSpentFuelDecayTicks() / 20.0)
              : "x" + this.type.getAmountPerCycle() + " consumed per cycle";
      FissionEmiUtils.text(widgets, amt, 100 - font.width(amt) / 2, 58, -1);
   }
}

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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.api.block.iface.IFissionBlanketType;
import org.jetbrains.annotations.Nullable;

public class FissionBlanketEmiRecipe implements EmiRecipe {
   private static final int W = 200;
   private static final int OUT_PER_ROW = 6;
   private static final int SLOT_STEP = 20;
   private final IFissionBlanketType type;
   private final ResourceLocation id;
   private final int outputRows;

   public FissionBlanketEmiRecipe(IFissionBlanketType type) {
      this.type = type;
      this.id = PhoenixFission.id("fission_blanket/" + type.getName().toLowerCase(Locale.ROOT).replace(' ', '_'));
      int count = type.getOutputs().size();
      this.outputRows = Math.max(1, (count + 6 - 1) / 6);
   }

   public EmiRecipeCategory getCategory() {
      return PhoenixFissionEmiPlugin.BLANKET;
   }

   @Nullable
   public ResourceLocation getId() {
      return this.id;
   }

   public List<EmiIngredient> getInputs() {
      EmiStack s = FissionEmiUtils.resolveItem(this.type.getInputKey(), this.type.getAmountPerCycle());
      return s.isEmpty() ? List.of() : List.of(s);
   }

   public List<EmiStack> getOutputs() {
      return this.type.getOutputs().stream().map(o -> FissionEmiUtils.resolveItem(o.key(), 1)).filter(s -> !s.isEmpty()).toList();
   }

   public int getDisplayWidth() {
      return 200;
   }

   public int getDisplayHeight() {
      return 44 + this.outputRows * 20;
   }

   public void addWidgets(WidgetHolder widgets) {
      Font font = Minecraft.getInstance().font;
      int h = this.getDisplayHeight();
      FissionEmiUtils.drawPanel(widgets, 200, h);
      String name = FissionEmiUtils.formatName(this.type.getName());
      FissionEmiUtils.text(widgets, name, 100 - font.width(name) / 2, 6, -1);
      int inputY = 20;
      widgets.addSlot(FissionEmiUtils.resolveItem(this.type.getInputKey(), this.type.getAmountPerCycle()), 8, inputY);
      EmiTexture arrow = EmiTexture.FULL_ARROW;
      int arrowX = 30;
      widgets.addTexture(arrow, arrowX, inputY + 1);
      int gridX = arrowX + arrow.width + 6;
      int totalWeight = this.type.getOutputs().stream().mapToInt(IFissionBlanketType.BlanketOutput::weight).sum();
      List<IFissionBlanketType.BlanketOutput> outputs = this.type.getOutputs();

      for (int i = 0; i < outputs.size(); i++) {
         IFissionBlanketType.BlanketOutput out = outputs.get(i);
         EmiStack stack = FissionEmiUtils.resolveItem(out.key(), 1);
         if (!stack.isEmpty()) {
            int col = i % 6;
            int row = i / 6;
            int x = gridX + col * 20;
            int y = inputY + row * 20;
            widgets.addSlot(stack, x, y).recipeContext(this);
            double pct = totalWeight > 0 ? 100.0 * out.weight() / totalWeight : 0.0;
            String pctLabel = String.format(Locale.ROOT, "%.0f%%", pct);
            widgets.addTooltipText(List.of(Component.literal(pctLabel + " chance, " + out.instability() + " instability")), x, y, 18, 18);
         }
      }

      int statsY = inputY + this.outputRows * 20 + 4;
      String dur = String.format(Locale.ROOT, "%.0fs cycle", this.type.getDurationTicks() / 20.0);
      String amt = "x" + this.type.getAmountPerCycle() + " consumed";
      FissionEmiUtils.text(widgets, dur, 8, statsY, -5579265);
      FissionEmiUtils.text(widgets, amt, 200 - font.width(amt) - 8, statsY, -1);
   }
}

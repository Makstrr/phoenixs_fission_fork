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
import net.phoenix.phoenix_fission.api.block.iface.IFissionCoolerType;
import org.jetbrains.annotations.Nullable;

public class FissionCoolantCycleEmiRecipe implements EmiRecipe {
   private static final int W = 200;
   private final IFissionCoolerType type;
   private final ResourceLocation id;

   public FissionCoolantCycleEmiRecipe(IFissionCoolerType type) {
      this.type = type;
      this.id = PhoenixFission.id("fission_coolant/" + type.getName().toLowerCase(Locale.ROOT).replace(' ', '_'));
   }

   public EmiRecipeCategory getCategory() {
      return PhoenixFissionEmiPlugin.COOLANT_CYCLE;
   }

   @Nullable
   public ResourceLocation getId() {
      return this.id;
   }

   public List<EmiIngredient> getInputs() {
      if (this.type.isPassive()) {
         return List.of();
      }

      EmiStack s = FissionEmiUtils.resolveFluid(this.type.getInputCoolantFluidId(), this.type.getCoolantPerTick());
      return s.isEmpty() ? List.of() : List.of(s);
   }

   public List<EmiStack> getOutputs() {
      if (this.type.isPassive()) {
         return List.of();
      }

      String outId = this.type.getOutputCoolantFluidId();
      if (outId.equals(this.type.getInputCoolantFluidId())) {
         return List.of();
      }

      EmiStack s = FissionEmiUtils.resolveFluid(outId, this.type.getCoolantPerTick());
      return s.isEmpty() ? List.of() : List.of(s);
   }

   public int getDisplayWidth() {
      return 200;
   }

   public int getDisplayHeight() {
      return this.type.isPassive() ? 58 : 74;
   }

   public void addWidgets(WidgetHolder widgets) {
      Font font = Minecraft.getInstance().font;
      int h = this.getDisplayHeight();
      FissionEmiUtils.drawPanel(widgets, 200, h);
      String name = FissionEmiUtils.formatName(this.type.getName());
      FissionEmiUtils.text(widgets, name, 100 - font.width(name) / 2, 8, -1);
      if (this.type.isPassive()) {
         String label = "Passive Cooler: no coolant needed";
         FissionEmiUtils.text(widgets, label, 100 - font.width(label) / 2, 22, -7798904);
         String flat = String.format(Locale.ROOT, "%.0f HU/t (always active)", this.type.getFlatCoolingHUt());
         FissionEmiUtils.text(widgets, flat, 100 - font.width(flat) / 2, 34, -11141121);
         String note = "Active even during coolant outage";
         FissionEmiUtils.text(widgets, note, 100 - font.width(note) / 2, 46, -1);
      } else {
         EmiStack inFluid = FissionEmiUtils.resolveFluid(this.type.getInputCoolantFluidId(), this.type.getCoolantPerTick());
         String outFluidId = this.type.getOutputCoolantFluidId();
         boolean sameFluid = outFluidId.equals(this.type.getInputCoolantFluidId());
         int slotY = 22;
         EmiTexture arrow = EmiTexture.FULL_ARROW;
         int outWidth = sameFluid ? font.width("(same fluid)") : 18;
         int groupWidth = 24 + arrow.width + 6 + outWidth;
         int groupX = 100 - groupWidth / 2;
         widgets.addSlot(inFluid, groupX, slotY);
         widgets.addTexture(arrow, groupX + 18 + 6, slotY + 1);
         int outX = groupX + 18 + 6 + arrow.width + 6;
         if (!sameFluid) {
            EmiStack outFluid = FissionEmiUtils.resolveFluid(outFluidId, this.type.getCoolantPerTick());
            widgets.addSlot(outFluid, outX, slotY).recipeContext(this);
         } else {
            FissionEmiUtils.text(widgets, "(same fluid)", outX, slotY + 6, -1);
         }

         String thresh = this.type.getCoolerTemperature() + " K threshold";
         String mbt = this.type.getCoolantPerTick() + " mB/t";
         FissionEmiUtils.text(widgets, thresh, 8, 46, -11141121);
         FissionEmiUtils.text(widgets, mbt, 200 - font.width(mbt) - 8, 46, -5579265);
         String cond = "Cools when reactor heat > threshold";
         FissionEmiUtils.text(widgets, cond, 100 - font.width(cond) / 2, 60, -1);
      }
   }
}

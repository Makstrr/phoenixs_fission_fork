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
import net.phoenix.phoenix_fission.api.block.iface.IMSRCoreLinerType;
import org.jetbrains.annotations.Nullable;

public class FissionMsrLinerEmiRecipe implements EmiRecipe {
   private static final int W = 200;
   private static final int H = 74;
   private final IMSRCoreLinerType type;
   private final ResourceLocation id;

   public FissionMsrLinerEmiRecipe(IMSRCoreLinerType type) {
      this.type = type;
      this.id = PhoenixFission.id("fission_msr_liner/" + type.getName().toLowerCase(Locale.ROOT).replace(' ', '_'));
   }

   public EmiRecipeCategory getCategory() {
      return PhoenixFissionEmiPlugin.MSR_LINER;
   }

   @Nullable
   public ResourceLocation getId() {
      return this.id;
   }

   public List<EmiIngredient> getInputs() {
      EmiStack s = FissionEmiUtils.resolveFluid(this.type.getInputFluidId(), this.type.getFluidFlowRate());
      return s.isEmpty() ? List.of() : List.of(s);
   }

   public List<EmiStack> getOutputs() {
      String outId = this.type.getOutputFluidId();
      if (outId.equals(this.type.getInputFluidId())) {
         return List.of();
      }

      EmiStack s = FissionEmiUtils.resolveFluid(outId, this.type.getFluidFlowRate());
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
      String name = FissionEmiUtils.formatName(this.type.getName());
      FissionEmiUtils.text(widgets, name, 100 - font.width(name) / 2, 8, -1);
      EmiStack inFluid = FissionEmiUtils.resolveFluid(this.type.getInputFluidId(), this.type.getFluidFlowRate());
      String outFluidId = this.type.getOutputFluidId();
      boolean sameFluid = outFluidId.equals(this.type.getInputFluidId());
      int slotY = 22;
      EmiTexture arrow = EmiTexture.FULL_ARROW;
      int outWidth = sameFluid ? font.width("(same fluid)") : 18;
      int groupWidth = 24 + arrow.width + 6 + outWidth;
      int groupX = 100 - groupWidth / 2;
      widgets.addSlot(inFluid, groupX, slotY);
      widgets.addTexture(arrow, groupX + 18 + 6, slotY + 1);
      int outX = groupX + 18 + 6 + arrow.width + 6;
      if (!sameFluid) {
         EmiStack outFluid = FissionEmiUtils.resolveFluid(outFluidId, this.type.getFluidFlowRate());
         widgets.addSlot(outFluid, outX, slotY).recipeContext(this);
      } else {
         FissionEmiUtils.text(widgets, "(same fluid)", outX, slotY + 6, -1);
      }

      String heat = String.format(Locale.ROOT, "%.1f HU per mB", this.type.getHeatPerMb());
      String flow = this.type.getFluidFlowRate() + " mB/t flow";
      FissionEmiUtils.text(widgets, heat, 8, 46, -26300);
      FissionEmiUtils.text(widgets, flow, 200 - font.width(flow) - 8, 46, -5579265);
      String cond = "Transfers reactor heat into the salt loop";
      FissionEmiUtils.text(widgets, cond, 100 - font.width(cond) / 2, 60, -1);
   }
}

package net.phoenix.phoenix_fission.api.machine.multiblock.part;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.IntInputWidget;
import com.gregtechceu.gtceu.api.gui.widget.ToggleButtonWidget;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class AdvancedFissionStabilitySensorPart extends SensorHatchPartMachine {
   public static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
      AdvancedFissionStabilitySensorPart.class, SensorHatchPartMachine.MANAGED_FIELD_HOLDER
   );
   @Persisted
   private int minPercent = 0;
   @Persisted
   private int maxPercent = 95;
   @Persisted
   private boolean inverted = false;
   @Persisted
   private int emitStrength = 15;

   public AdvancedFissionStabilitySensorPart(IMachineBlockEntity holder, int tier) {
      super(holder, tier);
   }

   @NotNull
   @Override
   public ManagedFieldHolder getFieldHolder() {
      return MANAGED_FIELD_HOLDER;
   }

   public Widget createUIWidget() {
      WidgetGroup group = new WidgetGroup(0, 0, 200, 185);
      group.addWidget(new LabelWidget(10, 8, "§bAdvanced Fission Stability Sensor"));
      group.addWidget(new LabelWidget(10, 24, () -> {
         if (this.getController() instanceof FissionWorkableElectricMultiblockMachine fission) {
            double maxSafe = fission.getMaxSafeHeatHU();
            double pct = maxSafe > 0.0 ? fission.getHeat() / maxSafe * 100.0 : 0.0;
            int sig = this.getOutputSignal(null);
            String sigColor = sig > 0 ? "§a" : "§c";
            return String.format("§7Heat: §f%.1f%%  §7Signal: %s%d", pct, sigColor, sig);
         } else {
            return "§7Heat: §8N/A  §7Signal: §80";
         }
      }));
      group.addWidget(new Widget(10, 43, 180, 1).setBackground(new IGuiTexture[]{GuiTextures.BLANK}));
      group.addWidget(new LabelWidget(10, 54, "§fMin Heat Percent:"));
      group.addWidget(new IntInputWidget(115, 49, 75, 20, () -> this.minPercent, val -> this.minPercent = Mth.clamp(val, 0, 200)));
      group.addWidget(new LabelWidget(10, 78, "§fMax Heat Percent:"));
      group.addWidget(new IntInputWidget(115, 73, 75, 20, () -> this.maxPercent, val -> this.maxPercent = Mth.clamp(val, 0, 200)));
      group.addWidget(new LabelWidget(10, 102, "§fEmit Strength §7(1-15):"));
      group.addWidget(new IntInputWidget(115, 97, 75, 20, () -> this.emitStrength, val -> this.emitStrength = Mth.clamp(val, 1, 15)));
      group.addWidget(new LabelWidget(10, 126, "§fInvert output:"));
      group.addWidget(
         new ToggleButtonWidget(115, 122, 18, 18, GuiTextures.INVERT_REDSTONE_BUTTON, this::isInverted, this::setInverted)
            .setTooltipText("Invert Signal Output")
      );
      group.addWidget(new Widget(10, 151, 180, 1).setBackground(new IGuiTexture[]{GuiTextures.BLANK}));
      group.addWidget(new LabelWidget(10, 162, "Emits fixed strength on all block faces."));
      group.addWidget(new LabelWidget(10, 172, "Pair with an Advanced SCRAM Hatch."));
      return group;
   }

   @Override
   public int getOutputSignal(@Nullable Direction direction) {
      if (this.getController() instanceof FissionWorkableElectricMultiblockMachine fission) {
         double maxSafe = fission.getMaxSafeHeatHU();
         if (maxSafe <= 0.0) {
            return 0;
         }

         double heatPct = fission.getHeat() / maxSafe * 100.0;
         boolean inRange = heatPct >= this.minPercent && heatPct <= this.maxPercent;
         boolean emit = this.inverted != inRange;
         return emit ? Mth.clamp(this.emitStrength, 1, 15) : 0;
      } else {
         return 0;
      }
   }

   public int getMinPercent() {
      return this.minPercent;
   }

   public void setMinPercent(int minPercent) {
      this.minPercent = minPercent;
   }

   public int getMaxPercent() {
      return this.maxPercent;
   }

   public void setMaxPercent(int maxPercent) {
      this.maxPercent = maxPercent;
   }

   public boolean isInverted() {
      return this.inverted;
   }

   public void setInverted(boolean inverted) {
      this.inverted = inverted;
   }

   public int getEmitStrength() {
      return this.emitStrength;
   }

   public void setEmitStrength(int emitStrength) {
      this.emitStrength = emitStrength;
   }
}

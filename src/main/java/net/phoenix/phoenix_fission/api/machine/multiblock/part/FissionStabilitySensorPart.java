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
import java.util.Locale;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class FissionStabilitySensorPart extends SensorHatchPartMachine {
   public static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
      FissionStabilitySensorPart.class, SensorHatchPartMachine.MANAGED_FIELD_HOLDER
   );
   @Persisted
   private int minPercent = 0;
   @Persisted
   private int maxPercent = 95;
   @Persisted
   private boolean inverted = false;

   public FissionStabilitySensorPart(IMachineBlockEntity holder, int tier) {
      super(holder, tier);
   }

   @NotNull
   @Override
   public ManagedFieldHolder getFieldHolder() {
      return MANAGED_FIELD_HOLDER;
   }

   public Widget createUIWidget() {
      WidgetGroup group = new WidgetGroup(0, 0, 200, 160);
      group.addWidget(new LabelWidget(10, 8, "§6Fission Stability Sensor"));
      group.addWidget(new LabelWidget(10, 24, "§7Heat: --   §7Signal: --") {
         public void updateScreen() {
            super.updateScreen();
            String text;
            if (FissionStabilitySensorPart.this.getController() instanceof FissionWorkableElectricMultiblockMachine fission) {
               double maxSafe = fission.getMaxSafeHeatHU();
               double pct = maxSafe > 0.0 ? fission.getHeat() / maxSafe * 100.0 : 0.0;
               int sig = FissionStabilitySensorPart.this.getOutputSignal(null);
               String sigColor = sig > 0 ? "§a" : "§c";
               String formattedPct = String.format(Locale.ROOT, "%.1f", pct);
               text = "§7Heat: §f" + formattedPct + "%   §7Signal: " + sigColor + sig;
            } else {
               text = "§7Heat: §8N/A   §7Signal: §80";
            }

            this.setComponent(Component.literal(text));
         }
      });
      group.addWidget(new Widget(10, 43, 180, 1).setBackground(new IGuiTexture[]{GuiTextures.BLANK}));
      group.addWidget(new LabelWidget(10, 54, "§fMin Heat Percent:"));
      group.addWidget(new IntInputWidget(115, 49, 75, 20, () -> this.minPercent, val -> this.minPercent = Mth.clamp(val, 0, 200)));
      group.addWidget(new LabelWidget(10, 78, "§fMax Heat Percent:"));
      group.addWidget(new IntInputWidget(115, 73, 75, 20, () -> this.maxPercent, val -> this.maxPercent = Mth.clamp(val, 0, 200)));
      group.addWidget(new LabelWidget(10, 102, "§fInvert output:"));
      group.addWidget(
         new ToggleButtonWidget(115, 98, 18, 18, GuiTextures.INVERT_REDSTONE_BUTTON, this::isInverted, this::setInverted)
            .setTooltipText("Invert Signal Output")
      );
      group.addWidget(new Widget(10, 127, 180, 1).setBackground(new IGuiTexture[]{GuiTextures.BLANK}));
      group.addWidget(new LabelWidget(10, 138, "Emits signal on all block faces."));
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
         int strength = (int)Math.round(heatPct / 200.0 * 15.0);
         strength = Mth.clamp(strength, 0, 15);
         boolean inRange = heatPct >= this.minPercent && heatPct <= this.maxPercent;
         boolean emit = this.inverted != inRange;
         return emit ? strength : 0;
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
}

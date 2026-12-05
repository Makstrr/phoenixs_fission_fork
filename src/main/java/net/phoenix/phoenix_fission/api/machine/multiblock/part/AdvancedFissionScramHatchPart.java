package net.phoenix.phoenix_fission.api.machine.multiblock.part;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.IntInputWidget;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.multiblock.part.TieredPartMachine;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import org.jetbrains.annotations.NotNull;

public class AdvancedFissionScramHatchPart extends TieredPartMachine {
   public static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
      AdvancedFissionScramHatchPart.class, TieredPartMachine.MANAGED_FIELD_HOLDER
   );
   @Persisted
   private int signalThreshold = 8;
   @Persisted
   private int sustainTicks = 5;
   private int sustainCounter = 0;
   private boolean isScrammed = false;

   public AdvancedFissionScramHatchPart(IMachineBlockEntity holder, int tier) {
      super(holder, tier);
   }

   @NotNull
   public ManagedFieldHolder getFieldHolder() {
      return MANAGED_FIELD_HOLDER;
   }

   public void onLoad() {
      super.onLoad();
      this.updateScramStatus();
   }

   public void addedToController(@NotNull IMultiController controller) {
      super.addedToController(controller);
      this.updateScramStatus();
   }

   public boolean canConnectRedstone(@NotNull Direction side) {
      return true;
   }

   public void onNeighborChanged(@NotNull Block block, @NotNull BlockPos fromPos, boolean isMoving) {
      super.onNeighborChanged(block, fromPos, isMoving);
      this.updateScramStatus();
   }

   public void tick() {
      Level level = this.getLevel();
      if (level != null && !level.isClientSide) {
         int signal = level.getBestNeighborSignal(this.getPos());
         if (signal >= this.signalThreshold) {
            this.sustainCounter = Math.min(this.sustainCounter + 1, this.sustainTicks);
            if (this.sustainCounter >= this.sustainTicks && !this.isScrammed) {
               this.isScrammed = true;
               this.notifyController();
            }
         } else if (this.sustainCounter > 0 || this.isScrammed) {
            this.sustainCounter = 0;
            this.isScrammed = false;
            this.notifyController();
         }
      }
   }

   private void updateScramStatus() {
      Level level = this.getLevel();
      if (level != null && !level.isClientSide) {
         if (level.getBestNeighborSignal(this.getPos()) < this.signalThreshold) {
            this.sustainCounter = 0;
            if (this.isScrammed) {
               this.isScrammed = false;
               this.notifyController();
            }
         }
      }
   }

   private void notifyController() {
      for (IMultiController controller : this.getControllers()) {
         if (controller instanceof FissionWorkableElectricMultiblockMachine fission) {
            fission.markDirty();
         }
      }
   }

   public Widget createUIWidget() {
      WidgetGroup group = new WidgetGroup(0, 0, 200, 175);
      group.addWidget(new LabelWidget(10, 8, "§6Advanced Fission SCRAM Hatch"));
      group.addWidget(new LabelWidget(10, 24, () -> this.isScrammed ? "§c[SCRAM] Reactor HALTED" : "§a[OK] Standby - Reactor Permitted"));
      group.addWidget(new LabelWidget(10, 36, () -> {
         if (this.sustainCounter > 0 && !this.isScrammed) {
            return String.format("§eArming: %d / %d ticks", this.sustainCounter, this.sustainTicks);
         } else {
            return this.isScrammed ? "§cArmed and triggered." : "§7Waiting for signal...";
         }
      }));
      group.addWidget(new Widget(10, 53, 180, 1).setBackground(new IGuiTexture[]{GuiTextures.BLANK}));
      group.addWidget(new LabelWidget(10, 64, "§fMin Signal Strength §7(1-15):"));
      group.addWidget(new IntInputWidget(10, 76, 80, 20, () -> this.signalThreshold, val -> this.signalThreshold = Mth.clamp(val, 1, 15)));
      group.addWidget(new LabelWidget(10, 104, "§fSustain Ticks §7(1-100):"));
      group.addWidget(new IntInputWidget(10, 116, 80, 20, () -> this.sustainTicks, val -> this.sustainTicks = Mth.clamp(val, 1, 100)));
      group.addWidget(new Widget(10, 147, 180, 1).setBackground(new IGuiTexture[]{GuiTextures.BLANK}));
      group.addWidget(new LabelWidget(10, 156, "Signal must meet strength threshold"));
      group.addWidget(new LabelWidget(10, 166, "for the full sustain duration to SCRAM."));
      return group;
   }

   public boolean isScrammed() {
      return this.isScrammed;
   }
}

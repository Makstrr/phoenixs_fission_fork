package net.phoenix.phoenix_fission.api.machine.multiblock.part;

import com.gregtechceu.gtceu.api.machine.ConditionalSubscriptionHandler;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.multiblock.part.TieredPartMachine;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class SensorHatchPartMachine extends TieredPartMachine {
   public static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(SensorHatchPartMachine.class, TieredPartMachine.MANAGED_FIELD_HOLDER);
   protected final ConditionalSubscriptionHandler signalUpdateHandler = new ConditionalSubscriptionHandler(
      this, this::updateSignal, this::isAttachedToFormedController
   );

   public SensorHatchPartMachine(IMachineBlockEntity holder, int tier) {
      super(holder, tier);
   }

   @NotNull
   public ManagedFieldHolder getFieldHolder() {
      return MANAGED_FIELD_HOLDER;
   }

   public void onLoad() {
      super.onLoad();
      this.signalUpdateHandler.updateSubscription();
   }

   public void onUnload() {
      super.onUnload();
      this.signalUpdateHandler.unsubscribe();
   }

   public void addedToController(@NotNull IMultiController controller) {
      super.addedToController(controller);
      this.signalUpdateHandler.updateSubscription();
   }

   public void removedFromController(@NotNull IMultiController controller) {
      super.removedFromController(controller);
      this.signalUpdateHandler.updateSubscription();
   }

   public boolean canConnectRedstone(@NotNull Direction side) {
      return side == this.getFrontFacing().getOpposite();
   }

   public abstract int getOutputSignal(@Nullable Direction var1);

   public void updateSignal() {
      if (this.getLevel() != null && !this.getLevel().isClientSide) {
         this.getLevel().updateNeighborsAt(this.getPos(), this.getHolder().getSelf().getBlockState().getBlock());
      }
   }

   @Nullable
   public IMultiController getController() {
      if (this.getControllers().isEmpty()) {
         return null;
      }

      IMultiController controller = (IMultiController)this.getControllers().iterator().next();
      return controller != null && controller.isFormed() ? controller : null;
   }

   private boolean isAttachedToFormedController() {
      return this.getController() != null;
   }
}

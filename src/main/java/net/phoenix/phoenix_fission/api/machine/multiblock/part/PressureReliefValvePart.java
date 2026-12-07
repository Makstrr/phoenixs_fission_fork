package net.phoenix.phoenix_fission.api.machine.multiblock.part;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.multiblock.part.TieredPartMachine;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.Direction;

/**
 * Предохранительный клапан сброса давления.
 * Управляется редстоуном: сигнал 0 = закрыт, 15 = полностью открыт.
 * При аварии (P > maxOperational) реактор открывает его автоматически.
 */
@MethodsReturnNonnullByDefault
public class PressureReliefValvePart extends TieredPartMachine {
    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            PressureReliefValvePart.class, TieredPartMachine.MANAGED_FIELD_HOLDER
    );

    @Persisted @DescSynced public double openingFraction = 0.0;

    public PressureReliefValvePart(IMachineBlockEntity holder, int tier) {
        super(holder, tier);
    }

    @Override public ManagedFieldHolder getFieldHolder() { return MANAGED_FIELD_HOLDER; }

    public double getOpeningFraction() { return this.openingFraction; }

    public boolean isOpen() {
        return this.openingFraction > 0.0;
    }

    /** Вызывается реактором каждый тик — синхронизирует с редстоуном. */
    public void pollRedstone() {
        if (this.getLevel() == null) return;
        int max = 0;
        for (Direction dir : Direction.values()) {
            max = Math.max(max, this.getLevel().getSignal(this.getPos().relative(dir), dir));
        }
        double newOpening = max / 15.0;
        if (Math.abs(newOpening - this.openingFraction) > 0.01) {
            this.openingFraction = newOpening;
            this.markDirty();
        }
    }
}
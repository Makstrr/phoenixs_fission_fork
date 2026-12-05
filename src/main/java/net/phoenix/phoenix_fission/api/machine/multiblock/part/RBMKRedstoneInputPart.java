package net.phoenix.phoenix_fission.api.machine.multiblock.part;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.multiblock.part.TieredPartMachine;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.Direction;
import net.phoenix.phoenix_fission.api.machine.multiblock.RBMKReactorMachine;

@MethodsReturnNonnullByDefault
public class RBMKRedstoneInputPart extends TieredPartMachine {
    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            RBMKRedstoneInputPart.class, TieredPartMachine.MANAGED_FIELD_HOLDER
    );

    public static final int MODE_ROD_POSITION = 0;
    public static final int MODE_POWER_TARGET = 1;
    public static final int MODE_SCRAM = 2;
    public static final int MODE_TOGGLE_AUTO = 3;

    @Persisted @DescSynced public int mode = MODE_ROD_POSITION;
    private transient int lastSignal = -1;

    public RBMKRedstoneInputPart(IMachineBlockEntity holder, int tier) {
        super(holder, tier);
    }

    @Override public ManagedFieldHolder getFieldHolder() { return MANAGED_FIELD_HOLDER; }

    public int readSignal() {
        if (this.getLevel() == null) return 0;
        int max = 0;
        for (Direction dir : Direction.values()) {
            max = Math.max(max, this.getLevel().getSignal(this.getPos().relative(dir), dir));
        }
        return Math.min(15, max);
    }

    /** Вызывается РБМК каждый тик. Применяет сигнал согласно режиму. */
    public void applyTo(RBMKReactorMachine reactor) {
        int signal = this.readSignal();
        switch (this.mode) {
            case MODE_ROD_POSITION -> {
                // Аналоговый: 0→0%, 15→100%. Стержни следуют за сигналом напрямую.
                if (signal != this.lastSignal) {
                    reactor.targetInsertion = signal / 15.0;
                    reactor.autoMode = false;
                    this.lastSignal = signal;
                }
            }
            case MODE_POWER_TARGET -> {
                // Аналоговый: 0→0%, 15→100%. Включает AUTO.
                if (signal > 0) {
                    reactor.targetPowerPercent = signal / 15.0;
                    reactor.autoMode = true;
                }
                this.lastSignal = signal;
            }
            case MODE_SCRAM -> {
                // Цифровой: rising edge >=1 → AZ-5
                if (signal >= 1 && this.lastSignal < 1) {
                    reactor.triggerAZ5FromRedstone();
                }
                this.lastSignal = signal;
            }
            case MODE_TOGGLE_AUTO -> {
                // Цифровой: rising edge → toggle auto
                if (signal >= 1 && this.lastSignal < 1) {
                    reactor.autoMode = !reactor.autoMode;
                    if (!reactor.autoMode) reactor.targetInsertion = reactor.rodInsertion;
                }
                this.lastSignal = signal;
            }
        }
    }

    public void setMode(int m) { this.mode = m; this.markDirty(); }
}
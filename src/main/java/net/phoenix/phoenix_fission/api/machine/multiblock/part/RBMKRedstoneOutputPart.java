package net.phoenix.phoenix_fission.api.machine.multiblock.part;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.multiblock.part.TieredPartMachine;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.phoenix.phoenix_fission.api.machine.multiblock.RBMKReactorMachine;

@MethodsReturnNonnullByDefault
public class RBMKRedstoneOutputPart extends TieredPartMachine {
    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            RBMKRedstoneOutputPart.class, TieredPartMachine.MANAGED_FIELD_HOLDER
    );

    public static final int MODE_POWER_LEVEL = 0;
    public static final int MODE_DANGER = 1;
    public static final int MODE_STEAM_FLOW = 2;
    public static final int MODE_SCRAM_STATUS = 3;

    @Persisted @DescSynced public int mode = MODE_POWER_LEVEL;
    @Persisted @DescSynced protected byte signal = 0;

    public RBMKRedstoneOutputPart(IMachineBlockEntity holder, int tier) {
        super(holder, tier);
    }

    @Override public ManagedFieldHolder getFieldHolder() { return MANAGED_FIELD_HOLDER; }

    public int getSignal() { return this.signal; }
    public void setMode(int m) { this.mode = m; this.markDirty(); }

    /** Вызывается РБМК каждый тик, обновляет выходной сигнал. */
    public void updateFrom(RBMKReactorMachine reactor) {
        int newSignal = switch (this.mode) {
            case MODE_POWER_LEVEL -> (int) Math.round(Math.min(1.0, reactor.getHeatRatio()) * 15);
            case MODE_DANGER -> {
                if (reactor.isPromptCriticalityRisk()) yield 15;
                if (reactor.isAz5Triggered()) yield 15;
                double heatRatio = reactor.getHeatRatio();
                yield heatRatio > 1.0 ? 15 : (int) Math.round(heatRatio * 15);
            }
            case MODE_STEAM_FLOW -> {
                long peak = Math.max(1, reactor.getLastSteamOutputMb());
                yield (int) Math.round(Math.min(1.0, peak / 1000.0) * 15);
            }
            case MODE_SCRAM_STATUS -> reactor.isAz5Triggered() ? 15 : 0;
            default -> 0;
        };
        if (newSignal != this.signal) {
            this.signal = (byte) newSignal;
            if (this.getLevel() != null && !this.getLevel().isClientSide()) {
                this.getLevel().updateNeighborsAt(this.getPos(), this.getBlockState().getBlock());
                this.markDirty();
            }
        }
    }
}
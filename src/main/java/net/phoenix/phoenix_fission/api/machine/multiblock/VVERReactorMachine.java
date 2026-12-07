package net.phoenix.phoenix_fission.api.machine.multiblock;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.phoenix.phoenix_fission.api.machine.multiblock.managers.FissionPressureManager;
import net.phoenix.phoenix_fission.api.machine.multiblock.part.PressureReliefValvePart;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import org.jetbrains.annotations.NotNull;

/**
 * ВВЭР — водо-водяной корпусной реактор под давлением.
 * ТЕПЛОВОЙ: выдаёт пар, а не EU. Внутренне устойчив (отрицательный паровой коэффициент).
 */
@MethodsReturnNonnullByDefault
public class VVERReactorMachine extends FissionWorkableElectricMultiblockMachine {
    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            VVERReactorMachine.class, FissionWorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER
    );

    public static final double VVER_NOMINAL_PRESSURE_MPA = 16.0;
    public static final double VVER_MIN_PRESSURE_MPA = 12.0;
    public static final double VVER_NEGATIVE_VOID_GAIN = -0.35;
    private long lastWaterInjectedMb = 0L;

    @Persisted @DescSynced public double primaryLoopPressureMPa = 0.0;
    @Persisted @DescSynced public double steamGeneratorLoad = 0.0;
    @Persisted @DescSynced public boolean pressureNominal = false;
    @Persisted @DescSynced public double voidCoefficient = 0.0;
    @Persisted @DescSynced public long lastSteamOutputMb = 0L;
    @Persisted @DescSynced public float baseReactivity = 0.7f;

    public VVERReactorMachine(IMachineBlockEntity holder) { super(holder); }

    @Override public ManagedFieldHolder getFieldHolder() { return MANAGED_FIELD_HOLDER; }

    @Override public boolean isThermalReactor() { return true; }

    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        this.primaryLoopPressureMPa = VVER_NOMINAL_PRESSURE_MPA;
        this.pressureNominal = true;
    }

    @Override
    public void onStructureInvalid() {
        super.onStructureInvalid();
        this.primaryLoopPressureMPa = 0.0;
        this.steamGeneratorLoad = 0.0;
        this.voidCoefficient = 0.0;
        this.pressureNominal = false;
        this.lastSteamOutputMb = 0L;
    }

    @Override
    protected void reactorTick() {
        super.reactorTick();
        if (this.getLevel() != null && !this.getLevel().isClientSide() && this.isFormed()) {
            for (IMultiPart part : this.getParts()) {
                if (part instanceof PressureReliefValvePart valve) valve.pollRedstone();
            }
            this.tickSteamProduction();
            this.updatePressureState();

            double heatDelta = this.lastHeatGainedPerTick - this.lastHeatRemovedPerTick;
            boolean isRunning = this.lastHeatGainedPerTick > 0.0 || this.getRecipeLogic().isWorking();
            this.getPressureManager().tick(
                    isRunning,
                    heatDelta,
                    this.lastSteamOutputMb,
                    this.lastWaterInjectedMb
            );

            if (this.getPressureManager().isRuptured()) {
                this.getPressureManager().tickPostRupture();
            }
        }
    }

    private void tickSteamProduction() {
        this.lastSteamOutputMb = 0L;
        if (!this.isRunningForHud() || this.isScramActive()) return;

        PhoenixFissionConfigs.VVERConfigs cfg = PhoenixFissionConfigs.INSTANCE.fission.vver;
        double maxSafeHU = Math.max(1.0, this.getMaxSafeHeatHU());
        double heatRatio = this.getHeat() / maxSafeHU;

        // Защита по давлению/температуре: вне рабочего окна — пар не выдаём
        if (heatRatio < cfg.minHeatRatio || heatRatio > cfg.maxHeatRatio) return;

        double heatProduced = this.lastHeatGainedPerTick;
        if (heatProduced <= 1.0E-4) return;

        int steamMb = (int)Math.floor(heatProduced * cfg.steamMbPerHU);
        int waterMb = (int)Math.ceil(steamMb * cfg.waterMbPerSteamMb);
        if (steamMb <= 0 || waterMb <= 0) return;

        FluidStack waterIn = new FluidStack(Fluids.WATER, waterMb);
        if (!this.executeFluidIO(waterIn, IO.IN, false)) return; // нет воды — безопасный останов

        FluidStack steamOut = GTMaterials.Steam.getFluid(steamMb);
        this.executeFluidIO(steamOut, IO.OUT, false);
        this.lastSteamOutputMb = steamMb;

        double heatRemoved = heatProduced * 0.95; // ВВЭР эффективнее РБМК
        this.setHeat(this.getHeat() - heatRemoved);
        this.lastHeatRemovedPerTick += heatRemoved;
    }

    private void updatePressureState() {
        FissionPressureManager pm = this.getPressureManager();
        double heatRatio = this.getHeatRatio();

        // ВВЭР: давление следует за температурой (закон идеального газа + пресс-узел)
        // Но менеджер давления уже обновляет pressureMPa сам
        this.primaryLoopPressureMPa = pm.getPressureMPa();
        this.pressureNominal = pm.isPressureNominal();
        this.steamGeneratorLoad = this.isRunningForHud() ? Math.min(1.0, heatRatio) : 0.0;

        // Отрицательный паровой коэффициент: перегрев → автоснижение
        if (this.isRunningForHud() && !this.isScramActive()) {
            this.voidCoefficient = VVER_NEGATIVE_VOID_GAIN * Math.max(0.0, heatRatio - 0.7);
            this.setReactivityFactor(this.getBaseReactivity() * (1.0 + this.voidCoefficient));
        } else {
            this.voidCoefficient = 0.0;
        }
    }

    private double getBaseReactivity() {
        return this.baseReactivity;
    }

    @Override
    public double getEffectiveReactivityFactor() {
        double base = super.getEffectiveReactivityFactor();
        return Math.max(0.0, Math.min(2.0, base + this.voidCoefficient));
    }

    @Override
    public void addDisplayText(@NotNull List<Component> textList) {
        super.addDisplayText(textList);
        if (!this.isFormed()) return;

        textList.add(Component.literal("ВВЭР — Корпусной реактор (тепловой)")
                .withStyle(ChatFormatting.AQUA));
        textList.add(Component.literal(String.format("  I контур: %.2f МПа", this.primaryLoopPressureMPa)));
        textList.add(Component.literal(String.format("  Парогенератор: %.0f%%", this.steamGeneratorLoad * 100.0)));
        textList.add(Component.literal(String.format("  Паровой коэффициент: %.2f", this.voidCoefficient))
                .withStyle(ChatFormatting.GREEN));
        textList.add(Component.literal("  Выход пара: " + this.lastSteamOutputMb + " mB/t")
                .withStyle(ChatFormatting.GOLD));
        textList.add(Component.literal("  Свойство: внутренне устойчив")
                .withStyle(ChatFormatting.GREEN));

        if (!this.pressureNominal && this.isRunningForHud()) {
            textList.add(Component.literal("  Давление вне номинала — пар не идёт")
                    .withStyle(ChatFormatting.YELLOW));
        }
    }
}
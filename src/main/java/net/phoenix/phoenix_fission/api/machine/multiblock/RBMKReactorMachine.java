package net.phoenix.phoenix_fission.api.machine.multiblock;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.gui.fancy.TabsWidget;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.FluidStack;
import net.minecraft.core.Direction;
import net.phoenix.phoenix_fission.api.machine.multiblock.part.PressureReliefValvePart;
import net.phoenix.phoenix_fission.api.machine.multiblock.part.RBMKRedstoneInputPart;
import net.phoenix.phoenix_fission.api.machine.multiblock.part.RBMKRedstoneOutputPart;
import net.phoenix.phoenix_fission.common.data.PhoenixFissionMaterials;
import net.phoenix.phoenix_fission.client.gui.RBMKControlPage;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import org.jetbrains.annotations.NotNull;

@MethodsReturnNonnullByDefault
public class RBMKReactorMachine extends FissionWorkableElectricMultiblockMachine {
    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            RBMKReactorMachine.class, FissionWorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER
    );

    // === Физика реактора ===
    public static final double RBMK_STEAM_ONSET = 0.55;
    public static final double RBMK_VOID_GAIN = 0.75;
    public static final double RBMK_PROMPT_VOID = 0.85;
    public static final double RBMK_ROD_MAX_SUPPRESSION = 0.95;
    private long lastWaterInjectedMb = 0L;

    // === Скорости стержней ===
    public static final double ROD_SPEED_MANUAL = 0.004;    // ~4 сек от 0 до 100%
    public static final double ROD_SPEED_AZ5 = 0.025;       // аварийная, ~0.7 сек
    public static final double ROD_AUTO_GAIN = 0.02;        // пропорциональный регулятор

    // === Эффект графитового вытеснителя ===
    public static final double GRAPHITE_ZONE = 0.20;        // зона, где вытеснитель ещё в активной зоне
    public static final double GRAPHITE_SPIKE_MAX = 0.20;   // макс. всплеск реактивности
    public static final double GRAPHITE_SPIKE_DECAY = 0.015;

    // === Сетевые ID ===
    public static final int ACTION_SET_ROD = 1;
    public static final int ACTION_TOGGLE_AUTO = 2;
    public static final int ACTION_SET_TARGET_POWER = 3;
    public static final int ACTION_AZ5 = 4;
    public static final int ACTION_RESET = 5;

    // === Состояние управления ===
    @Persisted @DescSynced public double rodInsertion = 0.0;
    @Persisted @DescSynced public double targetInsertion = 0.0;
    @Persisted @DescSynced public boolean autoMode = false;
    @Persisted @DescSynced public double targetPowerPercent = 0.7;
    @Persisted @DescSynced public boolean az5Triggered = false;
    @Persisted public double lastTickRodInsertion = 0.0;

    // === Состояние физики ===
    @Persisted @DescSynced public double steamQuality = 0.0;
    @Persisted @DescSynced public double voidCoefficient = 0.0;
    @Persisted @DescSynced public double graphiteDisplacerSpike = 0.0;
    @Persisted @DescSynced public boolean positiveFeedbackActive = false;
    @Persisted @DescSynced public boolean promptCriticalityRisk = false;
    @Persisted @DescSynced public int channelCount = 0;
    @Persisted @DescSynced public long lastSteamOutputMb = 0L;

    // Поля состояния redstone
    @Persisted @DescSynced public int redstoneInRodPosition = -1;
    @Persisted @DescSynced public int redstoneInPowerTarget = -1;
    @Persisted @DescSynced public int redstoneInScram = -1;

    private transient double pendingGraphiteSpike = 0.0;

    public RBMKReactorMachine(IMachineBlockEntity holder) { super(holder); }

    @Override public ManagedFieldHolder getFieldHolder() { return MANAGED_FIELD_HOLDER; }
    @Override public boolean isThermalReactor() { return true; }

    // ============================================================
    // Эффективная реактивность: базовая × стержни × пар × графит
    // ============================================================
    @Override
    public double getEffectiveReactivityFactor() {
        double rodMult = 1.0 - this.rodInsertion * RBMK_ROD_MAX_SUPPRESSION;
        double voidMult = 1.0 + this.voidCoefficient;
        double graphiteMult = 1.0 + this.graphiteDisplacerSpike;
        return super.getEffectiveReactivityFactor() * rodMult * voidMult * graphiteMult;
    }

    // ============================================================
    // Жизненный цикл
    // ============================================================
    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        this.channelCount = Math.max(1, this.getComponentManager().getActiveFuelRods().size());
        this.resetRBMKState();
    }

    @Override
    public void onStructureInvalid() {
        super.onStructureInvalid();
        this.resetRBMKState();
        this.channelCount = 0;
    }

    private void resetRBMKState() {
        this.rodInsertion = 0.0;
        this.targetInsertion = 0.0;
        this.lastTickRodInsertion = 0.0;
        this.autoMode = false;
        this.az5Triggered = false;
        this.steamQuality = 0.0;
        this.voidCoefficient = 0.0;
        this.graphiteDisplacerSpike = 0.0;
        this.pendingGraphiteSpike = 0.0;
        this.positiveFeedbackActive = false;
        this.promptCriticalityRisk = false;
        this.lastSteamOutputMb = 0L;
    }

    // ============================================================
    // Основной тик РБМК
    // ============================================================
    @Override
    protected void reactorTick() {
        if (this.getLevel() == null || this.getLevel().isClientSide() || !this.isFormed()) {
            return;
        }
        for (IMultiPart part : this.getParts()) {
            if (part instanceof PressureReliefValvePart valve) valve.pollRedstone();
        }
        this.pollRedstone();

        // 1. Авторегулятор и движение стержней
        this.tickAutoMode();
        this.tickControlRods();

        // 2. Паровой коэффициент (влияет на реактивность через getEffectiveReactivityFactor)
        this.updateVoidCoefficient();

        // 3. Стандартный тик: генерация тепла, расход топлива, охлаждение, meltdown
        super.reactorTick();

        // 4. Применение графитового всплеска (после расчёта тепла — прямое впрыскивание)
        this.applyGraphiteSpike();

        // 5. Затухание всплеска
        if (this.graphiteDisplacerSpike > 0.0) {
            this.graphiteDisplacerSpike = Math.max(0.0, this.graphiteDisplacerSpike - GRAPHITE_SPIKE_DECAY);
        }

        // 6. Производство пара из тепла этого тика
        this.tickSteamProduction();

        // 7. Обновление давления (после генерации пара и закачки воды)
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

    private void pollRedstone() {
        for (IMultiPart part : this.getParts()) {
            if (part instanceof RBMKRedstoneInputPart in) in.applyTo(this);
        }
    }


    // ============================================================
    // Автоматический регулятор мощности
    // ============================================================
    private void tickAutoMode() {
        if (!this.autoMode || this.isScramActive() || !this.isRunningForHud()) return;

        double currentPower = this.getHeatRatio();
        double error = this.targetPowerPercent - currentPower;

        // Если мощность ниже цели (error > 0) — извлекаем стержни (targetInsertion уменьшается)
        this.targetInsertion = clamp01(this.targetInsertion - error * ROD_AUTO_GAIN);
    }

    // ============================================================
    // Движение стержней + расчёт графитового всплеска
    // ============================================================
    private void tickControlRods() {
        double speed = this.az5Triggered ? ROD_SPEED_AZ5 : ROD_SPEED_MANUAL;
        double delta = this.targetInsertion - this.rodInsertion;

        if (Math.abs(delta) <= speed) {
            this.rodInsertion = this.targetInsertion;
        } else {
            this.rodInsertion += Math.signum(delta) * speed;
        }
        this.rodInsertion = clamp01(this.rodInsertion);

        // Графитовый вытеснитель: положительный всплеск при вводе из низкого положения
        double movement = this.rodInsertion - this.lastTickRodInsertion;
        this.pendingGraphiteSpike = 0.0;
        if (movement > 0 && this.rodInsertion < GRAPHITE_ZONE) {
            double zoneFactor = (GRAPHITE_ZONE - this.rodInsertion) / GRAPHITE_ZONE;
            this.pendingGraphiteSpike = movement * zoneFactor * GRAPHITE_SPIKE_MAX;
        }

        this.lastTickRodInsertion = this.rodInsertion;
    }

    private void applyGraphiteSpike() {
        if (this.pendingGraphiteSpike <= 0.0 || !this.isRunningForHud() || this.isScramActive()) {
            return;
        }
        this.graphiteDisplacerSpike = Math.min(0.30, this.graphiteDisplacerSpike + this.pendingGraphiteSpike);

        // Прямой впрыск тепла — имитация разгона на мгновенных нейтронах
        double extraHeat = this.getMaxSafeHeatHU() * this.pendingGraphiteSpike * 0.5;
        this.setHeat(this.getHeat() + extraHeat);
        this.lastHeatGainedPerTick += extraHeat;
    }

    // ============================================================
    // Паровой коэффициент
    // ============================================================
    private void updateVoidCoefficient() {
        double maxSafeHU = Math.max(1.0, this.getMaxSafeHeatHU());
        double heatRatio = this.getHeat() / maxSafeHU;

        // Точка кипения зависит от давления!
        double maxSafeHeatK = PhoenixFissionConfigs.INSTANCE.fission.heatModel.maxSafeTempK;
        double boilRatio = this.getPressureManager().getBoilingPointRatio(maxSafeHeatK);

        // Если тепло ниже точки кипения — пара нет
        if (heatRatio <= boilRatio) {
            this.steamQuality = 0.0;
        } else {
            this.steamQuality = clamp01((heatRatio - boilRatio) / (1.0 - boilRatio));
        }

        // Паровой коэффициент усиливается низким давлением
        double pressureMult = this.getPressureManager().getVoidPressureMultiplier();
        this.voidCoefficient = this.steamQuality * RBMK_VOID_GAIN * pressureMult;

        if (!this.isRunningForHud() || this.isScramActive()) {
            this.positiveFeedbackActive = false;
            this.promptCriticalityRisk = false;
            return;
        }

        this.positiveFeedbackActive = this.steamQuality > 0.0;
        this.promptCriticalityRisk = this.steamQuality >= RBMK_PROMPT_VOID
                && this.getEffectiveReactivityFactor() >= 1.0
                && !this.isScramActive();
    }

    // ============================================================
    // Производство пара
    // ============================================================
    private void tickSteamProduction() {
        this.lastSteamOutputMb = 0L;
        this.lastWaterInjectedMb = 0L;
        if (!this.isRunningForHud() || this.isScramActive()) return;

        double heatProduced = this.lastHeatGainedPerTick;
        if (heatProduced <= 1.0E-4) return;

        PhoenixFissionConfigs.RBMKConfigs cfg = PhoenixFissionConfigs.INSTANCE.fission.rbmk;
        double bonus = this.getGraphiteBonus();
        double voidBoost = 1.0 + this.steamQuality * 0.5;
        int steamMb = (int) Math.floor(heatProduced * cfg.steamMbPerHU * bonus * voidBoost);
        int waterMb = (int) Math.ceil(steamMb * cfg.waterMbPerSteamMb);
        if (steamMb <= 0 || waterMb <= 0) return;

        FluidStack waterIn = new FluidStack(Fluids.WATER, waterMb);
        if (!this.executeFluidIO(waterIn, IO.IN, false)) return;
        this.lastWaterInjectedMb = waterMb;

        FluidStack mixtureOut = PhoenixFissionMaterials.STEAM_WATER_MIXTURE.getFluid(steamMb);
        if (!this.executeFluidIO(mixtureOut, IO.OUT, false)) {
            return; // нет места под смесь — нет охлаждения → перегрев (реализм)
        }
        this.lastSteamOutputMb = steamMb;

        double heatRemoved = heatProduced * 0.85;
        this.setHeat(this.getHeat() - heatRemoved);
        this.lastHeatRemovedPerTick += heatRemoved;
    }

    public double getGraphiteBonus() {
        return this.getComponentManager().getActiveModerators().isEmpty()
                ? 1.0 : PhoenixFissionConfigs.INSTANCE.fission.rbmk.graphiteBonusMult;
    }

    private static double clamp01(double v) { return Math.max(0.0, Math.min(1.0, v)); }

    // ============================================================
    // Сетевые команды от GUI
    // ============================================================
    public void executeGuiAction(int id, FriendlyByteBuf buffer) {
        switch (id) {
            case ACTION_SET_ROD -> {
                this.targetInsertion = clamp01(buffer.readDouble() / 100.0);
                this.autoMode = false;
                this.az5Triggered = false;
                this.markDirty();
            }
            case ACTION_TOGGLE_AUTO -> {
                this.autoMode = !this.autoMode;
                if (!this.autoMode) this.targetInsertion = this.rodInsertion;
                this.markDirty();
            }
            case ACTION_SET_TARGET_POWER -> {
                this.targetPowerPercent = clamp01(buffer.readDouble() / 100.0);
                this.markDirty();
            }
            case ACTION_AZ5 -> this.triggerAZ5();
            case ACTION_RESET -> {
                this.az5Triggered = false;
                this.targetInsertion = this.rodInsertion;
                this.autoMode = false;
                this.markDirty();
            }
        }
    }

    private void triggerAZ5() {
        this.az5Triggered = true;
        this.autoMode = false;
        this.targetInsertion = 1.0;
        this.markDirty();
        this.getHolder().self().setChanged();
    }

    public void triggerAZ5FromRedstone() {
        this.az5Triggered = true;
        this.autoMode = false;
        this.targetInsertion = 1.0;
        this.markDirty();
    }

    // ============================================================
    // Геттеры для GUI
    // ============================================================
    public double getRodInsertion() { return this.rodInsertion; }
    public double getTargetInsertion() { return this.targetInsertion; }
    public boolean isAutoMode() { return this.autoMode; }
    public double getTargetPowerPercent() { return this.targetPowerPercent; }
    public boolean isAz5Triggered() { return this.az5Triggered; }
    public long getLastSteamOutputMb() { return this.lastSteamOutputMb; }
    public double getSteamQuality() { return this.steamQuality; }
    public double getVoidCoefficient() { return this.voidCoefficient; }
    public double getGraphiteDisplacerSpike() { return this.graphiteDisplacerSpike; }
    public boolean isPromptCriticalityRisk() { return this.promptCriticalityRisk; }

    // ============================================================
    // GUI
    // ============================================================
    @OnlyIn(Dist.CLIENT)
    @Override
    public void attachSideTabs(TabsWidget tabs) {
        super.attachSideTabs(tabs);
        tabs.attachSubTab(new RBMKControlPage(this));
    }

    @Override
    public void addDisplayText(@NotNull List<Component> textList) {
        super.addDisplayText(textList);
        if (!this.isFormed()) return;

        textList.add(Component.literal("РБМК — Канальный реактор").withStyle(ChatFormatting.AQUA));
        textList.add(Component.literal("  Каналов: " + this.channelCount).withStyle(ChatFormatting.GRAY));
        textList.add(Component.literal(String.format("  Стержни: %.0f%% (цель %.0f%%)",
                this.rodInsertion * 100.0, this.targetInsertion * 100.0)));
        textList.add(Component.literal(String.format("  Мощность: %.0f%% / цель %.0f%%",
                this.getHeatRatio() * 100.0, this.targetPowerPercent * 100.0)));
        textList.add(Component.literal(String.format("  Паросодержание: %.1f%%",
                this.steamQuality * 100.0)));
        textList.add(Component.literal(String.format("  Паровой коэффициент: +%.2f", this.voidCoefficient)));
        textList.add(Component.literal("  Пароводяная смесь: " + this.lastSteamOutputMb + " mB/t")
                .withStyle(ChatFormatting.GOLD));

        if (this.autoMode) {
            textList.add(Component.literal("  АВТОРЕГУЛЯТОР АКТИВЕН").withStyle(ChatFormatting.GREEN));
        }
        if (this.az5Triggered) {
            textList.add(Component.literal("  АЗ-5 СРАБОТАЛА").withStyle(ChatFormatting.RED));
        }
        if (this.graphiteDisplacerSpike > 0.01) {
            textList.add(Component.literal(String.format("  ⚠ Графитовый вытеснитель: +%.0f%%",
                    this.graphiteDisplacerSpike * 100.0)).withStyle(ChatFormatting.YELLOW));
        }
        if (this.positiveFeedbackActive) {
            textList.add(Component.literal("  ⚠ Положительная обратная связь!")
                    .withStyle(ChatFormatting.RED));
        }
        if (this.promptCriticalityRisk) {
            textList.add(Component.literal("  !!! ОПАСНОСТЬ ПРОМПТ-КРИТИЧНОСТИ !!!")
                    .withStyle(ChatFormatting.DARK_RED));
        }
    }
}
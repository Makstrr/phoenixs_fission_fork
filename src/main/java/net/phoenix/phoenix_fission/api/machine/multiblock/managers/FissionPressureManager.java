package net.phoenix.phoenix_fission.api.machine.multiblock.managers;

import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.util.INBTSerializable;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.part.PressureReliefValvePart;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;

public class FissionPressureManager implements INBTSerializable<CompoundTag> {
    protected final FissionWorkableElectricMultiblockMachine machine;

    // === Физические константы ===
    public static final double ATMOSPHERIC_MPA = 0.101325;
    public static final double WATER_BOILING_K_AT_ATM = 373.15;

    // === Состояние ===
    private double pressureMPa = 0.0;
    private double reliefOpening = 0.0;      // 0..1, текущее открытие предохранительного клапана
    private boolean ruptured = false;
    private long ruptureTick = -1L;
    private double reliefMassVented = 0.0;   // накопленная утечка теплоносителя
    private double lowPressureDebuff = 0.0;  // множитель риска при низком давлении

    // === Конфигурация (заполняется в onStructureFormed) ===
    private double nominalMPa = 7.0;
    private double minOperationalMPa = 5.0;
    private double maxOperationalMPa = 8.0;
    private double ruptureMPa = 10.0;
    private double pressureRisePerHU = 0.00004;
    private double pressureDropPerCoolantMb = 0.0008;
    private double pressureDropPerSteamMb = 0.0004;
    private double reliefMaxRateMPa = 0.05;
    private double reliefVentPerMb = 0.001;
    private double autoRegulationStrength = 0.02;
    private double lowPressureVoidGain = 0.5;

    public FissionPressureManager(FissionWorkableElectricMultiblockMachine machine) {
        this.machine = machine;
    }

    // ============================================================
    // Инициализация
    // ============================================================
    public void onStructureFormed() {
        this.loadConfigFromMachineType();
        this.pressureMPa = this.nominalMPa;
        this.reliefOpening = 0.0;
        this.ruptured = false;
        this.ruptureTick = -1L;
        this.reliefMassVented = 0.0;
        this.lowPressureDebuff = 0.0;
    }

    public void onStructureInvalid() {
        this.pressureMPa = 0.0;
        this.reliefOpening = 0.0;
        this.ruptured = false;
        this.ruptureTick = -1L;
        this.lowPressureDebuff = 0.0;
    }

    private void loadConfigFromMachineType() {
        // Определяем тип по имени класса машины
        String className = this.machine.getClass().getSimpleName();
        if (className.contains("RBMK")) {
            PhoenixFissionConfigs.RBMKPressureConfigs cfg =
                    PhoenixFissionConfigs.INSTANCE.fission.rbmkPressure;
            this.nominalMPa = cfg.nominalMPa;
            this.minOperationalMPa = cfg.minOperationalMPa;
            this.maxOperationalMPa = cfg.maxOperationalMPa;
            this.ruptureMPa = cfg.ruptureMPa;
            this.pressureRisePerHU = cfg.pressureRisePerHU;
            this.pressureDropPerCoolantMb = cfg.pressureDropPerCoolantMb;
            this.pressureDropPerSteamMb = cfg.pressureDropPerSteamMb;
            this.reliefMaxRateMPa = cfg.reliefMaxRateMPa;
            this.reliefVentPerMb = cfg.reliefVentPerMb;
            this.autoRegulationStrength = cfg.autoRegulationStrength;
            this.lowPressureVoidGain = cfg.lowPressureVoidGain;
        } else if (className.contains("VVER")) {
            PhoenixFissionConfigs.VVERPressureConfigs cfg =
                    PhoenixFissionConfigs.INSTANCE.fission.vverPressure;
            this.nominalMPa = cfg.nominalMPa;
            this.minOperationalMPa = cfg.minOperationalMPa;
            this.maxOperationalMPa = cfg.maxOperationalMPa;
            this.ruptureMPa = cfg.ruptureMPa;
            this.pressureRisePerHU = cfg.pressureRisePerHU;
            this.pressureDropPerCoolantMb = cfg.pressureDropPerCoolantMb;
            this.pressureDropPerSteamMb = cfg.pressureDropPerSteamMb;
            this.reliefMaxRateMPa = cfg.reliefMaxRateMPa;
            this.reliefVentPerMb = cfg.reliefVentPerMb;
            this.autoRegulationStrength = cfg.autoRegulationStrength;
            this.lowPressureVoidGain = cfg.lowPressureVoidGain;
        }
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("pressureMPa", this.pressureMPa);
        tag.putBoolean("ruptured", this.ruptured);
        tag.putDouble("reliefOpening", this.reliefOpening);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        if (tag.contains("pressureMPa")) {
            this.pressureMPa = tag.getDouble("pressureMPa");
        }
        if (tag.contains("ruptured")) {
            this.ruptured = tag.getBoolean("ruptured");
        }
        if (tag.contains("reliefOpening")) {
            this.reliefOpening = tag.getDouble("reliefOpening");
        }
    }

    // ============================================================
    // Основной тик
    // ============================================================
    /**
     * @param running         реактор работает
     * @param heatDelta       изменение тепла за тик (+ избыток тепла = больше пара)
     * @param steamMbExtracted сколько mB пара ушло в барабаны
     * @param coolantMbInjected сколько mB воды подано в контур
     */
    public void tick(boolean running, double heatDelta, long steamMbExtracted, long coolantMbInjected) {
        if (!this.machine.isThermalReactor()) {
            return;
        }
        if (this.ruptured) {
            this.tickPostRupture();
            return;
        }

        // === Динамика давления ===
        double dp = 0.0;

        // 1. Тепло → пар → давление (только если реактор работает)
        if (running && heatDelta > 0.0) {
            dp += heatDelta * this.pressureRisePerHU;
        }

        // 2. Подача холодной воды → снижение давления (субокулинг)
        dp -= coolantMbInjected * this.pressureDropPerCoolantMb;

        // 3. Отбор пара в барабаны → снижение давления
        dp -= steamMbExtracted * this.pressureDropPerSteamMb;

        // 4. Авторегуляция: стремление к номиналу (упрощение пресс-узла / уровня в барабанах)
        double autoDelta = (this.nominalMPa - this.pressureMPa) * this.autoRegulationStrength;
        dp += autoDelta;

        // 5. Предохранительный клапан
        this.updateReliefValve();
        if (this.reliefOpening > 0.0) {
            double reliefDrop = this.reliefOpening * this.reliefMaxRateMPa;
            dp -= reliefDrop;
            this.reliefMassVented += this.reliefOpening * this.reliefVentPerMb * 1000.0;
        }

        // === Применение ===
        this.pressureMPa = clamp(this.pressureMPa + dp, 0.0, this.ruptureMPa * 1.2);

        // === Разрыв ===
        if (this.pressureMPa >= this.ruptureMPa) {
            this.triggerRupture();
        }

        // === Дебафф при низком давлении ===
        this.lowPressureDebuff = this.computeLowPressureDebuff();
    }

    private void updateReliefValve() {
        int valveCount = 0;
        double manualSum = 0.0;

        for (IMultiPart part : this.machine.getParts()) {
            if (part instanceof PressureReliefValvePart valve) {
                valveCount++;
                manualSum += valve.getOpeningFraction();
            }
        }

        // Если клапанов в конструкции нет — аварийный сброс невозможен
        if (valveCount == 0) {
            this.reliefOpening = 0.0;
            return;
        }

        // Автоматическое открытие при превышении максимума (на каждый клапан)
        double autoPerValve = 0.0;
        if (this.pressureMPa > this.maxOperationalMPa) {
            double excess = this.pressureMPa - this.maxOperationalMPa;
            double range = Math.max(0.01, this.ruptureMPa - this.maxOperationalMPa);
            autoPerValve = Math.min(1.0, excess / range);
        }

        // Итоговое открытие: каждый клапан открыт минимум на autoPerValve или вручную редстоуном
        double totalEffectiveOpening = 0.0;
        for (IMultiPart part : this.machine.getParts()) {
            if (part instanceof PressureReliefValvePart valve) {
                double effective = Math.max(valve.getOpeningFraction(), autoPerValve);
                totalEffectiveOpening += effective;
            }
        }

        // 1 клапан даёт reliefOpening = 1.0, 2 клапана = 2.0 (удвоенный сброс)
        this.reliefOpening = totalEffectiveOpening;
    }

    private double computeLowPressureDebuff() {
        if (this.pressureMPa >= this.nominalMPa) return 0.0;
        double deficit = (this.nominalMPa - this.pressureMPa) / Math.max(0.01, this.nominalMPa);
        return Math.min(1.0, deficit) * this.lowPressureVoidGain;
    }

    private void triggerRupture() {
        this.ruptured = true;
        this.ruptureTick = this.machine.getLevel() != null && !this.machine.getLevel().isClientSide()
                ? this.machine.getLevel().getGameTime() : 0L;
        // Мгновенный сброс давления
        this.pressureMPa = ATMOSPHERIC_MPA * 2.0;
        this.reliefOpening = 1.0;
        this.machine.markDirty();
    }

    public void tickPostRupture() {
        // Давление падает к атмосферному
        this.pressureMPa = Math.max(ATMOSPHERIC_MPA, this.pressureMPa - 0.1);
        this.reliefOpening = 1.0;
        // Охлаждение останавливается: каждый тик добавляем штрафное тепло
        double extraHeat = this.machine.getMaxSafeHeatHU() * 0.005;
        this.machine.setHeat(this.machine.getHeat() + extraHeat);
        this.machine.lastHeatGainedPerTick += extraHeat;
    }

    // ============================================================
    // Точка кипения и влияние на паровой коэффициент
    // ============================================================
    /** Точка кипения в Кельвинах для текущего давления. */
    public double getBoilingPointK() {
        if (this.pressureMPa < 0.01) return 273.15;
        return WATER_BOILING_K_AT_ATM * Math.pow(this.pressureMPa / ATMOSPHERIC_MPA, 0.25);
    }

    /**
     * Доля от maxSafeHeat (в К), при которой начинается кипение.
     * Чем меньше — тем раньше пар, тем опаснее для РБМК.
     */
    public double getBoilingPointRatio(double maxSafeHeatK) {
        if (maxSafeHeatK <= 0.0) return 0.5;
        return Math.max(0.1, Math.min(0.99, this.getBoilingPointK() / maxSafeHeatK));
    }

    /** Множитель риска парового коэффициента от низкого давления. */
    public double getVoidPressureMultiplier() {
        return 1.0 + this.lowPressureDebuff;
    }

    // ============================================================
    // Геттеры
    // ============================================================
    public double getPressureMPa() { return this.pressureMPa; }
    public double getNominalMPa() { return this.nominalMPa; }
    public double getMinOperationalMPa() { return this.minOperationalMPa; }
    public double getMaxOperationalMPa() { return this.maxOperationalMPa; }
    public double getRuptureMPa() { return this.ruptureMPa; }
    public double getReliefOpening() { return this.reliefOpening; }
    public boolean isRuptured() { return this.ruptured; }
    public long getRuptureTick() { return this.ruptureTick; }
    public double getReliefMassVented() { return this.reliefMassVented; }
    public double getLowPressureDebuff() { return this.lowPressureDebuff; }

    public boolean isPressureNominal() {
        return this.pressureMPa >= this.minOperationalMPa && this.pressureMPa <= this.maxOperationalMPa;
    }

    public boolean isPressureCritical() {
        return this.pressureMPa > this.maxOperationalMPa
                || (this.pressureMPa < this.minOperationalMPa && this.pressureMPa > 0.0);
    }

    // ============================================================
    // GUI
    // ============================================================
    public void addDisplayText(List<Component> textList) {
        int color = this.ruptured ? 0xFF3333
                : (this.isPressureCritical() ? 0xFFAA00
                : (this.isPressureNominal() ? 0x55FF55 : 0x888888));

        textList.add(Component.literal(String.format("Давление контура: %.2f / %.2f МПа",
                        this.pressureMPa, this.nominalMPa))
                .withStyle(s -> s.withColor(color)));

        if (!this.ruptured) {
            textList.add(Component.literal(String.format("  Точка кипения: %.1f°C",
                            this.getBoilingPointK() - 273.15))
                    .withStyle(ChatFormatting.GRAY));
        }

        if (this.reliefOpening > 0.01) {
            textList.add(Component.literal(String.format("  ⚙ Клапан: %.0f%% (утечка: %.1f мB)",
                            this.reliefOpening * 100.0, this.reliefMassVented))
                    .withStyle(ChatFormatting.YELLOW));
        }

        if (this.lowPressureDebuff > 0.05) {
            textList.add(Component.literal(String.format("  ⚠ Низкое давление: +%.0f%% к паровому риску",
                            this.lowPressureDebuff * 100.0))
                    .withStyle(ChatFormatting.RED));
        }

        if (this.ruptured) {
            textList.add(Component.literal("  !!! РАЗРЫВ КОНТУРА !!!")
                    .withStyle(ChatFormatting.DARK_RED));
            textList.add(Component.literal("  Требуется капитальный ремонт")
                    .withStyle(ChatFormatting.RED));
        }
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
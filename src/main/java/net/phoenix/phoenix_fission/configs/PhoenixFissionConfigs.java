package net.phoenix.phoenix_fission.configs;

import dev.toma.configuration.Configuration;
import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.ConfigHolder;
import dev.toma.configuration.config.Configurable;
import dev.toma.configuration.config.Configurable.Comment;
import dev.toma.configuration.config.format.ConfigFormats;

@Config(id = "phoenix_fission")
public class PhoenixFissionConfigs {
   public static PhoenixFissionConfigs INSTANCE;
   public static ConfigHolder<PhoenixFissionConfigs> CONFIG_HOLDER;
   @Configurable
   public PhoenixFissionConfigs.FissionConfigs fission = new PhoenixFissionConfigs.FissionConfigs();

   public static void init() {
      CONFIG_HOLDER = Configuration.registerConfig(PhoenixFissionConfigs.class, ConfigFormats.yaml());
      INSTANCE = (PhoenixFissionConfigs)CONFIG_HOLDER.getConfigInstance();
   }

   public static class EUOutputConfigs {
      @Configurable
      @Comment("EU generated per unit of heat activity per tick.")
      public double euPerHeatUnit = 1.0;
      @Configurable
      @Comment("Optional EU/t ceiling. Set <= 0 for no cap.")
      public long maxGeneratedEUt = 0L;
      @Configurable
      @Comment("Minimum EU/t while the reactor is active. Set 0 to allow zero output.")
      public long minGeneratedEUt = 1024L;
      @Configurable
      @Comment("Exponent for the heat-to-power curve. 1 = linear, >1 rewards high heat.")
      public double powerCurveExponent = 2.0;
      @Configurable
      @Comment("Heat fraction of maxSafeHeat at which EU generation begins. 0.0 = always generating.")
      public double powerStartFraction = 0.0;
   }

   public static class ExplosionConfigs {
      @Configurable
      @Comment("If true, replaces blocks with air/fire. If false, uses standard GT explosion (drops items).")
      public boolean destructiveExplosion = false;
      @Configurable
      @Comment("Base explosion power added before fuel scaling.")
      public float baseExplosionPower = 2.0F;
      @Configurable
      @Comment({"Additional explosion power per installed fuel rod.", "Power = baseExplosionPower + (rodCount * perRod) + (avgFuelHeat * perHeatUnit)."})
      public double explosionPowerPerFuelRod = 1.5;
      @Configurable
      @Comment("Additional explosion power per unit of average fuel rod base heat production.")
      public double explosionPowerPerHeatUnit = 0.001;
   }

   public static class FissionConfigs {
      @Configurable
      @Comment("Enable the base Fission Reactor multiblock.")
      public boolean fissionReactorEnabled = true;
      @Configurable
      @Comment("Enable the High-Performance Breeder Reactor multiblock.")
      public boolean breederReactorEnabled = true;
      @Configurable
      @Comment("Enable the RBMK Reactor multiblock.")
      public boolean rbmkReactorEnabled = true;
      @Configurable
      @Comment("Enable the VVER Reactor multiblock.")
      public boolean vverReactorEnabled = true;
      @Configurable
      @Comment("Enable the Molten Salt Reactor multiblock.")
      public boolean msrEnabled = true;
      @Configurable
      @Comment("The Fluid that poisons the Molten Salt Reactor's efficiency")
      public String msrReactorPoisoningOutputFluid = "minecraft:lava";
      @Configurable
      @Comment("Enable the Nuke block.")
      public boolean nukeEnabled = true;
      @Configurable
      @Comment(
              {
                      "If false, the reactor produces no EU/t at all.",
                      "Heat, fuel consumption, and cooling still function normally.",
                      "Use this for heat-only or steam-only pack configs."
              }
      )
      public boolean enableDirectEUOutput = true;
      @Configurable
      @Comment("If false, coolant fluid is never consumed or required (cooling still reduces heat via temperature differential).")
      public boolean coolingRequiresCoolant = true;
      @Configurable
      @Comment("If true, every installed cooler type contributes its cooling each tick. If false, only one coolant loop is processed.")
      public boolean coolantUsageAdditive = true;
      @Configurable
      @Comment("If true, all installed blanket types are processed each breeding cycle. If false, only the highest-tier blanket is used.")
      public boolean blanketUsageAdditive = true;
      @Configurable
      public PhoenixFissionConfigs.HeatModelConfigs heatModel = new PhoenixFissionConfigs.HeatModelConfigs();
      @Configurable
      @Comment("Base GT recipe parallels contributed by each installed fuel rod.")
      public int parallelsPerFuelRod = 1;
      @Configurable
      @Comment("Hard ceiling on total GT recipe parallels.")
      public int maxParallels = 256;
      @Configurable
      public PhoenixFissionConfigs.EUOutputConfigs euOutput = new PhoenixFissionConfigs.EUOutputConfigs();
      @Configurable
      @Comment("Maximum bonus percent applied to heat production and EU output after long continuous run. Example: 30 = up to +30%.")
      public double burnBonusMaxPercent = 30.0;
      @Configurable
      @Comment("Seconds of continuous running required to reach the full burn bonus.")
      public double burnBonusRampSeconds = 1200.0;
      @Configurable
      @Comment("Maximum total fuel discount percent that moderators can contribute.")
      public int maxFuelDiscountPercent = 90;
      @Configurable
      @Comment("Maximum total EU/heat boost percent that moderators can contribute.")
      public int maxEUBoostPercent = 100;
      @Configurable
      public PhoenixFissionConfigs.MeltdownConfigs meltdown = new PhoenixFissionConfigs.MeltdownConfigs();
      @Configurable
      public PhoenixFissionConfigs.ExplosionConfigs explosion = new PhoenixFissionConfigs.ExplosionConfigs();
      @Configurable
      public PhoenixFissionConfigs.ThermoelectricGeneratorConfigs thermoelectricGenerator = new PhoenixFissionConfigs.ThermoelectricGeneratorConfigs();
      @Configurable
      @Comment("Cube radius in blocks. Total affected volume is (2r+1)^3.")
      public int nukeCubeRadius = 16;
      @Configurable
      @Comment("Hard cap on nuke cube radius to prevent insane values.")
      public int nukeCubeRadiusCap = 48;
      @Configurable
      @Comment("Fuse time in ticks before the nuke detonates (20 ticks = 1 second).")
      public int nukeFuseTicks = 120;
      @Configurable
      @Comment("Blocks processed per tick during the nuke wipe pass.")
      public int nukeBatchPerTick = 4000;
      @Configurable
      @Comment("Skip blocks containing a BlockEntity (machines, chests, etc.) during the nuke wipe.")
      public boolean nukeSkipBlockEntities = true;
      @Configurable
      @Comment("Skip blocks in unloaded chunks (prevents forced chunk loading).")
      public boolean nukeSkipUnloadedChunks = true;
      @Configurable
      @Comment("Replace destroyed blocks with fire instead of air.")
      public boolean nukeReplaceWithFire = false;
      public RBMKConfigs rbmk = new RBMKConfigs();
      public VVERConfigs vver = new VVERConfigs();
      public DrumSeparatorConfigs drumSeparator = new DrumSeparatorConfigs();
      public RBMKPressureConfigs rbmkPressure = new RBMKPressureConfigs();
      public VVERPressureConfigs vverPressure = new VVERPressureConfigs();
      public SpentFuelPoolConfigs spentFuelPool = new SpentFuelPoolConfigs();
   }

   public static class RBMKConfigs {
      @Configurable
      @Comment("мВ пара на 1 HU тепла (для РБМК)")
      public double steamMbPerHU = 1.0;        // мВ пара на 1 HU тепла
      @Configurable
      @Comment("мВ воды на 1 мВ пара (для РБМК)")
      public double waterMbPerSteamMb = 0.25;  // мВ воды на 1 мВ пара
      @Configurable
      @Comment("множитель графитовых стержней для тепла (для РБМК)")
      public double graphiteBonusMult = 1.15;
      @Configurable
      @Comment("скорость авторегулятора реактивности")
      public double autoRegulatorGain = 0.02;   // скорость авторегулятора
   }

   public static class VVERConfigs {
      @Configurable
      @Comment("мВ пара на 1 HU тепла (для ВВЭР)")
      public double steamMbPerHU = 1.25;       // чуть эффективнее РБМК
      @Configurable
      @Comment("мВ воды на 1 мВ пара (для ВВЭР)")
      public double waterMbPerSteamMb = 0.25;
      @Configurable
      @Comment("минимальный коэффициент кипения (для ВВЭР)")
      public double minHeatRatio = 0.35;       // ниже — не кипит
      @Configurable
      @Comment("максимальный коэффициент кипения (для ВВЭР)")
      public double maxHeatRatio = 0.95;       // выше — аварийный сброс
   }

   public static class DrumSeparatorConfigs {
      @Configurable
      @Comment("максимальная пропускная способность в мБ/тик")
      public int maxThroughputPerTick = 1000;
      @Configurable
      @Comment("доля пара в пароводяной смеси [0.0; 1.0]")
      public double steamFraction = 0.5;
      @Configurable
      @Comment("потребление eu на 1000 мБ")
      public int euPer1000Mb = 8;
   }

   public static class RBMKPressureConfigs {
      @Configurable public double nominalMPa = 7.0;
      @Configurable public double minOperationalMPa = 5.0;
      @Configurable public double maxOperationalMPa = 8.0;
      @Configurable public double ruptureMPa = 10.0;
      @Configurable public double pressureRisePerHU = 0.00004;
      @Configurable public double pressureDropPerCoolantMb = 0.0008;
      @Configurable public double pressureDropPerSteamMb = 0.0004;
      @Configurable public double reliefMaxRateMPa = 0.05;
      @Configurable public double reliefVentPerMb = 0.001;
      @Configurable public double autoRegulationStrength = 0.02;
      @Configurable public double lowPressureVoidGain = 0.5;
   }

   public static class VVERPressureConfigs {
      @Configurable public double nominalMPa = 16.0;
      @Configurable public double minOperationalMPa = 12.0;
      @Configurable public double maxOperationalMPa = 17.5;
      @Configurable public double ruptureMPa = 22.0;
      @Configurable public double pressureRisePerHU = 0.00002;  // пресс-узел сглаживает
      @Configurable public double pressureDropPerCoolantMb = 0.0003;
      @Configurable public double pressureDropPerSteamMb = 0.0002;
      @Configurable public double reliefMaxRateMPa = 0.03;
      @Configurable public double reliefVentPerMb = 0.002;
      @Configurable public double autoRegulationStrength = 0.08; // сильнее
      @Configurable public double lowPressureVoidGain = 0.0;    // отрицательный коэффициент
   }

   public static class SpentFuelPoolConfigs {
      @Configurable public int capacity = 64;
      @Configurable public double maxHeatHU = 100_000.0;
      @Configurable public int waterPerAssemblyPerSecond = 10;
      @Configurable public double coolingSpeedMultiplier = 1.0;
      @Configurable public double meltdownHeatRatio = 1.0;
   }

   public static class HeatModelConfigs {
      @Configurable
      @Comment(
         {
               "Safe operating temperature threshold in Kelvin.",
               "Meltdown sequence begins when the reactor temperature exceeds this value.",
               "Actual HU threshold = maxSafeTempK * heatCapacity (scales with multi size).",
               "Default 1000 K matches old 100 000 HU behaviour for a 100-block reactor."
         }
      )
      public double maxSafeTempK = 1000.0;
      @Configurable
      @Comment("Heat floor - reactor cannot cool below ambient temperature.")
      public double minHeat = 0.0;
      @Configurable
      @Comment(
         {
               "Absolute temperature ceiling in Kelvin to prevent numeric overflow.",
               "Actual HU ceiling = maxHeatClampTempK * heatCapacity (scales with multi size).",
               "Default 2500 K matches old 250 000 HU behaviour for a 100-block reactor."
         }
      )
      public double maxHeatClampTempK = 2500.0;
      @Configurable
      @Comment(
         {
               "Heat capacity per structural block (HU per Kelvin per block).",
               "Temperature (K) = storedHeat (HU) / heatCapacity.",
               "heatCapacity = blockCount * heatCapacityPerBlock.",
               "Larger reactors therefore have a higher HU buffer at the same K threshold,",
               "giving bigger structures a greater safety margin without changing the K thresholds."
         }
      )
      public double heatCapacityPerBlock = 1.0;
      @Configurable
      @Comment({"Ambient temperature in Kelvin.", "Initialized as room temperature (293K). Passive cooling pulls toward this value."})
      public double ambientTemperatureHU = 293.0;
      @Configurable
      @Comment(
         {
               "Fuel heat conductivity constant (C_fuel).",
               "Scales how effectively your fuel rods emit thermal energy.",
               "Formula: baseHeatRate * ((totalRods+1)/2) * (1 + temp/maxSafeTemp)^2 * parallels * moderatorBonus * reactivity * C_fuel"
         }
      )
      public double fuelConductivity = 1.0;
      @Configurable
      @Comment("Exponent scaling for the fuel consumption rate curve. Xefyr recommends: 4.0")
      public double fuelConsumptionExponent = 4.0;
      @Configurable
      @Comment("Exponent scaling for the fuel heat generation curve. Xefyr recommends: 2.0")
      public double heatGenerationExponent = 2.0;
      @Configurable
      @Comment(
         {
               "Active cooling conductivity constant (C_active).",
               "Scales how effectively coolant cells transfer heat away.",
               "Formula: (coolantTemp - reactorTemp) * parallels * C_active"
         }
      )
      public double activeCoolingConductivity = 0.25;
      @Configurable
      @Comment(
         {
               "Passive cooling conductivity constant (C_passive).",
               "Scales the thermal leak rate to ambient air.",
               "Formula: (ambientTemp - reactorTemp) * C_passive"
         }
      )
      public double passiveCoolingConductivity = 0.005;
      @Configurable
      @Comment(
         {
               "How heat production scales with current heat.",
               "false (default): production is normalized against maxSafeTempK, so it's bounded to a modest",
               "  multiple of baseline output across the whole safe range - reactors settle into a stable idle",
               "  equilibrium well below maxSafeTempK and effectively can't melt down from thermal effects alone,",
               "  no matter how long they're left running unattended.",
               "true: production grows exponentially with current heat instead of the normalized/bounded curve",
               "  above, so once cooling falls behind, the reactor genuinely spirals toward meltdown rather than",
               "  asymptoting to a safe plateau. Exponential growth is much more sensitive to heatGenerationExponent",
               "  than the default curve is - tune that down first if reactors melt down too easily."
         }
      )
      public boolean exponentialHeatGrowth = false;
      @Configurable
      @Comment(
         {
               "How quickly the reactor ramps reactivity up or down when control state changes, as a fraction per tick.",
               "1.0 = instant transition, 0.02 = ~1-second ramp, 0.005 = ~4-second ramp."
         }
      )
      public double reactivityRampRatePerTick = 1.0;
      @Configurable
      @Comment(
         {
               "Reference active-cooling heat removal (HU/t) that corresponds to 100% of an active cooler's",
               "configured coolant usage per tick (both input coolant consumed and hot coolant produced).",
               "Coolant usage scales linearly with how much heat a cooler is actually removing this tick:",
               "coolantConsumed = coolantUsagePerTick * (actualHeatRemoved / coolantReferenceHeatRemovalHUt).",
               "Lower this to make coolers burn through coolant faster as load increases; raise it to soften the scaling."
         }
      )
      public double coolantReferenceHeatRemovalHUt = 100.0;
   }

   public static class MeltdownConfigs {
      @Configurable
      @Comment("Grace period in seconds when heat barely exceeds maxSafeHeat.")
      public double baseGraceSeconds = 60.0;
      @Configurable
      @Comment("Minimum grace period in seconds when heat is far above maxSafeHeat.")
      public double minGraceSeconds = 15.0;
      @Configurable
      @Comment("Severity multiplier - higher values shorten the grace period faster as heat rises.")
      public double excessHeatSeverity = 1.0;
      @Configurable
      @Comment("If true, dropping back below maxSafeHeat cancels the meltdown timer.")
      public boolean clearTimerWhenSafe = true;
   }

   public static class ThermoelectricGeneratorConfigs {
      @Configurable
      @Comment("Cold coolant fluid the Thermoelectric Generator consumes (when not running on the helium cryo-boost loop).")
      public String coldCoolantFluidId = "gtceu:distilled_water";
      @Configurable
      @Comment("Hot coolant fluid produced from the cold coolant.")
      public String hotCoolantFluidId = "gtceu:steam";
      @Configurable
      @Comment(
         {
               "Base mB/s of cold coolant consumed (and hot coolant produced) at 1 exchange column.",
               "Actual usage scales with column count the same way it always has: base * (1 + (columns - 1) * 0.2)."
         }
      )
      public int baseCoolantAmount = 100;
   }
}

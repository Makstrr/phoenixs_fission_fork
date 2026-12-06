package net.phoenix.phoenix_fission.api.machine.multiblock.managers;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction.FunctionBuilder;
import com.gregtechceu.gtceu.utils.FormattingUtil;
import com.gregtechceu.gtceu.utils.GTUtil;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.phoenix.phoenix_fission.api.block.iface.IFissionFuelRodType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionModeratorType;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import net.minecraft.nbt.CompoundTag;

public class FissionFuelManager {
   protected final FissionWorkableElectricMultiblockMachine machine;

   public FissionFuelManager(FissionWorkableElectricMultiblockMachine machine) {
      this.machine = machine;
   }

   private static double clamp(double val, double max) {
      return Math.max(0.0, Math.min(max, val));
   }

   public static ModifierFunction buildRecipeModifier(FissionWorkableElectricMultiblockMachine m) {
      int parallels = Math.max(1, m.getFuelManager().machine.lastParallels);
      double eutMulti = 1.0 + m.getFuelManager().calcEUBoost() / 100.0;
      double durMulti = Math.max(0.01, 1.0 - m.getFuelManager().calcFuelDiscount() / 100.0);
      FunctionBuilder builder = ModifierFunction.builder().eutMultiplier(eutMulti).durationMultiplier(durMulti);
      if (parallels > 1) {
         ContentModifier contentMultiplier = ContentModifier.multiplier(parallels);
         builder.inputModifier(contentMultiplier).outputModifier(contentMultiplier).parallels(parallels);
      }

      return builder.build();
   }

   public void onStructureFormed() {
      this.recalcRuntimeParallels();
   }

   public void onStructureInvalid() {
      this.machine.lastParallels = 1;
      this.machine.lastGeneratedEUt = 0L;
   }

   public void recalcRuntimeParallels() {
      int totalRods = this.machine.getComponentManager().getActiveFuelRods().size();
      this.machine.lastParallels = Math.max(1, totalRods);
   }

   protected double computeRodInteractionFactor(int totalRods) {
      return (totalRods + 1.0) / 2.0;
   }

   protected double computeHeatThermalScalar(double heat, double maxSafeHeat, double exponent) {
      double ratio = heat / Math.max(1.0, maxSafeHeat);
      return PhoenixFissionConfigs.INSTANCE.fission.heatModel.exponentialHeatGrowth ? Math.exp(ratio * exponent) : Math.pow(1.0 + ratio, exponent);
   }

   protected double computeFuelConsumptionThermalScalar(double heat, double maxSafeHeat, double exponent) {
      double ratio = heat / Math.max(1.0, maxSafeHeat);
      return PhoenixFissionConfigs.INSTANCE.fission.heatModel.exponentialHeatGrowth ? Math.exp(ratio * exponent) : Math.pow(1.0 + ratio, exponent);
   }

   protected double computeModeratorHeatMultiplier() {
      return 1.0 + this.calcEUBoost() / 100.0;
   }

   protected double computeModeratorFuelDiscountMultiplier() {
      return Math.max(0.0, 1.0 - this.calcFuelDiscount() / 100.0);
   }

   protected double computeHeatDeltaForRodGroup(IFissionFuelRodType rod, long count, FissionFuelManager.HeatContext context) {
      return rod.getBaseHeatProduction() * count
         * context.rodInteraction()
         * context.thermalFactor()
         * context.modBonus()
         * context.reactivity()
         * context.fuelConductivity();
   }

   protected double computeFuelConsumptionForRodGroup(
      IFissionFuelRodType rod, long count, double rodInteraction, double thermalScalar, double discountMulti, double reactivity
   ) {
      double baseRate = (double)rod.getAmountPerCycle() / Math.max(1, rod.getDurationTicks());
      return baseRate * rodInteraction * thermalScalar * count * discountMulti * reactivity;
   }

   protected double computePowerOutput(double activity, double currentHeat, FissionFuelManager.PowerOutputConfig config) {
      double baseEU = activity * config.euPerHeatUnit();
      double heatRange = Math.max(1.0, config.maxSafeHeat() - config.minHeat());
      double heatFraction = clamp((currentHeat - config.minHeat()) / heatRange, 1.5);
      double startThreshold = clamp(config.powerStart(), 0.99);
      double curveProgress = clamp((heatFraction - startThreshold) / (1.0 - startThreshold), 1.0);
      double exponent = Math.max(0.01, config.curveExponent());
      double bonusMultiplier = 1.0 + Math.pow(curveProgress, exponent) * 1.5;
      return baseEU * bonusMultiplier;
   }

   public double calculateTickHeat(int ignoredMachineParallels) {
      FissionComponentManager comp = this.machine.getComponentManager();
      List<IFissionFuelRodType> activeRods = comp.getActiveFuelRods();
      double reactivity = this.machine.getEffectiveReactivityFactor();
      if (!activeRods.isEmpty() && !(reactivity <= 0.0)) {
         PhoenixFissionConfigs.HeatModelConfigs hm = PhoenixFissionConfigs.INSTANCE.fission.heatModel;
         FissionFuelManager.HeatContext context = new FissionFuelManager.HeatContext(
            this.computeRodInteractionFactor(activeRods.size()),
            this.computeHeatThermalScalar(this.machine.getHeat(), this.machine.getMaxSafeHeatHU(), hm.heatGenerationExponent),
            this.computeModeratorHeatMultiplier(),
            reactivity,
            hm.fuelConductivity
         );
         return activeRods.stream()
            .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
            .entrySet()
            .stream()
            .mapToDouble(e -> this.computeHeatDeltaForRodGroup(e.getKey(), e.getValue(), context))
            .sum();
      } else {
         return 0.0;
      }
   }

   public void consumeFuelTick(int ignoredMachineParallels) {
      FissionComponentManager comp = this.machine.getComponentManager();
      if (!comp.getActiveFuelRods().isEmpty() && !(this.machine.getEffectiveReactivityFactor() <= 0.0)) {
         PhoenixFissionConfigs.HeatModelConfigs hm = PhoenixFissionConfigs.INSTANCE.fission.heatModel;
         int totalRods = comp.getActiveFuelRods().size();
         double rodInteractionFactor = this.computeRodInteractionFactor(totalRods);
         double heatScalar = this.computeFuelConsumptionThermalScalar(this.machine.getHeat(), this.machine.getMaxSafeHeatHU(), hm.fuelConsumptionExponent);
         double reactivity = this.machine.getEffectiveReactivityFactor();
         double discountMulti = this.computeModeratorFuelDiscountMultiplier();
         Map<IFissionFuelRodType, Long> fuelRodThreads = comp.getActiveFuelRods()
                 .stream()
                 .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

         for (Entry<IFissionFuelRodType, Long> threadGroup : fuelRodThreads.entrySet()) {
            IFissionFuelRodType fuelType = threadGroup.getKey();
            long countOfThisType = threadGroup.getValue();
            if (fuelType.getAmountPerCycle() > 0) {
               double perTickConsumption = this.computeFuelConsumptionForRodGroup(
                       fuelType, countOfThisType, rodInteractionFactor, heatScalar, discountMulti, reactivity
               );
               String key = fuelType.getName();
               double remainder = this.machine.fuelRemainderPerType.getOrDefault(key, 0.0) + perTickConsumption;
               int directConsume = (int)Math.floor(remainder);
               if (directConsume <= 0) {
                  this.machine.fuelRemainderPerType.put(key, remainder);
               } else {
                  String itemIn = fuelType.getFuelKey();
                  if (itemIn.isEmpty() || "minecraft:air".equalsIgnoreCase(itemIn)) {
                     this.machine.fuelRemainderPerType.put(key, remainder);
                  } else if (!this.processItemConsumption(itemIn, directConsume)) {
                     this.machine.fuelRemainderPerType.put(key, remainder);
                  } else {
                     this.machine.fuelRemainderPerType.put(key, remainder - directConsume);

                     String itemOut = fuelType.getOutputKey();
                     String spentKey = fuelType.getSpentFuelKey();

                     if (!spentKey.isEmpty() && (itemOut.isEmpty() || "none".equalsIgnoreCase(itemOut) || "minecraft:air".equalsIgnoreCase(itemOut) || itemOut.equalsIgnoreCase(spentKey))) {
                        AssemblyState state = new AssemblyState(1.0, fuelType.getDurationTicks());
                        for (int i = 0; i < directConsume; i++) {
                           ItemStack spentStack = this.createSpentFuelItem(fuelType, state);
                           if (!spentStack.isEmpty()) {
                              this.machine.executeItemIO(spentStack, IO.OUT);
                           }
                        }
                     } else if (!itemOut.isEmpty() && !"none".equalsIgnoreCase(itemOut) && !"minecraft:air".equalsIgnoreCase(itemOut) && !itemOut.equalsIgnoreCase(itemIn)) {
                        ResourceLocation outRl = ResourceLocation.tryParse(itemOut);
                        if (outRl != null && ForgeRegistries.ITEMS.containsKey(outRl)) {
                           this.machine.executeItemIO(
                                   new ItemStack(Objects.requireNonNull(ForgeRegistries.ITEMS.getValue(outRl)), directConsume),
                                   IO.OUT
                           );
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public boolean hasFuelAvailableForNextTick() {
      Set<String> verifiedTypes = new HashSet<>();

      for (IFissionFuelRodType rod : this.machine.getComponentManager().getActiveFuelRods()) {
         if (!rod.getFuelKey().isEmpty() && !verifiedTypes.contains(rod.getFuelKey())) {
            verifiedTypes.add(rod.getFuelKey());
            ResourceLocation rl = ResourceLocation.tryParse(rod.getFuelKey());
            if (rl == null
               || !ForgeRegistries.ITEMS.containsKey(rl)
               || !this.machine.executeItemIO(new ItemStack(Objects.requireNonNull((Item)ForgeRegistries.ITEMS.getValue(rl)), 1), IO.IN, true)) {
               return false;
            }
         }
      }

      return true;
   }

   private boolean processItemConsumption(String id, int count) {
      ResourceLocation rl = ResourceLocation.tryParse(id);
      return rl != null && ForgeRegistries.ITEMS.containsKey(rl)
         ? this.machine.executeItemIO(new ItemStack(Objects.requireNonNull((Item)ForgeRegistries.ITEMS.getValue(rl)), count), IO.IN, false)
         : false;
   }

   private ItemStack createSpentFuelItem(IFissionFuelRodType type, AssemblyState state) {
      String wasteKey = type.getSpentFuelKey();
      if (wasteKey == null || wasteKey.isEmpty()) return ItemStack.EMPTY;
      ItemStack stack = resolveKeyToItem(wasteKey, 1);
      if (stack == null || stack.isEmpty()) return ItemStack.EMPTY;

      CompoundTag tag = stack.getOrCreateTag();
      tag.putString("fuelType", type.getName());
      tag.putDouble("burnup", state.burnup);
      tag.putLong("totalTicks", state.ticksInCore);
      long initialDecay = type.getSpentFuelDecayTicks();
      tag.putLong("decayTicksRemaining", initialDecay);
      tag.putLong("initialDecayTicks", initialDecay);          // NEW
      tag.putDouble("decayHeatFraction", type.getDecayHeatFraction());
      tag.putDouble("initialDecayHU", type.getBaseHeatProduction() * type.getDecayHeatFraction()); // NEW
      tag.putString("rodType", type.getName());                 // для поиска типа в пуле
      return stack;
   }

   public void processPowerGeneration(boolean running) {
      if (this.machine.isThermalReactor()) {
         this.machine.lastGeneratedEUt = 0L;
         return;
      }

      PhoenixFissionConfigs.FissionConfigs fissionConfig = PhoenixFissionConfigs.INSTANCE.fission;
      if (fissionConfig.enableDirectEUOutput && !this.machine.isOverCooled && running && !this.machine.isScramActive()) {
         double activity = this.machine.lastHeatGainedPerTick;
         if (activity <= 1.0E-4) {
            this.machine.lastGeneratedEUt = 0L;
         } else {
            PhoenixFissionConfigs.EUOutputConfigs euConfig = fissionConfig.euOutput;
            FissionFuelManager.PowerOutputConfig powerConfig = new FissionFuelManager.PowerOutputConfig(
               0.0, this.machine.getMaxSafeHeatHU(), euConfig.euPerHeatUnit, euConfig.powerStartFraction, euConfig.powerCurveExponent
            );
            double finalEUt = this.computePowerOutput(activity, this.machine.getHeat(), powerConfig);
            if (euConfig.maxGeneratedEUt > 0L) {
               finalEUt = Math.min(finalEUt, euConfig.maxGeneratedEUt);
            }

            long outputEU = (long)Math.floor(finalEUt);
            if (euConfig.minGeneratedEUt > 0L) {
               outputEU = Math.max(outputEU, euConfig.minGeneratedEUt);
            }

            if (outputEU > 0L) {
               this.machine.lastGeneratedEUt = outputEU;
               this.machine.getEnergyContainer().addEnergy(outputEU);
            } else {
               this.machine.lastGeneratedEUt = 0L;
            }
         }
      } else {
         this.machine.lastGeneratedEUt = 0L;
      }
   }

   public record AssemblyState(double burnup, long ticksInCore) {}

   private ItemStack resolveKeyToItem(String key, int count) {
      ResourceLocation rl = ResourceLocation.tryParse(key);
      if (rl != null && ForgeRegistries.ITEMS.containsKey(rl)) {
         Item item = ForgeRegistries.ITEMS.getValue(rl);
         if (item != null) return new ItemStack(item, count);
      }
      return ItemStack.EMPTY;
   }

   public int calcEUBoost() {
      return Math.min(
         PhoenixFissionConfigs.INSTANCE.fission.maxEUBoostPercent,
         this.machine.getComponentManager().getActiveModerators().stream().mapToInt(IFissionModeratorType::getEUBoost).sum()
      );
   }

   public int calcFuelDiscount() {
      return Math.min(
         PhoenixFissionConfigs.INSTANCE.fission.maxFuelDiscountPercent,
         this.machine.getComponentManager().getActiveModerators().stream().mapToInt(IFissionModeratorType::getFuelDiscount).sum()
      );
   }

   public void addDisplayText(List<Component> textList) {
      long currentEUt = this.machine.lastGeneratedEUt;
      int tier = GTUtil.getTierByVoltage(currentEUt);
      String tierName = GTValues.VNF[tier];
      textList.add(Component.translatable("gtceu.multiblock.max_energy_per_tick", new Object[]{FormattingUtil.formatNumbers(currentEUt), tierName}));
      textList.add(Component.translatable("phoenix_fission.parallels", new Object[]{this.machine.lastParallels}));
      textList.add(Component.translatable("block.phoenix_fission.fission_moderator.boost", new Object[]{this.calcEUBoost() + "%"}));
      textList.add(Component.translatable("block.phoenix_fission.fission_moderator.fuel_discount", new Object[]{this.calcFuelDiscount() + "%"}));
   }

   protected record HeatContext(double rodInteraction, double thermalFactor, double modBonus, double reactivity, double fuelConductivity) {
   }

   public record PowerOutputConfig(double minHeat, double maxSafeHeat, double euPerHeatUnit, double powerStart, double curveExponent) {
   }
}

package net.phoenix.phoenix_fission.api.examples.managers;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import java.util.List;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.phoenix.phoenix_fission.api.block.iface.IFissionFuelRodType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionModeratorType;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.managers.FissionComponentManager;
import net.phoenix.phoenix_fission.api.machine.multiblock.managers.FissionFuelManager;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;

public class LegacyPhysicsFuelManager extends FissionFuelManager {
   private final double baseHeatPerTick;
   private final double heatPerParallel;
   private final boolean fuelScalesWithRodCount;
   private final boolean fuelScalesWithParallels;

   public LegacyPhysicsFuelManager(FissionWorkableElectricMultiblockMachine machine) {
      this(machine, 0.0, 0.0, true, false);
   }

   public LegacyPhysicsFuelManager(
      FissionWorkableElectricMultiblockMachine machine,
      double baseHeatPerTick,
      double heatPerParallel,
      boolean fuelScalesWithRodCount,
      boolean fuelScalesWithParallels
   ) {
      super(machine);
      this.baseHeatPerTick = Math.max(0.0, baseHeatPerTick);
      this.heatPerParallel = Math.max(0.0, heatPerParallel);
      this.fuelScalesWithRodCount = fuelScalesWithRodCount;
      this.fuelScalesWithParallels = fuelScalesWithParallels;
   }

   @Override
   public void recalcRuntimeParallels() {
      PhoenixFissionConfigs.FissionConfigs cfg = PhoenixFissionConfigs.INSTANCE.fission;
      int rodCount = this.machine.getComponentManager().getActiveFuelRods().size();
      int base = cfg.parallelsPerFuelRod * rodCount;
      int modBonus = this.machine.getComponentManager().getActiveModerators().stream().mapToInt(IFissionModeratorType::getParallelBonus).sum();
      int heatBonus = 0;
      if (this.heatPerParallel > 0.0) {
         heatBonus = (int)Math.floor(Math.max(0.0, this.machine.getHeat()) / this.heatPerParallel);
      }

      int total = base + modBonus + heatBonus;
      this.machine.lastParallels = Math.max(1, Math.min(total, cfg.maxParallels));
   }

   @Override
   public double calculateTickHeat(int machineParallels) {
      List<IFissionFuelRodType> rods = this.machine.getComponentManager().getActiveFuelRods();
      if (!rods.isEmpty() && !(this.machine.getReactivityFactor() <= 0.0)) {
         double totalRodHeat = rods.stream().mapToDouble(IFissionFuelRodType::getBaseHeatProduction).sum();
         double modAdd = this.machine.getComponentManager().getActiveModerators().stream().mapToDouble(IFissionModeratorType::getHeatMultiplier).sum();
         double moderatorMulti = 0.1 + modAdd / 10.0;
         double parallels = Math.max(1.0, this.machine.lastParallels);
         double burnMulti = this.computeBurnMultiplier();
         double reactivity = this.machine.getReactivityFactor();
         return (this.baseHeatPerTick + totalRodHeat * moderatorMulti) * parallels * burnMulti * reactivity;
      } else {
         return 0.0;
      }
   }

   @Override
   public void consumeFuelTick(int machineParallels) {
      FissionComponentManager comp = this.machine.getComponentManager();
      if (!comp.getActiveFuelRods().isEmpty() && !(this.machine.getReactivityFactor() <= 0.0)) {
         IFissionFuelRodType fuelType = comp.getPrimaryFuelRodType();
         if (fuelType == null) {
            fuelType = comp.getActiveFuelRods().get(0);
         }

         int amountPerCycle = Math.max(0, fuelType.getAmountPerCycle());
         if (amountPerCycle != 0) {
            double totalPerCycle = amountPerCycle;
            if (this.fuelScalesWithRodCount) {
               totalPerCycle *= Math.max(1, comp.getActiveFuelRods().size());
            }

            if (this.fuelScalesWithParallels) {
               totalPerCycle *= Math.max(1, this.machine.lastParallels);
            }

            double discountMult = this.computeModeratorFuelDiscountMultiplier();
            totalPerCycle *= discountMult;
            double perTick = totalPerCycle / Math.max(1, fuelType.getDurationTicks());
            String key = fuelType.getName();
            double remainder = this.machine.fuelRemainderPerType.getOrDefault(key, 0.0) + perTick;
            int toConsume = (int)Math.floor(remainder);
            if (toConsume <= 0) {
               this.machine.fuelRemainderPerType.put(key, remainder);
            } else {
               this.machine.fuelRemainderPerType.put(key, remainder - toConsume);
               String itemIn = fuelType.getFuelKey();
               if (!itemIn.isEmpty()) {
                  ResourceLocation inRl = ResourceLocation.tryParse(itemIn);
                  if (inRl != null && ForgeRegistries.ITEMS.containsKey(inRl)) {
                     ItemStack inStack = new ItemStack(Objects.requireNonNull((Item)ForgeRegistries.ITEMS.getValue(inRl)), toConsume);
                     if (!this.machine.executeItemIO(inStack, IO.IN, false)) {
                        this.machine.setHeat(Math.max(this.machine.getHeat(), this.machine.getMaxSafeHeatHU() + 1.0));
                     } else {
                        String itemOut = fuelType.getOutputKey();
                        if (!itemOut.isEmpty() && !"none".equalsIgnoreCase(itemOut) && !itemOut.equalsIgnoreCase(itemIn)) {
                           ResourceLocation outRl = ResourceLocation.tryParse(itemOut);
                           if (outRl != null && ForgeRegistries.ITEMS.containsKey(outRl)) {
                              this.machine.executeItemIO(new ItemStack(Objects.requireNonNull((Item)ForgeRegistries.ITEMS.getValue(outRl)), toConsume), IO.OUT);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @Override
   protected double computePowerOutput(double activity, double currentHeat, FissionFuelManager.PowerOutputConfig config) {
      double base = super.computePowerOutput(activity, currentHeat, config);
      return base * this.computeBurnMultiplier();
   }

   @Override
   protected double computeHeatThermalScalar(double heat, double maxSafeHeat, double exponent) {
      return 1.0;
   }

   @Override
   protected double computeFuelConsumptionThermalScalar(double heat, double maxSafeHeat, double exponent) {
      return 1.0;
   }

   protected double computeBurnMultiplier() {
      PhoenixFissionConfigs.FissionConfigs cfg = PhoenixFissionConfigs.INSTANCE.fission;
      double maxPct = Math.max(0.0, cfg.burnBonusMaxPercent);
      double rampTicks = Math.max(1.0, cfg.burnBonusRampSeconds * 20.0);
      double t = Math.min(1.0, this.machine.continuousBurnTicks / rampTicks);
      return 1.0 + maxPct / 100.0 * t;
   }
}

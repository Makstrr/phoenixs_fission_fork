package net.phoenix.phoenix_fission.api.machine.multiblock.managers;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.phoenix.phoenix_fission.api.block.FissionFuelRodBlock;
import net.phoenix.phoenix_fission.api.block.FissionModeratorBlock;
import net.phoenix.phoenix_fission.api.block.iface.IFissionCoolerType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionFuelRodType;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.common.data.block.PhoenixFissionBlocks;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;

public class FissionThermalManager {
   protected final FissionWorkableElectricMultiblockMachine machine;
   private boolean meltdownInProgress = false;
   private boolean overcooledThisTick = false;

   public FissionThermalManager(FissionWorkableElectricMultiblockMachine machine) {
      this.machine = machine;
   }

   public void onStructureFormed() {
      this.machine.meltdownTimerTicks = -1;
      this.machine.meltdownTimerMax = 0;
   }

   public void onStructureInvalid() {
      this.meltdownInProgress = false;
      this.machine.meltdownTimerTicks = -1;
      this.machine.meltdownTimerMax = 0;
      this.machine.lastRequiredCooling = 0;
      this.machine.lastProvidedCooling = 0;
      this.machine.lastHasCoolant = true;
      this.machine.lastHeatGainedPerTick = 0.0;
      this.machine.lastHeatRemovedPerTick = 0.0;
      this.machine.isOverCooled = false;
      this.overcooledThisTick = false;
   }

   protected double computePassiveCoolingDelta(double heat, double ambientTemp, double conductivity) {
      return (ambientTemp - heat) * conductivity;
   }

   protected double computeActiveCoolerHeatRemoval(IFissionCoolerType cooler, double heat, long count, double conductivity, double heatCapacity) {
      double coolerTempHU = cooler.getCoolerTemperature() * heatCapacity;
      double delta = (coolerTempHU - heat) * count * conductivity;
      return delta < 0.0 ? -delta : 0.0;
   }

   protected static double resolveConductivity(IFissionCoolerType cooler, PhoenixFissionConfigs.HeatModelConfigs hm) {
      double c = cooler.getConductivity();
      return c >= 0.0 ? c : hm.activeCoolingConductivity;
   }

   protected FissionThermalManager.CoolerLoad computeCoolerLoad() {
      PhoenixFissionConfigs.HeatModelConfigs hm = PhoenixFissionConfigs.INSTANCE.fission.heatModel;
      FissionComponentManager comp = this.machine.getComponentManager();
      double heatCapacity = this.machine.getHeatCapacity();
      Map<IFissionCoolerType, Long> counts = comp.getActiveCoolers()
         .stream()
         .filter(c -> !c.isPassive())
         .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
      Map<IFissionCoolerType, Double> removal = new HashMap<>();

      for (Entry<IFissionCoolerType, Long> entry : counts.entrySet()) {
         double conductivity = resolveConductivity(entry.getKey(), hm);
         removal.put(entry.getKey(), this.computeActiveCoolerHeatRemoval(entry.getKey(), this.machine.getHeat(), entry.getValue(), conductivity, heatCapacity));
      }

      return new FissionThermalManager.CoolerLoad(counts, removal);
   }

   protected int computeMeltdownGracePeriodTicks(double heat, double maxSafeHeat, double minGrace, double baseGrace, double severity) {
      double scale = (heat - maxSafeHeat) / Math.max(1.0, maxSafeHeat) * Math.max(1.0E-4, severity);
      double grace = Math.max(minGrace, baseGrace - (baseGrace - minGrace) * Math.min(1.0, scale));
      return (int)Math.max(1.0, Math.floor(grace * 20.0));
   }

   protected float computeExplosionPower(double base, double powerPerRod, double powerPerHeat) {
      FissionComponentManager comp = this.machine.getComponentManager();
      double avgRodHeat = comp.getActiveFuelRods().stream().mapToDouble(IFissionFuelRodType::getBaseHeatProduction).average().orElse(0.0);
      return (float)(base + comp.getActiveFuelRods().size() * powerPerRod + avgRodHeat * powerPerHeat);
   }

   protected double computeCoolingFloorHU(double ambientTemperatureK, double heatCapacity) {
      return ambientTemperatureK * heatCapacity;
   }

   public void tickThermalLogic(boolean running) {
      this.machine.ensureAmbientHeatInitialized();
      this.machine.lastHeatGainedPerTick = 0.0;
      this.machine.lastHeatRemovedPerTick = 0.0;
      this.machine.lastGeneratedEUt = 0L;
      PhoenixFissionConfigs.HeatModelConfigs hm = PhoenixFissionConfigs.INSTANCE.fission.heatModel;
      FissionComponentManager comp = this.machine.getComponentManager();
      boolean hasActiveRods = !comp.getActiveFuelRods().isEmpty();
      if (running && hasActiveRods && !this.machine.isScramActive()) {
         this.machine.setReactivityFactor(Math.min(1.0, this.machine.getReactivityFactor() + hm.reactivityRampRatePerTick));
         this.machine.continuousBurnTicks++;
      } else {
         this.machine.setReactivityFactor(Math.max(0.0, this.machine.getReactivityFactor() - hm.reactivityRampRatePerTick));
         this.machine.continuousBurnTicks = 0L;
      }

      if (running && hasActiveRods) {
         double heatProduced = this.machine.getFuelManager().calculateTickHeat(this.machine.lastParallels);
         this.machine.setHeat(this.machine.getHeat() + heatProduced);
         this.machine.lastHeatGainedPerTick += heatProduced;
         this.machine.getFuelManager().consumeFuelTick(this.machine.lastParallels);
      }

      double coolingFloorHU = this.computeCoolingFloorHU(hm.ambientTemperatureHU, this.machine.getHeatCapacity());
      double passiveDelta = this.computePassiveCoolingDelta(this.machine.getHeat(), coolingFloorHU, hm.passiveCoolingConductivity);
      this.machine.setHeat(this.machine.getHeat() + passiveDelta);
      if (passiveDelta < 0.0) {
         this.machine.lastHeatRemovedPerTick += -passiveDelta;
      } else {
         this.machine.lastHeatGainedPerTick += passiveDelta;
      }

      double activeCoolingRemoved = 0.0;
      double activeHeatingAdded = 0.0;
      if (!comp.getActiveCoolers().isEmpty()) {
         for (IFissionCoolerType cooler : comp.getActiveCoolers()) {
            if (cooler.isPassive()) {
               double flat = cooler.getFlatCoolingHUt();
               if (flat > 0.0) {
                  if (!(this.machine.getHeat() <= coolingFloorHU)) {
                     double applied = Math.min(flat, this.machine.getHeat() - coolingFloorHU);
                     this.machine.setHeat(this.machine.getHeat() - applied);
                     activeCoolingRemoved += applied;
                  }
               } else if (flat < 0.0) {
                  double added = -flat;
                  this.machine.setHeat(this.machine.getHeat() + added);
                  activeHeatingAdded += added;
               }
            }
         }
      }

      this.overcooledThisTick = running && hasActiveRods && this.machine.getHeat() <= coolingFloorHU;
      this.machine.isOverCooled = this.overcooledThisTick;
      this.machine.lastHasCoolant = true;
      double heatCapacityForCoolers = this.machine.getHeatCapacity();
      boolean requiresActiveCooling = comp.getActiveCoolers()
         .stream()
         .anyMatch(c -> !c.isPassive() && c.getCoolerTemperature() * heatCapacityForCoolers < this.machine.getHeat());
      FissionThermalManager.CoolerLoad load = this.computeCoolerLoad();
      if (requiresActiveCooling && PhoenixFissionConfigs.INSTANCE.fission.coolingRequiresCoolant) {
         this.machine.lastHasCoolant = this.processCoolantAction(false, load) && this.processCoolantAction(true, load);
      }

      if (requiresActiveCooling && (!PhoenixFissionConfigs.INSTANCE.fission.coolingRequiresCoolant || this.machine.lastHasCoolant)) {
         for (Entry<IFissionCoolerType, Long> entry : load.counts().entrySet()) {
            double removed = load.removal().getOrDefault(entry.getKey(), 0.0);
            if (removed > 0.0) {
               this.machine.setHeat(this.machine.getHeat() - removed);
               activeCoolingRemoved += removed;
            }
         }
      }

      this.machine.lastHeatGainedPerTick += activeHeatingAdded;
      this.machine.lastHeatRemovedPerTick += activeCoolingRemoved;
      this.machine.lastProvidedCooling = (int)Math.round(this.calculateMaxCooling(this.machine.getMaxSafeHeatHU()));
      this.limitHeat();
      if (this.machine.getHeat() > 0.0) {
         this.machine.getFuelManager().processPowerGeneration(running);
      } else {
         this.machine.lastGeneratedEUt = 0L;
      }

      this.processMeltdownTimer();
   }

   public boolean canConsumeCoolantForThisTick() {
      return this.processCoolantAction(false, this.computeCoolerLoad());
   }

   static int scaledCoolantAmount(int baseAmountPerBlock, long count, double removalForType, PhoenixFissionConfigs.HeatModelConfigs hm) {
      if (baseAmountPerBlock > 0 && count > 0L && !(removalForType <= 0.0)) {
         double refHU = Math.max(1.0E-4, hm.coolantReferenceHeatRemovalHUt);
         double scaled = (double)baseAmountPerBlock * count * (removalForType / refHU);
         return (int)Math.round(Math.max(0.0, scaled));
      } else {
         return 0;
      }
   }

   private boolean processCoolantAction(boolean execute, FissionThermalManager.CoolerLoad load) {
      PhoenixFissionConfigs.FissionConfigs cfg = PhoenixFissionConfigs.INSTANCE.fission;
      PhoenixFissionConfigs.HeatModelConfigs hm = cfg.heatModel;
      FissionComponentManager comp = this.machine.getComponentManager();
      if (comp.getActiveCoolers().isEmpty()) {
         return true;
      }

      if (!cfg.coolantUsageAdditive) {
         IFissionCoolerType primary = comp.getPrimaryCoolerType();
         if (primary == null) {
            return true;
         }

         long count = Math.max(1L, load.counts().getOrDefault(primary, 1L));
         double removalPerBlock = load.removal().getOrDefault(primary, 0.0) / count;
         int scaledIn = scaledCoolantAmount(primary.getCoolantPerTick(), 1L, removalPerBlock, hm);
         int scaledOut = scaledCoolantAmount(primary.getOutputCoolantPerTick(), 1L, removalPerBlock, hm);
         return this.handleFluidConversion(primary.getInputCoolantFluidId(), primary.getOutputCoolantFluidId(), scaledIn, scaledOut, execute);
      } else {
         Map<String, Integer> totalPerInput = new HashMap<>();

         record ConversionGroup(String inId, String outId) {
         }

         Map<ConversionGroup, Integer> groupInput = new HashMap<>();
         Map<ConversionGroup, Integer> groupOutput = new HashMap<>();

         for (Entry<IFissionCoolerType, Long> entry : load.counts().entrySet()) {
            IFissionCoolerType c = entry.getKey();
            if (c.getCoolantPerTick() > 0 && !c.getInputCoolantFluidId().isEmpty() && !"none".equalsIgnoreCase(c.getInputCoolantFluidId())) {
               double removalForType = load.removal().getOrDefault(c, 0.0);
               int scaledIn = scaledCoolantAmount(c.getCoolantPerTick(), entry.getValue(), removalForType, hm);
               int scaledOut = scaledCoolantAmount(c.getOutputCoolantPerTick(), entry.getValue(), removalForType, hm);
               if (scaledIn > 0) {
                  totalPerInput.merge(c.getInputCoolantFluidId(), scaledIn, Integer::sum);
                  ConversionGroup key = new ConversionGroup(c.getInputCoolantFluidId(), c.getOutputCoolantFluidId());
                  groupInput.merge(key, scaledIn, Integer::sum);
                  groupOutput.merge(key, scaledOut, Integer::sum);
               }
            }
         }

         if (!execute) {
            for (Entry<String, Integer> entry : totalPerInput.entrySet()) {
               if (!this.handleFluidConversion(entry.getKey(), "", entry.getValue(), 0, false)) {
                  return false;
               }
            }

            return true;
         } else {
            for (Entry<ConversionGroup, Integer> entry : groupInput.entrySet()) {
               ConversionGroup key = entry.getKey();
               if (!this.handleFluidConversion(key.inId(), key.outId(), entry.getValue(), groupOutput.getOrDefault(key, entry.getValue()), true)) {
                  return false;
               }
            }

            return true;
         }
      }
   }

   private boolean handleFluidConversion(String inId, String outId, int inAmount, int outAmount, boolean execute) {
      if (inAmount <= 0) {
         return true;
      }

      ResourceLocation inRl = ResourceLocation.tryParse(inId);
      if (inRl == null) {
         return false;
      }

      Fluid inFluid = (Fluid)ForgeRegistries.FLUIDS.getValue(inRl);
      if (inFluid == null) {
         return false;
      }

      FluidStack inStack = new FluidStack(inFluid, inAmount);
      if (!this.machine.executeFluidIO(inStack, IO.IN, !execute)) {
         return false;
      }

      if (execute) {
         if (this.overcooledThisTick) {
            this.handleOvercooledRefund(inFluid, inAmount);
         } else {
            this.handleFluidOutput(inId, outId, outAmount);
         }
      }

      return true;
   }

   private void handleOvercooledRefund(Fluid inFluid, int inAmount) {
      int refund = (int)Math.floor(inAmount * 0.9);
      if (refund > 0) {
         this.machine.executeFluidIO(new FluidStack(inFluid, refund), IO.OUT, false);
      }
   }

   private void handleFluidOutput(String inId, String outId, int outAmount) {
      if (outAmount > 0 && !outId.equalsIgnoreCase(inId)) {
         ResourceLocation outRl = ResourceLocation.tryParse(outId);
         if (outRl != null) {
            Fluid outFluid = (Fluid)ForgeRegistries.FLUIDS.getValue(outRl);
            if (outFluid != null) {
               this.machine.executeFluidIO(new FluidStack(outFluid, outAmount), IO.OUT, false);
            }
         }
      }
   }

   private double calculateMaxCooling(double maxSafe) {
      PhoenixFissionConfigs.HeatModelConfigs hm = PhoenixFissionConfigs.INSTANCE.fission.heatModel;
      double heatCapacity = this.machine.getHeatCapacity();
      double ambientHU = hm.ambientTemperatureHU * heatCapacity;
      double maxCooling = Math.max(0.0, (maxSafe - ambientHU) * hm.passiveCoolingConductivity);

      for (IFissionCoolerType c : this.machine.getComponentManager().getActiveCoolers()) {
         double coolerTempHU = c.getCoolerTemperature() * heatCapacity;
         maxCooling += c.isPassive() ? c.getFlatCoolingHUt() : Math.max(0.0, (maxSafe - coolerTempHU) * resolveConductivity(c, hm));
      }

      return maxCooling;
   }

   public void limitHeat() {
      if (this.machine.getHeat() < PhoenixFissionConfigs.INSTANCE.fission.heatModel.minHeat) {
         this.machine.setHeat(PhoenixFissionConfigs.INSTANCE.fission.heatModel.minHeat);
      }
   }

   private void processMeltdownTimer() {
      PhoenixFissionConfigs.MeltdownConfigs md = PhoenixFissionConfigs.INSTANCE.fission.meltdown;
      double maxSafeHU = this.machine.getMaxSafeHeatHU();
      double maxClampHU = this.machine.getMaxHeatClampHU();
      if (this.machine.getHeat() >= maxClampHU) {
         this.machine.setHeat(maxClampHU);
         this.machine.meltdownTimerMax = (int)Math.max(1.0, Math.floor(md.minGraceSeconds * 20.0));
         if (this.machine.meltdownTimerTicks < 0) {
            this.machine.meltdownTimerTicks = this.machine.meltdownTimerMax;
         }
      } else if (this.machine.meltdownTimerTicks > 0) {
         if (!this.machine.isScramActive()) {
            this.machine.meltdownTimerTicks--;
         }

         if (this.machine.meltdownTimerTicks == 0) {
            this.triggerThermalDetonation();
         }

         return;
      }

      if (this.machine.getHeat() <= maxSafeHU) {
         if (md.clearTimerWhenSafe) {
            this.machine.meltdownTimerTicks = -1;
            this.machine.meltdownTimerMax = 0;
         }
      } else {
         this.machine.meltdownTimerMax = this.computeMeltdownGracePeriodTicks(
            this.machine.getHeat(), maxSafeHU, md.minGraceSeconds, md.baseGraceSeconds, md.excessHeatSeverity
         );
         if (this.machine.meltdownTimerTicks < 0) {
            this.machine.meltdownTimerTicks = this.machine.meltdownTimerMax;
         } else if (this.machine.meltdownTimerTicks > 0) {
            this.machine.meltdownTimerTicks--;
         }

         if (this.machine.meltdownTimerTicks == 0) {
            this.triggerThermalDetonation();
         }
      }
   }

   private void triggerThermalDetonation() {
      if (!this.meltdownInProgress) {
         this.meltdownInProgress = true;
         if (this.machine.getLevel() instanceof ServerLevel world) {
            BlockPos pos = this.machine.getPos();
            List<BlockPos> cachedBlocks = new ArrayList<>(
               this.machine.getMultiblockState().getCache() != null ? this.machine.getMultiblockState().getCache() : List.of()
            );
            this.machine.onStructureInvalid();
            if (PhoenixFissionConfigs.INSTANCE.fission.explosion.destructiveExplosion) {
               for (BlockPos targetPos : cachedBlocks) {
                  if (!targetPos.equals(pos)) {
                     BlockState state = world.getBlockState(targetPos);
                     boolean vaporize = state.is((Block)PhoenixFissionBlocks.FISSILE_HEAT_SAFE_CASING.get())
                        || state.is((Block)PhoenixFissionBlocks.FISSILE_REACTION_SAFE_CASING.get())
                        || state.is((Block)PhoenixFissionBlocks.FISSILE_SAFE_GEARBOX_CASING.get())
                        || state.is(Blocks.TINTED_GLASS)
                        || state.getBlock() instanceof FissionFuelRodBlock
                        || state.getBlock() instanceof FissionModeratorBlock;
                     if (vaporize) {
                        world.removeBlock(targetPos, false);
                        world.sendParticles(
                           ParticleTypes.LARGE_SMOKE, targetPos.getX() + 0.5, targetPos.getY() + 0.5, targetPos.getZ() + 0.5, 3, 0.1, 0.1, 0.1, 0.05
                        );
                     }
                  }
               }
            }

            PhoenixFissionConfigs.ExplosionConfigs exp = PhoenixFissionConfigs.INSTANCE.fission.explosion;
            float finalPower = this.computeExplosionPower(exp.baseExplosionPower, exp.explosionPowerPerFuelRod, exp.explosionPowerPerHeatUnit);
            world.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, finalPower, false, ExplosionInteraction.NONE);
            world.removeBlock(pos, false);
         }

         this.machine.meltdownTimerTicks = -1;
         this.machine.setHeat(PhoenixFissionConfigs.INSTANCE.fission.heatModel.minHeat);
         this.meltdownInProgress = false;
      }
   }

   public void addDisplayText(List<Component> textList) {
      textList.add(
         Component.translatable(
               "phoenix_fission.current_heat_display",
               new Object[]{String.format("%.1f", this.machine.getHeat()), String.format("%.1f", this.machine.getMaxSafeHeatHU())}
            )
            .withStyle(s -> s.withColor(this.machine.getHeat() > this.machine.getMaxSafeHeatHU() ? 16724787 : 3407667))
      );
      textList.add(Component.translatable("phoenix_fission.cooling_power", new Object[]{this.machine.lastProvidedCooling}).withStyle(s -> s.withColor(5636095)));
      textList.add(Component.translatable(this.machine.lastHasCoolant ? "phoenix_fission.coolant_status.ok" : "phoenix_fission.coolant_status.empty"));
      if (this.machine.meltdownTimerTicks > 0) {
         textList.add(
            Component.translatable("phoenix_fission.status.danger_timer", new Object[]{(int)Math.ceil(this.machine.meltdownTimerTicks / 20.0)})
               .withStyle(s -> s.withColor(16729156))
         );
      }
   }

   protected record CoolerLoad(Map<IFissionCoolerType, Long> counts, Map<IFissionCoolerType, Double> removal) {
   }
}

package net.phoenix.phoenix_fission.api.examples.managers;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.managers.FissionComponentManager;
import net.phoenix.phoenix_fission.api.machine.multiblock.managers.FissionThermalManager;
import net.phoenix.phoenix_fission.common.data.block.PhoenixFissionBlocks;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;

public class LegacyFlatCoolingThermalManager extends FissionThermalManager {
   private final double idleHeatLoss;

   public LegacyFlatCoolingThermalManager(FissionWorkableElectricMultiblockMachine machine, double idleHeatLoss) {
      super(machine);
      this.idleHeatLoss = Math.max(0.0, idleHeatLoss);
   }

   public LegacyFlatCoolingThermalManager(FissionWorkableElectricMultiblockMachine machine) {
      this(machine, 2.0);
   }

   @Override
   public void tickThermalLogic(boolean running) {
      this.machine.lastHeatGainedPerTick = 0.0;
      this.machine.lastHeatRemovedPerTick = 0.0;
      this.machine.lastGeneratedEUt = 0L;
      PhoenixFissionConfigs.HeatModelConfigs hm = PhoenixFissionConfigs.INSTANCE.fission.heatModel;
      PhoenixFissionConfigs.FissionConfigs cfg = PhoenixFissionConfigs.INSTANCE.fission;
      FissionComponentManager comp = this.machine.getComponentManager();
      if (running && !comp.getActiveFuelRods().isEmpty() && !this.machine.isScramActive()) {
         this.machine.setReactivityFactor(Math.min(1.0, this.machine.getReactivityFactor() + hm.reactivityRampRatePerTick));
         this.machine.continuousBurnTicks++;
      } else {
         this.machine.setReactivityFactor(Math.max(0.0, this.machine.getReactivityFactor() - hm.reactivityRampRatePerTick));
         this.machine.continuousBurnTicks = 0L;
      }

      if (running && !comp.getActiveFuelRods().isEmpty()) {
         double heatProduced = this.machine.getFuelManager().calculateTickHeat(this.machine.lastParallels);
         this.machine.setHeat(this.machine.getHeat() + heatProduced);
         this.machine.lastHeatGainedPerTick = heatProduced;
         this.machine.getFuelManager().consumeFuelTick(this.machine.lastParallels);
      }

      int totalCooling = comp.getActiveCoolers().stream().mapToInt(IFissionCoolerType::getCoolerTemperature).sum();
      this.machine.lastProvidedCooling = totalCooling;
      double removed = 0.0;
      if (running) {
         this.machine.lastHasCoolant = true;
         if (cfg.coolingRequiresCoolant && !comp.getActiveCoolers().isEmpty()) {
            this.machine.lastHasCoolant = this.legacyCanConsumeCoolant() && this.legacyConsumeCoolant();
         }

         if (!cfg.coolingRequiresCoolant || this.machine.lastHasCoolant) {
            double aboveMin = Math.max(0.0, this.machine.getHeat() - hm.minHeat);
            removed = Math.min(aboveMin, totalCooling);
            this.machine.setHeat(this.machine.getHeat() - removed);
         }
      } else {
         this.machine.lastHasCoolant = true;
         double aboveMin = Math.max(0.0, this.machine.getHeat() - hm.minHeat);
         double idleCooling = Math.min(aboveMin, totalCooling * 0.25);
         this.machine.setHeat(this.machine.getHeat() - idleCooling);
         removed += idleCooling;
         double variableDrain = this.machine.getHeat() * 0.005;
         double passiveDrain = Math.min(Math.max(0.0, this.machine.getHeat() - hm.minHeat), Math.max(this.idleHeatLoss, variableDrain));
         this.machine.setHeat(this.machine.getHeat() - passiveDrain);
         removed += passiveDrain;
      }

      this.machine.lastHeatRemovedPerTick = removed;
      this.limitHeat();
      this.machine.getFuelManager().processPowerGeneration(running);
      this.processMeltdownTimer();
   }

   private boolean legacyCanConsumeCoolant() {
      return this.processCoolantAction(false);
   }

   private boolean legacyConsumeCoolant() {
      return this.processCoolantAction(true);
   }

   private boolean processCoolantAction(boolean execute) {
      PhoenixFissionConfigs.FissionConfigs cfg = PhoenixFissionConfigs.INSTANCE.fission;
      FissionComponentManager comp = this.machine.getComponentManager();
      if (comp.getActiveCoolers().isEmpty()) {
         return true;
      }

      if (!cfg.coolantUsageAdditive) {
         IFissionCoolerType primary = comp.getPrimaryCoolerType();
         return primary == null
            ? true
            : this.handleFluidConversion(primary.getInputCoolantFluidId(), primary.getOutputCoolantFluidId(), primary.getCoolantPerTick(), execute);
      }

      Map<String, Integer> requirements = new HashMap<>();
      Map<String, String> outputs = new HashMap<>();

      for (IFissionCoolerType c : comp.getActiveCoolers()) {
         if (c.getCoolantPerTick() > 0 && !c.getInputCoolantFluidId().isEmpty() && !"none".equalsIgnoreCase(c.getInputCoolantFluidId())) {
            requirements.merge(c.getInputCoolantFluidId(), c.getCoolantPerTick(), Integer::sum);
            outputs.put(c.getInputCoolantFluidId(), c.getOutputCoolantFluidId());
         }
      }

      for (Entry<String, Integer> entry : requirements.entrySet()) {
         if (!this.handleFluidConversion(entry.getKey(), outputs.get(entry.getKey()), entry.getValue(), execute)) {
            return false;
         }
      }

      return true;
   }

   private boolean handleFluidConversion(String inId, String outId, int amount, boolean execute) {
      if (amount > 0 && !inId.isEmpty() && !"none".equalsIgnoreCase(inId)) {
         ResourceLocation inRl = ResourceLocation.tryParse(inId);
         if (inRl != null && ForgeRegistries.FLUIDS.containsKey(inRl)) {
            FluidStack inStack = new FluidStack((Fluid)ForgeRegistries.FLUIDS.getValue(inRl), amount);
            if (!this.machine.executeFluidIO(inStack, IO.IN, !execute)) {
               return false;
            }

            if (execute && !outId.isEmpty() && !"none".equalsIgnoreCase(outId) && !outId.equalsIgnoreCase(inId)) {
               ResourceLocation outRl = ResourceLocation.tryParse(outId);
               if (outRl != null && ForgeRegistries.FLUIDS.containsKey(outRl)) {
                  this.machine.executeFluidIO(new FluidStack((Fluid)ForgeRegistries.FLUIDS.getValue(outRl), amount), IO.OUT, false);
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return true;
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
            this.triggerDetonation();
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
            this.triggerDetonation();
         }
      }
   }

   private void triggerDetonation() {
      if (this.machine.getLevel() instanceof ServerLevel world) {
         PhoenixFissionConfigs.ExplosionConfigs var10 = PhoenixFissionConfigs.INSTANCE.fission.explosion;
         float power = this.computeExplosionPower(var10.baseExplosionPower, var10.explosionPowerPerFuelRod, var10.explosionPowerPerHeatUnit);
         BlockPos pos = this.machine.getPos();
         List<BlockPos> cached = new ArrayList<>(
            this.machine.getMultiblockState().getCache() != null ? this.machine.getMultiblockState().getCache() : List.of()
         );
         this.machine.onStructureInvalid();
         if (var10.destructiveExplosion) {
            for (BlockPos targetPos : cached) {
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

         world.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, power, false, ExplosionInteraction.NONE);
         world.removeBlock(pos, false);
         this.machine.meltdownTimerTicks = -1;
         this.machine.setHeat(PhoenixFissionConfigs.INSTANCE.fission.heatModel.minHeat);
      }
   }
}

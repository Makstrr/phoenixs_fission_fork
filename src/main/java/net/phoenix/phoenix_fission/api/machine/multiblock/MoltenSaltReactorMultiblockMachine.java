package net.phoenix.phoenix_fission.api.machine.multiblock;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic.Status;
import com.gregtechceu.gtceu.api.pattern.util.PatternMatchContext;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.phoenix.phoenix_fission.api.block.iface.IMSRCoreLinerType;
import net.phoenix.phoenix_fission.client.gui.MSRFancyUIWidget;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@MethodsReturnNonnullByDefault
public class MoltenSaltReactorMultiblockMachine extends FissionWorkableElectricMultiblockMachine {
   protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
      MoltenSaltReactorMultiblockMachine.class, FissionWorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER
   );
   @Persisted
   @DescSynced
   public double xenonPoisonLevel = 0.0;
   @Persisted
   @DescSynced
   public int structuralLinerCount = 0;
   @Nullable
   protected IMSRCoreLinerType coreLinerSpec = null;
   @Persisted
   @DescSynced
   public String linerName = "";
   @Persisted
   @DescSynced
   public int linerFlowRate = 0;
   @Persisted
   @DescSynced
   public double linerHeatPerMb = 0.0;
   @Persisted
   @DescSynced
   public boolean lastCatalystActive = false;
   @Persisted
   @DescSynced
   public boolean lastXenonPurgeSucceeded = false;

   public MoltenSaltReactorMultiblockMachine(IMachineBlockEntity holder) {
      super(holder);
   }

   @Override
   public ManagedFieldHolder getFieldHolder() {
      return MANAGED_FIELD_HOLDER;
   }

   @Override
   public void onStructureFormed() {
      super.onStructureFormed();
      PatternMatchContext context = this.getMultiblockState().getMatchContext();
      if (context != null) {
         List<IMSRCoreLinerType> liners = new ArrayList<>();
         Object rawList = context.get("LinerTypes");
         if (rawList instanceof List) {
            for (Object obj : (List)rawList) {
               if (obj instanceof IMSRCoreLinerType liner) {
                  liners.add(liner);
               }
            }
         }

         this.structuralLinerCount = liners.size();
         this.coreLinerSpec = liners.stream()
            .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
            .entrySet()
            .stream()
                 .max(Entry.<IMSRCoreLinerType, Long>comparingByValue().thenComparing(e -> e.getKey().getName()))
                 .map(Entry::getKey)
            .orElse(null);
      }

      if (this.coreLinerSpec != null) {
         this.linerName = this.coreLinerSpec.getName();
         this.linerFlowRate = this.coreLinerSpec.getFluidFlowRate();
         this.linerHeatPerMb = this.coreLinerSpec.getHeatPerMb();
      } else {
         this.linerName = "";
         this.linerFlowRate = 0;
         this.linerHeatPerMb = 0.0;
      }

      this.lastHasCoolant = true;
      this.lastParallels = Math.max(1, this.structuralLinerCount);
      this.getRecipeLogic().setStatus(Status.IDLE);
      this.markDirty();
   }

   @Override
   public void onStructureInvalid() {
      super.onStructureInvalid();
      this.structuralLinerCount = 0;
      this.coreLinerSpec = null;
      this.linerName = "";
      this.linerFlowRate = 0;
      this.linerHeatPerMb = 0.0;
      this.lastCatalystActive = false;
      this.lastXenonPurgeSucceeded = false;
   }

   @Override
   protected boolean shouldRunReactor() {
      if (!this.isFormed() || this.coreLinerSpec == null) {
         return false;
      }

      if (this.isScramActive()) {
         return false;
      }

      int totalRequiredMb = Math.max(1, this.structuralLinerCount) * this.coreLinerSpec.getFluidFlowRate();
      FluidStack targetSalt = this.resolveFluidStack(this.coreLinerSpec.getInputFluidId(), totalRequiredMb);
      assert targetSalt != null;
      return this.executeFluidIO(targetSalt, IO.IN, true);
   }

   public boolean onWorking() {
      boolean wasWorking = super.onWorking();
      this.ensureAmbientHeatInitialized();
      boolean running = this.shouldRunReactor();
      this.lastHeatGainedPerTick = 0.0;
      this.lastHeatRemovedPerTick = 0.0;
      this.lastGeneratedEUt = 0L;
      this.lastCatalystActive = false;
      this.lastXenonPurgeSucceeded = false;
      if (this.coreLinerSpec == null) {
         return wasWorking;
      }

      int parallels = Math.max(1, this.structuralLinerCount);
      int saltToProcess = parallels * this.coreLinerSpec.getFluidFlowRate();
      String inputSalt = this.coreLinerSpec.getInputFluidId();
      String outputSalt = this.coreLinerSpec.getOutputFluidId();
      if (running) {
         this.continuousBurnTicks++;
         this.xenonPoisonLevel = Math.min(0.5, this.xenonPoisonLevel + 4.0E-5);
      } else {
         this.continuousBurnTicks = 0L;
         this.xenonPoisonLevel = Math.max(0.0, this.xenonPoisonLevel - 2.0E-4);
      }

      this.lastParallels = parallels;
      double cleanCoreBonus = 1.0;
      if (running) {
         if (this.tryConvertFuelSalt(inputSalt, outputSalt, saltToProcess)) {
            double heatProduced = saltToProcess * this.coreLinerSpec.getHeatPerMb() * (1.0 - this.xenonPoisonLevel);
            this.setHeat(this.getHeat() + heatProduced);
            this.lastHeatGainedPerTick = heatProduced;
            int xenonPerTick = Math.max(1, (int)Math.ceil(saltToProcess * 0.1 / 20.0));
            this.lastXenonPurgeSucceeded = this.tryOutputPoisonFluidBoolean(xenonPerTick);
            if (this.lastXenonPurgeSucceeded) {
               this.xenonPoisonLevel = Math.max(0.0, this.xenonPoisonLevel - 0.002);
               if (this.xenonPoisonLevel < 0.05) {
                  cleanCoreBonus = 1.5;
               }
            }
         } else {
            running = false;
         }
      } else {
         PhoenixFissionConfigs.HeatModelConfigs hm = PhoenixFissionConfigs.INSTANCE.fission.heatModel;
         double structureFactor = 1.0 / Math.max(1, this.structuralLinerCount);
         double ambientHU = hm.ambientTemperatureHU * this.getHeatCapacity();
         double passiveDelta = (ambientHU - this.getHeat()) * hm.passiveCoolingConductivity * 2.0 * structureFactor;
         if (passiveDelta < 0.0) {
            this.setHeat(this.getHeat() + passiveDelta);
         }
      }

      if (running) {
         double maxSafeHeat = Math.max(1.0, this.getMaxSafeHeatHU());
         double heatRatio = this.getHeat() / maxSafeHeat;
         double thermalEfficiency = 0.5 + Math.pow(heatRatio, 2.0) * 2.0;
         double catalystMultiplier = 1.0;
         FluidStack catalystIn = this.resolveFluidStack("gtceu:liquid_fluorine", 10);
         assert catalystIn != null;
         if (this.executeFluidIO(catalystIn, IO.IN, true) && this.executeFluidIO(catalystIn, IO.IN, false)) {
            catalystMultiplier = 3.0;
            this.lastCatalystActive = true;
            this.xenonPoisonLevel = Math.min(0.5, this.xenonPoisonLevel + 4.0E-4);
         }

         double euPerHeatUnit = PhoenixFissionConfigs.INSTANCE.fission.euOutput.euPerHeatUnit;
         long baseEU = (long)(this.lastHeatGainedPerTick * euPerHeatUnit);
         double structuralDamping = 1.0 - this.xenonPoisonLevel;
         this.lastGeneratedEUt = (long)(baseEU * thermalEfficiency * structuralDamping * cleanCoreBonus * catalystMultiplier);
         if (this.lastGeneratedEUt > 0L) {
            this.tryAddEnergy(this.lastGeneratedEUt);
         }
      } else {
         this.lastGeneratedEUt = 0L;
      }

      return running || wasWorking;
   }

   protected boolean tryConvertFuelSalt(@NotNull String inFluid, @NotNull String outFluid, int mb) {
      if (mb <= 0) {
         return true;
      }

      FluidStack inStack = this.resolveFluidStack(inFluid, mb);
      FluidStack outStack = this.resolveFluidStack(outFluid, mb);
      assert inStack != null;
      if (!this.executeFluidIO(inStack, IO.IN, true)) {
         return false;
      }

      if (!this.executeFluidIO(inStack, IO.IN, false)) {
         return false;
      }

      assert outStack != null;
      this.executeFluidIO(outStack, IO.OUT, false);
      return true;
   }

   protected boolean tryOutputPoisonFluidBoolean(int mb) {
      if (mb <= 0) {
         return true;
      }

      FluidStack fs = this.resolveFluidStack(PhoenixFissionConfigs.INSTANCE.fission.msrReactorPoisoningOutputFluid, mb);
      assert fs != null;
      return fs.isEmpty() ? false : this.executeFluidIO(fs, IO.OUT, false);
   }

   @Nullable
   private FluidStack resolveFluidStack(String fluidId, int amount) {
      ResourceLocation rl = ResourceLocation.tryParse(fluidId);
      if (rl == null) {
         return null;
      }

      Fluid fluid = (Fluid)ForgeRegistries.FLUIDS.getValue(rl);
      return fluid != null && fluid != Fluids.EMPTY ? new FluidStack(fluid, amount) : null;
   }

   private void tryAddEnergy(long joules) {
      this.getEnergyContainer().addEnergy(joules);
   }

   @Override
   public void addDisplayText(@NotNull List<Component> textList) {
      if (this.isFormed() && this.coreLinerSpec != null) {
         double maxSafeHU = this.getMaxSafeHeatHU();
         boolean overheat = this.getHeat() > maxSafeHU;
         textList.add(
            Component.translatable(
                  "phoenix_fission.current_heat_display", new Object[]{String.format("%.1f", this.getHeat()), String.format("%.1f", maxSafeHU)}
               )
               .withStyle(s -> s.withColor(overheat ? 16724787 : 3407667))
         );
         double maxSafeHeat = Math.max(1.0, maxSafeHU);
         double heatRatio = this.getHeat() / maxSafeHeat;
         double thermalEfficiency = 0.5 + Math.pow(heatRatio, 2.0) * 2.0;
         int effColor = thermalEfficiency > 1.8 ? 5635925 : (thermalEfficiency > 1.0 ? 16755200 : 16733525);
         textList.add(
            Component.translatable("phoenix_fission.msr.thermal_efficiency", new Object[]{String.format(Locale.ROOT, "%.1f", thermalEfficiency * 100.0) + "%"})
               .withStyle(s -> s.withColor(effColor))
         );
         textList.add(this.getVoltageFormattedOutputMSR(this.lastGeneratedEUt));
         textList.add(Component.translatable("phoenix_fission.parallels", new Object[]{this.lastParallels}));
         textList.add(
            Component.translatable("phoenix_fission.msr.structural_type", new Object[]{this.coreLinerSpec.getName().toUpperCase()})
               .withStyle(s -> s.withColor(5635925))
         );
         textList.add(Component.translatable("phoenix_fission.msr.active_liners", new Object[]{this.structuralLinerCount}).withStyle(s -> s.withColor(5614335)));
         textList.add(
            Component.translatable(
                  "phoenix_fission.msr.processing_rate", new Object[]{Math.max(1, this.structuralLinerCount) * this.coreLinerSpec.getFluidFlowRate() + " mb/t"}
               )
               .withStyle(s -> s.withColor(16755200))
         );
         if (this.lastCatalystActive) {
            textList.add(Component.translatable("phoenix_fission.msr.catalyst_fluorine").withStyle(s -> s.withColor(5636095)));
         }

         double xenonPct = this.xenonPoisonLevel * 100.0;
         int xenonColor = this.xenonPoisonLevel < 0.05 ? 5635925 : (this.xenonPoisonLevel > 0.35 ? 16724787 : 11141290);
         if (this.xenonPoisonLevel < 0.05 && this.lastGeneratedEUt > 0L) {
            textList.add(Component.translatable("phoenix_fission.msr.xenon_clean").withStyle(s -> s.withColor(5635925)));
         } else {
            textList.add(
               Component.translatable("phoenix_fission.msr.xenon_poisoning", new Object[]{String.format(Locale.ROOT, "%.1f", xenonPct) + "%"})
                  .withStyle(s -> s.withColor(xenonColor))
            );
         }

         textList.add(
            Component.literal("  Xe Purge: ")
               .withStyle(ChatFormatting.GRAY)
               .append(
                  Component.literal(this.lastXenonPurgeSucceeded ? "OK" : "Blocked")
                     .withStyle(s -> s.withColor(this.lastXenonPurgeSucceeded ? 5635925 : 16733525))
               )
         );
         textList.add(Component.translatable("phoenix_fission.cooling_power", new Object[]{this.lastProvidedCooling}).withStyle(s -> s.withColor(5636095)));
         textList.add(Component.translatable(this.lastHasCoolant ? "phoenix_fission.coolant_status.ok" : "phoenix_fission.coolant_status.empty"));
         if (this.meltdownTimerTicks > 0) {
            textList.add(Component.translatable("phoenix_fission.status.danger_timer", new Object[]{this.meltdownTimerTicks / 20}));
         }
      } else {
         textList.add(Component.translatable("phoenix_fission.not_formed").withStyle(s -> s.withColor(16729156)));
      }
   }

   @Override
   public ModularUI createUI(@NotNull Player player) {
      if (this.getLevel() != null && !this.getLevel().isClientSide) {
         this.getLevel().sendBlockUpdated(this.getPos(), this.getBlockState(), this.getBlockState(), 3);
      }

      return new ModularUI(264, 256, this, player).widget(new MSRFancyUIWidget(this, 264, 256));
   }

   private Component getVoltageFormattedOutputMSR(long euOut) {
      int tier = 0;
      int i = 0;

      while (i < GTValues.V.length && euOut >= GTValues.V[i]) {
         tier = i++;
      }

      return Component.translatable("phoenix_fission.eu_generation", new Object[]{euOut})
         .append(Component.literal(" (").withStyle(ChatFormatting.GRAY))
         .append(Component.literal(GTValues.VNF[tier]))
         .append(Component.literal(")").withStyle(ChatFormatting.GRAY));
   }
}

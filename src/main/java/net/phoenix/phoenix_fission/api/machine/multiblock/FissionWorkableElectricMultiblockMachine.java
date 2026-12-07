package net.phoenix.phoenix_fission.api.machine.multiblock;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.gui.fancy.TabsWidget;
import com.gregtechceu.gtceu.api.machine.ConditionalSubscriptionHandler;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IExplosionMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.annotation.UpdateListener;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.FluidStack;
import net.phoenix.phoenix_fission.api.machine.multiblock.managers.FissionComponentManager;
import net.phoenix.phoenix_fission.api.machine.multiblock.managers.FissionFuelManager;
import net.phoenix.phoenix_fission.api.machine.multiblock.managers.FissionPressureManager;
import net.phoenix.phoenix_fission.api.machine.multiblock.managers.FissionThermalManager;
import net.phoenix.phoenix_fission.api.machine.multiblock.part.AdvancedFissionScramHatchPart;
import net.phoenix.phoenix_fission.api.machine.multiblock.part.FissionScramHatchPart;
import net.phoenix.phoenix_fission.api.machine.multiblock.part.PressureReliefValvePart;
import net.phoenix.phoenix_fission.api.machine.multiblock.part.SensorHatchPartMachine;
import net.phoenix.phoenix_fission.client.gui.FissionGraphsPage;
import net.phoenix.phoenix_fission.client.gui.FissionMathPage;
import net.phoenix.phoenix_fission.client.gui.FissionReactorFancyUIWidget;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import net.phoenix.phoenix_fission.api.machine.multiblock.util.FissionIOHelper;
import org.jetbrains.annotations.NotNull;

@MethodsReturnNonnullByDefault
public class FissionWorkableElectricMultiblockMachine extends WorkableElectricMultiblockMachine implements IExplosionMachine {
   protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
      FissionWorkableElectricMultiblockMachine.class, WorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER
   );
   private final FissionComponentManager componentManager;
   private final FissionThermalManager thermalManager;
   private final FissionFuelManager fuelManager;
   private final FissionPressureManager pressureManager;
   @Persisted
   @DescSynced
   public int meltdownTimerTicks = -1;
   @Persisted
   @DescSynced
   public int meltdownTimerMax = 0;
   @Persisted
   public long continuousBurnTicks = 0L;
   @Persisted
   @DescSynced
   protected double heat = 0.0;
   @Persisted
   protected double reactivityFactor = 0.0;
   @Persisted
   @DescSynced
   @UpdateListener(methodName = "onComponentIDsUpdated")
   protected List<String> persistedCoolerIDs = new ArrayList<>();
   @Persisted
   @DescSynced
   @UpdateListener(methodName = "onComponentIDsUpdated")
   protected List<String> persistedModeratorIDs = new ArrayList<>();
   @Persisted
   @DescSynced
   @UpdateListener(methodName = "onComponentIDsUpdated")
   protected List<String> persistedFuelRodIDs = new ArrayList<>();
   @Persisted
   @DescSynced
   @UpdateListener(methodName = "onComponentIDsUpdated")
   protected List<String> persistedBlanketIDs = new ArrayList<>();
   @Persisted
   @DescSynced
   @UpdateListener(methodName = "onComponentIDsUpdated")
   protected List<String> persistedStabilityIDs = new ArrayList<>();
   @Persisted
   @DescSynced
   @UpdateListener(methodName = "onComponentIDsUpdated")
   protected List<String> persistedSensorIDs = new ArrayList<>();
   @Persisted
   @DescSynced
   public int lastRequiredCooling = 0;
   @Persisted
   @DescSynced
   public int lastProvidedCooling = 0;
   @Persisted
   @DescSynced
   public boolean lastHasCoolant = true;
   @Persisted
   @DescSynced
   public int lastParallels = 1;
   @Persisted
   @DescSynced
   public long lastGeneratedEUt = 0L;
   @Persisted
   @DescSynced
   public double lastHeatGainedPerTick = 0.0;
   @Persisted
   @DescSynced
   public double lastHeatRemovedPerTick = 0.0;
   @Persisted
   @DescSynced
   public boolean isOverCooled = false;
   @Persisted
   @DescSynced
   private boolean isScrammedClientCache = false;
   @Persisted
   @DescSynced
   private boolean runningForHud = false;
   @Persisted
   @DescSynced
   public int multiBlockCount = 0;
   @Persisted
   private boolean ambientHeatInitialized = false;
   protected final ConditionalSubscriptionHandler reactorTickHandler;
   public final Map<String, Double> fuelRemainderPerType = new HashMap<>();

   public FissionWorkableElectricMultiblockMachine(IMachineBlockEntity holder) {
      super(holder, new Object[0]);
      this.componentManager = this.createComponentManager();
      this.thermalManager = this.createThermalManager();
      this.fuelManager = this.createFuelManager();
      this.pressureManager = this.createPressureManager();
      this.reactorTickHandler = new ConditionalSubscriptionHandler(this, this::reactorTick, this::isFormed);
   }

   protected FissionComponentManager createComponentManager() {
      return new FissionComponentManager(this);
   }

   protected FissionThermalManager createThermalManager() {
      return new FissionThermalManager(this);
   }

   protected FissionFuelManager createFuelManager() {
      return new FissionFuelManager(this);
   }

   protected FissionPressureManager createPressureManager() {
      return new FissionPressureManager(this);
   }

   public FissionPressureManager getPressureManager() {
      return this.pressureManager;
   }

   public int getActiveReliefValves() {
      double totalOpening = 0.0;
      for (IMultiPart part : this.getParts()) {
         if (part instanceof PressureReliefValvePart valve) {
            totalOpening += valve.getOpeningFraction();
         }
      }
      return (int) Math.ceil(totalOpening);
   }

   @Override
   public void saveCustomPersistedData(@NotNull CompoundTag tag, boolean forDrop) {
      super.saveCustomPersistedData(tag, forDrop);
      if (this.isThermalReactor()) {
         tag.put("PressureManager", this.pressureManager.serializeNBT());
      }
   }

   @Override
   public void loadCustomPersistedData(@NotNull CompoundTag tag) {
      super.loadCustomPersistedData(tag);
      if (this.isThermalReactor() && tag.contains("PressureManager")) {
         this.pressureManager.deserializeNBT(tag.getCompound("PressureManager"));
      }
   }

   public ManagedFieldHolder getFieldHolder() {
      return MANAGED_FIELD_HOLDER;
   }

   public double getHeatCapacity() {
      PhoenixFissionConfigs.HeatModelConfigs hm = PhoenixFissionConfigs.INSTANCE.fission.heatModel;
      return Math.max(1.0, this.multiBlockCount * hm.heatCapacityPerBlock);
   }

   public double getMaxSafeHeatHU() {
      return PhoenixFissionConfigs.INSTANCE.fission.heatModel.maxSafeTempK * this.getHeatCapacity();
   }

   public double getMaxHeatClampHU() {
      return PhoenixFissionConfigs.INSTANCE.fission.heatModel.maxHeatClampTempK * this.getHeatCapacity();
   }

   public double getHeatKelvin() {
      return this.heat / this.getHeatCapacity();
   }

   public void ensureAmbientHeatInitialized() {
      if (!this.ambientHeatInitialized) {
         this.heat = PhoenixFissionConfigs.INSTANCE.fission.heatModel.ambientTemperatureHU * this.getHeatCapacity();
         this.ambientHeatInitialized = true;
      }
   }

   public void onLoad() {
      super.onLoad();
      this.componentManager.resolvePersistedComponents();
      this.thermalManager.limitHeat();
      this.reactorTickHandler.updateSubscription();
   }

   private void onComponentIDsUpdated(List<String> oldValue, List<String> newValue) {
      this.componentManager.resolvePersistedComponents();
   }

   public void onStructureFormed() {
      super.onStructureFormed();
      this.multiBlockCount = this.getMultiblockState().getCache() != null ? this.getMultiblockState().getCache().size() : 0;
      this.componentManager.onStructureFormed();
      this.thermalManager.onStructureFormed();
      this.fuelManager.onStructureFormed();
      this.pressureManager.onStructureFormed();
      this.reactorTickHandler.updateSubscription();
      this.markDirty();
   }

   public void onStructureInvalid() {
      super.onStructureInvalid();
      this.componentManager.onStructureInvalid();
      this.thermalManager.onStructureInvalid();
      this.fuelManager.onStructureInvalid();
      this.pressureManager.onStructureInvalid();
      if (this.runningForHud) {
         this.runningForHud = false;
      }

      this.reactorTickHandler.updateSubscription();
      this.markDirty();
   }

   protected void reactorTick() {
      if (this.getLevel() != null && !this.getLevel().isClientSide && this.isFormed()) {
         boolean running = this.shouldRunReactor();
         if (this.runningForHud != running) {
            this.runningForHud = running;
            this.markDirty();
            this.getHolder().self().setChanged();
         }

         boolean scramFound = this.checkHardwareScram();
         if (this.isScrammedClientCache != scramFound) {
            this.isScrammedClientCache = scramFound;
            this.markDirty();
            this.getHolder().self().setChanged();
         }

         this.fuelManager.recalcRuntimeParallels();
         this.thermalManager.tickThermalLogic(running);
//         this.pressureManager.tick(  // перенесен в реализации рбмк и ввэр
//                 running,
//                 this.lastHeatGainedPerTick,
//                 this.lastHeatRemovedPerTick > 0 ? (long)this.lastHeatRemovedPerTick : 0L,
//                 0L // coolantInjected = 0 для базового случая; см. ниже
//         );
         this.tickPeripheralHatches();
         this.markDirty();
      }
   }

   protected boolean shouldRunReactor() {
      // Универсальные инварианты — для ВСЕХ реакторов
      if (!this.isFormed()
              || !this.getRecipeLogic().isWorkingEnabled()
              || this.componentManager.getActiveFuelRods().isEmpty()
              || this.isScramActive()) {
         return false;
      }

      // Тепловые (РБМК/ВВЭР) не зависят от GTRecipe - им важен только расход топлива
      if (this.isThermalReactor()) {
         return this.fuelManager.hasFuelAvailableForNextTick();
      }

      // Электрические — требуют активного рецепта
      if (!this.getRecipeLogic().isWorking()) {
         return false;
      }

      return (!PhoenixFissionConfigs.INSTANCE.fission.coolingRequiresCoolant
              || this.componentManager.getActiveCoolers().isEmpty()
              || this.thermalManager.canConsumeCoolantForThisTick())
              && this.fuelManager.hasFuelAvailableForNextTick();
   }

   public boolean isScramActive() {
      return this.isScrammedClientCache;
   }

   private boolean checkHardwareScram() {
      for (IMultiPart part : this.getParts()) {
         if (part instanceof FissionScramHatchPart basic && basic.isScrammed()) {
            return true;
         }

         if (part instanceof AdvancedFissionScramHatchPart adv && adv.isScrammed()) {
            return true;
         }
      }

      return false;
   }

   private void tickPeripheralHatches() {
      for (IMultiPart part : this.getParts()) {
         if (part instanceof SensorHatchPartMachine sensor) {
            sensor.updateSignal();
         }

         if (part instanceof AdvancedFissionScramHatchPart advanced) {
            advanced.tick();
         }
      }
   }

   public boolean executeFluidIO(FluidStack stack, IO type, boolean simulate) {
      return FissionIOHelper.executeFluidIO(this, stack, type, simulate);
   }

   public void executeItemIO(ItemStack stack, IO type) {
      this.executeItemIO(stack, type, false);
   }

   public boolean executeItemIO(ItemStack stack, IO type, boolean simulate) {
      return FissionIOHelper.executeItemIO(this, stack, type, simulate);
   }

   public static ModifierFunction recipeModifier(MetaMachine machine, GTRecipe recipe) {
      return machine instanceof FissionWorkableElectricMultiblockMachine m && m.isFormed()
         ? FissionFuelManager.buildRecipeModifier(m)
         : ModifierFunction.IDENTITY;
   }

   @OnlyIn(Dist.CLIENT)
   public void attachSideTabs(TabsWidget tabs) {
      super.attachSideTabs(tabs);
      tabs.attachSubTab(new FissionMathPage(this));
      tabs.attachSubTab(new FissionGraphsPage(this));
   }

   public ModularUI createUI(@NotNull Player player) {
      if (this.getLevel() != null && !this.getLevel().isClientSide) {
         this.getLevel().sendBlockUpdated(this.getPos(), this.getBlockState(), this.getBlockState(), 3);
      }

      return new ModularUI(264, 256, this, player).widget(new FissionReactorFancyUIWidget(this, 264, 256));
   }

   public Widget createUIWidget() {
      return new WidgetGroup(0, 0, 224, 196);
   }

   public void addDisplayText(@NotNull List<Component> textList) {
      super.addDisplayText(textList);
      if (!this.isFormed()) {
         textList.add(Component.translatable("phoenix_fission.not_formed").withStyle(s -> s.withColor(16729156)));
      } else if (this.isThermalReactor()) {
         textList.add(Component.literal(String.format(
                 "Давление контура: %.2f / %.2f МПа%s",
                 this.pressureManager.getPressureMPa(),
                 this.pressureManager.getNominalMPa(),
                 this.pressureManager.isRuptured() ? " §c[РАЗРЫВ]" : ""
         )));
      } else {
         this.thermalManager.addDisplayText(textList);
         this.fuelManager.addDisplayText(textList);
         this.componentManager.addDisplayText(textList);
         this.pressureManager.addDisplayText(textList);
      }
   }

   public FissionComponentManager getComponentManager() {
      return this.componentManager;
   }

   public FissionThermalManager getThermalManager() {
      return this.thermalManager;
   }

   public FissionFuelManager getFuelManager() {
      return this.fuelManager;
   }

   public void setHeat(double heat) {
      this.heat = heat;
   }

   public double getHeat() {
      return this.heat;
   }

   public void setReactivityFactor(double reactivityFactor) {
      this.reactivityFactor = reactivityFactor;
   }

   public double getReactivityFactor() {
      return this.reactivityFactor;
   }

   public List<String> getPersistedCoolerIDs() {
      return this.persistedCoolerIDs;
   }

   public List<String> getPersistedModeratorIDs() {
      return this.persistedModeratorIDs;
   }

   public List<String> getPersistedFuelRodIDs() {
      return this.persistedFuelRodIDs;
   }

   public List<String> getPersistedBlanketIDs() {
      return this.persistedBlanketIDs;
   }

   public List<String> getPersistedStabilityIDs() {
      return this.persistedStabilityIDs;
   }

   public List<String> getPersistedSensorIDs() {
      return this.persistedSensorIDs;
   }

   /**
    * Тепловой ли это реактор (выдаёт пар, а не EU).
    * По умолчанию false. Переопределяется в RBMK/VVER.
    */
   public boolean isThermalReactor() {
      return false;
   }

   /**
    * Эффективная реактивность для расчёта тепла и расхода топлива.
    * Базовая реализация возвращает поле reactivityFactor.
    * Переопределяется в РБМК для учёта стержней и парового коэффициента.
    */
   public double getEffectiveReactivityFactor() {
      return this.reactivityFactor;
   }

   /**
    * Текущая тепловая мощность как доля от максимально безопасной (0.0..1.5+).
    */
   public double getHeatRatio() {
      return this.getHeat() / Math.max(1.0, this.getMaxSafeHeatHU());
   }

   public boolean isRunningForHud() {
      return this.runningForHud;
   }
}

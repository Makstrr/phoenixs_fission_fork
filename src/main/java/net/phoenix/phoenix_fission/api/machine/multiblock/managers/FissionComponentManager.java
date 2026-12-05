package net.phoenix.phoenix_fission.api.machine.multiblock.managers;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.phoenix.phoenix_fission.api.PhoenixAPI;
import net.phoenix.phoenix_fission.api.block.iface.IFissionBlanketType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionCoolerType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionFuelRodType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionModeratorType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionSensorHatchType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionStabilityHatchType;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import org.jetbrains.annotations.Nullable;

public class FissionComponentManager {
   private final FissionWorkableElectricMultiblockMachine machine;
   protected final List<IFissionCoolerType> activeCoolers = new ArrayList<>();
   protected final List<IFissionModeratorType> activeModerators = new ArrayList<>();
   protected final List<IFissionFuelRodType> activeFuelRods = new ArrayList<>();
   protected final List<IFissionBlanketType> activeBlankets = new ArrayList<>();
   protected final List<IFissionStabilityHatchType> activeStabilityHatches = new ArrayList<>();
   protected final List<IFissionSensorHatchType> activeSensorHatches = new ArrayList<>();
   @Nullable
   protected IFissionCoolerType primaryCoolerType = null;
   @Nullable
   protected IFissionModeratorType primaryModeratorType = null;
   @Nullable
   protected IFissionFuelRodType primaryFuelRodType = null;

   public FissionComponentManager(FissionWorkableElectricMultiblockMachine machine) {
      this.machine = machine;
   }

   public void onStructureFormed() {
      this.activeCoolers.addAll(this.getListFromContext("CoolerTypes"));
      this.activeModerators.addAll(this.getListFromContext("ModeratorTypes"));
      this.activeFuelRods.addAll(this.getListFromContext("FuelRodTypes"));
      this.activeBlankets.addAll(this.getListFromContext("BlanketTypes"));
      this.activeStabilityHatches.addAll(this.getListFromContext("StabilityTypes"));
      this.activeSensorHatches.addAll(this.getListFromContext("SensorTypes"));
      this.machine.getPersistedCoolerIDs().clear();
      this.machine.getPersistedCoolerIDs().addAll(this.activeCoolers.stream().map(IFissionCoolerType::getName).toList());
      this.machine.getPersistedModeratorIDs().clear();
      this.machine.getPersistedModeratorIDs().addAll(this.activeModerators.stream().map(IFissionModeratorType::getName).toList());
      this.machine.getPersistedFuelRodIDs().clear();
      this.machine.getPersistedFuelRodIDs().addAll(this.activeFuelRods.stream().map(IFissionFuelRodType::getName).toList());
      this.machine.getPersistedBlanketIDs().clear();
      this.machine.getPersistedBlanketIDs().addAll(this.activeBlankets.stream().map(IFissionBlanketType::getName).toList());
      this.machine.getPersistedStabilityIDs().clear();
      this.machine.getPersistedStabilityIDs().addAll(this.activeStabilityHatches.stream().map(IFissionStabilityHatchType::getName).toList());
      this.machine.getPersistedSensorIDs().clear();
      this.machine.getPersistedSensorIDs().addAll(this.activeSensorHatches.stream().map(IFissionSensorHatchType::getName).toList());
      this.recalcPrimaries();
   }

   public void onStructureInvalid() {
      this.activeCoolers.clear();
      this.activeModerators.clear();
      this.activeFuelRods.clear();
      this.activeBlankets.clear();
      this.activeStabilityHatches.clear();
      this.activeSensorHatches.clear();
      this.machine.getPersistedCoolerIDs().clear();
      this.machine.getPersistedModeratorIDs().clear();
      this.machine.getPersistedFuelRodIDs().clear();
      this.machine.getPersistedBlanketIDs().clear();
      this.machine.getPersistedStabilityIDs().clear();
      this.machine.getPersistedSensorIDs().clear();
      this.primaryCoolerType = null;
      this.primaryModeratorType = null;
      this.primaryFuelRodType = null;
   }

   public void resolvePersistedComponents() {
      this.activeCoolers.clear();
      this.activeModerators.clear();
      this.activeFuelRods.clear();
      this.activeBlankets.clear();
      this.activeStabilityHatches.clear();
      this.activeSensorHatches.clear();
      this.primaryCoolerType = null;
      this.primaryModeratorType = null;
      this.primaryFuelRodType = null;

      for (String id : this.machine.getPersistedCoolerIDs()) {
         PhoenixAPI.FISSION_COOLERS.keySet().stream().filter(t -> t.getName().equals(id)).findFirst().ifPresent(this.activeCoolers::add);
      }

      for (String id : this.machine.getPersistedModeratorIDs()) {
         PhoenixAPI.FISSION_MODERATORS.keySet().stream().filter(t -> t.getName().equals(id)).findFirst().ifPresent(this.activeModerators::add);
      }

      for (String id : this.machine.getPersistedFuelRodIDs()) {
         PhoenixAPI.FISSION_FUEL_RODS.keySet().stream().filter(t -> t.getName().equals(id)).findFirst().ifPresent(this.activeFuelRods::add);
      }

      for (String id : this.machine.getPersistedBlanketIDs()) {
         PhoenixAPI.FISSION_BLANKETS.keySet().stream().filter(t -> t.getName().equals(id)).findFirst().ifPresent(this.activeBlankets::add);
      }

      for (String id : this.machine.getPersistedStabilityIDs()) {
         PhoenixAPI.FISSION_STABILITY_HATCHES.keySet().stream().filter(t -> t.getName().equals(id)).findFirst().ifPresent(this.activeStabilityHatches::add);
      }

      for (String id : this.machine.getPersistedSensorIDs()) {
         PhoenixAPI.FISSION_SENSOR_HATCHES.keySet().stream().filter(t -> t.getName().equals(id)).findFirst().ifPresent(this.activeSensorHatches::add);
      }

      this.recalcPrimaries();
   }

   private void recalcPrimaries() {
      this.primaryCoolerType = this.calcPrimary(this.activeCoolers);
      this.primaryModeratorType = this.calcPrimary(this.activeModerators);
      this.primaryFuelRodType = this.calcPrimary(this.activeFuelRods);
   }

   @Nullable
   private <T extends StringRepresentable> T calcPrimary(List<T> list) {
      return list.isEmpty()
         ? null
         : list.stream()
            .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
            .entrySet()
            .stream()
            .max(Comparator.comparingLong(Entry::getValue))
            .map(Entry::getKey)
            .orElse(null);
   }

   private <T> List<T> getListFromContext(String key) {
      @SuppressWarnings("unchecked")
      List<T> list = this.machine.getMultiblockState().getMatchContext().get(key) instanceof List<?> l ? (List<T>) l : new ArrayList<>();
      return list;
   }

   public void addDisplayText(List<Component> textList) {
      this.addBreakdown(textList, this.activeFuelRods, "Fuel Rods");
      this.addBreakdown(textList, this.activeModerators, "Moderators");
      this.addBreakdown(textList, this.activeCoolers, "Coolers");
   }

   private <T extends StringRepresentable> void addBreakdown(List<Component> textList, List<T> components, String header) {
      textList.add(Component.literal(header + " (" + components.size() + "):").withStyle(ChatFormatting.AQUA));
      if (components.isEmpty()) {
         textList.add(Component.literal("  None").withStyle(ChatFormatting.DARK_GRAY));
      } else {
         components.stream()
            .collect(Collectors.groupingBy(StringRepresentable::getSerializedName, LinkedHashMap::new, Collectors.counting()))
            .forEach(
               (name, count) -> textList.add(
                  Component.literal("  ")
                     .append(Component.translatable("phoenix_fission." + name).withStyle(ChatFormatting.YELLOW))
                     .append(Component.literal(" x" + count).withStyle(ChatFormatting.GRAY))
               )
            );
      }
   }

   public List<IFissionCoolerType> getActiveCoolers() {
      return this.activeCoolers;
   }

   public List<IFissionModeratorType> getActiveModerators() {
      return this.activeModerators;
   }

   public List<IFissionFuelRodType> getActiveFuelRods() {
      return this.activeFuelRods;
   }

   public List<IFissionBlanketType> getActiveBlankets() {
      return this.activeBlankets;
   }

   public List<IFissionStabilityHatchType> getActiveStabilityHatches() {
      return this.activeStabilityHatches;
   }

   public List<IFissionSensorHatchType> getActiveSensorHatches() {
      return this.activeSensorHatches;
   }

   @Nullable
   public IFissionCoolerType getPrimaryCoolerType() {
      return this.primaryCoolerType;
   }

   @Nullable
   public IFissionModeratorType getPrimaryModeratorType() {
      return this.primaryModeratorType;
   }

   @Nullable
   public IFissionFuelRodType getPrimaryFuelRodType() {
      return this.primaryFuelRodType;
   }
}

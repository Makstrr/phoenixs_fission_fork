package net.phoenix.phoenix_fission.integration.jade.provider;

import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.registries.ForgeRegistries;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.api.block.iface.IFissionBlanketType;
import net.phoenix.phoenix_fission.api.machine.multiblock.BreederWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.MoltenSaltReactorMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.RBMKReactorMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.SpentFuelPoolMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.SteamDrumSeparatorMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.VVERReactorMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.managers.FissionPressureManager;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public class FissionMachineProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
   public static final ResourceLocation UID = PhoenixFission.id("fission_machine_info");

   @Override
   public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
      if (!config.get(UID)) return;
      if (!(accessor.getBlockEntity() instanceof MetaMachineBlockEntity metaBE)) return;

      CompoundTag data = accessor.getServerData();
      if (data.isEmpty()) return;

      String machineType = data.getString("pf_machine_type");
      switch (machineType) {
         case "drum_separator" -> this.appendDrumSeparatorTooltip(tooltip, data);
         case "spent_fuel_pool" -> this.appendSpentFuelPoolTooltip(tooltip, data);
         case "reactor" -> this.appendReactorTooltip(tooltip, data);
      }
   }

   private void appendDrumSeparatorTooltip(ITooltip tooltip, CompoundTag data) {
      int processed = data.getInt("pf_drum_processed");
      int maxThroughput = data.getInt("pf_drum_max");
      double fraction = data.getDouble("pf_drum_fraction");
      int steamOut = (int) (processed * fraction);
      int waterOut = processed - steamOut;

      tooltip.add(Component.literal(String.format("Поток смеси: %d / %d mB/t", processed, maxThroughput))
              .withStyle(ChatFormatting.GOLD));
      tooltip.add(Component.literal(String.format("Выход: %d mB/t пара | %d mB/t воды", steamOut, waterOut))
              .withStyle(ChatFormatting.AQUA));
   }

   private void appendSpentFuelPoolTooltip(ITooltip tooltip, CompoundTag data) {
      int count = data.getInt("pf_pool_count");
      int capacity = data.getInt("pf_pool_capacity");
      double avgRemaining = data.getDouble("pf_pool_decay_rem");
      double heat = data.getDouble("pf_pool_heat");
      double maxHeat = data.getDouble("pf_pool_max_heat");
      boolean waterOk = data.getBoolean("pf_pool_water");
      boolean overheated = data.getBoolean("pf_pool_overheated");

      tooltip.add(Component.literal(String.format("Сборок ОЯТ: %d / %d (остаток распада: %.1f%%)",
              count, capacity, avgRemaining * 100.0)).withStyle(ChatFormatting.AQUA));

      int heatColor = (heat / Math.max(1.0, maxHeat)) > 0.8 ? 0xFF5555 : 0x55FF55;
      tooltip.add(Component.literal(String.format("Тепло бассейна: %.0f / %.0f HU", heat, maxHeat))
              .withStyle(s -> s.withColor(heatColor)));

      if (!waterOk) {
         tooltip.add(Component.literal("НЕТ ВОДЫ — охлаждение остановлено!").withStyle(ChatFormatting.RED));
      } else {
         tooltip.add(Component.literal("Охлаждение водой: активно").withStyle(ChatFormatting.GREEN));
      }

      if (overheated) {
         tooltip.add(Component.literal("⚠ ПЕРЕГРЕВ БАССЕЙНА!").withStyle(ChatFormatting.DARK_RED));
      }
   }

   private void appendReactorTooltip(ITooltip tooltip, CompoundTag data) {
      boolean isMSR = data.getBoolean("pf_is_msr");
      boolean isThermal = data.getBoolean("pf_is_thermal");
      boolean isRBMK = data.getBoolean("pf_is_rbmk");
      boolean isVVER = data.getBoolean("pf_is_vver");

      double heat = data.getDouble("pf_heat");
      double netHeat = data.getDouble("pf_net_heat");
      int meltdownSeconds = data.getInt("pf_meltdown_seconds");

      if (meltdownSeconds > 0) {
         tooltip.add(
                 Component.translatable("jade.phoenix_fission.fission_meltdown_timer", meltdownSeconds)
                         .withStyle(s -> s.withColor(0xFFAA00))
         );
         tooltip.add(Component.translatable("jade.phoenix_fission.heat", (long) heat));
      } else {
         tooltip.add(Component.translatable("jade.phoenix_fission.fission_safe").withStyle(s -> s.withColor(0x33FF33)));
      }

      if (!isRBMK && !data.getBoolean("pf_has_coolant")) {
         tooltip.add(Component.translatable("jade.phoenix_fission.fission_no_coolant").withStyle(s -> s.withColor(0xFF3333)));
      }

      if (netHeat > 1.0E-4) {
         tooltip.add(Component.translatable("jade.phoenix_fission.fission_heating").withStyle(s -> s.withColor(0xFF5555)));
      }

      if (isThermal) {
         double pressure = data.getDouble("pf_pressure");
         double nominal = data.getDouble("pf_pressure_nominal");
         boolean ruptured = data.getBoolean("pf_pressure_ruptured");

         if (ruptured) {
            tooltip.add(Component.literal("!!! РАЗРЫВ КОНТУРА ДАВЛЕНИЯ !!!").withStyle(ChatFormatting.DARK_RED));
         } else {
            tooltip.add(Component.literal(String.format(Locale.ROOT, "Давление: %.2f / %.2f МПа", pressure, nominal))
                    .withStyle(ChatFormatting.AQUA));
         }

         if (isRBMK) {
            double rods = data.getDouble("pf_rbmk_rods");
            long steamMb = data.getLong("pf_rbmk_steam_mb");
            double voidCoeff = data.getDouble("pf_rbmk_void");
            tooltip.add(Component.literal(String.format(Locale.ROOT, "Стержни: %.0f%% | Паровой коэф.: +%.2f", rods * 100.0, voidCoeff))
                    .withStyle(ChatFormatting.YELLOW));
            tooltip.add(Component.literal("Пароводяная смесь: " + steamMb + " mB/t").withStyle(ChatFormatting.GOLD));

            if (data.getBoolean("pf_rbmk_az5")) {
               tooltip.add(Component.literal("АЗ-5 СРАБОТАЛА").withStyle(ChatFormatting.RED));
            }
            if (data.getBoolean("pf_rbmk_prompt_risk")) {
               tooltip.add(Component.literal("⚠ РИСК ПРОМПТ-КРИТИЧНОСТИ").withStyle(ChatFormatting.DARK_RED));
            }
         } else if (isVVER) {
            long steamMb = data.getLong("pf_vver_steam_mb");
            double voidCoeff = data.getDouble("pf_vver_void");
            tooltip.add(Component.literal(String.format(Locale.ROOT, "Паровой коэф.: %.2f (устойчив)", voidCoeff))
                    .withStyle(ChatFormatting.GREEN));
            tooltip.add(Component.literal("Выход пара: " + steamMb + " mB/t").withStyle(ChatFormatting.GOLD));
         }
      } else {
         int parallels = data.getInt("pf_parallels");
         long eut = data.getLong("pf_eut");
         tooltip.add(Component.literal("Parallels: " + parallels));
         if (PhoenixFissionConfigs.INSTANCE.fission.enableDirectEUOutput) {
            tooltip.add(Component.literal("EU/t: " + eut));
         }
      }

      if (isMSR) {
         double xenon = data.getDouble("pf_xenon_level");
         long eut = data.getLong("pf_eut");
         String formattedXenon = String.format(Locale.ROOT, "%.1f", xenon * 100.0) + "%";
         int xenonColor = xenon < 0.05 ? 0x33FF33 : (xenon > 0.35 ? 0xFF3333 : 0xAA00AA);
         if (xenon < 0.05 && eut > 0L) {
            tooltip.add(Component.translatable("phoenix_fission.msr.xenon_clean").withStyle(s -> s.withColor(0x33FF33)));
         } else {
            tooltip.add(
                    Component.translatable("phoenix_fission.msr.xenon_poisoning", formattedXenon)
                            .withStyle(s -> s.withColor(xenonColor))
            );
         }

         if (data.getBoolean("pf_catalyst_active")) {
            tooltip.add(Component.translatable("phoenix_fission.msr.catalyst_fluorine").withStyle(s -> s.withColor(0x55FFFF)));
         }
      } else {
         int rods = data.getInt("pf_rods");
         int coolers = data.getInt("pf_coolers");
         int mods = data.getInt("pf_mods");
         tooltip.add(Component.literal("Rods: " + rods + "  Mods: " + mods + "  Coolers: " + coolers));
      }

      if (!isRBMK) {
         int coolingPower = data.getInt("pf_cooling_power");
         tooltip.add(Component.literal("Max Cool @ Cap: " + coolingPower + " HU/t").withStyle(s -> s.withColor(0x55FFFF)));
      }

      if (!isMSR && data.getBoolean("pf_is_breeder") && data.getInt("pf_blankets") > 0 && data.contains("pf_blanket_input")) {
         String inKey = data.getString("pf_blanket_input");
         Component inName = resolveKeyToDisplayName(inKey);
         tooltip.add(Component.translatable("jade.phoenix_fission.blanket_input", inName).withStyle(s -> s.withColor(0xAAAAFF)));
         if (data.contains("pf_blanket_output")) {
            String outKey = data.getString("pf_blanket_output");
            if (!outKey.isEmpty()) {
               Component outName = resolveKeyToDisplayName(outKey);
               tooltip.add(Component.translatable("jade.phoenix_fission.blanket_output", outName).withStyle(s -> s.withColor(0xFFBBFF)));
            }
         }
         if (data.contains("pf_blanket_outputs", 9)) {
            ListTag list = data.getList("pf_blanket_outputs", 8);
            if (!list.isEmpty()) {
               tooltip.add(Component.translatable("phoenix_fission.blanket.potential_outputs").withStyle(s -> s.withColor(0xFFDD88)));
               int shown = 0;
               for (int i = 0; i < list.size() && shown++ < 5; i++) {
                  String entry = list.getString(i);
                  String[] parts = entry.split("\\|");
                  String key = parts.length > 0 ? parts[0] : entry;
                  String w = parts.length > 1 ? parts[1] : "?";
                  String inst = parts.length > 2 ? parts[2] : "?";
                  Component outName = resolveKeyToDisplayName(key);
                  tooltip.add(
                          Component.literal("- ")
                                  .append(outName)
                                  .append(Component.literal("  w=" + w + "  inst=" + inst).withStyle(s -> s.withColor(0x888888)))
                                  .withStyle(s -> s.withColor(0xCCCCCC))
                  );
               }
            }
         }
         if (data.contains("pf_blanket_amount")) {
            int amt = data.getInt("pf_blanket_amount");
            tooltip.add(Component.translatable("jade.phoenix_fission.blanket_amount", amt).withStyle(s -> s.withColor(0xBBBBBB)));
         }
      }
   }
   @Override
   public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
      if (!(accessor.getBlockEntity() instanceof MetaMachineBlockEntity metaBE)) return;
      MetaMachine metaMachine = metaBE.getMetaMachine();
      if (metaMachine instanceof SteamDrumSeparatorMachine drum) {
         tag.putString("pf_machine_type", "drum_separator");
         tag.putInt("pf_drum_processed", drum.processedLastTick);
         tag.putInt("pf_drum_max", SteamDrumSeparatorMachine.MAX_THROUGHPUT_PER_TICK);
         tag.putDouble("pf_drum_fraction", SteamDrumSeparatorMachine.STEAM_FRACTION);
         return;
      }
      if (metaMachine instanceof SpentFuelPoolMachine pool) {
         tag.putString("pf_machine_type", "spent_fuel_pool");
         tag.putInt("pf_pool_count", pool.getAssemblyCount());
         tag.putInt("pf_pool_capacity", pool.getCapacity());
         tag.putDouble("pf_pool_decay_rem", pool.getAverageRemainingFraction());
         tag.putDouble("pf_pool_heat", pool.poolHeatHU);
         tag.putDouble("pf_pool_max_heat", pool.poolMaxHeatHU);
         tag.putBoolean("pf_pool_water", pool.isWaterActive());
         tag.putBoolean("pf_pool_overheated", pool.isOverheated());
         return;
      }
      if (metaMachine instanceof FissionWorkableElectricMultiblockMachine machine) {
         tag.putString("pf_machine_type", "reactor");
         boolean isMSR = machine instanceof MoltenSaltReactorMultiblockMachine;
         boolean isRBMK = machine instanceof RBMKReactorMachine;
         boolean isVVER = machine instanceof VVERReactorMachine;
         tag.putBoolean("pf_is_msr", isMSR);
         tag.putBoolean("pf_is_thermal", machine.isThermalReactor());
         tag.putBoolean("pf_is_rbmk", isRBMK);
         tag.putBoolean("pf_is_vver", isVVER);
         tag.putInt("pf_coolers", machine.getComponentManager().getActiveCoolers().size());
         tag.putDouble("pf_heat", machine.getHeat());
         tag.putDouble("pf_net_heat", machine.lastHeatGainedPerTick - machine.lastHeatRemovedPerTick);
         tag.putBoolean("pf_has_coolant", machine.lastHasCoolant);
         tag.putBoolean("pf_running", machine.getRecipeLogic().isWorking());
         tag.putInt("pf_parallels", machine.lastParallels);
         tag.putLong("pf_eut", machine.lastGeneratedEUt);
         tag.putInt("pf_cooling_power", machine.lastProvidedCooling);
         int secondsRemaining = machine.meltdownTimerTicks > 0 ? (int) Math.ceil(machine.meltdownTimerTicks / 20.0) : 0;
         tag.putInt("pf_meltdown_seconds", secondsRemaining);
         if (machine.isThermalReactor()) {
            FissionPressureManager pm = machine.getPressureManager();
            tag.putDouble("pf_pressure", pm.getPressureMPa());
            tag.putDouble("pf_pressure_nominal", pm.getNominalMPa());
            tag.putBoolean("pf_pressure_ruptured", pm.isRuptured());
         }
         if (isRBMK) {
            RBMKReactorMachine rbmk = (RBMKReactorMachine) machine;
            tag.putDouble("pf_rbmk_rods", rbmk.getRodInsertion());
            tag.putLong("pf_rbmk_steam_mb", rbmk.getLastSteamOutputMb());
            tag.putDouble("pf_rbmk_void", rbmk.getVoidCoefficient());
            tag.putBoolean("pf_rbmk_az5", rbmk.isAz5Triggered());
            tag.putBoolean("pf_rbmk_prompt_risk", rbmk.isPromptCriticalityRisk());
         } else if (isVVER) {
            VVERReactorMachine vver = (VVERReactorMachine) machine;
            tag.putLong("pf_vver_steam_mb", vver.lastSteamOutputMb);
            tag.putDouble("pf_vver_void", vver.voidCoefficient);
         }
         if (isMSR) {
            MoltenSaltReactorMultiblockMachine msrMachine = (MoltenSaltReactorMultiblockMachine) machine;
            try {
               Field xenonField = MoltenSaltReactorMultiblockMachine.class.getDeclaredField("xenonPoisonLevel");
               xenonField.setAccessible(true);
               tag.putDouble("pf_xenon_level", xenonField.getDouble(msrMachine));
               Field catalystField = MoltenSaltReactorMultiblockMachine.class.getDeclaredField("lastCatalystActive");
               catalystField.setAccessible(true);
               tag.putBoolean("pf_catalyst_active", catalystField.getBoolean(msrMachine));
            } catch (Throwable ignored) {
               tag.putDouble("pf_xenon_level", 0.0);
               tag.putBoolean("pf_catalyst_active", false);
            }
            tag.putInt("pf_rods", 0);
            tag.putInt("pf_mods", 0);
            tag.putInt("pf_blankets", 0);
         } else {
            tag.putInt("pf_rods", machine.getComponentManager().getActiveFuelRods().size());
            tag.putInt("pf_mods", machine.getComponentManager().getActiveModerators().size());
            tag.putInt("pf_blankets", machine.getComponentManager().getActiveBlankets().size());
            boolean breeder = machine instanceof BreederWorkableElectricMultiblockMachine;
            tag.putBoolean("pf_is_breeder", breeder);
            if (breeder) {
               BreederWorkableElectricMultiblockMachine b = (BreederWorkableElectricMultiblockMachine) machine;
               List activeBlankets = b.getComponentManager().getActiveBlankets();
               boolean hasBlankets = activeBlankets != null && !activeBlankets.isEmpty() && b.getPrimaryBlanket() != null;
               if (hasBlankets) {
                  IFissionBlanketType primary = b.getPrimaryBlanket();
                  tag.putInt("pf_blankets", activeBlankets.size());
                  tag.putString("pf_blanket_input", primary.getInputKey());
                  tag.putInt("pf_blanket_amount", Math.max(0, primary.getAmountPerCycle()));
                  String primaryOut = "";
                  if (primary.getOutputs() != null && !primary.getOutputs().isEmpty() && primary.getOutputs().get(0) != null) {
                     primaryOut = primary.getOutputs().get(0).key();
                  }
                  tag.putString("pf_blanket_output", primaryOut);
                  ListTag outs = new ListTag();
                  if (primary.getOutputs() != null) {
                     for (IFissionBlanketType.BlanketOutput o : primary.getOutputs()) {
                        if (o != null) {
                           outs.add(StringTag.valueOf(o.key() + "|" + o.weight() + "|" + o.instability()));
                        }
                     }
                  }
                  tag.put("pf_blanket_outputs", outs);
               } else {
                  this.clearBreederNBT(tag);
               }
            } else {
               this.clearBreederNBT(tag);
            }
         }
      }
   }
   private void clearBreederNBT(CompoundTag tag) {
      tag.remove("pf_blanket_input");
      tag.remove("pf_blanket_output");
      tag.remove("pf_blanket_outputs");
      tag.remove("pf_blanket_amount");
      tag.putInt("pf_blankets", 0);
   }
   private static Component resolveKeyToDisplayName(String key) {
      if (key != null && !key.isEmpty() && !"none".equalsIgnoreCase(key)) {
         Material mat = GTMaterials.get(key);
         if (mat != GTMaterials.NULL) {
            String transKey = mat.getDefaultTranslation();
            return transKey != null && !transKey.isEmpty() ? Component.translatable(transKey) : Component.literal(key);
         }
         ResourceLocation rl = ResourceLocation.tryParse(key);
         if (rl != null) {
            Item item = ForgeRegistries.ITEMS.getValue(rl);
            if (item != null && item != Items.AIR) {
               return new ItemStack(item, 1).getHoverName();
            }
            Fluid fluid = ForgeRegistries.FLUIDS.getValue(rl);
            if (fluid != null && fluid != Fluids.EMPTY) {
               return Component.translatable(fluid.getFluidType().getDescriptionId());
            }
         }
         return Component.literal(key);
      } else {
         return Component.literal("None");
      }
   }
   @Override
   public ResourceLocation getUid() {
      return UID;
   }
}
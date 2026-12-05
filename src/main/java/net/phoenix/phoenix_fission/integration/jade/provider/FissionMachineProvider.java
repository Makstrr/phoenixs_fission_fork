package net.phoenix.phoenix_fission.integration.jade.provider;

import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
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
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public class FissionMachineProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
   public static final ResourceLocation UID = PhoenixFission.id("fission_machine_info");
   private static final String NBT_HEAT = "pf_heat";
   private static final String NBT_NET_HEAT = "pf_net_heat";
   private static final String NBT_MELTDOWN_SECONDS = "pf_meltdown_seconds";
   private static final String NBT_HAS_COOLANT = "pf_has_coolant";
   private static final String NBT_IS_BREEDER = "pf_is_breeder";
   private static final String NBT_IS_MSR = "pf_is_msr";
   private static final String NBT_XENON_LEVEL = "pf_xenon_level";
   private static final String NBT_CATALYST_ACTIVE = "pf_catalyst_active";
   private static final String NBT_RUNNING = "pf_running";
   private static final String NBT_PARALLELS = "pf_parallels";
   private static final String NBT_EUT = "pf_eut";
   private static final String NBT_RODS = "pf_rods";
   private static final String NBT_COOLERS = "pf_coolers";
   private static final String NBT_MODS = "pf_mods";
   private static final String NBT_BLANKETS = "pf_blankets";
   private static final String NBT_COOLING_POWER = "pf_cooling_power";
   private static final String NBT_BLANKET_INPUT = "pf_blanket_input";
   private static final String NBT_BLANKET_OUTPUT = "pf_blanket_output";
   private static final String NBT_BLANKET_OUTPUTS = "pf_blanket_outputs";
   private static final String NBT_BLANKET_AMOUNT = "pf_blanket_amount";

   public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
      if (config.get(UID)) {
         if (accessor.getBlockEntity() instanceof MetaMachineBlockEntity metaBE && metaBE.getMetaMachine() instanceof FissionWorkableElectricMultiblockMachine) {
            CompoundTag data = accessor.getServerData();
            if (!data.isEmpty()) {
               boolean isMSR = data.getBoolean("pf_is_msr");
               double heat = data.getDouble("pf_heat");
               double netHeat = data.getDouble("pf_net_heat");
               int meltdownSeconds = data.getInt("pf_meltdown_seconds");
               if (meltdownSeconds > 0) {
                  tooltip.add(
                     Component.translatable("jade.phoenix_fission.fission_meltdown_timer", new Object[]{meltdownSeconds}).withStyle(s -> s.withColor(16755200))
                  );
                  tooltip.add(Component.translatable("jade.phoenix_fission.heat", new Object[]{(long)heat}));
               } else {
                  tooltip.add(Component.translatable("jade.phoenix_fission.fission_safe").withStyle(s -> s.withColor(3407667)));
               }

               if (!data.getBoolean("pf_has_coolant")) {
                  tooltip.add(Component.translatable("jade.phoenix_fission.fission_no_coolant").withStyle(s -> s.withColor(16724787)));
               }

               if (netHeat > 1.0E-4) {
                  tooltip.add(Component.translatable("jade.phoenix_fission.fission_heating").withStyle(s -> s.withColor(16733525)));
               }

               int parallels = data.getInt("pf_parallels");
               long eut = data.getLong("pf_eut");
               tooltip.add(Component.literal("Parallels: " + parallels));
               if (PhoenixFissionConfigs.INSTANCE.fission.enableDirectEUOutput) {
                  tooltip.add(Component.literal("EU/t: " + eut));
               }

               if (isMSR) {
                  double xenon = data.getDouble("pf_xenon_level");
                  String formattedXenon = String.format(Locale.ROOT, "%.1f", xenon * 100.0) + "%";
                  int xenonColor = xenon < 0.05 ? 3407667 : (xenon > 0.35 ? 16724787 : 11141290);
                  if (xenon < 0.05 && eut > 0L) {
                     tooltip.add(Component.translatable("phoenix_fission.msr.xenon_clean").withStyle(s -> s.withColor(3407667)));
                  } else {
                     tooltip.add(
                        Component.translatable("phoenix_fission.msr.xenon_poisoning", new Object[]{formattedXenon}).withStyle(s -> s.withColor(xenonColor))
                     );
                  }

                  if (data.getBoolean("pf_catalyst_active")) {
                     tooltip.add(Component.translatable("phoenix_fission.msr.catalyst_fluorine").withStyle(s -> s.withColor(5636095)));
                  }
               } else {
                  int rods = data.getInt("pf_rods");
                  int coolers = data.getInt("pf_coolers");
                  int mods = data.getInt("pf_mods");
                  tooltip.add(Component.literal("Rods: " + rods + "  Mods: " + mods + "  Coolers: " + coolers));
               }

               int coolingPower = data.getInt("pf_cooling_power");
               tooltip.add(Component.literal("Max Cool @ Cap: " + coolingPower + " HU/t").withStyle(s -> s.withColor(5636095)));
               if (!isMSR && data.getBoolean("pf_is_breeder") && data.getInt("pf_blankets") > 0 && data.contains("pf_blanket_input")) {
                  String inKey = data.getString("pf_blanket_input");
                  Component inName = resolveKeyToDisplayName(inKey);
                  tooltip.add(Component.translatable("jade.phoenix_fission.blanket_input", new Object[]{inName}).withStyle(s -> s.withColor(11184895)));
                  if (data.contains("pf_blanket_output")) {
                     String outKey = data.getString("pf_blanket_output");
                     if (!outKey.isEmpty()) {
                        Component outName = resolveKeyToDisplayName(outKey);
                        tooltip.add(Component.translatable("jade.phoenix_fission.blanket_output", new Object[]{outName}).withStyle(s -> s.withColor(16759807)));
                     }
                  }

                  if (data.contains("pf_blanket_outputs", 9)) {
                     ListTag list = data.getList("pf_blanket_outputs", 8);
                     if (!list.isEmpty()) {
                        tooltip.add(Component.translatable("phoenix_fission.blanket.potential_outputs").withStyle(s -> s.withColor(16768392)));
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
                                 .append(Component.literal("  w=" + w + "  inst=" + inst).withStyle(s -> s.withColor(8947848)))
                                 .withStyle(s -> s.withColor(13421772))
                           );
                        }
                     }
                  }

                  if (data.contains("pf_blanket_amount")) {
                     int amt = data.getInt("pf_blanket_amount");
                     tooltip.add(Component.translatable("jade.phoenix_fission.blanket_amount", new Object[]{amt}).withStyle(s -> s.withColor(12303291)));
                  }
               }
            }
         }
      }
   }

   public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
      if (accessor.getBlockEntity() instanceof MetaMachineBlockEntity metaBE
         && metaBE.getMetaMachine() instanceof FissionWorkableElectricMultiblockMachine machine) {
         boolean var18 = machine instanceof MoltenSaltReactorMultiblockMachine;
         tag.putBoolean("pf_is_msr", var18);
         tag.putInt("pf_coolers", machine.getComponentManager().getActiveCoolers().size());
         tag.putDouble("pf_heat", machine.getHeat());
         tag.putDouble("pf_net_heat", machine.lastHeatGainedPerTick - machine.lastHeatRemovedPerTick);
         tag.putBoolean("pf_has_coolant", machine.lastHasCoolant);
         tag.putBoolean("pf_running", machine.getRecipeLogic().isWorking());
         tag.putInt("pf_parallels", machine.lastParallels);
         tag.putLong("pf_eut", machine.lastGeneratedEUt);
         tag.putInt("pf_cooling_power", machine.lastProvidedCooling);
         int secondsRemaining = machine.meltdownTimerTicks > 0 ? (int)Math.ceil(machine.meltdownTimerTicks / 20.0) : 0;
         tag.putInt("pf_meltdown_seconds", secondsRemaining);
         if (var18) {
            MoltenSaltReactorMultiblockMachine msrMachine = (MoltenSaltReactorMultiblockMachine)machine;

            try {
               Field xenonField = MoltenSaltReactorMultiblockMachine.class.getDeclaredField("xenonPoisonLevel");
               xenonField.setAccessible(true);
               double xenonVal = xenonField.getDouble(msrMachine);
               tag.putDouble("pf_xenon_level", xenonVal);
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
               BreederWorkableElectricMultiblockMachine b = (BreederWorkableElectricMultiblockMachine)machine;
               List<IFissionBlanketType> activeBlankets = b.getComponentManager().getActiveBlankets();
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
            Item item = (Item)ForgeRegistries.ITEMS.getValue(rl);
            if (item != null && item != Items.AIR) {
               return new ItemStack(item, 1).getHoverName();
            }

            Fluid fluid = (Fluid)ForgeRegistries.FLUIDS.getValue(rl);
            if (fluid != null && fluid != Fluids.EMPTY) {
               return Component.translatable(fluid.getFluidType().getDescriptionId());
            }
         }

         return Component.literal(key);
      } else {
         return Component.literal("None");
      }
   }

   public ResourceLocation getUid() {
      return UID;
   }
}

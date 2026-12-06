package net.phoenix.phoenix_fission.integration.emi;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import java.util.HashSet;
import java.util.Map.Entry;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.api.PhoenixAPI;
import net.phoenix.phoenix_fission.api.block.FissionBlanketBlock;
import net.phoenix.phoenix_fission.api.block.FissionCoolerBlock;
import net.phoenix.phoenix_fission.api.block.FissionFuelRodBlock;
import net.phoenix.phoenix_fission.api.block.FissionModeratorBlock;
import net.phoenix.phoenix_fission.api.block.MSRCoreLinerBlock;
import net.phoenix.phoenix_fission.api.block.iface.IFissionBlanketType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionCoolerType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionFuelRodType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionModeratorType;
import net.phoenix.phoenix_fission.api.block.iface.IMSRCoreLinerType;
import net.phoenix.phoenix_fission.api.machine.multiblock.BreederWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.MoltenSaltReactorMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.RBMKReactorMachine;
import net.phoenix.phoenix_fission.common.PhoenixFissionMachines;
import net.phoenix.phoenix_fission.common.data.PhoenixFissionItems;

@EmiEntrypoint
public class PhoenixFissionEmiPlugin implements EmiPlugin {
   public static EmiRecipeCategory FUEL_BURN;
   public static EmiRecipeCategory COOLANT_CYCLE;
   public static EmiRecipeCategory MODERATOR;
   public static EmiRecipeCategory BLANKET;
   public static EmiRecipeCategory MSR_LINER;
   public static EmiRecipeCategory DRUM_SEPARATOR;
   public static EmiRecipeCategory SPENT_FUEL_POOL;

   @Override
   public void register(EmiRegistry registry) {
      FUEL_BURN = new EmiRecipeCategory(PhoenixFission.id("fission_fuel_burn"), EmiStack.of(Items.BLAZE_POWDER));
      COOLANT_CYCLE = new EmiRecipeCategory(PhoenixFission.id("fission_coolant_cycle"), EmiStack.of(Items.PACKED_ICE));
      MODERATOR = new EmiRecipeCategory(PhoenixFission.id("fission_moderator"), EmiStack.of(Items.GLOWSTONE));
      BLANKET = new EmiRecipeCategory(PhoenixFission.id("fission_blanket"), EmiStack.of(Items.IRON_BARS));
      MSR_LINER = new EmiRecipeCategory(PhoenixFission.id("fission_msr_liner"), EmiStack.of(Items.MAGMA_BLOCK));
      DRUM_SEPARATOR = new EmiRecipeCategory(
              PhoenixFission.id("steam_drum_separator"),
              PhoenixFissionMachines.STEAM_DRUM_SEPARATOR != null
                      ? safeStack(PhoenixFissionMachines.STEAM_DRUM_SEPARATOR.asStack())
                      : EmiStack.of(Items.CAULDRON)
      );
      SPENT_FUEL_POOL = new EmiRecipeCategory(
              PhoenixFission.id("spent_fuel_pool"),
              PhoenixFissionItems.SPENT_FUEL_ASSEMBLY != null
                      ? EmiStack.of(PhoenixFissionItems.SPENT_FUEL_ASSEMBLY.get())
                      : EmiStack.of(Items.WATER_BUCKET)
      );

      registry.addCategory(FUEL_BURN);
      registry.addCategory(COOLANT_CYCLE);
      registry.addCategory(MODERATOR);
      registry.addCategory(BLANKET);
      registry.addCategory(MSR_LINER);
      registry.addCategory(DRUM_SEPARATOR);
      registry.addCategory(SPENT_FUEL_POOL);

      // Реакторы как рабочие станции
      for (PhoenixFissionMachines.FissionReactorEntry reactor : PhoenixFissionMachines.ALL_FISSION_REACTORS) {
         if (reactor.definition() != null) {
            EmiStack stack = safeStack(reactor.definition().asStack());
            if (!stack.isEmpty()) {
               Class<? extends FissionWorkableElectricMultiblockMachine> machineClass = reactor.machineClass();
               if (MoltenSaltReactorMultiblockMachine.class.isAssignableFrom(machineClass)) {
                  registry.addWorkstation(COOLANT_CYCLE, stack);
                  registry.addWorkstation(MSR_LINER, stack);
               } else {
                  registry.addWorkstation(FUEL_BURN, stack);
                  registry.addWorkstation(MODERATOR, stack);
                  if (!RBMKReactorMachine.class.isAssignableFrom(machineClass)) {
                     registry.addWorkstation(COOLANT_CYCLE, stack);
                  }
                  if (BreederWorkableElectricMultiblockMachine.class.isAssignableFrom(machineClass)) {
                     registry.addWorkstation(BLANKET, stack);
                  }
               }
            }
         }
      }

      // Рабочая станция: Барабан-сепаратор
      if (PhoenixFissionMachines.STEAM_DRUM_SEPARATOR != null) {
         EmiStack drumStack = safeStack(PhoenixFissionMachines.STEAM_DRUM_SEPARATOR.asStack());
         if (!drumStack.isEmpty()) {
            registry.addWorkstation(DRUM_SEPARATOR, drumStack);
         }
      }

      // Рабочая станция: Бассейн выдержки ОЯТ
      if (PhoenixFissionMachines.SPENT_FUEL_POOL != null) {
         EmiStack poolStack = safeStack(PhoenixFissionMachines.SPENT_FUEL_POOL.asStack());
         if (!poolStack.isEmpty()) {
            registry.addWorkstation(SPENT_FUEL_POOL, poolStack);
         }
      }

      // Блоки-компоненты как рабочие станции
      for (Entry<IFissionFuelRodType, Supplier<FissionFuelRodBlock>> entry : PhoenixAPI.FISSION_FUEL_RODS.entrySet()) {
         FissionFuelRodBlock block = entry.getValue().get();
         if (block != null) {
            EmiStack s = safeStack(new ItemStack(block.asItem()));
            if (!s.isEmpty()) {
               registry.addWorkstation(FUEL_BURN, s);
            }
         }
      }

      for (Entry<IFissionCoolerType, Supplier<FissionCoolerBlock>> entry : PhoenixAPI.FISSION_COOLERS.entrySet()) {
         FissionCoolerBlock block = entry.getValue().get();
         if (block != null) {
            EmiStack s = safeStack(new ItemStack(block.asItem()));
            if (!s.isEmpty()) {
               registry.addWorkstation(COOLANT_CYCLE, s);
            }
         }
      }

      for (Entry<IFissionModeratorType, Supplier<FissionModeratorBlock>> entry : PhoenixAPI.FISSION_MODERATORS.entrySet()) {
         FissionModeratorBlock block = entry.getValue().get();
         if (block != null) {
            EmiStack s = safeStack(new ItemStack(block.asItem()));
            if (!s.isEmpty()) {
               registry.addWorkstation(MODERATOR, s);
            }
         }
      }

      for (Entry<IFissionBlanketType, Supplier<FissionBlanketBlock>> entry : PhoenixAPI.FISSION_BLANKETS.entrySet()) {
         FissionBlanketBlock block = entry.getValue().get();
         if (block != null) {
            EmiStack s = safeStack(new ItemStack(block.asItem()));
            if (!s.isEmpty()) {
               registry.addWorkstation(BLANKET, s);
            }
         }
      }

      for (Entry<IMSRCoreLinerType, Supplier<MSRCoreLinerBlock>> entry : PhoenixAPI.MSR_LINERS.entrySet()) {
         MSRCoreLinerBlock block = entry.getValue().get();
         if (block != null) {
            EmiStack s = safeStack(new ItemStack(block.asItem()));
            if (!s.isEmpty()) {
               registry.addWorkstation(MSR_LINER, s);
            }
         }
      }

      // Рецепты: Барабан-сепаратор
      try {
         registry.addRecipe(new SteamDrumSeparatorEmiRecipe());
      } catch (Exception ignored) {
      }

      // Рецепты: Топливо и Бассейн выдержки ОЯТ
      Set<String> registeredPoolPairs = new HashSet<>();
      for (IFissionFuelRodType fuel : PhoenixAPI.FISSION_FUEL_RODS.keySet()) {
         try {
            registry.addRecipe(new FissionFuelBurnEmiRecipe(fuel));
         } catch (Exception ignored) {
         }

         try {
            String out = fuel.getOutputKey();
            String spent = fuel.getSpentFuelKey();
            boolean usesPool = !spent.isEmpty()
                    && (out.isEmpty() || "none".equalsIgnoreCase(out) || "minecraft:air".equalsIgnoreCase(out) || out.equalsIgnoreCase(spent));
            if (usesPool) {
               String pairKey = spent + "->" + fuel.getCooledSpentFuelKey() + ":" + fuel.getSpentFuelDecayTicks();
               if (registeredPoolPairs.add(pairKey)) {
                  registry.addRecipe(new SpentFuelPoolEmiRecipe(fuel));
               }
            }
         } catch (Exception ignored) {
         }
      }

      // Рецепты: Охладители, замедлители, бланкеты, лайнеры
      for (IFissionCoolerType cooler : PhoenixAPI.FISSION_COOLERS.keySet()) {
         try {
            registry.addRecipe(new FissionCoolantCycleEmiRecipe(cooler));
         } catch (Exception ignored) {
         }
      }

      for (IFissionModeratorType moderator : PhoenixAPI.FISSION_MODERATORS.keySet()) {
         try {
            registry.addRecipe(new FissionModeratorEmiRecipe(moderator));
         } catch (Exception ignored) {
         }
      }

      for (IFissionBlanketType blanket : PhoenixAPI.FISSION_BLANKETS.keySet()) {
         try {
            registry.addRecipe(new FissionBlanketEmiRecipe(blanket));
         } catch (Exception ignored) {
         }
      }

      for (IMSRCoreLinerType liner : PhoenixAPI.MSR_LINERS.keySet()) {
         try {
            registry.addRecipe(new FissionMsrLinerEmiRecipe(liner));
         } catch (Exception ignored) {
         }
      }
   }

   private static EmiStack safeStack(ItemStack stack) {
      return stack != null && !stack.isEmpty() ? EmiStack.of(stack) : EmiStack.EMPTY;
   }
}

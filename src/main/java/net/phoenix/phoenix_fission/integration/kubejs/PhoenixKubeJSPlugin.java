package net.phoenix.phoenix_fission.integration.kubejs;

import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.recipe.schema.RegisterRecipeSchemasEvent;
import dev.latvian.mods.kubejs.registry.RegistryInfo;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.kubejs.util.ClassFilter;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceLocation;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.api.PhoenixAPI;
import net.phoenix.phoenix_fission.api.machine.multiblock.BreederWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.DynamicFissionReactorMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.MoltenSaltReactorMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.RBMKReactorMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.SpentFuelPoolMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.SteamDrumSeparatorMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.VVERReactorMachine;
import net.phoenix.phoenix_fission.api.pattern.PhoenixFissionPredicates;
import net.phoenix.phoenix_fission.common.PhoenixFissionMachines;
import net.phoenix.phoenix_fission.common.data.PhoenixFissionItems;
import net.phoenix.phoenix_fission.common.data.PhoenixFissionMaterials;
import net.phoenix.phoenix_fission.common.data.PhoenixRecipeTypes;
import net.phoenix.phoenix_fission.common.data.block.PhoenixFissionBlocks;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import net.phoenix.phoenix_fission.integration.kubejs.builders.FissionBlanketRodBlockBuilder;
import net.phoenix.phoenix_fission.integration.kubejs.builders.FissionCoolerBlockBuilder;
import net.phoenix.phoenix_fission.integration.kubejs.builders.FissionFuelRodBlockBuilder;
import net.phoenix.phoenix_fission.integration.kubejs.builders.FissionModeratorBlockBuilder;
import net.phoenix.phoenix_fission.integration.kubejs.builders.MSRCoreLinerBlockBuilder;
import net.phoenix.phoenix_fission.integration.kubejs.recipe.PhoenixRecipeSchema;

public class PhoenixKubeJSPlugin extends KubeJSPlugin {
   @Override
   public void registerClasses(ScriptType type, ClassFilter filter) {
      super.registerClasses(type, filter);
      filter.allow("net.phoenix.phoenix_fission");
   }

   @Override
   public void registerRecipeSchemas(RegisterRecipeSchemasEvent event) {
      for (Entry<ResourceLocation, GTRecipeType> entry : GTRegistries.RECIPE_TYPES.entries()) {
         if ("phoenix_fission".equals(entry.getKey().getNamespace())) {
            event.register(entry.getKey(), PhoenixRecipeSchema.SCHEMA);
         }
      }
   }

   @Override
   public void registerBindings(BindingsEvent event) {
      super.registerBindings(event);
      event.add("PhoenixAPI", PhoenixAPI.class);
      event.add("PhoenixFission", PhoenixFission.class);
      event.add("PhoenixFissionConfigs", PhoenixFissionConfigs.class);
      event.add("PhoenixFissionBlocks", PhoenixFissionBlocks.class);
      event.add("PhoenixFissionItems", PhoenixFissionItems.class);
      event.add("PhoenixFissionMaterials", PhoenixFissionMaterials.class);
      event.add("PhoenixFissionMachines", PhoenixFissionMachines.class);
      event.add("PhoenixFissionRecipeTypes", PhoenixRecipeTypes.class);
      event.add("PhoenixFissionPredicates", PhoenixFissionPredicates.class);

      // Машины
      event.add("FissionWorkableElectricMultiblockMachine", FissionWorkableElectricMultiblockMachine.class);
      event.add("BreederWorkableElectricMultiblockMachine", BreederWorkableElectricMultiblockMachine.class);
      event.add("DynamicFissionReactorMachine", DynamicFissionReactorMachine.class);
      event.add("MoltenSaltReactorMultiblockMachine", MoltenSaltReactorMultiblockMachine.class);
      event.add("RBMKReactorMachine", RBMKReactorMachine.class);
      event.add("VVERReactorMachine", VVERReactorMachine.class);
      event.add("SteamDrumSeparatorMachine", SteamDrumSeparatorMachine.class);
      event.add("SpentFuelPoolMachine", SpentFuelPoolMachine.class);
   }

   @Override
   public void init() {
      super.init();
      RegistryInfo.BLOCK.addType("fission_fuel_rod", FissionFuelRodBlockBuilder.class, FissionFuelRodBlockBuilder::new);
      RegistryInfo.BLOCK.addType("fission_cooler", FissionCoolerBlockBuilder.class, FissionCoolerBlockBuilder::new);
      RegistryInfo.BLOCK.addType("fission_moderator", FissionModeratorBlockBuilder.class, FissionModeratorBlockBuilder::new);
      RegistryInfo.BLOCK.addType("fission_blanket", FissionBlanketRodBlockBuilder.class, FissionBlanketRodBlockBuilder::new);
      RegistryInfo.BLOCK.addType("msr_core_liner", MSRCoreLinerBlockBuilder.class, MSRCoreLinerBlockBuilder::new);
   }
}

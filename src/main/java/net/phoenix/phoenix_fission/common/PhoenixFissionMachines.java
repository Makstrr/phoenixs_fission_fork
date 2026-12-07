package net.phoenix.phoenix_fission.common;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.block.IMachineBlock;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.MultiblockShapeInfo;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.pattern.MultiblockShapeInfo.ShapeInfoBuilder;
import com.gregtechceu.gtceu.api.pattern.util.RelativeDirection;
import com.gregtechceu.gtceu.api.recipe.OverclockingLogic;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifier;
import com.gregtechceu.gtceu.api.registry.registrate.MachineBuilder;
import com.gregtechceu.gtceu.api.registry.registrate.MultiblockMachineBuilder;
import com.gregtechceu.gtceu.common.data.*;
import com.gregtechceu.gtceu.common.data.models.GTMachineModels;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.api.machine.PhoenixPartAbility;
import net.phoenix.phoenix_fission.api.machine.multiblock.BreederWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.DynamicFissionReactorMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.MoltenSaltReactorMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.ThermoelectricGeneratorMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.part.*;
import net.phoenix.phoenix_fission.api.pattern.PhoenixFissionPredicates;
import net.phoenix.phoenix_fission.common.data.PhoenixRecipeTypes;
import net.phoenix.phoenix_fission.common.data.block.PhoenixFissionBlocks;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import net.phoenix.phoenix_fission.api.machine.multiblock.RBMKReactorMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.VVERReactorMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.SteamDrumSeparatorMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.SpentFuelPoolMachine;

public class PhoenixFissionMachines {
   public static final String OVERLAY_PLASMA_HATCH_TEX = "overlay_plasma_hatch_input";
   public static final String OVERLAY_PLASMA_HATCH_HALF_PX_TEX = "overlay_plasma_hatch_half_px_out";
   public static final MachineDefinition[] FISSION_ADVANCED_STABILITY_SENSOR = registerAdvancedStabilitySensors(
      "fission_advanced_stability_sensor", "Advanced Fission Stability Sensor", 3, 8
   );
   public static final MachineDefinition[] FISSION_SCRAM_HATCH = registerScramHatches("fission_scram_hatch", "Fission SCRAM Hatch", 3, 8);
   public static final MachineDefinition[] FISSION_ADVANCED_SCRAM_HATCH = registerAdvancedScramHatches(
      "fission_advanced_scram_hatch", "Advanced Fission SCRAM Hatch", 3, 8
   );
   public static final MachineDefinition[] FISSION_STABILITY_SENSOR = registerStabilitySensors("fission_stability_sensor", "Fission Stability Sensor", 3, 8);
   public static MultiblockMachineDefinition HIGH_PERFORMANCE_BREEDER_REACTOR = null;
   public static MultiblockMachineDefinition MOLTEN_SALT_REACTOR = null;
   public static MultiblockMachineDefinition PRESSURIZED_FISSION_REACTOR = null;
   public static final List<FissionReactorEntry> ALL_FISSION_REACTORS = new ArrayList<>();
   public static MultiblockMachineDefinition THERMOELECTRIC_GENERATOR = null;
   public static MultiblockMachineDefinition RBMK_REACTOR = null;
   public static MultiblockMachineDefinition VVER_REACTOR = null;
   public static MachineDefinition[] RBMK_REDSTONE_IN = null;
   public static MachineDefinition[] RBMK_REDSTONE_OUT = null;
   public static MultiblockMachineDefinition STEAM_DRUM_SEPARATOR = null;
   public static MachineDefinition[] PRESSURE_RELIEF_VALVE = null;
   public static MultiblockMachineDefinition SPENT_FUEL_POOL = null;

   private static MachineDefinition[] registerScramHatches(String name, String displayName, int minTier, int maxTier) {
      String ioOverlay = "overlay_pipe_in_emissive";
      String emissiveOverlay = "overlay_plasma_hatch_input";
      return registerTieredMachines(
         name,
         (holder, tier) -> new FissionScramHatchPart(holder, tier),
         (tier, builder) -> builder.langValue(GTValues.VNF[tier] + " " + displayName)
            .rotationState(RotationState.ALL)
            .abilities(new PartAbility[]{PhoenixPartAbility.FISSION_SCRAM})
            .colorOverlayTieredHullModel("overlay_pipe_in_emissive", null, "overlay_plasma_hatch_input")
            .tooltips(
               new Component[]{
                  Component.translatable("phoenix_fission.machine.fission_scram_hatch.tooltip"),
                  Component.translatable("phoenix_fission.machine.fission_scram_hatch.tooltip2")
               }
            )
            .register(),
         3
      );
   }

   public static MachineDefinition[] registerTieredMachines(
      String name,
      BiFunction<IMachineBlockEntity, Integer, MetaMachine> factory,
      BiFunction<Integer, MachineBuilder<MachineDefinition, ?>, MachineDefinition> builder,
      int... tiers
   ) {
      MachineDefinition[] definitions = new MachineDefinition[GTValues.TIER_COUNT];

      for (int tier : tiers) {
         MachineBuilder<MachineDefinition, ?> register = PhoenixFission.PHOENIX_REGISTRATE
            .machine(GTValues.VN[tier].toLowerCase(Locale.ROOT) + "_" + name, holder -> factory.apply(holder, tier))
            .tier(tier);
         definitions[tier] = builder.apply(tier, register);
      }

      return definitions;
   }

   private static MachineDefinition[] registerAdvancedStabilitySensors(String name, String displayName, int minTier, int maxTier) {
      String ioOverlay = "overlay_pipe_out_emissive";
      String emissiveOverlay = "overlay_plasma_hatch_input";
      return registerTieredMachines(
         name,
         (holder, tier) -> new AdvancedFissionStabilitySensorPart(holder, tier),
         (tier, builder) -> builder.langValue(GTValues.VNF[tier] + " " + displayName)
            .rotationState(RotationState.ALL)
            .abilities(new PartAbility[]{PhoenixPartAbility.FISSION_SENSOR})
            .colorOverlayTieredHullModel("overlay_pipe_out_emissive", null, "overlay_plasma_hatch_input")
            .tooltips(
               new Component[]{
                  Component.translatable("phoenix_fission.machine.fission_advanced_stability_sensor.tooltip"),
                  Component.translatable("phoenix_fission.machine.fission_advanced_stability_sensor.tooltip2")
               }
            )
            .register(),
         minTier
      );
   }

   private static MachineDefinition[] registerStabilitySensors(String name, String displayName, int minTier, int maxTier) {
      String ioOverlay = "overlay_pipe_out_emissive";
      String emissiveOverlay = "overlay_plasma_hatch_input";
      return registerTieredMachines(
         name,
         (holder, tier) -> new FissionStabilitySensorPart(holder, tier),
         (tier, builder) -> builder.langValue(GTValues.VNF[tier] + " " + displayName)
            .abilities(new PartAbility[]{PhoenixPartAbility.FISSION_SENSOR})
            .rotationState(RotationState.ALL)
            .colorOverlayTieredHullModel("overlay_pipe_out_emissive", null, "overlay_plasma_hatch_input")
            .tooltips(new Component[]{Component.translatable("phoenix_fission.machine.fission_stability_sensor.tooltip")})
            .register(),
         3
      );
   }

   private static MachineDefinition[] registerAdvancedScramHatches(String name, String displayName, int minTier, int maxTier) {
      String ioOverlay = "overlay_pipe_in_emissive";
      String emissiveOverlay = "overlay_plasma_hatch_input";
      return registerTieredMachines(
         name,
         (holder, tier) -> new AdvancedFissionScramHatchPart(holder, tier),
         (tier, builder) -> builder.langValue(GTValues.VNF[tier] + " " + displayName)
            .rotationState(RotationState.ALL)
            .abilities(new PartAbility[]{PhoenixPartAbility.FISSION_SCRAM})
            .colorOverlayTieredHullModel("overlay_pipe_in_emissive", null, "overlay_plasma_hatch_input")
            .tooltips(
               new Component[]{
                  Component.translatable("phoenix_fission.machine.fission_advanced_scram_hatch.tooltip"),
                  Component.translatable("phoenix_fission.machine.fission_advanced_scram_hatch.tooltip2")
               }
            )
            .register(),
         minTier
      );
   }

   public static void registerFissionReactor(MultiblockMachineDefinition definition, Class<? extends FissionWorkableElectricMultiblockMachine> machineClass) {
      ALL_FISSION_REACTORS.add(new FissionReactorEntry(definition, machineClass));
   }

   public static void init() {
   }

   static {
       PhoenixFission.PHOENIX_REGISTRATE.creativeModeTab(() -> PhoenixFission.PHOENIX_CREATIVE_TAB);
       if (PhoenixFissionConfigs.INSTANCE != null && PhoenixFissionConfigs.INSTANCE.fission.breederReactorEnabled || GTCEu.isDataGen()) {
           HIGH_PERFORMANCE_BREEDER_REACTOR = PhoenixFission.PHOENIX_REGISTRATE
                   .multiblock("high_performance_breeder_reactor", BreederWorkableElectricMultiblockMachine::new)
                   .langValue("§bHigh Performance Breeder Reactor")
                   .recipeType(PhoenixRecipeTypes.HIGH_PERFORMANCE_BREEDER_REACTOR_RECIPES)
                   .generator(true)
                   .regressWhenWaiting(false)
                   .recipeModifiers(
                           BreederWorkableElectricMultiblockMachine::recipeModifier,
                           GTRecipeModifiers.ELECTRIC_OVERCLOCK.apply(OverclockingLogic.NON_PERFECT_OVERCLOCK_SUBTICK)
                   )
                   .appearanceBlock(PhoenixFissionBlocks.FISSILE_REACTION_SAFE_CASING)
                   .pattern(definition -> FactoryBlockPattern.start()
                           .aisle(new String[]{"BBCCCCCBB", "BBDEEEDBB", "BBDEEEDBB", "BBDEEEDBB", "BBDFFFDBB", "BBDFFFDBB", "BBCFFFCBB", "BBCFFFCBB", "BBBBBBBBB"})
                           .aisle(new String[]{"BCCCCCCCB", "BGAAAAHGB", "BGAAAAHGB", "BGAAAAHGB", "BGAAAAHGB", "BGAAAAHGB", "BCAAAAHCB", "BCAAAAHCB", "BBCCCCCBB"})
                           .aisle(new String[]{"CCCCCCCCC", "DHIAAAIHD", "DHIAAAIHD", "DHIAAAIHD", "DHIAAAIHD", "DHIJJJIHD", "CHIKKKIHC", "CHIAAAIHC", "BCCCCCCCB"})
                           .aisle(new String[]{"CCCCCCCCC", "EAALILAAE", "EAALILAAE", "EAALILAAE", "FAALILAAF", "FAJJIJJAF", "FAKKIKKAF", "FAAAIAAAF", "BCCGGGCCB"})
                           .aisle(new String[]{"CCCCCCCCC", "EAAIJIAAE", "EAAIJIAAE", "EAAIJIAAE", "FAAIJIAAF", "FAJIJIJAF", "FAKIDIKAF", "FAAIDIAAF", "BCCGJGCCB"})
                           .aisle(new String[]{"CCCCCCCCC", "EAALILAAE", "EAALILAAE", "EAALILAAE", "FAALILAAF", "FAJJIJJAF", "FAKKIKKAF", "FAAAIAAAF", "BCCGGGCCB"})
                           .aisle(new String[]{"CCCCCCCCC", "DHIAAAIHD", "DHIAAAIHD", "DHIAAAIHD", "DHIAAAIHD", "DHIJJJIHD", "CHIKKKIHC", "CHIAAAIHC", "BCCCCCCCB"})
                           .aisle(new String[]{"BCCCCCCCB", "BGHAAAHGB", "BGHAAAHGB", "BGHAAAHGB", "BGHAAAHGB", "BGHAAAHGB", "BCHAAAHCB", "BCHAAAHCB", "BBCCCCCBB"})
                           .aisle(new String[]{"BBCCMCCBB", "BBDEEEDBB", "BBDEEEDBB", "BBDEEEDBB", "BBDFFFDBB", "BBDFFFDBB", "BBCFFFCBB", "BBCFFFCBB", "BBBBBBBBB"})
                           .where('A', Predicates.air())
                           .where('B', Predicates.any())
                           .where(
                                   "C",
                                   Predicates.blocks(PhoenixFissionBlocks.FISSILE_REACTION_SAFE_CASING.get())
                                           .setMinGlobalLimited(10)
                                           .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                                           .or(Predicates.abilities(PartAbility.SUBSTATION_OUTPUT_ENERGY).setMaxGlobalLimited(2))
                                           .or(Predicates.autoAbilities(definition.getRecipeTypes()))
                                           .or(Predicates.abilities(PhoenixPartAbility.FISSION_SCRAM).setMaxGlobalLimited(1))
                                           .or(Predicates.abilities(PhoenixPartAbility.FISSION_SENSOR).setMaxGlobalLimited(2))
                           )
                           .where('D', Predicates.blocks(PhoenixFissionBlocks.FISSILE_HEAT_SAFE_CASING.get()))
                           .where('E', Predicates.blocks(Blocks.TINTED_GLASS))
                           .where('F', Predicates.blocks(GCYMBlocks.CASING_HIGH_TEMPERATURE_SMELTING.get()))
                           .where("G", Predicates.blocks(GCYMBlocks.HEAT_VENT.get()))
                           .where("H", Predicates.blocks(GTBlocks.CASING_POLYTETRAFLUOROETHYLENE_PIPE.get()))
                           .where('I', PhoenixFissionPredicates.fissionModerators().or(PhoenixFissionPredicates.fissionBlankets()))
                           .where("J", Predicates.blocks(GTBlocks.COIL_HSSG.get()))
                           .where("K", PhoenixFissionPredicates.fissionCoolers().or(PhoenixFissionPredicates.fissionFuelRods()))
                           .where("L", Predicates.blocks(GTBlocks.CASING_TUNGSTENSTEEL_PIPE.get()))
                           .where("M", Predicates.controller(Predicates.blocks(definition.get())))
                           .build()
                   )
                   .model(
                           GTMachineModels.createWorkableCasingMachineModel(
                                   PhoenixFission.id("block/fission/fissile_reaction_safe_casing"),
                                   GTCEu.id("block/multiblock/fusion_reactor")
                           )
                   )
                   .register();
           registerFissionReactor(HIGH_PERFORMANCE_BREEDER_REACTOR, BreederWorkableElectricMultiblockMachine.class);
       }

       if (PhoenixFissionConfigs.INSTANCE != null && PhoenixFissionConfigs.INSTANCE.fission.fissionReactorEnabled || GTCEu.isDataGen()) {
           PRESSURIZED_FISSION_REACTOR = PhoenixFission.PHOENIX_REGISTRATE
                   .multiblock("pressurized_fission_reactor", DynamicFissionReactorMachine::new)
                   .langValue("§bPressurized Fission Reactor")
                   .recipeType(PhoenixRecipeTypes.PRESSURIZED_FISSION_REACTOR_RECIPES)
                   .generator(true)
                   .regressWhenWaiting(false)
                   .recipeModifiers(
                           DynamicFissionReactorMachine::recipeModifier,
                           GTRecipeModifiers.ELECTRIC_OVERCLOCK.apply(OverclockingLogic.NON_PERFECT_OVERCLOCK_SUBTICK)
                   )
                   .appearanceBlock(PhoenixFissionBlocks.FISSILE_REACTION_SAFE_CASING)
                   .pattern(
                           definition -> FactoryBlockPattern.start()
                                   .aisle(new String[]{"BCCCB", "CDDDC", "CDDDC", "CDDDC", "BCCCB"})
                                   .aisle(new String[]{"CEFEC", "DGGGD", "DGGGD", "DGGGD", "CDHDC"})
                                   .aisle(new String[]{"CFEFC", "DGFGD", "DGFGD", "DGFGD", "CHEHC"})
                                   .aisle(new String[]{"CEFEC", "DGGGD", "DGGGD", "DGGGD", "CDHDC"})
                                   .aisle(new String[]{"BCICB", "CDDDC", "CDDDC", "CDDDC", "BCCCB"})
                                   .where("A", Predicates.air())
                                   .where("B", Predicates.any())
                                   .where(
                                           "C",
                                           Predicates.blocks(PhoenixFissionBlocks.FISSILE_REACTION_SAFE_CASING.get())
                                                   .setMinGlobalLimited(12)
                                                   .or(Predicates.abilities(PartAbility.IMPORT_FLUIDS).setPreviewCount(1))
                                                   .or(Predicates.abilities(PartAbility.EXPORT_FLUIDS).setPreviewCount(1))
                                                   .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                                                   .or(Predicates.abilities(PhoenixPartAbility.FISSION_SCRAM).setMaxGlobalLimited(1))
                                                   .or(Predicates.abilities(PhoenixPartAbility.FISSION_SENSOR).setMaxGlobalLimited(2))
                                                   .or(Predicates.autoAbilities(definition.getRecipeTypes()))
                                   )
                                   .where("D", Predicates.blocks(Blocks.TINTED_GLASS))
                                   .where("E", Predicates.blocks(GTBlocks.COIL_KANTHAL.get()))
                                   .where('F', PhoenixFissionPredicates.fissionModerators().or(PhoenixFissionPredicates.fissionBlankets()))
                                   .where("G", PhoenixFissionPredicates.fissionCoolers().or(PhoenixFissionPredicates.fissionFuelRods()))
                                   .where("H", Predicates.blocks(PhoenixFissionBlocks.FISSILE_HEAT_SAFE_CASING.get()))
                                   .where("I", Predicates.controller(Predicates.blocks(definition.get())))
                                   .build()
                   )
                   .model(
                           GTMachineModels.createWorkableCasingMachineModel(
                                   PhoenixFission.id("block/fission/fissile_reaction_safe_casing"), GTCEu.id("block/multiblock/fusion_reactor")
                           )
                   )
                   .register();
           registerFissionReactor(PRESSURIZED_FISSION_REACTOR, DynamicFissionReactorMachine.class);
       }

       if (PhoenixFissionConfigs.INSTANCE != null && PhoenixFissionConfigs.INSTANCE.fission.msrEnabled || GTCEu.isDataGen()) {
           MOLTEN_SALT_REACTOR = PhoenixFission.PHOENIX_REGISTRATE
                   .multiblock("molten_salt_reactor", MoltenSaltReactorMultiblockMachine::new)
                   .langValue("Molten Salt Reactor")
                   .recipeType(PhoenixRecipeTypes.PRESSURIZED_FISSION_REACTOR_RECIPES)
                   .generator(true)
                   .regressWhenWaiting(false)
                   .recipeModifiers(
                           FissionWorkableElectricMultiblockMachine::recipeModifier,
                           GTRecipeModifiers.ELECTRIC_OVERCLOCK.apply(OverclockingLogic.NON_PERFECT_OVERCLOCK_SUBTICK)
                   )
                   .appearanceBlock(GCYMBlocks.CASING_HIGH_TEMPERATURE_SMELTING)
                   .pattern(
                           definition -> FactoryBlockPattern.start()
                                   .aisle("ABACCCABA", "ADACCCADA", "ADACCCADA", "ADACCCADA", "ADACCCADA", "ADACCCADA", "ABACCCABA")
                                   .aisle("BEEBEBEEB", "DGHHDHHGD", "DGHHDHHGD", "DGHHDHHGD", "DGHHDHHGD", "DGHHDHHGD", "BHHBHBHHB")
                                   .aisle("AEAEEEAEA", "AHIJCJIHA", "AHIJCJIHA", "AHIJCJIHA", "AHIJCJIHA", "AHIJCJIHA", "AHHHHHHHA")
                                   .aisle("CBEEEEEBC", "CHJJKJJHC", "CHJJKJJHC", "CHJJKJJHC", "CHJJKJJHC", "CHJJKJJHC", "CBHHLHHBC")
                                   .aisle("CEEEEEEEC", "CDCKJKCDC", "CDCKMKCDC", "CDCKMKCDC", "CDCKMKCDC", "CDCKMKCDC", "CHHLLLHHC")
                                   .aisle("CBEEEEEBC", "CHJJKJJHC", "CHJJKJJHC", "CHJJKJJHC", "CHJJKJJHC", "CHJJKJJHC", "CBHHLHHBC")
                                   .aisle("AEAEEEAEA", "AHIJCJIHA", "AHIJCJIHA", "AHIJCJIHA", "AHIJCJIHA", "AHIJCJIHA", "AHHHHHHHA")
                                   .aisle("BEEBFBEEB", "DGHHDHHGD", "DGHHDHHGD", "DGHHDHHGD", "DGHHDHHGD", "DGHHDHHGD", "BHHBHBHHB")
                                   .aisle("ABACCCABA", "ADACCCADA", "ADACCCADA", "ADACCCADA", "ADACCCADA", "ADACCCADA", "ABACCCABA")
                                   .where("A", Predicates.blocks(new Block[]{(Block) PhoenixFissionBlocks.FISSILE_REACTION_SAFE_CASING.get()}))
                                   .where("B", Predicates.blocks(new Block[]{(Block) GCYMBlocks.HEAT_VENT.get()}))
                                   .where("C", Predicates.any())
                                   .where("D", Predicates.blocks(new Block[]{(Block) GTBlocks.CASING_LAMINATED_GLASS.get()}))
                                   .where("E", Predicates.blocks(new Block[]{(Block) GCYMBlocks.CASING_HIGH_TEMPERATURE_SMELTING.get()}))
                                   .where("F", Predicates.controller(Predicates.blocks(new IMachineBlock[]{definition.get()})))
                                   .where("G", Predicates.blocks(new Block[]{(Block) GTBlocks.HIGH_POWER_CASING.get()}))
                                   .where(
                                           "H",
                                           Predicates.blocks(new Block[]{(Block) GCYMBlocks.CASING_HIGH_TEMPERATURE_SMELTING.get()})
                                                   .or(Predicates.abilities(new PartAbility[]{PartAbility.IMPORT_FLUIDS}).setPreviewCount(1))
                                                   .or(Predicates.abilities(new PartAbility[]{PartAbility.EXPORT_FLUIDS}).setPreviewCount(1))
                                                   .or(Predicates.abilities(new PartAbility[]{PartAbility.OUTPUT_ENERGY}).setPreviewCount(1))
                                                   .or(Predicates.abilities(new PartAbility[]{PartAbility.SUBSTATION_OUTPUT_ENERGY}).setPreviewCount(1))
                                                   .or(Predicates.abilities(new PartAbility[]{PartAbility.MAINTENANCE}).setExactLimit(1))
                                                   .or(Predicates.abilities(new PartAbility[]{PhoenixPartAbility.FISSION_SCRAM}).setMaxGlobalLimited(1))
                                                   .or(Predicates.abilities(new PartAbility[]{PhoenixPartAbility.FISSION_SENSOR}).setMaxGlobalLimited(2))
                                   )
                                   .where("J", Predicates.blocks(new Block[]{(Block) GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get()}))
                                   .where("I", Predicates.blocks(new Block[]{(Block) GTBlocks.CASING_TUNGSTENSTEEL_PIPE.get()}))
                                   .where("K", PhoenixFissionPredicates.fissionCoolers())
                                   .where("M", PhoenixFissionPredicates.msrCoreLiner())
                                   .where("L", Predicates.blocks(new Block[]{(Block) PhoenixFissionBlocks.FISSILE_HEAT_SAFE_CASING.get()}))
                                   .build()
                   )
                   .model(
                           GTMachineModels.createWorkableCasingMachineModel(
                                   GTCEu.id("block/casings/gcym/high_temperature_smelting_casing"), GTCEu.id("block/multiblock/fusion_reactor")
                           )
                   )
                   .register();
           registerFissionReactor(MOLTEN_SALT_REACTOR, MoltenSaltReactorMultiblockMachine.class);
       }

       if (PhoenixFissionConfigs.INSTANCE != null
               && PhoenixFissionConfigs.INSTANCE.fission.rbmkReactorEnabled || GTCEu.isDataGen()) {
           RBMK_REACTOR = PhoenixFission.PHOENIX_REGISTRATE
                   .multiblock("rbmk_reactor", RBMKReactorMachine::new)
                   .langValue("§bРБМК — Канальный реактор")
                   .recipeType(PhoenixRecipeTypes.RBMK_REACTOR_RECIPES)
                   .generator(false).regressWhenWaiting(false)
                   .recipeModifiers((machine, recipe) -> ModifierFunction.IDENTITY)
                   .appearanceBlock(PhoenixFissionBlocks.FISSILE_REACTION_SAFE_CASING)
                   .pattern(definition -> FactoryBlockPattern.start()
                           .aisle("NNCCCNN", "NNCCCNN", "NNCCCNN", "NNCCCNN", "NNCCCNN", "NNCCCNN", "NNCCCNN")
                           .aisle("NCGGGCN", "NCGKGCN", "NCGKGCN", "NCGKGCN", "NCGKGCN", "NCGKGCN", "NCGGGCN")
                           .aisle("CGGGGGC", "CGKKKGC", "CGKKKGC", "CGKKKGC", "CGKKKGC", "CGKKKGC", "CGGGGGC")
                           .aisle("CGGGGGC", "CGKKKGC", "CGKKKGC", "CGKKKGC", "CGKKKGC", "CGKKKGC", "CGGGGGC")
                           .aisle("CGGGGGC", "CGKKKGC", "CGKKKGC", "CGKKKGC", "CGKKKGC", "CGKKKGC", "CGGGGGC")
                           .aisle("NCGGGCN", "NCGKGCN", "NCGKGCN", "NCGKGCN", "NCGKGCN", "NCGKGCN", "NCGGGCN")
                           .aisle("NNCCCNN", "NNCCCNN", "NNCCCNN", "NNCCCNN", "NNCCCNN", "NNCMCNN", "NNCCCNN")
                           .where('A', Predicates.air())
                           .where('N', Predicates.any())
                           .where('C', Predicates.blocks(GTBlocks.CASING_STAINLESS_CLEAN.get())
                                   .setMinGlobalLimited(10)
                                   .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                                   .or(Predicates.autoAbilities(definition.getRecipeTypes()))   // fluid hatches
                                   .or(Predicates.abilities(PartAbility.IMPORT_ITEMS).setMaxGlobalLimited(1))
                                   .or(Predicates.abilities(PartAbility.EXPORT_ITEMS).setMaxGlobalLimited(1))
                                   .or(Predicates.abilities(PhoenixPartAbility.FISSION_SCRAM).setMaxGlobalLimited(2))
                                   .or(Predicates.abilities(PhoenixPartAbility.FISSION_SENSOR).setMaxGlobalLimited(2))
                                   .or(Predicates.abilities(PhoenixPartAbility.FISSION_REDSTONE_IN).setMaxGlobalLimited(2))
                                   .or(Predicates.abilities(PhoenixPartAbility.FISSION_REDSTONE_OUT).setMaxGlobalLimited(2))
                                   .or(Predicates.abilities(PhoenixPartAbility.FISSION_PRESSURE_VALVE).setMaxGlobalLimited(2)))
                           .where('G', Predicates.blocks(ChemicalHelper.getBlock(TagPrefix.block, GTMaterials.Lead)))
                           .where('K', PhoenixFissionPredicates.fissionModerators()
                                   .or(PhoenixFissionPredicates.fissionFuelRods())
                                   .or(Predicates.air()))
                           .where('M', Predicates.controller(Predicates.blocks(definition.get())))
                           .build())
                   .model(GTMachineModels.createWorkableCasingMachineModel(
                           GTCEu.id("block/casings/solid/machine_casing_clean_stainless_steel"),
                           GTCEu.id("block/multiblock/fusion_reactor")))
                   .register();
           registerFissionReactor(RBMK_REACTOR, RBMKReactorMachine.class);
       }

       if (PhoenixFissionConfigs.INSTANCE != null
               && PhoenixFissionConfigs.INSTANCE.fission.vverReactorEnabled || GTCEu.isDataGen()) {
           VVER_REACTOR = PhoenixFission.PHOENIX_REGISTRATE
                   .multiblock("vver_reactor", VVERReactorMachine::new)
                   .langValue("§bВВЭР — Прототип")
                   .recipeType(PhoenixRecipeTypes.VVER_REACTOR_RECIPES)
                   .generator(false).regressWhenWaiting(false)
                   .recipeModifiers((machine, recipe) -> ModifierFunction.IDENTITY)
                   .appearanceBlock(PhoenixFissionBlocks.FISSILE_REACTION_SAFE_CASING)
                   .pattern(definition -> FactoryBlockPattern.start()
                           .aisle("CCCCC", "CGGGC", "CGSGC", "CGSGC", "CGSGC", "CGGGC", "CCCCC")
                           .aisle("CGGGC", "GKKKG", "GKKKG", "GKKKG", "GKKKG", "GKKKG", "CGGGC")
                           .aisle("CGFGC", "GKAAM", "GKAAS", "GKAAS", "GKAAS", "GKKKG", "CGFGC")
                           .aisle("CGGGC", "GKKKG", "GKKKG", "GKKKG", "GKKKG", "GKKKG", "CGGGC")
                           .aisle("CCCCC", "CGGGC", "CGSGC", "CGSGC", "CGSGC", "CGGGC", "CCCCC")
                           .where('A', Predicates.air())
                           .where('.', Predicates.any())
                           .where('C', Predicates.blocks(PhoenixFissionBlocks.FISSILE_REACTION_SAFE_CASING.get())
                                   .setMinGlobalLimited(10)
                                   .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                                   .or(Predicates.autoAbilities(definition.getRecipeTypes()))
                                   .or(Predicates.abilities(PartAbility.IMPORT_ITEMS).setMaxGlobalLimited(1))
                                   .or(Predicates.abilities(PartAbility.EXPORT_ITEMS).setMaxGlobalLimited(1))
                                   .or(Predicates.abilities(PhoenixPartAbility.FISSION_SCRAM).setMaxGlobalLimited(1))
                                   .or(Predicates.abilities(PhoenixPartAbility.FISSION_SENSOR).setMaxGlobalLimited(2))
                                   .or(Predicates.abilities(PhoenixPartAbility.FISSION_PRESSURE_VALVE).setMaxGlobalLimited(2)))
                           .where('F', Predicates.blocks((Block) GTBlocks.CASING_POLYTETRAFLUOROETHYLENE_PIPE.get()))
                           .where('G', Predicates.blocks(GTBlocks.CASING_STAINLESS_CLEAN.get()))
                           .where('K', PhoenixFissionPredicates.fissionModerators()
                                   .or(PhoenixFissionPredicates.fissionFuelRods())
                                   .or(PhoenixFissionPredicates.fissionCoolers()))
                           .where('M', Predicates.controller(Predicates.blocks(definition.get())))
                           .where('S', Predicates.blocks(GTBlocks.CASING_LAMINATED_GLASS.get()))
                           .build())
                   .model(GTMachineModels.createWorkableCasingMachineModel(
                           PhoenixFission.id("block/fission/fissile_reaction_safe_casing"),
                           GTCEu.id("block/multiblock/fusion_reactor")))
                   .register();
           registerFissionReactor(VVER_REACTOR, VVERReactorMachine.class);
       }

       if (PhoenixFissionConfigs.INSTANCE != null
               && PhoenixFissionConfigs.INSTANCE.fission.rbmkReactorEnabled || GTCEu.isDataGen()) {
           RBMK_REDSTONE_IN = registerTieredMachines(
                   "rbmk_redstone_input",
                   (holder, tier) -> new RBMKRedstoneInputPart(holder, tier),
                   (tier, b) -> b.langValue(GTValues.VNF[tier] + " RBMK Redstone Input")
                           .rotationState(RotationState.ALL)
                           .abilities(new PartAbility[]{PhoenixPartAbility.FISSION_REDSTONE_IN})
                           .colorOverlayTieredHullModel("overlay_pipe_in_emissive", null, "overlay_plasma_hatch_input")
                           .register(),
                   3, 4, 5, 6, 7, 8
           );
       }

       if (PhoenixFissionConfigs.INSTANCE != null
               && PhoenixFissionConfigs.INSTANCE.fission.rbmkReactorEnabled || GTCEu.isDataGen()) {
           RBMK_REDSTONE_OUT = registerTieredMachines(
                   "rbmk_redstone_output",
                   (holder, tier) -> new RBMKRedstoneOutputPart(holder, tier),
                   (tier, b) -> b.langValue(GTValues.VNF[tier] + " RBMK Redstone Output")
                           .rotationState(RotationState.ALL)
                           .abilities(new PartAbility[]{PhoenixPartAbility.FISSION_REDSTONE_OUT})
                           .colorOverlayTieredHullModel("overlay_pipe_out_emissive", null, "overlay_plasma_hatch_input")
                           .register(),
                   3, 4, 5, 6, 7, 8
           );
       }

       STEAM_DRUM_SEPARATOR = PhoenixFission.PHOENIX_REGISTRATE
                       .multiblock("steam_drum_separator", SteamDrumSeparatorMachine::new)
                       .langValue("§bБарабан-сепаратор РБМК")
               .generator(false).regressWhenWaiting(false)
               .recipeModifiers((machine, recipe) -> ModifierFunction.IDENTITY)
               .recipeType(PhoenixRecipeTypes.DRUM_SEPARATOR_RECIPES)
               .appearanceBlock(PhoenixFissionBlocks.FISSILE_HEAT_SAFE_CASING)
               .pattern(definition -> FactoryBlockPattern.start()
                       // Вертикальный цилиндр 5x5, высота 7
                       .aisle("AXXXA", "AGGGA", "AGGGA", "AGGGA", "AGGGA", "AGXGA", "AAGAA")
                       .aisle("GKKKG", "GKAKG", "GAAAG", "GAEAG", "GKAKG", "GEKEG", "AGGGA")
                       .aisle("GKIKG", "GAEAG", "GAAAG", "GEEEG", "GAEAG", "GAEAG", "GGXGG")
                       .aisle("GKKKG", "GKAKG", "GAAAG", "GAEAG", "GKAKG", "GEKEG", "AGGGA")
                       .aisle("AGGGA", "AGMGA", "AGGGA", "AGGGA", "AGGGA", "AGXGA", "AAGAA")
                       .where('A', Predicates.air())
                       .where('E', Predicates.blocks(ChemicalHelper.getBlock(TagPrefix.frameGt, GTMaterials.StainlessSteel)))
//                       .where('G', Predicates.blocks(GTBlocks.STEEL_HULL.get())
                       .where('G', Predicates.blocks(GCYMBlocks.CASING_CORROSION_PROOF.get())
                               .setMinGlobalLimited(15)
                               .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                               .or(Predicates.abilities(PartAbility.INPUT_ENERGY).setMaxGlobalLimited(2)))
                       .where('I', Predicates.abilities(PartAbility.IMPORT_FLUIDS).setExactLimit(1))   // смесь
                       .where('X', Predicates.abilities(PartAbility.EXPORT_FLUIDS).setMinGlobalLimited(2).setMaxGlobalLimited(3)  // пар + вода
                               .or(Predicates.blocks(GCYMBlocks.CASING_CORROSION_PROOF.get())))
                       .where('K', Predicates.blocks(GTBlocks.CASING_POLYTETRAFLUOROETHYLENE_PIPE.get()))
                       .where('M', Predicates.controller(Predicates.blocks(definition.get())))
                       .build())
               .model(GTMachineModels.createWorkableCasingMachineModel(
                       GTCEu.id("block/casings/gcym/corrosion_proof_casing"),
                       GTCEu.id("block/multiblock/gcym/large_autoclave")))
               .register();

       PRESSURE_RELIEF_VALVE = registerTieredMachines(
               "pressure_relief_valve",
               (holder, tier) -> new PressureReliefValvePart(holder, tier),
               (tier, b) -> b.langValue(GTValues.VNF[tier] + " Pressure Relief Valve")
                       .rotationState(RotationState.ALL)
                       .abilities(new PartAbility[]{
                               PhoenixPartAbility.FISSION_PRESSURE_VALVE
                       })
                       .colorOverlayTieredHullModel("overlay_pipe_out_emissive", null, "overlay_plasma_hatch_input")
                       .tooltips(
                               Component.translatable("phoenix_fission.machine.pressure_relief_valve.tooltip"),
                               Component.translatable("phoenix_fission.machine.pressure_relief_valve.tooltip2")
                       )
                       .register(),
               3, 4, 5, 6, 7, 8
       );

       SPENT_FUEL_POOL = PhoenixFission.PHOENIX_REGISTRATE
                       .multiblock("spent_fuel_pool", SpentFuelPoolMachine::new)
                       .langValue("§bБассейн выдержки ОЯТ")
               .generator(false).regressWhenWaiting(false)
               .recipeModifiers((machine, recipe) -> ModifierFunction.IDENTITY)
               .recipeType(PhoenixRecipeTypes.SPENT_FUEL_POOL_RECIPES)
               .appearanceBlock(PhoenixFissionBlocks.FISSILE_HEAT_SAFE_CASING)
               .pattern(definition -> FactoryBlockPattern.start()
                       // 7x3x7 бассейн: дно + вода + открытый верх
                       .aisle("CCCCCCC", "CCCMCCC", "CCCCCCC")
                       .aisle("CCCCCCC", "CWWWWWC", "C.....C")
                       .aisle("CCCCCCC", "CWWWWWC", "C.....C")
                       .aisle("CCCCCCC", "CWWWWWC", "C.....C")  // контроллер в стене
                       .aisle("CCCCCCC", "CWWWWWC", "C.....C")
                       .aisle("CCCCCCC", "CWWWWWC", "C.....C")
                       .aisle("CCCCCCC", "CCCCCCC", "CCCCCCC")
                       .where('C', Predicates.blocks(GTBlocks.LIGHT_CONCRETE.get())
                               .or(Predicates.blocks(GTBlocks.DARK_CONCRETE.get()))
                               .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                               .or(Predicates.abilities(PartAbility.IMPORT_FLUIDS).setMaxGlobalLimited(2))
                               .or(Predicates.abilities(PartAbility.IMPORT_ITEMS).setMaxGlobalLimited(2))
                               .or(Predicates.abilities(PartAbility.EXPORT_ITEMS).setMaxGlobalLimited(2)))
                       .where('W', Predicates.blocks(Blocks.WATER))
                       .where('.', Predicates.air())
                       .where('M', Predicates.controller(Predicates.blocks(definition.get())))
                       .build())
               .model(GTMachineModels.createWorkableCasingMachineModel(
                       GTCEu.id("block/casings/mechanic/machine_casing_assembly_control"),
                       GTCEu.id("block/overlay/machine/overlay_closet")))
               .register();

      THERMOELECTRIC_GENERATOR = PhoenixFission.PHOENIX_REGISTRATE
              .multiblock("thermoelectric_generator", ThermoelectricGeneratorMachine::new)
              .langValue("§bThermoelectric Generator")
              .rotationState(RotationState.ALL)
              .allowExtendedFacing(true)
              .recipeType(PhoenixRecipeTypes.THERMOELECTRIC_GENERATOR_RECIPES)
              .recipeModifiers(ThermoelectricGeneratorMachine::recipeModifier)
              .appearanceBlock(PhoenixFissionBlocks.FISSILE_HEAT_SAFE_CASING)
              .pattern(
                      definition -> FactoryBlockPattern.start(RelativeDirection.LEFT, RelativeDirection.UP, RelativeDirection.BACK)
                  .aisle(new String[]{"ABBBBBA", "BBBCBBB", "BBCCCBB", "BCCGCCB", "BBCCCBB", "BBBCBBB", "ABBBBBA"})
                  .aisle(new String[]{"ABCCCBA", "BBAAABB", "CAAEAAC", "CAESEAC", "CAAEAAC", "BBAAABB", "ABCCCBA"})
                  .aisle(new String[]{"ABCCCBA", "BBAAABB", "CAAEAAC", "CAESEAC", "CAAEAAC", "BBAAABB", "ABCCCBA"})
                  .aisle(new String[]{"ABCCCBA", "BBAAABB", "CAAEAAC", "CAESEAC", "CAAEAAC", "BBAAABB", "ABCCCBA"})
                  .aisle(new String[]{"ABCCCBA", "BBAAABB", "CAAEAAC", "CAESEAC", "CAAEAAC", "BBAAABB", "ABCCCBA"})
                  .setRepeatable(1, 20)
                  .aisle(new String[]{"ABBBBBA", "BBBCBBB", "BBCCCBB", "BCCCCCB", "BBCCCBB", "BBBCBBB", "ABBBBBA"})
                  .where('A', Predicates.any())
                  .where('B', Predicates.blocks(new Block[]{(Block)PhoenixFissionBlocks.FISSILE_REACTION_SAFE_CASING.get()}))
                  .where(
                     'C',
                     Predicates.blocks(new Block[]{(Block)PhoenixFissionBlocks.FISSILE_HEAT_SAFE_CASING.get()})
                        .setMinGlobalLimited(6)
                        .or(Predicates.abilities(new PartAbility[]{PartAbility.IMPORT_ITEMS}))
                        .or(Predicates.abilities(new PartAbility[]{PartAbility.EXPORT_ITEMS}))
                        .or(Predicates.abilities(new PartAbility[]{PartAbility.IMPORT_FLUIDS}))
                        .or(Predicates.abilities(new PartAbility[]{PartAbility.EXPORT_FLUIDS}))
                        .or(Predicates.abilities(new PartAbility[]{PartAbility.OUTPUT_ENERGY}))
                  )
                  .where('E', Predicates.blocks(new Block[]{ChemicalHelper.getBlock(TagPrefix.frameGt, GTMaterials.Steel)}))
                  .where('S', Predicates.blocks(new Block[]{(Block)PhoenixFissionBlocks.FISSILE_SAFE_GEARBOX_CASING.get()}))
                  .where('G', Predicates.controller(Predicates.blocks(new IMachineBlock[]{definition.get()})))
                  .build()
            )
            .workableCasingModel(PhoenixFission.id("block/fission/fissile_heat_safe_casing"), GTCEu.id("block/multiblock/fusion_reactor"))
         .shapeInfos(
            definition -> {
                List shapeInfos = new ArrayList<>();

               for (int length = 1; length <= 20; length++) {
                  ShapeInfoBuilder builder = MultiblockShapeInfo.builder()
                              .where('G', definition, Direction.NORTH)
                              .where('B', PhoenixFissionBlocks.FISSILE_REACTION_SAFE_CASING.getDefaultState())
                              .where('C', PhoenixFissionBlocks.FISSILE_HEAT_SAFE_CASING.getDefaultState())
                              .where('S', PhoenixFissionBlocks.FISSILE_SAFE_GEARBOX_CASING.getDefaultState())
                              .where('E', ChemicalHelper.getBlock(TagPrefix.frameGt, GTMaterials.Steel).defaultBlockState())
                              .where('I', GTMachines.ITEM_IMPORT_BUS[1], Direction.NORTH)
                              .where('O', GTMachines.ITEM_EXPORT_BUS[1], Direction.NORTH)
                              .where('P', GTMachines.FLUID_IMPORT_HATCH[1], Direction.NORTH)
                              .where('Q', GTMachines.FLUID_EXPORT_HATCH[1], Direction.NORTH)
                              .where('Z', GTMachines.ENERGY_OUTPUT_HATCH[1], Direction.SOUTH)
                              .where('A', Blocks.AIR.defaultBlockState())
                              .aisle("ABBBBBA", "BBBCBBB", "BBCCCBB", "BCCGCCB", "BBCCCBB", "BBBCBBB", "ABBBBBA")
                           .aisle("ABCCCBA", "BBAAABB", "CAAEAAC", "CAESEAC", "CAAEAAC", "BBAAABB", "ABCCCBA")
                        .aisle("ABCCCBA", "BBAAABB", "CAAEAAC", "CAESEAC", "CAAEAAC", "BBAAABB", "ABCCCBA")
                     .aisle("ABCCCBA", "BBAAABB", "CAAEAAC", "CAESEAC", "CAAEAAC", "BBAAABB", "ABCCCBA");

                  for (int i = 0; i < length; i++) {
                     builder.aisle("ABCCCBA", "BBAAABB", "CAAEAAC", "CAESEAC", "CAAEAAC", "BBAAABB", "ABCCCBA");
                  }

                  builder.aisle("ABBBBBA", "BBBCBBB", "BBCCCBB", "BCCCCCB", "BBCCCBB", "BBBCBBB", "ABBBBBA");
                  shapeInfos.add(builder.build());
               }

               return shapeInfos;
            }
         )
         .register();
   }

   public record FissionReactorEntry(MultiblockMachineDefinition definition, Class<? extends FissionWorkableElectricMultiblockMachine> machineClass) {
   }
}

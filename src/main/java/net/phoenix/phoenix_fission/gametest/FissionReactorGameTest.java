package net.phoenix.phoenix_fission.gametest;

import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.MultiblockState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.phoenix.phoenix_fission.api.block.FissionCoolerBlock;
import net.phoenix.phoenix_fission.api.block.FissionFuelRodBlock;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.managers.FissionComponentManager;
import net.phoenix.phoenix_fission.common.PhoenixFissionMachines;
import net.phoenix.phoenix_fission.common.data.block.PhoenixFissionGameTestFixtures;

@PrefixGameTestTemplate(false)
public class FissionReactorGameTest {
   private static final BlockPos CONTROLLER_POS = new BlockPos(7, 7, 7);

   @GameTest(templateNamespace = "phoenix_fission", template = "pressurized_reactor", timeoutTicks = 400)
   public static void pressurizedReactorFormsAndDetectsComponents(GameTestHelper helper) {
      BlockState controllerState = PhoenixFissionMachines.PRESSURIZED_FISSION_REACTOR.defaultBlockState();
      helper.setBlock(CONTROLLER_POS, controllerState);
      helper.runAtTickTime(5L, () -> {
         if (!(MetaMachine.getMachine(helper.getLevel(), helper.absolutePos(CONTROLLER_POS)) instanceof FissionWorkableElectricMultiblockMachine reactor)) {
            helper.fail("Controller position did not resolve to a FissionWorkableElectricMultiblockMachine");
         } else {
            reactor.setFrontFacing(Direction.NORTH);
            BlockPattern pattern = (BlockPattern)PhoenixFissionMachines.PRESSURIZED_FISSION_REACTOR.getPatternFactory().get();
            Player fakePlayer = helper.makeMockPlayer();
            pattern.autoBuild(fakePlayer, reactor.getMultiblockState());
            if (pattern.checkPatternAt(reactor.getMultiblockState(), false)) {
               reactor.onStructureFormed();
            }

            BlockState fuelRodState = ((FissionFuelRodBlock)PhoenixFissionGameTestFixtures.GAMETEST_FUEL_ROD.get()).defaultBlockState();
            BlockPos controllerAbs = helper.absolutePos(CONTROLLER_POS);
            ServerLevel level = helper.getLevel();
            MutableBlockPos cursor = new MutableBlockPos();
            boolean swapped = false;

            label48:
            for (int dx = -6; dx <= 6; dx++) {
               for (int dy = -6; dy <= 6; dy++) {
                  for (int dz = -6; dz <= 6; dz++) {
                     cursor.set(controllerAbs.getX() + dx, controllerAbs.getY() + dy, controllerAbs.getZ() + dz);
                     if (level.getBlockState(cursor).getBlock() instanceof FissionCoolerBlock) {
                        level.setBlock(cursor, fuelRodState, 3);
                        swapped = true;
                        break label48;
                     }
                  }
               }
            }

            if (!swapped) {
               helper.fail("autoBuild produced no FissionCoolerBlock within radius 6 of the controller to swap to a fuel rod");
            } else {
               if (pattern.checkPatternAt(reactor.getMultiblockState(), false)) {
                  reactor.onStructureFormed();
               }
            }
         }
      });
      helper.runAtTickTime(
         20L,
         () -> {
            if (MetaMachine.getMachine(helper.getLevel(), helper.absolutePos(CONTROLLER_POS)) instanceof FissionWorkableElectricMultiblockMachine reactor) {
               BlockPattern pattern = (BlockPattern)PhoenixFissionMachines.PRESSURIZED_FISSION_REACTOR.getPatternFactory().get();
               if (!reactor.isFormed() && pattern.checkPatternAt(reactor.getMultiblockState(), false)) {
                  reactor.onStructureFormed();
               }

               if (!reactor.isFormed()) {
                  MultiblockState state = reactor.getMultiblockState();
                  String detail = "no error info available";
                  if (state != null && state.hasError() && state.error != null) {
                     BlockPos origin = helper.absolutePos(BlockPos.ZERO);
                     BlockPos relative = state.error.getPos().subtract(origin);
                     detail = "at world " + state.error.getPos() + " (local " + relative + "): " + state.error.getErrorInfo().getString();
                  }

                  helper.fail("Reactor did not form after autoBuild (" + detail + ")");
               } else {
                  FissionComponentManager comp = reactor.getComponentManager();
                  if (!comp.getActiveFuelRods().isEmpty() && !comp.getActiveCoolers().isEmpty() && !comp.getActiveModerators().isEmpty()) {
                     double heatBefore = reactor.getHeat();
                     reactor.getRecipeLogic().setWorkingEnabled(true);
                     helper.runAtTickTime(
                        80L,
                        () -> {
                           double heatAfter = reactor.getHeat();
                           if (!(heatAfter > heatBefore)) {
                              helper.fail(
                                 "Expected reactor heat to rise once running with fuel rods installed (before=" + heatBefore + ", after=" + heatAfter + ")"
                              );
                           } else {
                              helper.succeed();
                           }
                        }
                     );
                  } else {
                     helper.fail(
                        "Reactor formed but component manager saw fuelRods="
                           + comp.getActiveFuelRods().size()
                           + " coolers="
                           + comp.getActiveCoolers().size()
                           + " moderators="
                           + comp.getActiveModerators().size()
                     );
                  }
               }
            } else {
               helper.fail("Controller position did not resolve to a FissionWorkableElectricMultiblockMachine");
            }
         }
      );
   }

   @GameTest(templateNamespace = "phoenix_fission", template = "pressurized_reactor", timeoutTicks = 400)
   public static void noOverheatSpikeWhenFuelWithdrawalFails(GameTestHelper helper) {
      BlockState controllerState = PhoenixFissionMachines.PRESSURIZED_FISSION_REACTOR.defaultBlockState();
      helper.setBlock(CONTROLLER_POS, controllerState);
      helper.runAtTickTime(5L, () -> {
         if (!(MetaMachine.getMachine(helper.getLevel(), helper.absolutePos(CONTROLLER_POS)) instanceof FissionWorkableElectricMultiblockMachine reactor)) {
            helper.fail("Controller position did not resolve to a FissionWorkableElectricMultiblockMachine");
         } else {
            reactor.setFrontFacing(Direction.NORTH);
            BlockPattern pattern = (BlockPattern)PhoenixFissionMachines.PRESSURIZED_FISSION_REACTOR.getPatternFactory().get();
            Player fakePlayer = helper.makeMockPlayer();
            pattern.autoBuild(fakePlayer, reactor.getMultiblockState());
            if (pattern.checkPatternAt(reactor.getMultiblockState(), false)) {
               reactor.onStructureFormed();
            }

            BlockState fuelRodState = ((FissionFuelRodBlock)PhoenixFissionGameTestFixtures.GAMETEST_FUEL_ROD.get()).defaultBlockState();
            BlockPos controllerAbs = helper.absolutePos(CONTROLLER_POS);
            ServerLevel level = helper.getLevel();
            MutableBlockPos cursor = new MutableBlockPos();
            boolean swapped = false;

            label48:
            for (int dx = -6; dx <= 6; dx++) {
               for (int dy = -6; dy <= 6; dy++) {
                  for (int dz = -6; dz <= 6; dz++) {
                     cursor.set(controllerAbs.getX() + dx, controllerAbs.getY() + dy, controllerAbs.getZ() + dz);
                     if (level.getBlockState(cursor).getBlock() instanceof FissionCoolerBlock) {
                        level.setBlock(cursor, fuelRodState, 3);
                        swapped = true;
                        break label48;
                     }
                  }
               }
            }

            if (!swapped) {
               helper.fail("autoBuild produced no FissionCoolerBlock within radius 6 of the controller to swap to a fuel rod");
            } else {
               if (pattern.checkPatternAt(reactor.getMultiblockState(), false)) {
                  reactor.onStructureFormed();
               }
            }
         }
      });
      helper.runAtTickTime(
         20L,
         () -> {
            if (MetaMachine.getMachine(helper.getLevel(), helper.absolutePos(CONTROLLER_POS)) instanceof FissionWorkableElectricMultiblockMachine reactor) {
               BlockPattern pattern = (BlockPattern)PhoenixFissionMachines.PRESSURIZED_FISSION_REACTOR.getPatternFactory().get();
               if (!reactor.isFormed() && pattern.checkPatternAt(reactor.getMultiblockState(), false)) {
                  reactor.onStructureFormed();
               }

               FissionComponentManager comp = reactor.getComponentManager();
               if (reactor.isFormed() && !comp.getActiveFuelRods().isEmpty()) {
                  reactor.setReactivityFactor(1.0);
                  String fuelKey = comp.getActiveFuelRods().get(0).getName();
                  reactor.fuelRemainderPerType.put(fuelKey, 1.0E9);
                  double maxSafeHeat = reactor.getMaxSafeHeatHU();
                  reactor.getThermalManager().tickThermalLogic(true);
                  if (reactor.getHeat() > maxSafeHeat) {
                     helper.fail(
                        "A failed fuel withdrawal forced heat ("
                           + reactor.getHeat()
                           + ") above maxSafeHeatHU ("
                           + maxSafeHeat
                           + ") - the withdrawal-failure heat spike regressed"
                     );
                  } else {
                     helper.succeed();
                  }
               } else {
                  helper.fail("Reactor did not form with at least one fuel rod installed");
               }
            } else {
               helper.fail("Controller position did not resolve to a FissionWorkableElectricMultiblockMachine");
            }
         }
      );
   }
}

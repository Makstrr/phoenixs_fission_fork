package net.phoenix.phoenix_fission.common.data.block;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.tterrag.registrate.builders.BlockBuilder;
import com.tterrag.registrate.util.entry.BlockEntry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.api.PhoenixAPI;
import net.phoenix.phoenix_fission.api.block.FissionCoolerBlock;
import net.phoenix.phoenix_fission.api.block.FissionFuelRodBlock;
import net.phoenix.phoenix_fission.api.block.FissionModeratorBlock;
import net.phoenix.phoenix_fission.api.block.iface.IFissionCoolerType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionFuelRodType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionModeratorType;
import org.jetbrains.annotations.NotNull;

public class PhoenixFissionGameTestFixtures {
   public static final String FUEL_ROD_ID = "gametest_fuel_rod";
   public static final String COOLER_ID = "gametest_cooler";
   public static final String MODERATOR_ID = "gametest_moderator";
   public static BlockEntry<FissionFuelRodBlock> GAMETEST_FUEL_ROD = null;
   public static BlockEntry<FissionCoolerBlock> GAMETEST_COOLER = null;
   public static BlockEntry<FissionModeratorBlock> GAMETEST_MODERATOR = null;

   private static boolean enabled() {
      String namespaces = System.getProperty("forge.enabledGameTestNamespaces", "");
      return GTCEu.isDataGen() || namespaces.contains("phoenix_fission");
   }

   public static void init() {
      if (enabled()) {
         IFissionFuelRodType fuelRodType = new PhoenixFissionGameTestFixtures.GameTestFuelRodType();
         GAMETEST_FUEL_ROD = ((BlockBuilder)PhoenixFission.PHOENIX_REGISTRATE
               .block("gametest_fuel_rod", props -> new FissionFuelRodBlock(props, fuelRodType))
               .initialProperties(() -> Blocks.IRON_BLOCK)
               .blockstate(
                  (ctx, prov) -> prov.simpleBlock((Block)ctx.getEntry(), prov.models().cubeAll(ctx.getName(), PhoenixFission.id("block/fission/cooler_base")))
               )
               .lang("GameTest Fuel Rod")
               .item(BlockItem::new)
               .build())
            .register();
         PhoenixAPI.FISSION_FUEL_RODS.put(fuelRodType, GAMETEST_FUEL_ROD::get);
         IFissionCoolerType coolerType = new PhoenixFissionGameTestFixtures.GameTestCoolerType();
         GAMETEST_COOLER = ((BlockBuilder)PhoenixFission.PHOENIX_REGISTRATE
               .block("gametest_cooler", props -> new FissionCoolerBlock(props, coolerType))
               .initialProperties(() -> Blocks.IRON_BLOCK)
               .blockstate(
                  (ctx, prov) -> prov.simpleBlock((Block)ctx.getEntry(), prov.models().cubeAll(ctx.getName(), PhoenixFission.id("block/fission/cooler_base")))
               )
               .lang("GameTest Cooler")
               .item(BlockItem::new)
               .build())
            .register();
         PhoenixAPI.FISSION_COOLERS.put(coolerType, GAMETEST_COOLER::get);
         IFissionModeratorType moderatorType = new PhoenixFissionGameTestFixtures.GameTestModeratorType();
         GAMETEST_MODERATOR = ((BlockBuilder)PhoenixFission.PHOENIX_REGISTRATE
               .block("gametest_moderator", props -> new FissionModeratorBlock(props, moderatorType))
               .initialProperties(() -> Blocks.IRON_BLOCK)
               .blockstate(
                  (ctx, prov) -> prov.simpleBlock(
                     (Block)ctx.getEntry(), prov.models().cubeAll(ctx.getName(), PhoenixFission.id("block/fission/moderator_base"))
                  )
               )
               .lang("GameTest Moderator")
               .item(BlockItem::new)
               .build())
            .register();
         PhoenixAPI.FISSION_MODERATORS.put(moderatorType, GAMETEST_MODERATOR::get);
      }
   }

   private static final class GameTestCoolerType implements IFissionCoolerType {
      @NotNull
      @Override
      public String getName() {
         return "gametest_cooler";
      }

      @Override
      public int getCoolerTemperature() {
         return 0;
      }

      @NotNull
      @Override
      public String getRequiredCoolantMaterialId() {
         return "none";
      }

      @Override
      public int getCoolantUsagePerTick() {
         return 0;
      }

      @Override
      public double getFlatCoolingHUt() {
         return 50.0;
      }

      @Override
      public boolean isPassive() {
         return true;
      }

      @Override
      public Material getMaterial() {
         return GTMaterials.NULL;
      }

      @Override
      public ResourceLocation getTexture() {
         return PhoenixFission.id("block/fission/cooler_base");
      }
   }

   private static final class GameTestFuelRodType implements IFissionFuelRodType {
      @NotNull
      @Override
      public String getName() {
         return "gametest_fuel_rod";
      }

      @Override
      public int getBaseHeatProduction() {
         return 100;
      }

      @NotNull
      @Override
      public String getFuelKey() {
         return "minecraft:coal";
      }

      @NotNull
      @Override
      public String getOutputKey() {
         return "minecraft:charcoal";
      }

      @Override
      public int getDurationTicks() {
         return 200;
      }

      @Override
      public int getAmountPerCycle() {
         return 1;
      }

      @Override
      public ResourceLocation getTexture() {
         return PhoenixFission.id("block/fission/cooler_base");
      }
   }

   private static final class GameTestModeratorType implements IFissionModeratorType {
      @NotNull
      @Override
      public String getName() {
         return "gametest_moderator";
      }

      @Override
      public int getEUBoost() {
         return 10;
      }

      @Override
      public int getFuelDiscount() {
         return 5;
      }

      @Override
      public double getHeatMultiplier() {
         return 1.0;
      }

      @Override
      public int getParallelBonus() {
         return 0;
      }

      @Override
      public Material getMaterial() {
         return GTMaterials.NULL;
      }

      @Override
      public ResourceLocation getTexture() {
         return PhoenixFission.id("block/fission/moderator_base");
      }
   }
}

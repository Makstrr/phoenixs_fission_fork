package net.phoenix.phoenix_fission.api.pattern;

import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.lowdragmc.lowdraglib.utils.BlockInfo;
import com.tterrag.registrate.util.entry.BlockEntry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
import net.phoenix.phoenix_fission.common.data.block.PhoenixFissionBlocks;

public class PhoenixFissionPredicates {
   private static BlockInfo emptyComponentFallback() {
      BlockEntry<Block> reg = PhoenixFissionBlocks.EMPTY_REACTOR_COMPONENT;
      if (reg == null) {
         return BlockInfo.fromBlockState(Blocks.IRON_BLOCK.defaultBlockState());
      }

      Block block = (Block)reg.get();
      return block == null ? BlockInfo.fromBlockState(Blocks.IRON_BLOCK.defaultBlockState()) : BlockInfo.fromBlockState(block.defaultBlockState());
   }

   private static <B> B safeGet(Supplier<B> supplier) {
      if (supplier == null) {
         return null;
      }

      try {
         return supplier.get();
      } catch (Exception e) {
         return null;
      }
   }

   public static TraceabilityPredicate fissionCoolers() {
      return new TraceabilityPredicate(
            blockWorldState -> {
               BlockState blockState = blockWorldState.getBlockState();
               Block emptyBlock = safeGet(PhoenixFissionBlocks.EMPTY_REACTOR_COMPONENT);
               if (PhoenixAPI.FISSION_COOLERS.isEmpty() && emptyBlock != null && blockState.is(emptyBlock)) {
                  return true;
               }

               for (Entry<IFissionCoolerType, Supplier<FissionCoolerBlock>> entry : PhoenixAPI.FISSION_COOLERS.entrySet()) {
                  FissionCoolerBlock block = safeGet(entry.getValue());
                  if (block != null && blockState.is(block)) {
                     List<IFissionCoolerType> componentList = (List<IFissionCoolerType>)blockWorldState.getMatchContext()
                        .getOrPut("CoolerTypes", new ArrayList());
                     componentList.add(entry.getKey());
                     return true;
                  }
               }

               return false;
            },
            () -> {
               BlockInfo[] infos = PhoenixAPI.FISSION_COOLERS
                  .entrySet()
                  .stream()
                  .sorted(Comparator.comparing(e -> e.getKey().getName()))
                  .map(e -> safeGet(e.getValue()))
                  .filter(Objects::nonNull)
                  .map(b -> BlockInfo.fromBlockState(b.defaultBlockState()))
                  .toArray(BlockInfo[]::new);
               return infos.length > 0 ? infos : new BlockInfo[]{emptyComponentFallback()};
            }
         )
         .addTooltips(new Component[]{Component.translatable("phoenix.multiblock.pattern.info.multiple_coolers")});
   }

   public static TraceabilityPredicate fissionBlankets() {
      return new TraceabilityPredicate(
            blockWorldState -> {
               BlockState blockState = blockWorldState.getBlockState();
               Block emptyBlock = safeGet(PhoenixFissionBlocks.EMPTY_REACTOR_COMPONENT);
               if (PhoenixAPI.FISSION_BLANKETS.isEmpty() && emptyBlock != null && blockState.is(emptyBlock)) {
                  return true;
               }

               for (Entry<IFissionBlanketType, Supplier<FissionBlanketBlock>> entry : PhoenixAPI.FISSION_BLANKETS.entrySet()) {
                  FissionBlanketBlock block = safeGet(entry.getValue());
                  if (block != null && blockState.is(block)) {
                     List<IFissionBlanketType> componentList = (List<IFissionBlanketType>)blockWorldState.getMatchContext()
                        .getOrPut("BlanketTypes", new ArrayList());
                     componentList.add(entry.getKey());
                     return true;
                  }
               }

               return false;
            },
            () -> {
               BlockInfo[] infos = PhoenixAPI.FISSION_BLANKETS
                  .entrySet()
                  .stream()
                  .sorted(Comparator.comparing(e -> e.getKey().getName()))
                  .map(e -> safeGet(e.getValue()))
                  .filter(Objects::nonNull)
                  .map(b -> BlockInfo.fromBlockState(b.defaultBlockState()))
                  .toArray(BlockInfo[]::new);
               return infos.length > 0 ? infos : new BlockInfo[]{emptyComponentFallback()};
            }
         )
         .addTooltips(new Component[]{Component.translatable("phoenix.multiblock.pattern.info.multiple_blankets")});
   }

   public static TraceabilityPredicate fissionFuelRods() {
      return new TraceabilityPredicate(
            blockWorldState -> {
               BlockState blockState = blockWorldState.getBlockState();
               Block emptyBlock = safeGet(PhoenixFissionBlocks.EMPTY_REACTOR_COMPONENT);
               if (PhoenixAPI.FISSION_FUEL_RODS.isEmpty() && emptyBlock != null && blockState.is(emptyBlock)) {
                  return true;
               }

               for (Entry<IFissionFuelRodType, Supplier<FissionFuelRodBlock>> entry : PhoenixAPI.FISSION_FUEL_RODS.entrySet()) {
                  FissionFuelRodBlock block = safeGet(entry.getValue());
                  if (block != null && blockState.is(block)) {
                     List<IFissionFuelRodType> componentList = (List<IFissionFuelRodType>)blockWorldState.getMatchContext()
                        .getOrPut("FuelRodTypes", new ArrayList());
                     componentList.add(entry.getKey());
                     return true;
                  }
               }

               return false;
            },
            () -> {
               BlockInfo[] infos = PhoenixAPI.FISSION_FUEL_RODS
                  .entrySet()
                  .stream()
                  .sorted(Comparator.comparing(e -> e.getKey().getName()))
                  .map(e -> safeGet(e.getValue()))
                  .filter(Objects::nonNull)
                  .map(b -> BlockInfo.fromBlockState(b.defaultBlockState()))
                  .toArray(BlockInfo[]::new);
               return infos.length > 0 ? infos : new BlockInfo[]{emptyComponentFallback()};
            }
         )
         .addTooltips(new Component[]{Component.translatable("phoenix.multiblock.pattern.info.multiple_fuel_rods")});
   }

   public static TraceabilityPredicate fissionModerators() {
      return new TraceabilityPredicate(
            blockWorldState -> {
               BlockState blockState = blockWorldState.getBlockState();
               Block emptyBlock = safeGet(PhoenixFissionBlocks.EMPTY_REACTOR_COMPONENT);
               if (PhoenixAPI.FISSION_MODERATORS.isEmpty() && emptyBlock != null && blockState.is(emptyBlock)) {
                  return true;
               }

               for (Entry<IFissionModeratorType, Supplier<FissionModeratorBlock>> entry : PhoenixAPI.FISSION_MODERATORS.entrySet()) {
                  FissionModeratorBlock block = safeGet(entry.getValue());
                  if (block != null && blockState.is(block)) {
                     List<IFissionModeratorType> componentList = (List<IFissionModeratorType>)blockWorldState.getMatchContext()
                        .getOrPut("ModeratorTypes", new ArrayList());
                     componentList.add(entry.getKey());
                     return true;
                  }
               }

               return false;
            },
            () -> {
               BlockInfo[] infos = PhoenixAPI.FISSION_MODERATORS
                  .entrySet()
                  .stream()
                  .sorted(Comparator.comparing(e -> e.getKey().getName()))
                  .map(e -> safeGet(e.getValue()))
                  .filter(Objects::nonNull)
                  .map(b -> BlockInfo.fromBlockState(b.defaultBlockState()))
                  .toArray(BlockInfo[]::new);
               return infos.length > 0 ? infos : new BlockInfo[]{emptyComponentFallback()};
            }
         )
         .addTooltips(new Component[]{Component.translatable("phoenix.multiblock.pattern.info.multiple_moderators")});
   }

   public static TraceabilityPredicate msrCoreLiner() {
      return new TraceabilityPredicate(
            blockWorldState -> {
               BlockState blockState = blockWorldState.getBlockState();
               Block emptyBlock = safeGet(PhoenixFissionBlocks.EMPTY_REACTOR_COMPONENT);
               if (PhoenixAPI.MSR_LINERS.isEmpty() && emptyBlock != null && blockState.is(emptyBlock)) {
                  return true;
               }

               for (Entry<IMSRCoreLinerType, Supplier<MSRCoreLinerBlock>> entry : PhoenixAPI.MSR_LINERS.entrySet()) {
                  MSRCoreLinerBlock block = safeGet(entry.getValue());
                  if (block != null && blockState.is(block)) {
                     IMSRCoreLinerType type = entry.getKey();
                     blockWorldState.getMatchContext().increment("MSRLinerCount", 1);
                     List<IMSRCoreLinerType> componentList = (List<IMSRCoreLinerType>)blockWorldState.getMatchContext().getOrPut("LinerTypes", new ArrayList());
                     componentList.add(type);
                     return true;
                  }
               }

               return false;
            },
            () -> {
               BlockInfo[] infos = PhoenixAPI.MSR_LINERS
                  .entrySet()
                  .stream()
                  .sorted(Comparator.comparing(e -> e.getKey().getName()))
                  .map(e -> safeGet(e.getValue()))
                  .filter(Objects::nonNull)
                  .map(b -> BlockInfo.fromBlockState(b.defaultBlockState()))
                  .toArray(BlockInfo[]::new);
               return infos.length > 0 ? infos : new BlockInfo[]{emptyComponentFallback()};
            }
         )
         .addTooltips(new Component[]{Component.translatable("phoenix.multiblock.pattern.info.multiple_liners")});
   }
}

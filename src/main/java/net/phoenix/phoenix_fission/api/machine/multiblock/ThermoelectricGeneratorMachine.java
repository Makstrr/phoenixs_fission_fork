package net.phoenix.phoenix_fission.api.machine.multiblock;

import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.fluids.store.FluidStorageKeys;
import com.gregtechceu.gtceu.api.gui.fancy.TabsWidget;
import com.gregtechceu.gtceu.api.machine.ConditionalSubscriptionHandler;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.ITieredMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.machine.multiblock.part.EnergyHatchPartMachine;
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder;
import com.gregtechceu.gtceu.utils.GTUtil;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.phoenix.phoenix_fission.client.gui.ThermoelectricGeneratorFancyUIWidget;
import net.phoenix.phoenix_fission.client.gui.ThermoelectricGeneratorMathPage;
import net.phoenix.phoenix_fission.common.data.block.PhoenixFissionBlocks;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ThermoelectricGeneratorMachine extends WorkableElectricMultiblockMachine implements ITieredMachine {
   protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
      ThermoelectricGeneratorMachine.class, WorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER
   );
   @DescSynced
   @Persisted
   private int length = 0;
   @Persisted
   @DescSynced
   private int dynamoTier = 3;
   @Persisted
   @DescSynced
   private int heat = 0;
   @Persisted
   @DescSynced
   private int cooldownTicks = 0;
   @Persisted
   @DescSynced
   private boolean heliumActive = false;
   @Persisted
   @DescSynced
   private long maxHatchOutput = 0L;
   protected final ConditionalSubscriptionHandler updateHandler = new ConditionalSubscriptionHandler(this, this::updateLogic, this::isFormed);

   public ThermoelectricGeneratorMachine(IMachineBlockEntity holder) {
      super(holder, new Object[0]);
   }

   @NotNull
   public ManagedFieldHolder getFieldHolder() {
      return MANAGED_FIELD_HOLDER;
   }

   public void onStructureFormed() {
      super.onStructureFormed();
      this.calculateExchangerLength();
      this.detectDynamoTier();
      this.updateHandler.updateSubscription();
      this.getRecipeLogic().updateTickSubscription();
      if (!Objects.requireNonNull(this.getLevel()).isClientSide) {
         this.markDirty();
         this.getLevel().sendBlockUpdated(this.getPos(), this.getBlockState(), this.getBlockState(), 3);
      }
   }

   private void calculateExchangerLength() {
      if (this.getLevel() != null) {
         int validLayers = 0;
         Direction back = this.getFrontFacing().getOpposite();

         for (int depth = 1; depth <= 30; depth++) {
            BlockPos scanPos = this.getPos().relative(back, depth);
            Block blockAtCenter = this.getLevel().getBlockState(scanPos).getBlock();
            if (this.isExchangerLayerBlock(blockAtCenter)) {
               validLayers++;
            } else if (depth > 5) {
               break;
            }
         }

         this.length = Math.max(1, validLayers);
      }
   }

   protected boolean isExchangerLayerBlock(Block block) {
      return block == PhoenixFissionBlocks.FISSILE_SAFE_GEARBOX_CASING.get();
   }

   private void detectDynamoTier() {
      int detectedTier = 0;
      long totalPower = 0L;

      for (IMultiPart part : this.getParts()) {
         if (part instanceof EnergyHatchPartMachine hatch) {
            IEnergyContainer container = hatch.energyContainer;
            if (container != null) {
               long voltage = container.getOutputVoltage();
               long amperage = container.getOutputAmperage();
               if (voltage > 0L && amperage > 0L) {
                  detectedTier = Math.max(detectedTier, GTUtil.getFloorTierByVoltage(voltage));
                  totalPower += voltage * amperage;
               }
            }
         }
      }

      if (this.dynamoTier != detectedTier || this.maxHatchOutput != totalPower) {
         this.dynamoTier = detectedTier;
         this.maxHatchOutput = totalPower;
         if (this.isFormed() && this.getLevel() != null && !this.getLevel().isClientSide) {
            this.markDirty();
            this.getLevel().sendBlockUpdated(this.getPos(), this.getBlockState(), this.getBlockState(), 3);
         }
      }
   }

   public int getTier() {
      return this.isFormed() ? this.dynamoTier : 0;
   }

   public static ModifierFunction recipeModifier(@NotNull MetaMachine machine, @NotNull GTRecipe recipe) {
      if (machine instanceof ThermoelectricGeneratorMachine exchanger) {
         double multiplier = 1.5 + Math.max(0, exchanger.getLength() - 1) * 0.25;
         if (exchanger.heliumActive) {
            multiplier *= 2.0;
         }

         return ModifierFunction.builder().eutMultiplier(multiplier * multiplier).build();
      } else {
         return ModifierFunction.IDENTITY;
      }
   }

   protected void updateLogic() {
      if (this.getLevel() != null && !this.getLevel().isClientSide) {
         if (this.getOffsetTimer() % 20L == 0L) {
            this.detectDynamoTier();
         }

         if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
            if (this.getRecipeLogic().isWorking()) {
               this.getRecipeLogic().interruptRecipe();
            }
         } else {
            if (this.getRecipeLogic().isWorking()) {
               if (this.getOffsetTimer() % 20L == 0L) {
                  if (this.consumeColdCoolant()) {
                     this.heat = Math.max(0, this.heat - 5);
                  } else {
                     this.heat += 10;
                     if (this.heat >= 100) {
                        this.heat = 100;
                        this.cooldownTicks = 600;
                        this.getRecipeLogic().interruptRecipe();
                     }
                  }
               }
            } else if (this.getOffsetTimer() % 20L == 0L && this.heat > 0) {
               this.heat--;
            }
         }
      }
   }

   private boolean consumeColdCoolant() {
      int effectiveLength = Math.max(1, this.length);
      PhoenixFissionConfigs.ThermoelectricGeneratorConfigs cfg = PhoenixFissionConfigs.INSTANCE.fission.thermoelectricGenerator;
      int coolantAmount = (int)(Math.max(1, cfg.baseCoolantAmount) * (1.0 + (effectiveLength - 1) * 0.2));
      int heliumAmount = (int)(25.0 * (1.0 + (effectiveLength - 1) * 0.2));
      FluidStack heliumInput = GTMaterials.Helium.getFluid(FluidStorageKeys.LIQUID, heliumAmount);
      FluidStack heliumOutput = GTMaterials.Helium.getFluid(heliumAmount);
      GTRecipe heliumRecipe = GTRecipeBuilder.ofRaw().inputFluids(heliumInput).outputFluids(heliumOutput).buildRawRecipe();
      if (RecipeHelper.matchRecipe(this, heliumRecipe).isSuccess()
         && RecipeHelper.handleRecipeIO(this, heliumRecipe, IO.IN, this.getRecipeLogic().getChanceCaches()).isSuccess()) {
         this.heliumActive = true;
         return RecipeHelper.handleRecipeIO(this, heliumRecipe, IO.OUT, this.getRecipeLogic().getChanceCaches()).isSuccess();
      } else {
         this.heliumActive = false;
         FluidStack coldIn = resolveConfiguredFluid(cfg.coldCoolantFluidId, coolantAmount);
         FluidStack hotOut = resolveConfiguredFluid(cfg.hotCoolantFluidId, coolantAmount);
         if (coldIn != null && hotOut != null) {
            GTRecipe coolantRecipe = GTRecipeBuilder.ofRaw().inputFluids(coldIn).outputFluids(hotOut).buildRawRecipe();
            return RecipeHelper.matchRecipe(this, coolantRecipe).isSuccess()
                  && RecipeHelper.handleRecipeIO(this, coolantRecipe, IO.IN, this.getRecipeLogic().getChanceCaches()).isSuccess()
               ? RecipeHelper.handleRecipeIO(this, coolantRecipe, IO.OUT, this.getRecipeLogic().getChanceCaches()).isSuccess()
               : false;
         } else {
            return false;
         }
      }
   }

   @Nullable
   private static FluidStack resolveConfiguredFluid(String id, int amount) {
      ResourceLocation rl = ResourceLocation.tryParse(id);
      if (rl == null) {
         return null;
      }

      Fluid fluid = (Fluid)ForgeRegistries.FLUIDS.getValue(rl);
      return fluid != null && fluid != Fluids.EMPTY ? new FluidStack(fluid, Math.max(1, amount)) : null;
   }

   @OnlyIn(Dist.CLIENT)
   public void attachSideTabs(TabsWidget tabs) {
      super.attachSideTabs(tabs);
      tabs.attachSubTab(new ThermoelectricGeneratorMathPage(this));
   }

   @NotNull
   public ModularUI createUI(@NotNull Player entityPlayer) {
      return new ModularUI(198, 208, this, entityPlayer).widget(new ThermoelectricGeneratorFancyUIWidget(this, 198, 208));
   }

   public void addDisplayText(@NotNull List<Component> textList) {
   }

   public int getLength() {
      return this.length;
   }

   public int getDynamoTier() {
      return this.dynamoTier;
   }

   public int getHeat() {
      return this.heat;
   }

   public int getCooldownTicks() {
      return this.cooldownTicks;
   }

   public boolean isHeliumActive() {
      return this.heliumActive;
   }

   public long getMaxHatchOutput() {
      return this.maxHatchOutput;
   }
}

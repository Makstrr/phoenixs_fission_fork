package net.phoenix.phoenix_fission.api.machine.multiblock;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.recipe.ActionResult;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import net.phoenix.phoenix_fission.api.PhoenixAPI;
import net.phoenix.phoenix_fission.api.block.iface.IFissionBlanketType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionFuelRodType;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@MethodsReturnNonnullByDefault
public class BreederWorkableElectricMultiblockMachine extends DynamicFissionReactorMachine {
   protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
      BreederWorkableElectricMultiblockMachine.class, DynamicFissionReactorMachine.MANAGED_FIELD_HOLDER
   );
   private transient List<IFissionBlanketType> activeBlankets = new ArrayList<>();
   @Nullable
   private transient IFissionBlanketType primaryBlanket = null;
   @Persisted
   private long blanketCycleCount = 0L;
   @Persisted
   private int blanketCycleTicks = 0;

   public BreederWorkableElectricMultiblockMachine(IMachineBlockEntity holder) {
      super(holder);
   }

   @Override
   public ManagedFieldHolder getFieldHolder() {
      return MANAGED_FIELD_HOLDER;
   }

   @Override
   public void onLoad() {
      super.onLoad();
      this.resolveBlanketsFromPersisted();
      this.selectPrimaryBlanket();
   }

   @Override
   public void onStructureFormed() {
      super.onStructureFormed();
      if (this.getMultiblockState().getMatchContext().get("BlanketTypes") instanceof List<?> list) {
         this.activeBlankets = (List<IFissionBlanketType>)list;
      } else {
         this.activeBlankets = new ArrayList<>();
      }

      this.selectPrimaryBlanket();
   }

   @Override
   public void onStructureInvalid() {
      super.onStructureInvalid();
      this.activeBlankets.clear();
      this.primaryBlanket = null;
   }

   @Override
   protected boolean shouldRunReactor() {
      return this.isFormed() && !this.getComponentManager().getActiveFuelRods().isEmpty() && !this.isScramActive()
         ? this.getFuelManager().hasFuelAvailableForNextTick()
         : false;
   }

   public boolean onWorking() {
      boolean isWorking = super.onWorking();
      if (isWorking && this.isFormed() && this.primaryBlanket != null) {
         this.processBreeding(PhoenixFissionConfigs.INSTANCE.fission, Math.max(1, this.lastParallels));
      }

      return isWorking;
   }

   private void selectPrimaryBlanket() {
      this.primaryBlanket = this.activeBlankets
         .stream()
         .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
         .entrySet()
         .stream()
         .max(Comparator.comparingLong(Entry::getValue))
         .map(Entry::getKey)
         .orElse(null);
   }

   private void resolveBlanketsFromPersisted() {
      if (this.persistedBlanketIDs != null && !this.persistedBlanketIDs.isEmpty()) {
         this.activeBlankets = new ArrayList<>();

         for (String id : this.persistedBlanketIDs) {
            PhoenixAPI.FISSION_BLANKETS.keySet().stream().filter(b -> b.getName().equals(id)).findFirst().ifPresent(t -> this.activeBlankets.add(t));
         }
      }
   }

   private void processBreeding(PhoenixFissionConfigs.FissionConfigs cfg, int parallels) {
      if (this.activeBlankets != null && !this.activeBlankets.isEmpty()) {
         IFissionBlanketType primary = this.primaryBlanket != null ? this.primaryBlanket : this.activeBlankets.get(0);
         int duration = Math.max(1, primary.getDurationTicks());
         double burnMul = 1.0;
         if (!cfg.blanketUsageAdditive) {
            int amount = (int)Math.ceil(Math.max(0, primary.getAmountPerCycle()) * parallels * burnMul);
            if (amount > 0 && !this.canConsumeResource(primary.getInputKey(), amount)) {
               return;
            }
         }

         this.blanketCycleTicks++;
         if (this.blanketCycleTicks >= duration) {
            this.blanketCycleTicks = 0;
            this.blanketCycleCount++;
            int spectrumBias = this.getReactorSpectrumBias();
            Random rng = this.makeBlanketRng();
            if (!cfg.blanketUsageAdditive) {
               int amount = (int)Math.ceil(Math.max(0, primary.getAmountPerCycle()) * parallels * burnMul);
               if (amount > 0) {
                  if (!this.tryConsumeResource(primary.getInputKey(), amount)) {
                     List<BreederWorkableElectricMultiblockMachine.WeightedKey> dist = this.buildAdjustedDistribution(primary, spectrumBias);
                     Map<String, Integer> outputs = this.sampleOutputs(dist, amount, rng);
                     this.outputBatch(outputs);
                  }
               }
            } else {
               for (IFissionBlanketType blanket : this.activeBlankets) {
                  int amount = (int)Math.ceil(Math.max(0, blanket.getAmountPerCycle()) * parallels * burnMul);
                  if (amount > 0 && !this.tryConsumeResource(blanket.getInputKey(), amount)) {
                     List<BreederWorkableElectricMultiblockMachine.WeightedKey> dist = this.buildAdjustedDistribution(blanket, spectrumBias);
                     Map<String, Integer> outputs = this.sampleOutputs(dist, amount, rng);
                     this.outputBatch(outputs);
                  }
               }
            }
         }
      }
   }

   private boolean canConsumeResource(String key, int amount) {
      if (amount <= 0) {
         return true;
      }

      ItemStack is = this.resolveKeyToItem(key, amount);
      assert is != null;
      return !is.isEmpty() ? this.canConsumeItem(is) : false;
   }

   private boolean canConsumeItem(ItemStack stack) {
      if (stack.isEmpty()) {
         return true;
      }

      GTRecipe dummy = GTRecipeBuilder.ofRaw().inputItems(stack).buildRawRecipe();
      return RecipeHelper.matchRecipe(this, dummy).isSuccess();
   }

   public static ModifierFunction recipeModifier(MetaMachine machine, GTRecipe recipe) {
      return DynamicFissionReactorMachine.recipeModifier(machine, recipe);
   }

   @Nullable
   protected ItemStack resolveKeyToItem(String key, int amount) {
      if (amount <= 0) {
         return ItemStack.EMPTY;
      }

      ResourceLocation rl = ResourceLocation.tryParse(key);
      if (rl == null) {
         return ItemStack.EMPTY;
      }

      Item item = (Item)ForgeRegistries.ITEMS.getValue(rl);
      return item != null && item != Items.AIR ? new ItemStack(item, amount) : ItemStack.EMPTY;
   }

   private void tryOutputResource(String key, int amount) {
      if (amount > 0) {
         ItemStack is = this.resolveKeyToItem(key, amount);
         assert is != null;
         if (!is.isEmpty()) {
            GTRecipe dummy = GTRecipeBuilder.ofRaw().outputItems(is).buildRawRecipe();
            ActionResult result = RecipeHelper.handleRecipeIO(this, dummy, IO.OUT, this.getRecipeLogic().getChanceCaches());
            if (!result.isSuccess() && this.getLevel() != null) {
               Containers.dropItemStack(this.getLevel(), this.getPos().getX(), this.getPos().getY(), this.getPos().getZ(), is);
            }
         }
      }
   }

   private void outputBatch(Map<String, Integer> outputs) {
      for (Entry<String, Integer> e : outputs.entrySet()) {
         this.tryOutputResource(e.getKey(), e.getValue());
      }
   }

   private boolean tryConsumeResource(String key, int amount) {
      if (amount <= 0) {
         return false;
      }

      ItemStack is = this.resolveKeyToItem(key, amount);
      assert is != null;
      return !is.isEmpty() ? !this.tryConsumeItem(is) : true;
   }

   private boolean tryConsumeItem(ItemStack stack) {
      if (stack.isEmpty()) {
         return true;
      }

      GTRecipe dummy = GTRecipeBuilder.ofRaw().inputItems(stack).buildRawRecipe();
      return !RecipeHelper.matchRecipe(this, dummy).isSuccess()
         ? false
         : RecipeHelper.handleRecipeIO(this, dummy, IO.IN, this.getRecipeLogic().getChanceCaches()).isSuccess();
   }

   private int getReactorSpectrumBias() {
      IFissionFuelRodType rod = this.getComponentManager().getPrimaryFuelRodType();
      return rod == null ? 0 : Math.max(-100, Math.min(100, rod.getNeutronBias()));
   }

   private List<BreederWorkableElectricMultiblockMachine.WeightedKey> buildAdjustedDistribution(IFissionBlanketType blanket, int spectrumBias) {
      double normalizedBias = spectrumBias / 100.0;
      List<BreederWorkableElectricMultiblockMachine.WeightedKey> out = new ArrayList<>();

      for (IFissionBlanketType.BlanketOutput bo : blanket.getOutputs()) {
         if (bo != null) {
            int baseWeight = Math.max(0, bo.weight());
            if (baseWeight != 0) {
               double factor = 1.0 + normalizedBias * bo.instability() * 0.5;
               double adjustedWeight = baseWeight * Math.max(0.1, factor);
               out.add(new BreederWorkableElectricMultiblockMachine.WeightedKey(bo.key(), adjustedWeight, bo.instability()));
            }
         }
      }

      return out;
   }

   private Random makeBlanketRng() {
      long seed = -7046029254386353131L;
      if (this.getLevel() instanceof ServerLevel serverLevel) {
         seed ^= serverLevel.getSeed();
      }

      seed ^= this.getPos().asLong() * -3335678366873096957L;
      seed ^= this.blanketCycleCount * -7723592293110705685L;
      return new Random(seed);
   }

   private Map<String, Integer> sampleOutputs(List<BreederWorkableElectricMultiblockMachine.WeightedKey> dist, int amount, Random rng) {
      Map<String, Integer> result = new HashMap<>();
      if (amount > 0 && !dist.isEmpty()) {
         double totalWeight = dist.stream().mapToDouble(BreederWorkableElectricMultiblockMachine.WeightedKey::weight).sum();
         if (totalWeight <= 0.0) {
            return result;
         }

         for (int i = 0; i < amount; i++) {
            double selector = rng.nextDouble() * totalWeight;
            double runningSum = 0.0;
            boolean picked = false;

            for (BreederWorkableElectricMultiblockMachine.WeightedKey entry : dist) {
               runningSum += entry.weight();
               if (selector <= runningSum) {
                  result.merge(entry.key(), 1, Integer::sum);
                  picked = true;
                  break;
               }
            }

            if (!picked) {
               result.merge(dist.get(rng.nextInt(dist.size())).key(), 1, Integer::sum);
            }
         }

         return result;
      } else {
         return result;
      }
   }

   @Override
   public Widget createUIWidget() {
      return new WidgetGroup(0, 0, 224, 216);
   }

   @Override
   public void addDisplayText(@NotNull List<Component> textList) {
      super.addDisplayText(textList);
      if (this.isFormed()) {
         if (this.activeBlankets.isEmpty()) {
            textList.add(Component.literal("Breeding Offline - No Blankets Present").withStyle(ChatFormatting.RED));
         } else {
            textList.add(Component.literal("Breeding Active").withStyle(ChatFormatting.GREEN));
         }
      }
   }

   @Nullable
   public IFissionBlanketType getPrimaryBlanket() {
      return this.primaryBlanket;
   }

   private record WeightedKey(String key, double weight, int instability) {
   }
}

package net.phoenix.phoenix_fission.api.machine.multiblock;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.machine.ConditionalSubscriptionHandler;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.common.machine.multiblock.part.ItemBusPartMachine;
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.phoenix.phoenix_fission.api.PhoenixAPI;
import net.phoenix.phoenix_fission.client.gui.SpentFuelPoolPage;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import net.phoenix.phoenix_fission.api.block.iface.IFissionFuelRodType;

@MethodsReturnNonnullByDefault
public class SpentFuelPoolMachine extends WorkableElectricMultiblockMachine {
    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            SpentFuelPoolMachine.class, WorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER
    );

    // === Состояние ===
    @Persisted @DescSynced public int capacity = 64;
    @Persisted @DescSynced public double poolHeatHU = 0.0;
    @Persisted @DescSynced public double poolMaxHeatHU = 100_000.0;
    @Persisted @DescSynced public long totalCooledAssemblies = 0L;
    @Persisted @DescSynced public boolean waterActive = false;
    @Persisted @DescSynced public int lastLoaded = 0;
    @Persisted @DescSynced public int lastExtracted = 0;
    @Persisted @DescSynced public boolean overheated = false;

    @Persisted
    public List<ItemStack> poolAssemblies = new ArrayList<>();

    protected final ConditionalSubscriptionHandler poolTickHandler;

    public SpentFuelPoolMachine(IMachineBlockEntity holder) {
        super(holder, new Object[0]);
        this.poolTickHandler = new ConditionalSubscriptionHandler(this, this::poolTick, this::isFormed);
    }

    @Override public ManagedFieldHolder getFieldHolder() { return MANAGED_FIELD_HOLDER; }

    @Override public boolean isGenerator() { return false; }

    // ============================================================
    // Жизненный цикл
    // ============================================================
    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        this.reloadConfig();
        this.poolTickHandler.updateSubscription();
        this.getRecipeLogic().setStatus(
                com.gregtechceu.gtceu.api.machine.trait.RecipeLogic.Status.IDLE);
    }

    @Override
    public void onStructureInvalid() {
        super.onStructureInvalid();
        this.poolTickHandler.updateSubscription();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        this.reloadConfig();
        this.poolTickHandler.updateSubscription();
    }

    private void reloadConfig() {
        PhoenixFissionConfigs.SpentFuelPoolConfigs cfg =
                PhoenixFissionConfigs.INSTANCE.fission.spentFuelPool;
        this.capacity = Math.max(1, cfg.capacity);
        this.poolMaxHeatHU = Math.max(1.0, cfg.maxHeatHU);
    }

    // ============================================================
    // Основной тик
    // ============================================================
    private void poolTick() {
        if (this.getLevel() == null || this.getLevel().isClientSide() || !this.isFormed()) return;

        this.lastLoaded = 0;
        this.lastExtracted = 0;

        this.waterActive = this.consumeCoolingWater();

        this.loadFromInput();

        if (this.waterActive) {
            this.tickCooling();
        } else {
            // Без воды — сборки не остывают, только накапливают тепло
            this.tickNoCooling();
        }

        this.tickHeatDynamics();
        this.extractCooled();
        this.tickSafety();

        this.markDirty();
    }

    // ============================================================
    // Загрузка из входного люка
    // ============================================================
    private void loadFromInput() {
        if (this.poolAssemblies.size() >= this.capacity) return;

        for (IMultiPart part : this.getParts()) {
            if (!(part instanceof ItemBusPartMachine bus)) continue;
            var inv = bus.getInventory();
            if (inv == null) continue;
            for (int slot = 0; slot < inv.getSlots(); slot++) {
                ItemStack stack = inv.getStackInSlot(slot);
                if (stack.isEmpty() || !isSpentFuel(stack)) continue;
                if (this.poolAssemblies.size() >= this.capacity) return;

                ItemStack extracted = inv.extractItem(slot, 1, false);
                if (extracted.isEmpty()) continue;

                // Инициализируем поля пула, если их нет (страховка для старых ОЯТ)
                CompoundTag tag = extracted.getOrCreateTag();
                if (!tag.contains("initialDecayTicks")) {
                    tag.putLong("initialDecayTicks", Math.max(1, tag.getLong("decayTicksRemaining")));
                }
                if (!tag.contains("initialDecayHU")) {
                    tag.putDouble("initialDecayHU", tag.getDouble("decayHeatFraction") * 100.0);
                }
                if (!tag.contains("poolTicks")) {
                    tag.putLong("poolTicks", 0L);
                }

                this.poolAssemblies.add(extracted.copy());
                this.lastLoaded++;
            }
        }
    }

    // ============================================================
    // Потребление воды (охлаждение)
    // ============================================================
    private boolean consumeCoolingWater() {
        PhoenixFissionConfigs.SpentFuelPoolConfigs cfg =
                PhoenixFissionConfigs.INSTANCE.fission.spentFuelPool;
        int assemblies = this.poolAssemblies.size();
        if (assemblies == 0) return true;

        int waterMb = assemblies * cfg.waterPerAssemblyPerSecond / 20;
        if (waterMb <= 0) return true;

        FluidStack water = new FluidStack(Fluids.WATER, waterMb);
        if (!this.executeFluidIO(water, IO.IN, true)) {
            return false;
        }
        return this.executeFluidIO(water, IO.IN, false);
    }

    // ============================================================
    // С охлаждением: тикаем decayTicksRemaining
    // ============================================================
    private void tickCooling() {
        PhoenixFissionConfigs.SpentFuelPoolConfigs cfg =
                PhoenixFissionConfigs.INSTANCE.fission.spentFuelPool;

        for (ItemStack stack : this.poolAssemblies) {
            if (stack.isEmpty()) continue;
            CompoundTag tag = stack.getOrCreateTag();
            long remaining = tag.getLong("decayTicksRemaining");
            if (remaining <= 0) continue;

            long speed = Math.max(1L, (long) Math.round(cfg.coolingSpeedMultiplier));
            long newRemaining = Math.max(0L, remaining - speed);
            tag.putLong("decayTicksRemaining", newRemaining);
            tag.putLong("poolTicks", tag.getLong("poolTicks") + 1);
        }
    }

    // ============================================================
    // Без воды: останавливаем охлаждение, нагрев копится
    // ============================================================
    private void tickNoCooling() {
        for (ItemStack stack : this.poolAssemblies) {
            if (stack.isEmpty()) continue;
            CompoundTag tag = stack.getOrCreateTag();
            tag.putLong("poolTicks", tag.getLong("poolTicks") + 1);
        }
    }

    // ============================================================
    // Тепловая динамика: остаточное тепло от ОЯТ
    // ============================================================
    private void tickHeatDynamics() {
        PhoenixFissionConfigs.SpentFuelPoolConfigs cfg =
                PhoenixFissionConfigs.INSTANCE.fission.spentFuelPool;

        double decayHeat = 0.0;
        for (ItemStack stack : this.poolAssemblies) {
            decayHeat += computeCurrentDecayHU(stack);
        }
        // Масштабируем (иначе тысячи HU — перебор для пула)
        decayHeat *= 0.01;

        this.poolHeatHU += decayHeat;

        if (this.waterActive) {
            // Активное рассеивание: 5% в тик
            this.poolHeatHU *= 0.95;
        } else {
            // Пассивное: 0.5% в тик
            this.poolHeatHU *= 0.995;
        }

        this.poolHeatHU = Math.max(0.0, Math.min(this.poolHeatHU, this.poolMaxHeatHU * 1.5));
    }

    private double computeCurrentDecayHU(ItemStack stack) {
        if (stack.isEmpty()) return 0.0;
        CompoundTag tag = stack.getTag();
        if (tag == null) return 0.0;

        long initial = Math.max(1L, tag.getLong("initialDecayTicks"));
        long remaining = Math.max(0L, tag.getLong("decayTicksRemaining"));
        double initialHU = Math.max(0.0, tag.getDouble("initialDecayHU"));

        return initialHU * ((double) remaining / initial);
    }

    // ============================================================
    // Выгрузка остывших сборок
    // ============================================================
    private void extractCooled() {
        Iterator<ItemStack> it = this.poolAssemblies.iterator();
        while (it.hasNext()) {
            ItemStack stack = it.next();
            if (stack.isEmpty() || !isFullyCooled(stack)) continue;

            ItemStack cooled = makeCooledVersion(stack);
            if (cooled.isEmpty()) continue;
            if (!this.executeItemIO(cooled, IO.OUT, true)) return;
            this.executeItemIO(cooled, IO.OUT, false);

            it.remove();
            this.totalCooledAssemblies++;
            this.lastExtracted++;
        }
    }

    private boolean isFullyCooled(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getLong("decayTicksRemaining") <= 0L;
    }

    private ItemStack makeCooledVersion(ItemStack spent) {
        CompoundTag tag = spent.getTag();
        String rodType = tag != null ? tag.getString("rodType") : "";
        String cooledKey = resolveCooledKey(rodType);

        ResourceLocation rl = ResourceLocation.tryParse(cooledKey);
        if (rl == null) return ItemStack.EMPTY;
        Item item = ForgeRegistries.ITEMS.getValue(rl);
        if (item == null) return ItemStack.EMPTY;

        ItemStack result = new ItemStack(item, 1);
        if (tag != null) {
            CompoundTag copy = tag.copy();
            copy.putBoolean("cooled", true);
            result.setTag(copy);
        }
        return result;
    }

    private String resolveCooledKey(String rodType) {
        if (rodType != null && !rodType.isEmpty()) {
            return PhoenixAPI.FISSION_FUEL_RODS.keySet().stream()
                    .filter(t -> t.getName().equals(rodType))
                    .findFirst()
                    .map(t -> {
                        try { return t.getCooledSpentFuelKey(); }
                        catch (Throwable e) { return "phoenix_fission:cooled_spent_fuel_assembly"; }
                    })
                    .orElse("phoenix_fission:cooled_spent_fuel_assembly");
        }
        return "phoenix_fission:cooled_spent_fuel_assembly";
    }

    // ============================================================
    // Безопасность: перегрев без воды
    // ============================================================
    private void tickSafety() {
        PhoenixFissionConfigs.SpentFuelPoolConfigs cfg =
                PhoenixFissionConfigs.INSTANCE.fission.spentFuelPool;
        this.overheated = this.poolHeatHU > this.poolMaxHeatHU * cfg.meltdownHeatRatio;

        if (!this.overheated) return;

        if (this.getLevel() instanceof ServerLevel server && server.getGameTime() % 20 == 0) {
            // Паровые партиклы + радиация (визуально)
            for (int i = 0; i < 4; i++) {
                server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        this.getPos().getX() + 0.5 + (server.random.nextDouble() - 0.5) * 3,
                        this.getPos().getY() + 1.0,
                        this.getPos().getZ() + 0.5 + (server.random.nextDouble() - 0.5) * 3,
                        1, 0, 0.05, 0, 0.01);
            }
        }

        // При длительном перегреве — контаминация: ломаем воду внутри
        if (this.poolHeatHU >= this.poolMaxHeatHU * 1.3) {
            this.triggerContamination();
        }
    }

    private void triggerContamination() {
        if (!(this.getLevel() instanceof ServerLevel server)) return;
        // Испаряем воду в структуре
        for (var pos : this.getMultiblockState().getCache()) {
            if (server.getBlockState(pos).is(Blocks.WATER)) {
                server.removeBlock(pos, false);
            }
        }
        // Небольшой взрыв
        server.explode(null, this.getPos().getX() + 0.5, this.getPos().getY() + 0.5,
                this.getPos().getZ() + 0.5, 3.0f,
                Level.ExplosionInteraction.TNT);
        this.poolHeatHU = 0.0;
        this.onStructureInvalid();
    }

    // ============================================================
    // IO-хелперы
    // ============================================================
    public boolean executeItemIO(ItemStack stack, IO type, boolean simulate) {
        if (stack.isEmpty()) return false;
        GTRecipeBuilder builder = GTRecipeBuilder.ofRaw();
        if (type == IO.IN) {
            builder.input(ItemRecipeCapability.CAP, SizedIngredient.create(stack));
        } else {
            builder.output(ItemRecipeCapability.CAP, SizedIngredient.create(stack));
        }
        GTRecipe dummy = builder.buildRawRecipe();
        if (type == IO.IN) {
            boolean matches = RecipeHelper.matchRecipe(this, dummy).isSuccess();
            if (simulate || !matches) return matches;
        }
        return simulate ? true
                : RecipeHelper.handleRecipeIO(this, dummy, type,
                this.getRecipeLogic().getChanceCaches()).isSuccess();
    }

    public boolean executeFluidIO(FluidStack stack, IO type, boolean simulate) {
        if (stack.isEmpty()) return false;
        GTRecipeBuilder builder = GTRecipeBuilder.ofRaw();
        if (type == IO.IN) {
            builder.inputFluids(stack);
        } else {
            builder.outputFluids(stack);
        }
        GTRecipe dummy = builder.buildRawRecipe();
        if (type == IO.IN) {
            boolean matches = RecipeHelper.matchRecipe(this, dummy).isSuccess();
            if (simulate || !matches) return matches;
        }
        return simulate ? true
                : RecipeHelper.handleRecipeIO(this, dummy, type,
                this.getRecipeLogic().getChanceCaches()).isSuccess();
    }

    private static boolean isSpentFuel(ItemStack stack) {
        if (stack.isEmpty()) return false;
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains("decayTicksRemaining") && !tag.getBoolean("cooled");
    }

    public static ModifierFunction recipeModifier(
            com.gregtechceu.gtceu.api.machine.MetaMachine m, GTRecipe recipe) {
        return ModifierFunction.IDENTITY;
    }

    // ============================================================
    // Геттеры для GUI
    // ============================================================
    public int getAssemblyCount() { return this.poolAssemblies.size(); }
    public int getCapacity() { return this.capacity; }

    public double getAverageRemainingFraction() {
        if (this.poolAssemblies.isEmpty()) return 1.0;
        double sum = 0.0;
        for (ItemStack s : this.poolAssemblies) {
            if (s.isEmpty()) continue;
            CompoundTag tag = s.getTag();
            if (tag == null) continue;
            long initial = Math.max(1, tag.getLong("initialDecayTicks"));
            long remaining = Math.max(0, tag.getLong("decayTicksRemaining"));
            sum += (double) remaining / initial;
        }
        return sum / this.poolAssemblies.size();
    }

    public double getHeatRatio() { return this.poolHeatHU / Math.max(1.0, this.poolMaxHeatHU); }
    public boolean isWaterActive() { return this.waterActive; }
    public boolean isOverheated() { return this.overheated; }
    public long getTotalCooled() { return this.totalCooledAssemblies; }

    @Override
    public void addDisplayText(@NotNull List<Component> textList) {
        super.addDisplayText(textList);
        if (!this.isFormed()) return;

        textList.add(Component.literal("Бассейн выдержки ОЯТ")
                .withStyle(net.minecraft.ChatFormatting.AQUA));
        textList.add(Component.literal("  Сборок: " + this.getAssemblyCount() + " / " + this.capacity));
        textList.add(Component.literal(String.format("  Средний остаток распада: %.1f%%",
                this.getAverageRemainingFraction() * 100.0)));
        textList.add(Component.literal(String.format("  Тепло: %.0f / %.0f HU (%.0f%%)",
                        this.poolHeatHU, this.poolMaxHeatHU, this.getHeatRatio() * 100.0))
                .withStyle(s -> s.withColor(this.getHeatRatio() > 0.8 ? 0xFF5555 : 0x88FF88)));

        if (this.waterActive) {
            textList.add(Component.literal("  Вода: OK")
                    .withStyle(net.minecraft.ChatFormatting.GREEN));
        } else {
            textList.add(Component.literal("  Вода: НЕТ ПОДАЧИ — охлаждение остановлено")
                    .withStyle(net.minecraft.ChatFormatting.RED));
        }

        if (this.overheated) {
            textList.add(Component.literal("  ⚠ ПЕРЕГРЕВ: риск контаминации!")
                    .withStyle(net.minecraft.ChatFormatting.DARK_RED));
        }

        textList.add(Component.literal("  Всего остыло за всё время: " + this.totalCooledAssemblies)
                .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void attachSideTabs(com.gregtechceu.gtceu.api.gui.fancy.TabsWidget tabs) {
        super.attachSideTabs(tabs);
        tabs.attachSubTab(new SpentFuelPoolPage(this));
    }
}
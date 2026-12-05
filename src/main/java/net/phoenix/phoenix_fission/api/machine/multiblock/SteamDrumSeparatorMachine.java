package net.phoenix.phoenix_fission.api.machine.multiblock;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.ConditionalSubscriptionHandler;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.machine.multiblock.part.FluidHatchPartMachine;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import java.util.List;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.phoenix.phoenix_fission.common.data.PhoenixFissionMaterials;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import org.jetbrains.annotations.NotNull;
import net.phoenix.phoenix_fission.api.machine.multiblock.util.FissionIOHelper;

/**
 * Барабан-сепаратор РБМК.
 * Вход: пароводяная смесь. Выход: сухой пар + вода (возврат в реактор).
 * Параллельное подключение — несколько барабанов к одному РБМК.
 */
@MethodsReturnNonnullByDefault
public class SteamDrumSeparatorMachine extends WorkableElectricMultiblockMachine {
    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            SteamDrumSeparatorMachine.class, FissionWorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER
    );

    public static final int MAX_THROUGHPUT_PER_TICK = 1000; // mB/t на один барабан
    public static final double STEAM_FRACTION = 0.75;
    public static final int EU_PER_1000_MB = 8;

    @Persisted @DescSynced public int processedLastTick = 0;
    @Persisted @DescSynced public int totalProcessed = 0;

    protected final ConditionalSubscriptionHandler processHandler =
            new ConditionalSubscriptionHandler(this, this::processTick, this::isFormed);

    public SteamDrumSeparatorMachine(IMachineBlockEntity holder) {
        super(holder, new Object[0]);
    }

    @Override public ManagedFieldHolder getFieldHolder() { return MANAGED_FIELD_HOLDER; }

    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        this.processHandler.updateSubscription();
        this.getRecipeLogic().setStatus(
                com.gregtechceu.gtceu.api.machine.trait.RecipeLogic.Status.IDLE);
    }

    @Override
    public void onStructureInvalid() {
        super.onStructureInvalid();
        this.processedLastTick = 0;
        this.processHandler.updateSubscription();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        this.processHandler.updateSubscription();
    }

    private void processTick() {
        this.processedLastTick = 0;
        if (this.getLevel() == null || this.getLevel().isClientSide() || !this.isFormed()) return;

        // 1. Сначала определяем, сколько смеси реально есть
        int available = this.countMixtureInInput();
        if (available <= 0) return;

        int toProcess = Math.min(MAX_THROUGHPUT_PER_TICK, available);

        // 2. Проверяем EU
        long euCost = (long) toProcess * EU_PER_1000_MB / 1000;
        if (euCost > 0 && this.getEnergyContainer().getEnergyStored() < euCost) return;

        // 3. Пробуем симулировать всю цепочку
        FluidStack mixtureIn = PhoenixFissionMaterials.STEAM_WATER_MIXTURE.getFluid(toProcess);
        int steamOut = (int) (toProcess * STEAM_FRACTION);
        int waterOut = toProcess - steamOut;
        FluidStack steamStack = GTMaterials.Steam.getFluid(steamOut);
        FluidStack waterStack = new FluidStack(net.minecraft.world.level.material.Fluids.WATER, waterOut);

        if (!FissionIOHelper.executeFluidIO(this, mixtureIn, IO.IN, true)) return;
        if (!FissionIOHelper.executeFluidIO(this, steamStack, IO.OUT, true)) return;
        if (!FissionIOHelper.executeFluidIO(this, waterStack, IO.OUT, true)) return;

        if (!FissionIOHelper.executeFluidIO(this, mixtureIn, IO.IN, false)) return;
        if (!FissionIOHelper.executeFluidIO(this, steamStack, IO.OUT, false)) return;
        if (!FissionIOHelper.executeFluidIO(this, waterStack, IO.OUT, false)) return;

        if (euCost > 0) this.getEnergyContainer().removeEnergy(euCost);

        this.processedLastTick = toProcess;
        this.totalProcessed += toProcess;
        this.markDirty();
    }

    private int countMixtureInInput() {
        Fluid mixture = PhoenixFissionMaterials.STEAM_WATER_MIXTURE.getFluid(1).getFluid();
        long total = 0L;

        for (IMultiPart part : this.getParts()) {
            if (!(part instanceof FluidHatchPartMachine hatch)) continue;

            // NotifiableFluidTank реализует IFluidHandler — читаем через его API.
            // Направление (io) не проверяем: барабан только потребляет смесь,
            // в output-танке её быть не может.
            int tanks = hatch.tank.getTanks();
            for (int i = 0; i < tanks; i++) {
                FluidStack fs = hatch.tank.getFluidInTank(i);
                if (fs.isEmpty() || fs.getFluid() != mixture) continue;
                total += fs.getAmount();
                if (total >= MAX_THROUGHPUT_PER_TICK) return MAX_THROUGHPUT_PER_TICK;
            }
        }
        return (int) Math.min(MAX_THROUGHPUT_PER_TICK, total);
    }

    public static ModifierFunction recipeModifier(
            com.gregtechceu.gtceu.api.machine.MetaMachine m, GTRecipe recipe) {
        return ModifierFunction.IDENTITY;
    }

    @Override
    public void addDisplayText(@NotNull List<Component> textList) {
        super.addDisplayText(textList);
        if (!this.isFormed()) return;
        textList.add(Component.literal("Барабан-сепаратор").withStyle(
                net.minecraft.ChatFormatting.AQUA));
        textList.add(Component.literal("  Смесь: " + this.processedLastTick + " / "
                + MAX_THROUGHPUT_PER_TICK + " mB/t").withStyle(net.minecraft.ChatFormatting.GOLD));
        textList.add(Component.literal("  Пар: " + (int)(this.processedLastTick * STEAM_FRACTION)
                + " mB/t   Вода: " + (this.processedLastTick - (int)(this.processedLastTick * STEAM_FRACTION))
                + " mB/t").withStyle(net.minecraft.ChatFormatting.GRAY));
        textList.add(Component.literal("  Всего обработано: " + this.totalProcessed + " mB")
                .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }
}
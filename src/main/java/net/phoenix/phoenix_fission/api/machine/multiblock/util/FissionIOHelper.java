package net.phoenix.phoenix_fission.api.machine.multiblock.util;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient;
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/**
 * Утилитарные IO-методы для мультиблоков, которым нужен доступ к хатчам,
 * но которые не являются "реакторами" (например, барабан-сепаратор).
 * Дублирует логику FissionWorkableElectricMultiblockMachine.executeFluidIO/executeItemIO,
 * чтобы не тянуть за собой всю иерархию теплового реактора.
 */
public final class FissionIOHelper {
    private FissionIOHelper() {}

    public static boolean executeFluidIO(WorkableElectricMultiblockMachine machine,
                                         FluidStack stack, IO type, boolean simulate) {
        if (stack.isEmpty()) return false;

        GTRecipeBuilder builder = GTRecipeBuilder.ofRaw();
        if (type == IO.IN) {
            builder.input(FluidRecipeCapability.CAP, FluidIngredient.of(stack));
        } else {
            builder.output(FluidRecipeCapability.CAP, FluidIngredient.of(stack));
        }

        GTRecipe dummy = builder.buildRawRecipe();
        if (type == IO.IN) {
            boolean matches = RecipeHelper.matchRecipe(machine, dummy).isSuccess();
            if (simulate || !matches) return matches;
        }

        return simulate || RecipeHelper.handleRecipeIO(
                machine, dummy, type,
                machine.getRecipeLogic().getChanceCaches()
        ).isSuccess();
    }

    public static boolean executeItemIO(WorkableElectricMultiblockMachine machine,
                                        ItemStack stack, IO type, boolean simulate) {
        if (stack.isEmpty()) return false;

        GTRecipeBuilder builder = GTRecipeBuilder.ofRaw();
        if (type == IO.IN) {
            builder.input(ItemRecipeCapability.CAP, SizedIngredient.create(stack));
        } else {
            builder.output(ItemRecipeCapability.CAP, SizedIngredient.create(stack));
        }

        GTRecipe dummy = builder.buildRawRecipe();
        if (type == IO.IN) {
            boolean matches = RecipeHelper.matchRecipe(machine, dummy).isSuccess();
            if (simulate || !matches) return matches;
        }

        return simulate || RecipeHelper.handleRecipeIO(
                machine, dummy, type,
                machine.getRecipeLogic().getChanceCaches()
        ).isSuccess();
    }
}
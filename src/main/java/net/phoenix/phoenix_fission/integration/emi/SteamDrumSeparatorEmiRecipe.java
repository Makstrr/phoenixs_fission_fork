package net.phoenix.phoenix_fission.integration.emi;

import com.gregtechceu.gtceu.common.data.GTMaterials;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.api.machine.multiblock.SteamDrumSeparatorMachine;
import net.phoenix.phoenix_fission.common.data.PhoenixFissionMaterials;
import org.jetbrains.annotations.Nullable;

public class SteamDrumSeparatorEmiRecipe implements EmiRecipe {
    private static final int W = 200;
    private static final int H = 74;
    private final ResourceLocation id;

    public SteamDrumSeparatorEmiRecipe() {
        this.id = PhoenixFission.id("steam_drum_separator/separation");
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return PhoenixFissionEmiPlugin.DRUM_SEPARATOR;
    }

    @Nullable
    @Override
    public ResourceLocation getId() {
        return this.id;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        int amount = SteamDrumSeparatorMachine.MAX_THROUGHPUT_PER_TICK;
        return List.of(EmiStack.of(PhoenixFissionMaterials.STEAM_WATER_MIXTURE.getFluid(1).getFluid(), amount));
    }

    @Override
    public List<EmiStack> getOutputs() {
        int total = SteamDrumSeparatorMachine.MAX_THROUGHPUT_PER_TICK;
        int steamOut = (int) (total * SteamDrumSeparatorMachine.STEAM_FRACTION);
        int waterOut = total - steamOut;
        return List.of(
                EmiStack.of(GTMaterials.Steam.getFluid(1).getFluid(), Math.max(1, steamOut)),
                EmiStack.of(Fluids.WATER, Math.max(1, waterOut))
        );
    }

    @Override
    public int getDisplayWidth() {
        return W;
    }

    @Override
    public int getDisplayHeight() {
        return H;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        Font font = Minecraft.getInstance().font;
        FissionEmiUtils.drawPanel(widgets, W, H);

        int total = SteamDrumSeparatorMachine.MAX_THROUGHPUT_PER_TICK;
        int steamOut = (int) (total * SteamDrumSeparatorMachine.STEAM_FRACTION);
        int waterOut = total - steamOut;

        EmiStack mixtureIn = EmiStack.of(PhoenixFissionMaterials.STEAM_WATER_MIXTURE.getFluid(1).getFluid(), total);
        EmiStack steamStack = EmiStack.of(GTMaterials.Steam.getFluid(1).getFluid(), Math.max(1, steamOut));
        EmiStack waterStack = EmiStack.of(Fluids.WATER, Math.max(1, waterOut));

        // Вход слева
        widgets.addSlot(mixtureIn, 24, 10);

        // Стрелка по центру
        EmiTexture arrow = EmiTexture.FULL_ARROW;
        widgets.addTexture(arrow, 66, 11);

        // Два выхода справа (Пар и Вода)
        widgets.addSlot(steamStack, 112, 10).recipeContext(this);
        widgets.addSlot(waterStack, 134, 10).recipeContext(this);

        String title = "Сепарация пароводяной смеси";
        FissionEmiUtils.text(widgets, title, (W - font.width(title)) / 2, 34, -1);

        String rate = String.format(Locale.ROOT, "Поток: %d mB/t (%.0f%% пар)", total, SteamDrumSeparatorMachine.STEAM_FRACTION * 100.0);
        String eu = SteamDrumSeparatorMachine.EU_PER_1000_MB + " EU / 1000 mB";
        FissionEmiUtils.text(widgets, rate, 8, 46, -5579265);
        FissionEmiUtils.text(widgets, eu, W - font.width(eu) - 8, 46, -8875);

        String note = "Возвратная вода подаётся обратно в контур РБМК";
        FissionEmiUtils.text(widgets, note, (W - font.width(note)) / 2, 58, -5592406);
    }
}

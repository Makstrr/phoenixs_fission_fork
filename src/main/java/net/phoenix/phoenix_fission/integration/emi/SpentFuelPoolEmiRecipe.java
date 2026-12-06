package net.phoenix.phoenix_fission.integration.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.api.block.iface.IFissionFuelRodType;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import org.jetbrains.annotations.Nullable;

public class SpentFuelPoolEmiRecipe implements EmiRecipe {
    private static final int W = 200;
    private static final int H = 74;
    private final IFissionFuelRodType type;
    private final ResourceLocation id;

    public SpentFuelPoolEmiRecipe(IFissionFuelRodType type) {
        this.type = type;
        this.id = PhoenixFission.id("spent_fuel_pool/" + type.getName().toLowerCase(Locale.ROOT).replace(' ', '_'));
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return PhoenixFissionEmiPlugin.SPENT_FUEL_POOL;
    }

    @Nullable
    @Override
    public ResourceLocation getId() {
        return this.id;
    }

    private int getTotalWaterMb() {
        PhoenixFissionConfigs.SpentFuelPoolConfigs cfg = PhoenixFissionConfigs.INSTANCE.fission.spentFuelPool;
        double speed = Math.max(1.0, cfg.coolingSpeedMultiplier);
        double seconds = (this.type.getSpentFuelDecayTicks() / speed) / 20.0;
        return Math.max(1, (int) Math.ceil(seconds * cfg.waterPerAssemblyPerSecond));
    }

    @Override
    public List<EmiIngredient> getInputs() {
        List<EmiIngredient> list = new ArrayList<>();
        EmiStack spent = FissionEmiUtils.resolveItem(this.type.getSpentFuelKey(), 1);
        if (!spent.isEmpty()) {
            list.add(spent);
        }
        list.add(EmiStack.of(Fluids.WATER, this.getTotalWaterMb()));
        return list;
    }

    @Override
    public List<EmiStack> getOutputs() {
        EmiStack cooled = FissionEmiUtils.resolveItem(this.type.getCooledSpentFuelKey(), 1);
        return cooled.isEmpty() ? List.of() : List.of(cooled);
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

        EmiStack spentStack = FissionEmiUtils.resolveItem(this.type.getSpentFuelKey(), 1);
        EmiStack waterStack = EmiStack.of(Fluids.WATER, this.getTotalWaterMb());
        EmiStack cooledStack = FissionEmiUtils.resolveItem(this.type.getCooledSpentFuelKey(), 1);

        // Входы: ОЯТ + Вода
        widgets.addSlot(spentStack, 18, 10);
        widgets.addSlot(waterStack, 40, 10);

        // Стрелка
        EmiTexture arrow = EmiTexture.FULL_ARROW;
        widgets.addTexture(arrow, 86, 11);

        // Выход: Остывшее ОЯТ
        widgets.addSlot(cooledStack, 136, 10).recipeContext(this);

        String name = "Выдержка: " + FissionEmiUtils.formatName(this.type.getName());
        FissionEmiUtils.text(widgets, name, (W - font.width(name)) / 2, 34, -1);

        PhoenixFissionConfigs.SpentFuelPoolConfigs cfg = PhoenixFissionConfigs.INSTANCE.fission.spentFuelPool;
        double speed = Math.max(1.0, cfg.coolingSpeedMultiplier);
        double seconds = (this.type.getSpentFuelDecayTicks() / speed) / 20.0;

        String timeStr = seconds >= 60.0
                ? String.format(Locale.ROOT, "Время: %.1f мин (%.0fs)", seconds / 60.0, seconds)
                : String.format(Locale.ROOT, "Время: %.0f сек", seconds);
        String heatStr = String.format(Locale.ROOT, "Ост. тепло: %.1f HU/t", this.type.getBaseHeatProduction() * this.type.getDecayHeatFraction());

        FissionEmiUtils.text(widgets, timeStr, 8, 46, -5579265);
        FissionEmiUtils.text(widgets, heatStr, W - font.width(heatStr) - 8, 46, -26300);

        String waterInfo = String.format(Locale.ROOT, "Расход воды: %d mB/с на сборку", cfg.waterPerAssemblyPerSecond);
        FissionEmiUtils.text(widgets, waterInfo, (W - font.width(waterInfo)) / 2, 58, -5592406);
    }
}

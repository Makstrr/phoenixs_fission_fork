package net.phoenix.phoenix_fission.client.gui;

import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyUIProvider;
import com.lowdragmc.lowdraglib.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib.gui.texture.ProgressTexture;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.ProgressWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.phoenix.phoenix_fission.api.machine.multiblock.SpentFuelPoolMachine;
import net.phoenix.phoenix_fission.common.data.PhoenixFissionItems;

import static com.lowdragmc.lowdraglib.LDLib.isRemote;

@OnlyIn(Dist.CLIENT)
public class SpentFuelPoolPage implements IFancyUIProvider {
    private final SpentFuelPoolMachine machine;
    private ProgressWidget decayBar;
    private ProgressWidget heatBar;
    private LabelWidget statusLabel;

    public SpentFuelPoolPage(SpentFuelPoolMachine machine) {
        this.machine = machine;
    }

    @Override
    public Widget createMainPage(FancyMachineUIWidget widget) {
        WidgetGroup group = new WidgetGroup(0, 0, 200, 160);
        group.addWidget(new LabelWidget(5, 5, Component.literal("Бассейн выдержки ОЯТ")
                .withStyle(s -> s.withColor(0x33CCFF))));

        group.addWidget(new LabelWidget(10, 25, Component.literal("Остаток распада:")));
        this.decayBar = new ProgressWidget(
                () -> 1.0 - machine.getAverageRemainingFraction(), 10, 38, 180, 14,
                new ProgressTexture(new ColorRectTexture(0xFF333333), new ColorRectTexture(0xFF33AAFF)));
        group.addWidget(this.decayBar);

        group.addWidget(new LabelWidget(10, 60, Component.literal("Тепло бассейна:")));
        this.heatBar = new ProgressWidget(
                () -> machine.getHeatRatio(), 10, 73, 180, 14,
                new ProgressTexture(new ColorRectTexture(0xFF333333), new ColorRectTexture(0xFFFF8855)));
        group.addWidget(this.heatBar);

        group.addWidget(new LabelWidget(10, 100, () -> {
            String water = machine.isWaterActive() ? "§aВода OK" : "§cНЕТ ВОДЫ";
            String over = machine.isOverheated() ? " §4⚠ ПЕРЕГРЕВ" : "";
            return String.format("Сборок: %d/%d  |  %s%s  |  Остыло: %d",
                    machine.getAssemblyCount(), machine.getCapacity(),
                    water, over, machine.getTotalCooled());
        }));

        return group;
    }

    @Override
    public IGuiTexture getTabIcon() {
        return new ItemStackTexture(PhoenixFissionItems.SPENT_FUEL_ASSEMBLY.get());
    }

    @Override
    public Component getTitle() {
        return Component.literal("Бассейн ОЯТ");
    }
}
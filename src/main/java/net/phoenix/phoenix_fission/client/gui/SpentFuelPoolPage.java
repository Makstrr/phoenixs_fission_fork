package net.phoenix.phoenix_fission.client.gui;

import com.lowdragmc.lowdraglib.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib.gui.texture.ProgressTexture;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.ProgressWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.phoenix.phoenix_fission.api.machine.multiblock.SpentFuelPoolMachine;

@OnlyIn(Dist.CLIENT)
public class SpentFuelPoolPage extends WidgetGroup {
    private final SpentFuelPoolMachine machine;
    private ProgressWidget decayBar;
    private ProgressWidget heatBar;
    private LabelWidget statusLabel;

    public SpentFuelPoolPage(SpentFuelPoolMachine machine) {
        super(0, 0, 200, 160);
        this.machine = machine;
    }

    @Override
    public void initWidget() {
        super.initWidget();
        addWidget(new LabelWidget(5, 5,
                Component.literal("Бассейн выдержки ОЯТ").withStyle(s -> s.withColor(0x33CCFF))));

        addWidget(new LabelWidget(10, 25, Component.literal("Остаток распада:")));
        this.decayBar = new ProgressWidget(10, 38, 180, 14,
                () -> 1.0 - machine.getAverageRemainingFraction(),
                new ProgressTexture(new ColorRectTexture(0xFF333333), new ColorRectTexture(0xFF33AAFF)));
        addWidget(this.decayBar);

        addWidget(new LabelWidget(10, 60, Component.literal("Тепло бассейна:")));
        this.heatBar = new ProgressWidget(10, 73, 180, 14,
                () -> machine.getHeatRatio(),
                new ProgressTexture(new ColorRectTexture(0xFF333333), new ColorRectTexture(0xFFFF8855)));
        addWidget(this.heatBar);

        this.statusLabel = new LabelWidget(10, 100, "");
        addWidget(this.statusLabel);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (!isRemote()) return;
        String water = machine.isWaterActive() ? "§aВода OK" : "§cНЕТ ВОДЫ";
        String over = machine.isOverheated() ? " §4⚠ ПЕРЕГРЕВ" : "";
        this.statusLabel.setText(String.format(
                "Сборок: %d/%d  |  %s%s  |  Остыло: %d",
                machine.getAssemblyCount(), machine.getCapacity(),
                water, over, machine.getTotalCooled()));
    }
}
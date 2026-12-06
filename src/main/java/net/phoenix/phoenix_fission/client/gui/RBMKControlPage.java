package net.phoenix.phoenix_fission.client.gui;

import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyUIProvider;
import com.lowdragmc.lowdraglib.gui.texture.*;
import com.lowdragmc.lowdraglib.gui.widget.*;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.phoenix.phoenix_fission.api.machine.multiblock.RBMKReactorMachine;

import java.awt.*;

import static java.awt.Color.*;

/**
 * Панель управления стержнями-поглотителями РБМК.
 * Добавляется как под-вкладка через {@link RBMKReactorMachine#attachSideTabs}.
 */
@OnlyIn(Dist.CLIENT)
public class RBMKControlPage implements IFancyUIProvider {
    private final RBMKReactorMachine machine;

    public RBMKControlPage(RBMKReactorMachine machine) {
        this.machine = machine;
    }

    @Override
    public IGuiTexture getTabIcon() {
        return new ColorRectTexture(0xFF33CCFF);
    }

    @Override
    public Component getTitle() {
        return Component.literal("Управление РБМК");
    }

    @Override
    public Widget createMainPage(FancyMachineUIWidget parent) {
        return new RBMKControlWidget(this.machine);
    }

    private static class RBMKControlWidget extends WidgetGroup {
        private final RBMKReactorMachine machine;
        private TextFieldWidget targetPowerField;
        private ButtonWidget autoToggle;
        private LabelWidget statusLabel;
        private ProgressWidget pressureBar;
        private TextTexture autoTextTexture;

        public RBMKControlWidget(RBMKReactorMachine machine) {
            super(0, 0, 220, 200);
            this.machine = machine;
            initWidgets();
        }

        private void initWidgets() {
            addWidget(new LabelWidget(5, 5, Component.literal("РБМК — Управление стержнями").withStyle(s -> s.withColor(0x33CCFF))));

            // 1. ProgressWidget: сначала DoubleSupplier, потом координаты!
            this.pressureBar = new ProgressWidget(
                    () -> machine.getPressureManager().getPressureMPa() / machine.getPressureManager().getRuptureMPa(),
                    70, 185, 140, 10,
                    new ProgressTexture(new ColorRectTexture(0xFF333333), new ColorRectTexture(0xFF44AAFF)));
            addWidget(this.pressureBar);

            // 2. TextFieldWidget: (x, y, width, height, Supplier<String>, Consumer<String>)
            this.targetPowerField = new TextFieldWidget(115, 65, 50, 20,
                    () -> String.valueOf((int) Math.round(this.machine.getTargetPowerPercent() * 100.0)),
                    val -> {
                    });
            this.targetPowerField.setBackground(new ColorRectTexture(0xFF333333));
            this.targetPowerField.setNumbersOnly(0, 100);
            addWidget(this.targetPowerField);

            this.autoTextTexture = new TextTexture("АВТО: ВЫКЛ");
            this.autoToggle = new ButtonWidget(10, 65, 100, 20,
                    new GuiTextureGroup(
                            new ColorRectTexture(0xFF444444),
                            new TextTexture(() -> "АВТО: " + (this.machine.isAutoMode() ? "ВКЛ" : "ВЫКЛ"))
                    ),
                    cd -> sendAction(RBMKReactorMachine.ACTION_TOGGLE_AUTO, b -> {}));
            addWidget(this.autoToggle);

            // 3. Кнопки вместо проблемного SliderWidget (или свой кастомный слайдер)
            addWidget(new ButtonWidget(10, 42, 45, 16,
                    new GuiTextureGroup(new ColorRectTexture(0xFF444444), new TextTexture("-10%")),
                    cd -> sendAction(RBMKReactorMachine.ACTION_SET_ROD, b -> b.writeDouble(Math.max(0, machine.getTargetInsertion() * 100 - 10)))));
            addWidget(new ButtonWidget(60, 42, 45, 16,
                    new GuiTextureGroup(new ColorRectTexture(0xFF444444), new TextTexture("+10%")),
                    cd -> sendAction(RBMKReactorMachine.ACTION_SET_ROD, b -> b.writeDouble(Math.min(100, machine.getTargetInsertion() * 100 + 10)))));

            // Остальные кнопки (АВТО, АЗ-5, Сброс) добавляются аналогично через sendAction(...)
            this.statusLabel = new LabelWidget(10, 175, "");
            addWidget(this.statusLabel);
        }

        private void sendAction(int id, java.util.function.Consumer<FriendlyByteBuf> writer) {
            writeClientAction(id, buf -> {
                buf.writeInt(id);
                writer.accept(buf);
            });
        }

        @Override
        public void handleClientAction(int id, FriendlyByteBuf buffer) {
            int actionId = buffer.readInt();
            // Вызываем публичный метод в RBMKReactorMachine на сервере
            this.machine.executeGuiAction(actionId, buffer);
        }

        @Override
        public void updateScreen() {
            super.updateScreen();
            if (!isRemote()) return;

            // Синхронизация ползунка (если пользователь не тащит мышью)
//        if (!this.rodSlider.isMouseDown()) {
//            this.rodSlider.setValue((float) this.machine.getRodInsertion());
//        }

            double ratio = machine.getPressureManager().getPressureMPa() / machine.getPressureManager().getRuptureMPa();
            int colorHex = ratio > 0.85 ? 0xFFFF0000 : (ratio > 0.7 ? 0xFFFFFF00 : 0xFF00FF00);
            this.pressureBar.setBackground(new ColorRectTexture(colorHex));

            // Синхронизация AUTO-кнопки
            boolean auto = this.machine.isAutoMode();
            this.autoToggle.setBackground(new ColorRectTexture(auto ? 0xFF33AA33 : 0xFF444444));
//            this.autoTextTexture.setText("АВТО: " + (auto ? "ВКЛ" : "ВЫКЛ"));

            // Статус
            double power = this.machine.getHeatRatio() * 100.0;
            double target = this.machine.getTargetPowerPercent() * 100.0;
            double rods = this.machine.getRodInsertion() * 100.0;
            String status = String.format(
                    "Мощность: %.0f%% → %.0f%%  |  Стержни: %.0f%%  |  Пар: %d mB/t",
                    power, target, rods, this.machine.getLastSteamOutputMb());
            if (this.machine.isAz5Triggered()) {
                status = "§cАЗ-5 СРАБОТАЛА — требуется сброс";
            } else if (this.machine.isPromptCriticalityRisk()) {
                status = "§4!!! ПРОМПТ-КРИТИЧНОСТЬ !!!";
            } else if (this.machine.getGraphiteDisplacerSpike() > 0.01) {
                status = String.format("§e⚠ Графитовый всплеск: +%.0f%%",
                        this.machine.getGraphiteDisplacerSpike() * 100.0);
            }
            this.statusLabel.setText(status);
        }
    }
}
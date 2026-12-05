package net.phoenix.phoenix_fission.client.gui;

import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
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
public class RBMKControlPage extends FancyMachineUIWidget {
    private final RBMKReactorMachine machine;
    private SliderWidget rodSlider;
    private TextFieldWidget targetPowerField;
    private ButtonWidget autoToggle;
    private ButtonWidget az5Button;
    private ButtonWidget resetButton;
    private LabelWidget statusLabel;
    private ProgressWidget pressureBar;

    public RBMKControlPage(RBMKReactorMachine machine) {
        super(0, 0, 220, 200);
        this.machine = machine;
    }

    @Override
    public void initWidget() {
        super.initWidget();

        addWidget(new LabelWidget(5, 5,
                Component.literal("РБМК — Управление стержнями-поглотителями")
                        .withStyle(s -> s.withColor(0x33CCFF))));

        // --- Ползунок положения стержней ---
        addWidget(new LabelWidget(10, 28, Component.literal("Положение стержней (0% — извлечены, 100% — введены):")));
        this.rodSlider = new SliderWidget(10, 42, 200, 16,
                Component.literal(""),
                (float) this.machine.getRodInsertion(), 0f, 1f) {
            @Override
            public void applyValue() {
                // Вызывается на отпускании ползунка — отправляем на сервер
                if (isRemote()) {
                    int percent = (int) Math.round(this.getValue() * 100.0);
                    sendAction(RBMKReactorMachine.ACTION_SET_ROD,
                            buf -> buf.writeDouble(percent));
                }
            }
        };
        this.rodSlider.setBackground(new ColorRectTexture(0xFF333333));
        addWidget(this.rodSlider);

        addWidget(new LabelWidget(10, 185, "Давление:"));
        this.pressureBar = new ProgressWidget(70, 185, 140, 10,
                () -> machine.getPressureManager().getPressureMPa() / machine.getPressureManager().getRuptureMPa(),
                new ProgressTexture(new ColorRectTexture(0xFF333333), new ColorRectTexture(0xFF44AAFF)));
        addWidget(this.pressureBar);

        // --- Режим Авто + поле целевой мощности ---
        this.autoToggle = new ButtonWidget(10, 65, 100, 20,
                new GuiTextureGroup(new ColorRectTexture(0xFF444444),
                        new TextTexture("АВТО: ВЫКЛ")),
                cd -> sendAction(RBMKReactorMachine.ACTION_TOGGLE_AUTO, b -> {}));
        addWidget(this.autoToggle);

        this.targetPowerField = new TextFieldWidget(115, 65, 50, 20, true, true);
        this.targetPowerField.setBackground(new ColorRectTexture(0xFF333333));
        this.targetPowerField.setText(String.valueOf((int) Math.round(this.machine.getTargetPowerPercent() * 100.0)));
        addWidget(this.targetPowerField);

        addWidget(new ButtonWidget(170, 65, 40, 20,
                new GuiTextureGroup(new ColorRectTexture(0xFF666666),
                        new TextTexture("Прим")),
                cd -> {
                    try {
                        int val = Integer.parseInt(this.targetPowerField.getText());
                        val = Math.max(0, Math.min(100, val));
                        final int fval = val;
                        sendAction(RBMKReactorMachine.ACTION_SET_TARGET_POWER,
                                buf -> buf.writeDouble(fval));
                    } catch (NumberFormatException ignored) {}
                }));

        // --- Кнопка АЗ-5 ---
        this.az5Button = new ButtonWidget(10, 92, 200, 26,
                new GuiTextureGroup(new ColorRectTexture(0xFFAA2222),
                        new TextTexture("⚡ АЗ-5 — АВАРИЙНАЯ ЗАЩИТА ⚡")),
                cd -> sendAction(RBMKReactorMachine.ACTION_AZ5, b -> {}));
        addWidget(this.az5Button);

        // --- Быстрые действия ---
        addWidget(new ButtonWidget(10, 125, 95, 20,
                new GuiTextureGroup(new ColorRectTexture(0xFF333333),
                        new TextTexture("Извлечь всё")),
                cd -> sendAction(RBMKReactorMachine.ACTION_SET_ROD, buf -> buf.writeDouble(0))));
        addWidget(new ButtonWidget(115, 125, 95, 20,
                new GuiTextureGroup(new ColorRectTexture(0xFF333333),
                        new TextTexture("Ввести всё")),
                cd -> sendAction(RBMKReactorMachine.ACTION_SET_ROD, buf -> buf.writeDouble(100))));

        // --- Кнопка сброса АЗ-5 ---
        this.resetButton = new ButtonWidget(10, 150, 200, 20,
                new GuiTextureGroup(new ColorRectTexture(0xFF335533),
                        new TextTexture("Сброс АЗ-5 и авторежима")),
                cd -> sendAction(RBMKReactorMachine.ACTION_RESET, b -> {}));
        addWidget(this.resetButton);

        // --- Статус ---
        this.statusLabel = new LabelWidget(10, 175, "");
        addWidget(this.statusLabel);
    }

    private void sendAction(int actionId, java.util.function.Consumer<FriendlyByteBuf> writer) {
        if (!isRemote()) return;
        this.machine.getHolder().writeClientAction(actionId, writer);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (!isRemote()) return;

        // Синхронизация ползунка (если пользователь не тащит мышью)
        if (!this.rodSlider.isMouseDown()) {
            this.rodSlider.setValue((float) this.machine.getRodInsertion());
        }

        double pressure = machine.getPressureManager().getPressureMPa();
        double nominal = machine.getPressureManager().getNominalMPa();
        double rupt = machine.getPressureManager().getRuptureMPa();
        double ratio = pressure / rupt;
        Color color = ratio > 0.85 ? RED : (ratio > 0.7 ? YELLOW : GREEN);
        this.pressureBar.setBackground((IGuiTexture) color);

        // Синхронизация AUTO-кнопки
        boolean auto = this.machine.isAutoMode();
        String autoText = "АВТО: " + (auto ? "ВКЛ" : "ВЫКЛ");
        this.autoToggle.setBackground(new ColorRectTexture(auto ? 0xFF33AA33 : 0xFF444444));
        ((TextTexture) ((GuiTextureGroup) this.autoToggle.getButtonTexture()).textures.get(1))
                .setText(autoText);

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
            status = String.format("§e⚠ Графитовый высплеск: +%.0f%%",
                    this.machine.getGraphiteDisplacerSpike() * 100.0);
        }
        this.statusLabel.setText(status);
    }
}
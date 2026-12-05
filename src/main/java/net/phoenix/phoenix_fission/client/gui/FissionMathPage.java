package net.phoenix.phoenix_fission.client.gui;

import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyUIProvider;
import com.gregtechceu.gtceu.utils.FormattingUtil;
import com.lowdragmc.lowdraglib.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.util.DrawerHelper;
import com.lowdragmc.lowdraglib.gui.widget.DraggableScrollableWidgetGroup;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.gui.widget.DraggableScrollableWidgetGroup.ScrollWheelDirection;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nonnull;
import net.minecraft.client.Minecraft;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;

public class FissionMathPage implements IFancyUIProvider {
   private final FissionWorkableElectricMultiblockMachine reactor;

   public FissionMathPage(FissionWorkableElectricMultiblockMachine reactor) {
      this.reactor = reactor;
   }

   public IGuiTexture getTabIcon() {
      return new GuiTextureGroup(new IGuiTexture[]{new ColorRectTexture(-16709616), new TextTexture("M", -16718388)});
   }

   public Component getTitle() {
      return Component.literal("Fission Math");
   }

   public boolean hasPlayerInventory() {
      return false;
   }

   public Widget createMainPage(FancyMachineUIWidget widget) {
      int w = widget.getPageContainer().getSize().width;
      int h = widget.getPageContainer().getSize().height;
      int targetTextHeight = 420;
      DraggableScrollableWidgetGroup scrollPane = new DraggableScrollableWidgetGroup(0, 0, w, h);
      scrollPane.setScrollWheelDirection(ScrollWheelDirection.VERTICAL);
      scrollPane.setYScrollBarWidth(4);
      FissionMathPage.MathWidget mathWidget = new FissionMathPage.MathWidget(this.reactor, w - 10, targetTextHeight);
      scrollPane.addWidget(mathWidget);
      return scrollPane;
   }

   private static final class MathWidget extends WidgetGroup {
      private final FissionWorkableElectricMultiblockMachine reactor;
      private static final int BG = -301922288;
      private static final int C_CYAN = -16718388;
      private static final int C_DIM = -12951958;
      private static final int C_MID = -9790550;
      private static final int C_WHITE = -2297612;
      private static final int C_GOLD = -15283;
      private static final int C_ORANGE = -30669;
      private static final int C_RED = -52429;
      private static final int C_GREEN = -13369464;
      private static final int A_FUEL = -35004;
      private static final int A_COOL = -12276993;

      MathWidget(FissionWorkableElectricMultiblockMachine reactor, int w, int h) {
         super(0, 0, w, h);
         this.reactor = reactor;
      }

      @OnlyIn(Dist.CLIENT)
      public void drawInBackground(@Nonnull GuiGraphics g, int mouseX, int mouseY, float dt) {
         int x0 = this.getPosition().x;
         int y0 = this.getPosition().y;
         int w = this.getSize().width;
         int h = this.getSize().height;
         g.fill(x0, y0, x0 + w, y0 + h, -301922288);
         DrawerHelper.drawBorder(g, x0, y0, w, h, 855696844, 1);
         super.drawInBackground(g, mouseX, mouseY, dt);
         this.draw(g, x0 + 4, y0 + 4, w - 8);
      }

      @OnlyIn(Dist.CLIENT)
      private void draw(GuiGraphics g, int x, int y, int W) {
         Font font = Minecraft.getInstance().font;
         PhoenixFissionConfigs.FissionConfigs fcfg = PhoenixFissionConfigs.INSTANCE.fission;
         y = section(g, font, x, y, W, "HEAT GAIN / TICK", -35004);
         y = formula(g, font, x, y, W, "heat = sum(rodBase) * modMult * parallels", "modMult = sum(heatMult - 1) + 1");
         y = note(g, font, x, y, W, "Live: " + fmt1(this.reactor.lastHeatGainedPerTick) + " HU/t");
         y += 3;
         y = section(g, font, x, y, W, "COOLING / TICK", -12276993);
         double cond = fcfg.heatModel.activeCoolingConductivity;
         y = formula(g, font, x, y, W, "passive: sum(flatHU/t)", "active: sum((heat - coolerTemp) * conductivity)");
         y = note(g, font, x, y, W, "Default conductivity: " + fmt2(cond) + " (per-cooler types may override)");
         y = note(g, font, x, y, W, "Live: " + fmt1(this.reactor.lastHeatRemovedPerTick) + " HU/t removed");
         y += 3;
         y = section(g, font, x, y, W, "HEAT BOUNDS", -16718388);
         double maxSafe = this.reactor.getMaxSafeHeatHU();
         double heatRate = fcfg.heatModel.passiveCoolingConductivity;
         y = kv(g, font, x, y, W, "Meltdown Threshold", fmt0(maxSafe) + " HU");
         y = kv(g, font, x, y, W, "Passive Conductivity", fmt2(heatRate), -16718388);
         double heatPct = this.reactor.getHeat() / Math.max(1.0, maxSafe);
         String hpStr = String.format(Locale.ROOT, "%.1f%%", heatPct * 100.0);
         int hpCol = heatPct > 0.85 ? -52429 : (heatPct > 0.5 ? -30669 : -13369464);
         y = kv(g, font, x, y, W, "Current", hpStr + " of threshold", hpCol);
         y += 3;
         y = section(g, font, x, y, W, "MELTDOWN GRACE", -52429);
         double base = fcfg.meltdown.baseGraceSeconds;
         double min = fcfg.meltdown.minGraceSeconds;
         double sev = fcfg.meltdown.excessHeatSeverity;
         y = formula(
            g,
            font,
            x,
            y,
            W,
            "grace = base - (base - min) * min(1, excess% * sev)",
            String.format(Locale.ROOT, " = %.0f - (%.0f - %.0f) * min(1, x * %.1f)", base, base, min, sev)
         );
         y = kv(g, font, x, y, W, "base", fmt1(base) + "s", -9790550);
         y = kv(g, font, x, y, W, "min", fmt1(min) + "s", -9790550);
         y = kv(g, font, x, y, W, "severity", fmt2(sev), -9790550);
         int timerTicks = this.reactor.meltdownTimerTicks;
         int timerMax = this.reactor.meltdownTimerMax;
         if (timerMax > 0 && timerTicks >= 0) {
            String cd = String.format(Locale.ROOT, "%.1fs / %.1fs", timerTicks / 20.0, timerMax / 20.0);
            y = note(g, font, x, y, W, "Countdown: " + cd + (this.reactor.isScramActive() ? " (FROZEN)" : ""));
         } else {
            y = note(g, font, x, y, W, "No active countdown");
         }

         y += 3;
         if (fcfg.enableDirectEUOutput) {
            y = section(g, font, x, y, W, "EU OUTPUT", -15283);
            y = formula(g, font, x, y, W, "EU/t = heatHU * euConversion * (1 + boost%)", "fuel cost * (1 - discount%)");
            String formattedEU = FormattingUtil.formatNumbers(this.reactor.lastGeneratedEUt);
            y = note(g, font, x, y, W, "Live: " + formattedEU + " EU/t");
            y += 3;
         }

         y = section(g, font, x, y, W, "PARALLELS", -15283);
         y = formula(g, font, x, y, W, "parallels = base + sum(modParBonus)", "heat/tick scales * parallels");
         note(g, font, x, y, W, "Live: x" + this.reactor.lastParallels);
      }

      private static int section(GuiGraphics g, Font font, int x, int y, int W, String title, int accent) {
         g.fill(x, y + 2, x + 4, y + 7, accent);
         g.drawString(font, title, x + 7, y, accent, false);
         y += 11;
         g.fill(x, y, x + W, y + 1, 1711276032 | accent & 16777215);
         return y + 3;
      }

      private static int formula(GuiGraphics g, Font font, int x, int y, int W, String... lines) {
         StringSplitter splitter = font.getSplitter();

         for (String line : lines) {
            List<FormattedText> wrappedLines = new ArrayList<>();
            splitter.splitLines(Component.literal(line), W - 4, Style.EMPTY, (formattedText, bo) -> wrappedLines.add(formattedText));

            for (FormattedText subLine : wrappedLines) {
               g.drawString(font, subLine.getString(), x + 2, y, -2297612, false);
               y += 9;
            }
         }

         return y + 1;
      }

      private static int note(GuiGraphics g, Font font, int x, int y, int W, String text) {
         StringSplitter splitter = font.getSplitter();
         List<FormattedText> wrappedLines = new ArrayList<>();
         splitter.splitLines(Component.literal(text), W - 4, Style.EMPTY, (formattedText, bo) -> wrappedLines.add(formattedText));

         for (FormattedText subLine : wrappedLines) {
            g.drawString(font, subLine.getString(), x + 2, y, -12951958, false);
            y += 9;
         }

         return y;
      }

      private static int kv(GuiGraphics g, Font font, int x, int y, int W, String key, String value) {
         return kv(g, font, x, y, W, key, value, -16718388);
      }

      private static int kv(GuiGraphics g, Font font, int x, int y, int W, String key, String value, int valColor) {
         g.drawString(font, key, x + 2, y, -9790550, false);
         g.drawString(font, value, x + W - font.width(value), y, valColor, false);
         return y + 9;
      }

      private static String fmt0(double v) {
         return String.format(Locale.ROOT, "%.0f", v);
      }

      private static String fmt1(double v) {
         return String.format(Locale.ROOT, "%.1f", v);
      }

      private static String fmt2(double v) {
         return String.format(Locale.ROOT, "%.2f", v);
      }
   }
}

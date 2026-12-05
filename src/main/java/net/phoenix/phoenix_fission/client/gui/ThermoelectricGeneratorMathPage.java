package net.phoenix.phoenix_fission.client.gui;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyUIProvider;
import com.lowdragmc.lowdraglib.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.util.DrawerHelper;
import com.lowdragmc.lowdraglib.gui.widget.DraggableScrollableWidgetGroup;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.gui.widget.DraggableScrollableWidgetGroup.ScrollWheelDirection;
import java.util.Locale;
import javax.annotation.Nonnull;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.phoenix.phoenix_fission.api.machine.multiblock.ThermoelectricGeneratorMachine;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;

public class ThermoelectricGeneratorMathPage implements IFancyUIProvider {
   private static final int MAX_LENGTH = 20;
   private final ThermoelectricGeneratorMachine machine;

   public ThermoelectricGeneratorMathPage(ThermoelectricGeneratorMachine machine) {
      this.machine = machine;
   }

   public IGuiTexture getTabIcon() {
      return new GuiTextureGroup(new IGuiTexture[]{new ColorRectTexture(-16512753), new TextTexture("M", -16718388)});
   }

   public Component getTitle() {
      return Component.literal("Thermo Math");
   }

   public boolean hasPlayerInventory() {
      return false;
   }

   public Widget createMainPage(FancyMachineUIWidget widget) {
      int w = widget.getPageContainer().getSize().width;
      int h = widget.getPageContainer().getSize().height;
      DraggableScrollableWidgetGroup scrollPane = new DraggableScrollableWidgetGroup(0, 0, w, h);
      scrollPane.setScrollWheelDirection(ScrollWheelDirection.VERTICAL);
      scrollPane.setYScrollBarWidth(4);
      ThermoelectricGeneratorMathPage.MathWidget mathWidget = new ThermoelectricGeneratorMathPage.MathWidget(this.machine, w - 10, 300);
      scrollPane.addWidget(mathWidget);
      return scrollPane;
   }

   private static final class MathWidget extends WidgetGroup {
      private final ThermoelectricGeneratorMachine machine;
      private static final int BG = -301725425;
      private static final int C_TEAL = -16733536;
      private static final int C_CYAN = -16718388;
      private static final int C_DIM = -12951958;
      private static final int C_MID = -9790550;
      private static final int C_WHITE = -2297612;
      private static final int C_GOLD = -15283;
      private static final int C_ORANGE = -30669;
      private static final int C_GREEN = -13369464;
      private static final int C_BLUE = -12276993;
      private static final int C_CRYO = -11149825;

      MathWidget(ThermoelectricGeneratorMachine machine, int w, int h) {
         super(0, 0, w, h);
         this.machine = machine;
      }

      @OnlyIn(Dist.CLIENT)
      public void drawInBackground(@Nonnull GuiGraphics g, int mouseX, int mouseY, float dt) {
         int x0 = this.getPosition().x;
         int y0 = this.getPosition().y;
         int w = this.getSize().width;
         int h = this.getSize().height;
         g.fill(x0, y0, x0 + w, y0 + h, -301725425);
         DrawerHelper.drawBorder(g, x0, y0, w, h, 855696844, 1);
         super.drawInBackground(g, mouseX, mouseY, dt);
         this.draw(g, x0 + 4, y0 + 4, w - 8);
      }

      @OnlyIn(Dist.CLIENT)
      private void draw(GuiGraphics g, int x, int y, int W) {
         Font font = Minecraft.getInstance().font;
         boolean formed = this.machine.isFormed();
         int len = Math.max(1, this.machine.getLength());
         boolean helium = formed && this.machine.isHeliumActive();
         y = section(g, font, x, y, W, "EU MULTIPLIER", -15283);
         y = formula(g, font, x, y, W, "linear = 1.5 + (len - 1) * 0.25", "linear *= 2  if helium active", "EUt multiplier = linear^2");
         y = kv(g, font, x, y, W, "Columns (len)", len + "", formed ? -2297612 : -12951958);
         double linear = linearMultiplier(len, helium);
         y = kv(g, font, x, y, W, "Linear multiplier", fmt2(linear) + (helium ? "  (cryo)" : ""), helium ? -11149825 : -9790550);
         y = kv(g, font, x, y, W, "Live EUt multiplier", "x" + fmt2(linear * linear), linear * linear > 4.0 ? -13369464 : -9790550);
         y += 3;
         y = section(g, font, x, y, W, "COOLANT THROUGHPUT", -12276993);
         int baseCoolant = Math.max(1, PhoenixFissionConfigs.INSTANCE.fission.thermoelectricGenerator.baseCoolantAmount);
         y = formula(g, font, x, y, W, "coolant = " + baseCoolant + " * (1 + (len - 1) * 0.2)", "helium = 25 * (1 + (len - 1) * 0.2)");
         int coolantMb = throughput(baseCoolant, len);
         int heliumMb = throughput(25, len);
         y = kv(g, font, x, y, W, "Coolant", coolantMb + " mB/s", -9790550);
         y = kv(g, font, x, y, W, "Helium", heliumMb + " mB/s", -11149825);
         y += 3;
         y = section(g, font, x, y, W, "DYNAMO OUTPUT", -16733536);
         long maxOut = this.machine.getMaxHatchOutput();
         String tierStr = maxOut > 0L ? GTValues.VNF[this.machine.getDynamoTier()] : "none";
         y = kv(g, font, x, y, W, "Detected tier", tierStr, maxOut > 0L ? -13369464 : -12951958);
         y = kv(g, font, x, y, W, "Max hatch output", maxOut > 0L ? formatEU(maxOut) : "no dynamo hatches", maxOut > 0L ? -30669 : -12951958);
         y += 5;
         y = section(g, font, x, y, W, "EUT MULTIPLIER vs. COLUMNS", -16718388);
         this.drawMultiplierCurve(g, font, x, y, W, len, helium);
      }

      @OnlyIn(Dist.CLIENT)
      private void drawMultiplierCurve(GuiGraphics g, Font font, int x, int y, int W, int currentLen, boolean helium) {
         g.fill(x, y + 3, x + 8, y + 5, -9790550);
         g.drawString(font, "base", x + 10, y, -9790550, false);
         int lx2 = x + 10 + font.width("base") + 8;
         g.fill(lx2, y + 3, lx2 + 8, y + 5, -11149825);
         g.drawString(font, "helium", lx2 + 10, y, -11149825, false);
         y += 10;
         int plotH = 60;
         double[] baseY = new double[20];
         double[] heliumY = new double[20];
         double yMax = 1.0;

         for (int i = 0; i < 20; i++) {
            int len = i + 1;
            double base = linearMultiplier(len, false);
            double heliumMult = linearMultiplier(len, true);
            baseY[i] = base * base;
            heliumY[i] = heliumMult * heliumMult;
            yMax = Math.max(yMax, heliumY[i]);
         }

         yMax *= 1.1;
         drawPlot(g, x, y, W, plotH);
         drawCurve(g, x, y, W, plotH, baseY, yMax, -9790550);
         drawCurve(g, x, y, W, plotH, heliumY, yMax, -11149825);
         int markX = x + (int)((currentLen - 1) / 19.0 * W);
         double markVal = (helium ? heliumY : baseY)[Math.min(20, Math.max(1, currentLen)) - 1];
         double markNorm = Math.min(1.0, markVal / yMax);
         int markY = y + plotH - 2 - (int)(markNorm * (plotH - 4));
         g.fill(markX - 2, markY - 2, markX + 3, markY + 3, -1);
         g.fill(markX - 1, markY - 1, markX + 2, markY + 2, helium ? -11149825 : -15283);
         int labelY = y + plotH + 2;
         g.drawString(font, "1", x, labelY, -12951958, false);
         String maxLabel = "20";
         g.drawString(font, maxLabel, x + W - font.width(maxLabel), labelY, -12951958, false);
      }

      @OnlyIn(Dist.CLIENT)
      private static void drawPlot(GuiGraphics g, int x, int y, int W, int H) {
         g.fill(x, y, x + W, y + H, 419430399);
         DrawerHelper.drawBorder(g, x, y, W, H, 1140909516, 1);

         for (int gi = 1; gi <= 3; gi++) {
            int gy = y + H - (int)(gi * 0.25 * H);
            g.fill(x, gy, x + W, gy + 1, 419430399);
         }
      }

      @OnlyIn(Dist.CLIENT)
      private static void drawCurve(GuiGraphics g, int plotX, int plotY, int plotW, int plotH, double[] values, double yMax, int color) {
         Integer prevX = null;
         Integer prevY = null;

         for (int i = 0; i < values.length; i++) {
            int px = plotX + (int)((double)i / (values.length - 1) * plotW);
            double norm = Math.min(1.0, values[i] / yMax);
            int py = plotY + plotH - 2 - (int)(norm * (plotH - 4));
            py = Math.max(plotY + 1, Math.min(plotY + plotH - 2, py));
            if (prevX != null) {
               drawLine(g, prevX, prevY, px, py, color);
            }

            prevX = px;
            prevY = py;
         }
      }

      @OnlyIn(Dist.CLIENT)
      private static void drawLine(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
         int dx = x2 - x1;
         int dy = y2 - y1;
         int steps = Math.max(Math.abs(dx), Math.abs(dy));
         if (steps == 0) {
            g.fill(x1, y1, x1 + 1, y1 + 1, color);
         } else {
            for (int s = 0; s <= steps; s++) {
               int px = x1 + Math.round(dx * ((float)s / steps));
               int py = y1 + Math.round(dy * ((float)s / steps));
               g.fill(px, py, px + 1, py + 1, color);
            }
         }
      }

      private static double linearMultiplier(int len, boolean helium) {
         double linear = 1.5 + Math.max(0, len - 1) * 0.25;
         return helium ? linear * 2.0 : linear;
      }

      private static int throughput(int base, int len) {
         return (int)(base * (1.0 + Math.max(0, len - 1) * 0.2));
      }

      private static int section(GuiGraphics g, Font font, int x, int y, int W, String title, int accent) {
         g.fill(x, y + 2, x + 4, y + 7, accent);
         g.drawString(font, title, x + 7, y, accent, false);
         y += 11;
         g.fill(x, y, x + W, y + 1, 1711276032 | accent & 16777215);
         return y + 3;
      }

      private static int formula(GuiGraphics g, Font font, int x, int y, int W, String... lines) {
         for (String line : lines) {
            g.drawString(font, line, x + 2, y, -2297612, false);
            y += 9;
         }

         return y + 1;
      }

      private static int kv(GuiGraphics g, Font font, int x, int y, int W, String key, String value, int valColor) {
         g.drawString(font, key, x + 2, y, -9790550, false);
         g.drawString(font, value, x + W - font.width(value), y, valColor, false);
         return y + 9;
      }

      private static String formatEU(long eu) {
         if (eu >= 1000000L) {
            return String.format(Locale.ROOT, "%.1fM EU/t", eu / 1000000.0);
         } else {
            return eu >= 1000L ? String.format(Locale.ROOT, "%.1fk EU/t", eu / 1000.0) : eu + " EU/t";
         }
      }

      private static String fmt2(double v) {
         return String.format(Locale.ROOT, "%.2f", v);
      }
   }
}

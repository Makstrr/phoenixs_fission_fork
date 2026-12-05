package net.phoenix.phoenix_fission.client.gui;

import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyUIProvider;
import com.lowdragmc.lowdraglib.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.util.DrawerHelper;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Nonnull;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.phoenix.phoenix_fission.api.block.iface.IFissionCoolerType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionFuelRodType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionModeratorType;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.MoltenSaltReactorMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.managers.FissionComponentManager;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;

public class FissionGraphsPage implements IFancyUIProvider {
   private final FissionWorkableElectricMultiblockMachine reactor;

   public FissionGraphsPage(FissionWorkableElectricMultiblockMachine reactor) {
      this.reactor = reactor;
   }

   public IGuiTexture getTabIcon() {
      return new GuiTextureGroup(new IGuiTexture[]{new ColorRectTexture(-16709616), new TextTexture("~", -16718388)});
   }

   public Component getTitle() {
      return Component.literal("Heat Curves");
   }

   public boolean hasPlayerInventory() {
      return false;
   }

   public Widget createMainPage(FancyMachineUIWidget widget) {
      int w = widget.getPageContainer().getSize().width;
      int h = widget.getPageContainer().getSize().height;
      return new FissionGraphsPage.GraphWidget(this.reactor, w, h);
   }

   static final class GraphWidget extends WidgetGroup {
      private final FissionWorkableElectricMultiblockMachine reactor;
      private int activeGraph = 0;
      private final int[] tabRect0 = new int[4];
      private final int[] tabRect1 = new int[4];
      private static final int BG = -301922288;
      private static final int C_DIM = -12951958;
      private static final int C_WHITE = -2297612;
      private static final int C_TEAL = -16733536;
      private static final int C_CYAN = -16718388;
      private static final int C_GREEN = -13369464;
      private static final int C_HEAT = -43725;
      private static final int C_COOL = -12276993;
      private static final int C_POS = -39356;
      private static final int C_NEG = -12276993;
      private static final int C_RED = -52429;

      GraphWidget(FissionWorkableElectricMultiblockMachine reactor, int w, int h) {
         super(0, 0, w, h);
         this.reactor = reactor;
      }

      @OnlyIn(Dist.CLIENT)
      public boolean mouseClicked(double mx, double my, int btn) {
         if (btn == 0) {
            if (hit(this.tabRect0, mx, my)) {
               this.activeGraph = 0;
               return true;
            }

            if (hit(this.tabRect1, mx, my)) {
               this.activeGraph = 1;
               return true;
            }
         }

         return super.mouseClicked(mx, my, btn);
      }

      private static boolean hit(int[] r, double mx, double my) {
         return r[2] > 0 && mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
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
         this.drawContent(g, x0 + 4, y0 + 4, w - 8, mouseX, mouseY);
      }

      @OnlyIn(Dist.CLIENT)
      private void drawContent(GuiGraphics g, int x, int y, int W, int mouseX, int mouseY) {
         Font font = Minecraft.getInstance().font;
         if (!this.reactor.isFormed()) {
            g.drawString(font, "Reactor not formed.", x, y + 4, -12951958, false);
         } else {
            FissionComponentManager comp = this.reactor.getComponentManager();
            List<IFissionFuelRodType> rods = comp.getActiveFuelRods();
            List<IFissionModeratorType> mods = comp.getActiveModerators();
            List<IFissionCoolerType> coolers = comp.getActiveCoolers();
            PhoenixFissionConfigs.HeatModelConfigs hm = PhoenixFissionConfigs.INSTANCE.fission.heatModel;
            double modBonus = 1.0 + computeModBonus(mods) / 100.0;
            y = this.drawGraphTabs(g, font, x, y, W, mouseX, mouseY);
            int plotH = 62;
            if (this.activeGraph == 0) {
               y = this.drawEquilibriumGraph(g, font, x, y, W, plotH, rods, coolers, modBonus, hm);
            } else {
               y = this.drawNetRateGraph(g, font, x, y, W, plotH, rods, coolers, modBonus, hm);
            }

            g.fill(x, y, x + W, y + 1, 855696844);
            y += 5;
            boolean hasMSRLiners = this.reactor instanceof MoltenSaltReactorMultiblockMachine msr2 && msr2.linerFlowRate > 0 && msr2.linerHeatPerMb > 0.0;
            if (rods.isEmpty() && !hasMSRLiners) {
               g.drawString(
                  font, this.reactor instanceof MoltenSaltReactorMultiblockMachine ? "No liner installed." : "No fuel rods installed.", x, y, -12951958, false
               );
            } else {
               double stableT = this.findStableTemperature(rods, coolers, modBonus, this.reactor.getMaxHeatClampHU());
               this.drawAnnotations(g, font, x, y, W, stableT, this.reactor.getMaxSafeHeatHU(), this.reactor.getMaxHeatClampHU());
            }
         }
      }

      @OnlyIn(Dist.CLIENT)
      private int drawGraphTabs(GuiGraphics g, Font font, int x, int y, int W, int mouseX, int mouseY) {
         int btnH = 13;
         int gap = 3;
         int btnW = (W - gap) / 2;
         String[] labels = new String[]{"EQUIL", "NET RATE"};
         int[][] rects = new int[][]{this.tabRect0, this.tabRect1};

         for (int i = 0; i < 2; i++) {
            int bx = x + i * (btnW + gap);
            boolean active = this.activeGraph == i;
            boolean hovered = mouseX >= bx && mouseX < bx + btnW && mouseY >= y && mouseY < y + btnH;
            int fill = active ? -16766928 : (hovered ? -16377819 : -16709616);
            int border = active ? -16733536 : (hovered ? -872356404 : 1711334860);
            int txt = active ? -16718388 : (hovered ? -2297612 : -12951958);
            g.fill(bx, y, bx + btnW, y + btnH, fill);
            DrawerHelper.drawBorder(g, bx, y, btnW, btnH, border, 1);
            int tw = font.width(labels[i]);
            g.drawString(font, labels[i], bx + (btnW - tw) / 2, y + 3, txt, false);
            rects[i][0] = bx;
            rects[i][1] = y;
            rects[i][2] = btnW;
            rects[i][3] = btnH;
         }

         return y + btnH + 5;
      }

      @OnlyIn(Dist.CLIENT)
      private int drawEquilibriumGraph(
         GuiGraphics g,
         Font font,
         int x,
         int y,
         int SAMPLES,
         int plotH,
         List<IFissionFuelRodType> rods,
         List<IFissionCoolerType> coolers,
         double modBonus,
         PhoenixFissionConfigs.HeatModelConfigs hm
      ) {
         g.fill(x, y + 3, x + 8, y + 5, -43725);
         g.drawString(font, "production", x + 10, y, -43725, false);
         int lx2 = x + 10 + font.width("production") + 8;
         g.fill(lx2, y + 3, lx2 + 8, y + 5, -12276993);
         g.drawString(font, "cooling", lx2 + 10, y, -12276993, false);
         y += 10;
         double maxSafeHU = this.reactor.getMaxSafeHeatHU();
         double maxClampHU = this.reactor.getMaxHeatClampHU();
         double stableT = this.findStableTemperature(rods, coolers, modBonus, maxClampHU);
         double xMax = maxClampHU * 1.15;
         double[] prodY = new double[SAMPLES];
         double[] coolY = new double[SAMPLES];
         double yMax = 1.0;

         for (int i = 0; i < SAMPLES; i++) {
            double T = xMax * i / (SAMPLES - 1);
            prodY[i] = this.computeHeatProduction(T, rods, modBonus, hm);
            coolY[i] = this.computeCooling(T, coolers, hm);
            yMax = Math.max(yMax, Math.max(prodY[i], coolY[i]));
         }

         yMax *= 1.1;
         drawPlot(g, x, y, SAMPLES, plotH);
         drawCurve(g, x, y, SAMPLES, plotH, prodY, yMax, SAMPLES, -43725);
         drawCurve(g, x, y, SAMPLES, plotH, coolY, yMax, SAMPLES, -12276993);
         if (stableT > 0.0 && stableT <= xMax) {
            double sFrac = stableT / xMax;
            int sX = x + (int)(sFrac * SAMPLES);
            double sNorm = Math.min(1.0, this.computeHeatProduction(stableT, rods, modBonus, hm) / yMax);
            int sY = y + plotH - 2 - (int)(sNorm * (plotH - 4));
            g.fill(sX - 2, sY - 2, sX + 3, sY + 3, -1);
            g.fill(sX - 1, sY - 1, sX + 2, sY + 2, -13369464);
         }

         return this.drawXAxisLabels(g, font, x, y, SAMPLES, plotH, xMax, maxSafeHU, maxClampHU);
      }

      @OnlyIn(Dist.CLIENT)
      private int drawNetRateGraph(
         GuiGraphics g,
         Font font,
         int x,
         int y,
         int SAMPLES,
         int plotH,
         List<IFissionFuelRodType> rods,
         List<IFissionCoolerType> coolers,
         double modBonus,
         PhoenixFissionConfigs.HeatModelConfigs hm
      ) {
         g.fill(x, y + 3, x + 8, y + 5, -39356);
         g.drawString(font, "warming", x + 10, y, -39356, false);
         int lx2 = x + 10 + font.width("warming") + 8;
         g.fill(lx2, y + 3, lx2 + 8, y + 5, -12276993);
         g.drawString(font, "cooling", lx2 + 10, y, -12276993, false);
         y += 10;
         double maxSafeHU = this.reactor.getMaxSafeHeatHU();
         double maxClampHU = this.reactor.getMaxHeatClampHU();
         double stableT = this.findStableTemperature(rods, coolers, modBonus, maxClampHU);
         double xMax = maxClampHU * 1.15;
         double[] netY = new double[SAMPLES];
         double peakAbs = 1.0;

         for (int i = 0; i < SAMPLES; i++) {
            double T = xMax * i / (SAMPLES - 1);
            netY[i] = this.computeHeatProduction(T, rods, modBonus, hm) - this.computeCooling(T, coolers, hm);
            peakAbs = Math.max(peakAbs, Math.abs(netY[i]));
         }

         double scale = (plotH / 2.0 - 2.0) / (peakAbs * 1.1);
         int zeroY = y + plotH / 2;
         drawPlot(g, x, y, SAMPLES, plotH);
         g.fill(x, zeroY, x + SAMPLES, zeroY + 1, 1442840575);

         for (int i = 1; i < SAMPLES; i++) {
            double n0 = netY[i - 1];
            double n1 = netY[i];
            int px0 = x + i - 1;
            int px1 = x + i;
            int py0 = zeroY - (int)(n0 * scale);
            int py1 = zeroY - (int)(n1 * scale);
            py0 = Math.max(y + 1, Math.min(y + plotH - 2, py0));
            py1 = Math.max(y + 1, Math.min(y + plotH - 2, py1));
            drawLine(g, px0, py0, px1, py1, n0 + n1 >= 0.0 ? -39356 : -12276993);
         }

         if (stableT > 0.0 && stableT <= xMax) {
            int sX = x + (int)(stableT / xMax * SAMPLES);
            g.fill(sX - 2, zeroY - 2, sX + 3, zeroY + 3, -1);
            g.fill(sX - 1, zeroY - 1, sX + 2, zeroY + 2, -13369464);
         }

         return this.drawXAxisLabels(g, font, x, y, SAMPLES, plotH, xMax, maxSafeHU, maxClampHU);
      }

      @OnlyIn(Dist.CLIENT)
      private void drawAnnotations(GuiGraphics g, Font font, int x, int y, int W, double stableT, double maxSafe, double maxClamp) {
         double heatCap = this.reactor.getHeatCapacity();
         if (stableT < 0.0) {
            long t = System.currentTimeMillis();
            int pulse = (int)(128.0 + 127.0 * Math.sin(t * 0.006));
            int warnColor = 0xFF000000 | pulse << 16 | 8738;
            g.drawString(font, "!! NO STABLE TEMPERATURE", x, y, warnColor, false);
            y += 10;
            g.drawString(font, "Reactor will always trend to meltdown.", x, y, -12951958, false);
            y += 13;
         } else if (stableT == 0.0) {
            g.fill(x, y + 2, x + 5, y + 7, -13369464);
            g.drawString(font, "  Stable at minimum heat (0 K)", x, y, -13369464, false);
            g.drawString(font, "100% margin", x + W - font.width("100% margin"), y, -16733536, false);
            y += 13;
         } else if (stableT >= maxSafe) {
            g.fill(x, y + 2, x + 5, y + 7, -52429);
            g.drawString(font, "  STABLE ABOVE MELTDOWN THRESHOLD", x, y, -52429, false);
            y += 10;
            g.drawString(font, "  Equilibrium: " + formatK(stableT / heatCap), x, y, -30669, false);
            y += 10;
            g.drawString(font, "  Reactor melts before stabilising.", x, y, -12951958, false);
            y += 13;
         } else {
            g.fill(x, y + 2, x + 5, y + 7, -13369464);
            g.drawString(font, "  Stable temperature: " + formatK(stableT / heatCap), x, y, -13369464, false);
            double margin = (maxSafe - stableT) / maxSafe * 100.0;
            String marginStr = String.format("%.0f%% margin", margin);
            g.drawString(font, marginStr, x + W - font.width(marginStr), y, -16733536, false);
            y += 13;
         }

         g.fill(x, y + 2, x + 5, y + 7, -855668685);
         g.drawString(font, "  Threshold:  " + formatK(maxSafe / heatCap), x, y, -30669, false);
         y += 10;
         g.fill(x, y + 2, x + 5, y + 7, -52429);
         g.drawString(font, "  Meltdown: " + formatK(maxClamp / heatCap), x, y, -855690445, false);
         y += 12;
         g.drawString(font, "Assumes: reactivity=1.0, coolant present", x, y, -12951958, false);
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
      private int drawXAxisLabels(GuiGraphics g, Font font, int x, int y, int W, int plotH, double xMax, double maxSafe, double maxClamp) {
         int labelY = y + plotH + 2;
         double heatCap = this.reactor.getHeatCapacity();
         String zeroStr = "0";
         g.drawString(font, zeroStr, x, labelY, -12951958, false);
         String xMaxStr = formatK(xMax / heatCap);
         int endLabelX = x + W - font.width(xMaxStr);
         g.drawString(font, xMaxStr, endLabelX, labelY, -12951958, false);
         int zeroLabelRight = x + font.width(zeroStr);
         int pad = 4;
         double criticalFrac = maxSafe / xMax;
         int sx = x + (int)(criticalFrac * W);
         String sl = "threshold";
         int sLeft = sx - font.width(sl) / 2;
         if (sLeft > zeroLabelRight + pad && sLeft + font.width(sl) < endLabelX - pad) {
            g.drawString(font, sl, sLeft, labelY, -855668685, false);
         }

         double meltdownFrac = maxClamp / xMax;
         int mx = x + (int)(meltdownFrac * W);
         String ml = "meltdown";
         int mLeft = mx - font.width(ml) / 2;
         if (mLeft > zeroLabelRight + pad && mLeft + font.width(ml) < endLabelX - pad) {
            g.drawString(font, ml, mLeft, labelY, -855690445, false);
         }

         return labelY + 9 + 3;
      }

      @OnlyIn(Dist.CLIENT)
      private static void drawCurve(GuiGraphics g, int plotX, int plotY, int plotW, int plotH, double[] values, double yMax, int samples, int color) {
         Integer prevX = null;
         Integer prevY = null;

         for (int i = 0; i < samples; i++) {
            int px = plotX + (int)((double)i / (samples - 1) * plotW);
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

      private double computeHeatProduction(double T, List<IFissionFuelRodType> rods, double modBonus, PhoenixFissionConfigs.HeatModelConfigs hm) {
         if (this.reactor instanceof MoltenSaltReactorMultiblockMachine msr) {
            if (msr.linerFlowRate > 0 && !(msr.linerHeatPerMb <= 0.0)) {
               int flow = Math.max(1, msr.structuralLinerCount) * msr.linerFlowRate;
               return flow * msr.linerHeatPerMb * (1.0 - msr.xenonPoisonLevel);
            } else {
               return 0.0;
            }
         } else {
            if (rods.isEmpty()) {
               return 0.0;
            }

            double rodInteraction = (rods.size() + 1.0) / 2.0;
            double thermalScalar = Math.pow(1.0 + T / Math.max(1.0, this.reactor.getMaxSafeHeatHU()), 2.0);
            Map<IFissionFuelRodType, Long> groups = rods.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
            double total = 0.0;

            for (Entry<IFissionFuelRodType, Long> e : groups.entrySet()) {
               total += e.getKey().getBaseHeatProduction() * rodInteraction * thermalScalar * e.getValue().longValue() * modBonus * hm.fuelConductivity;
            }

            return total;
         }
      }

      private double computeCooling(double T, List<IFissionCoolerType> coolers, PhoenixFissionConfigs.HeatModelConfigs hm) {
         double cooling = 0.0;
         double heatCapacity = this.reactor.getHeatCapacity();
         double floor = hm.ambientTemperatureHU * heatCapacity;
         double amb = (T - floor) * hm.passiveCoolingConductivity;
         if (amb > 0.0) {
            cooling += amb;
         }

         Map<IFissionCoolerType, Long> groups = coolers.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

         for (Entry<IFissionCoolerType, Long> e : groups.entrySet()) {
            IFissionCoolerType c = e.getKey();
            if (c.isPassive()) {
               if (T > floor) {
                  cooling += c.getFlatCoolingHUt() * e.getValue().longValue();
               }
            } else {
               double conductivity = c.getConductivity() >= 0.0 ? c.getConductivity() : hm.activeCoolingConductivity;
               double coolerTempHU = c.getCoolerTemperature() * heatCapacity;
               double delta = (T - coolerTempHU) * e.getValue().longValue() * conductivity;
               if (delta > 0.0) {
                  cooling += delta;
               }
            }
         }

         return cooling;
      }

      private double findStableTemperature(List<IFissionFuelRodType> rods, List<IFissionCoolerType> coolers, double modBonus, double maxT) {
         PhoenixFissionConfigs.HeatModelConfigs hm = PhoenixFissionConfigs.INSTANCE.fission.heatModel;
         double prevNet = this.computeHeatProduction(0.0, rods, modBonus, hm) - this.computeCooling(0.0, coolers, hm);
         if (prevNet <= 0.0) {
            return 0.0;
         }

         for (int i = 1; i <= 600; i++) {
            double T = maxT * i / 600.0;
            double net = this.computeHeatProduction(T, rods, modBonus, hm) - this.computeCooling(T, coolers, hm);
            if (prevNet > 0.0 && net <= 0.0) {
               double step = maxT / 600.0;
               return T - step + step * (prevNet / (prevNet - net));
            }

            prevNet = net;
         }

         return -1.0;
      }

      private static int computeModBonus(List<IFissionModeratorType> mods) {
         int raw = mods.stream().mapToInt(IFissionModeratorType::getEUBoost).sum();
         return Math.min(raw, PhoenixFissionConfigs.INSTANCE.fission.maxEUBoostPercent);
      }

      private static String formatK(double v) {
         if (v >= 1000000.0) {
            return String.format("%.2fM K", v / 1000000.0);
         } else {
            return v >= 1000.0 ? String.format("%.1fk K", v / 1000.0) : String.format("%.0f K", v);
         }
      }
   }
}

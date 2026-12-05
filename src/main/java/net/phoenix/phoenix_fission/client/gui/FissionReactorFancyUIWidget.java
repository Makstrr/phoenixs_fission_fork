package net.phoenix.phoenix_fission.client.gui;

import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyUIProvider;
import com.gregtechceu.gtceu.api.gui.fancy.TabsWidget;
import com.gregtechceu.gtceu.utils.FormattingUtil;
import com.lowdragmc.lowdraglib.gui.texture.ColorBorderTexture;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.util.DrawerHelper;
import com.lowdragmc.lowdraglib.gui.widget.SlotWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Nonnull;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.phoenix.phoenix_fission.api.block.iface.IFissionBlanketType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionCoolerType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionFuelRodType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionModeratorType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionSensorHatchType;
import net.phoenix.phoenix_fission.api.block.iface.IFissionStabilityHatchType;
import net.phoenix.phoenix_fission.api.machine.multiblock.BreederWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.FissionWorkableElectricMultiblockMachine;
import net.phoenix.phoenix_fission.api.machine.multiblock.managers.FissionComponentManager;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;

public class FissionReactorFancyUIWidget extends FancyMachineUIWidget {
   private final FissionWorkableElectricMultiblockMachine reactor;
   private final boolean isBreeder;
   private static final int BG_TOP = -16512753;
   private static final int BG_BOT = -16710392;
   private static final int GRID_COL = 117499340;
   private static final int MIST_HUE = 8435920;
   private static final int C_CYAN = -16718388;
   private static final int C_TEAL = -16733536;
   private static final int C_DIM = -12951958;
   private static final int C_MID = -9790550;
   private static final int C_WHITE = -2297612;
   private static final int C_GOLD = -15283;
   private static final int C_ORANGE = -30669;
   private static final int C_RED = -52429;
   private static final int C_GREEN = -13369464;
   private static final int C_BLUE = -12276993;
   private static final int C_PURPLE = -3381505;
   private static final int A_FUEL = -35004;
   private static final int A_MODS = -12255318;
   private static final int A_COOL = -12276993;
   private static final int A_BLNK = -3381505;
   private int activePanel = 0;
   private int hudScroll = 0;
   private final int[] panelScroll = new int[5];
   private final int[][] tabBtnBounds = new int[4][4];
   private final int[] backBtnBounds = new int[4];
   private final int[] trendGraphBounds = new int[4];
   private int tabCount = 0;
   private static final int HISTORY_LEN = 64;
   private static final int HISTORY_SAMPLE_INTERVAL_MS = 250;
   private final double[] netHeatHistory = new double[64];
   private final double[] coolingHistory = new double[64];
   private int historyHead = 0;
   private int historyFilled = 0;
   private long lastSampleMs = 0L;
   private double netHeatPeak = 1.0;
   private double coolingPeak = 1.0;

   public FissionReactorFancyUIWidget(IFancyUIProvider provider, int width, int height) {
      super(provider, width, height);
      this.reactor = (FissionWorkableElectricMultiblockMachine)provider;
      this.isBreeder = provider instanceof BreederWorkableElectricMultiblockMachine;
      this.setBackground(new IGuiTexture[]{(IGuiTexture)null});
   }

   public void initWidget() {
      super.initWidget();
      this.applyTheme();
      applySlotTheme(this);
   }

   static void applySlotTheme(WidgetGroup group) {
      for (Widget w : group.widgets) {
         if (w instanceof SlotWidget slot) {
            slot.setBackground(new IGuiTexture[]{new ColorBorderTexture(1, -1157569076).setColor(-16444128)});
         } else if (w instanceof WidgetGroup wg) {
            applySlotTheme(wg);
         }
      }
   }

   static void applyTheme(TabsWidget tabs) {
      tabs.setTabTexture(new ColorBorderTexture(1, -1157569076).setColor(-16709616));
      tabs.setTabHoverTexture(new ColorBorderTexture(1, -587143732).setColor(-16377819));
      tabs.setTabPressedTexture(new ColorBorderTexture(1, -16733536).setColor(-16766928));
      tabs.setLeftButtonTexture(new ColorBorderTexture(1, -2013207092).setColor(-16709616));
      tabs.setLeftButtonHoverTexture(new ColorBorderTexture(1, -1157569076).setColor(-16377819));
      tabs.setRightButtonTexture(new ColorBorderTexture(1, -2013207092).setColor(-16709616));
      tabs.setRightButtonHoverTexture(new ColorBorderTexture(1, -1157569076).setColor(-16377819));
   }

   private void applyTheme() {
      applyTheme(this.sideTabsWidget);
      this.sideTabsWidget.addSelfPosition(-3, 0);
   }

   public boolean mouseWheelMove(double mouseX, double mouseY, double amount) {
      if (this.currentPage == this.mainPage) {
         if (this.activePanel > 0) {
            this.panelScroll[this.activePanel - 1] = Math.max(0, this.panelScroll[this.activePanel - 1] - (int)(amount * 10.0));
            return true;
         }

         if (this.activePanel == 0) {
            this.hudScroll = Math.max(0, Math.min(80, this.hudScroll - (int)(amount * 12.0)));
            return true;
         }
      }

      return super.mouseWheelMove(mouseX, mouseY, amount);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0 && this.currentPage == this.mainPage) {
         if (this.activePanel > 0 && inBounds(this.backBtnBounds, mouseX, mouseY)) {
            this.activePanel = 0;
            return true;
         }

         if (this.activePanel == 0 && inBounds(this.trendGraphBounds, mouseX, mouseY)) {
            this.activePanel = 5;
            this.panelScroll[4] = 0;
            return true;
         }

         if (this.activePanel == 0) {
            for (int i = 0; i < this.tabCount; i++) {
               if (inBounds(this.tabBtnBounds[i], mouseX, mouseY)) {
                  this.activePanel = i + 1;
                  this.panelScroll[i] = 0;
                  return true;
               }
            }
         }
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   private static boolean inBounds(int[] b, double mx, double my) {
      return b[2] > 0 && mx >= b[0] && mx <= b[0] + b[2] && my >= b[1] && my <= b[1] + b[3];
   }

   @OnlyIn(Dist.CLIENT)
   public void drawInBackground(@Nonnull GuiGraphics g, int mouseX, int mouseY, float dt) {
      int x = this.getPosition().x;
      int y = this.getPosition().y;
      int w = this.getSize().width;
      int h = this.getSize().height;
      DrawerHelper.drawGradientRect(g, x, y, w, h, -16512753, -16710392, false);
      this.drawGrid(g, x, y, w, h);
      this.drawScanlines(g, x, y, w, h);
      this.drawMist(g, x, y, w, h);
      super.drawInBackground(g, mouseX, mouseY, dt);
      if (this.currentPage == this.mainPage && this.pageContainer != null) {
         int contentY = this.pageContainer.getPosition().y;
         int titleH = contentY - y;
         if (titleH > 4) {
            g.fill(x, y, x + w, contentY, -16512753);
            g.fill(x + 3, y + 3, x + 6, contentY - 3, -16733536);
            Font titleFont = Minecraft.getInstance().font;
            String uiTitle = this.isBreeder ? "BREEDER FISSION REACTOR" : "FISSION REACTOR";
            int titleY = y + (titleH - 9) / 2;
            g.drawString(titleFont, uiTitle, x + 10, titleY, -16718388, false);
            g.fill(x, contentY - 1, x + w, contentY, 1140909516);
         }
      }

      this.sampleHistoryIfDue();
      this.drawHudIfHome(g);
      DrawerHelper.drawBorder(g, x, y, w, h, this.borderColor(), 1);
      DrawerHelper.drawBorder(g, x + 2, y + 2, w - 4, h - 4, 570484172, 1);
   }

   @OnlyIn(Dist.CLIENT)
   private void drawHudIfHome(GuiGraphics g) {
      if (this.currentPage == this.mainPage) {
         if (this.pageContainer != null && !this.pageContainer.widgets.isEmpty()) {
            Widget page = (Widget)this.pageContainer.widgets.get(0);
            int px = page.getPosition().x;
            int py = page.getPosition().y;
            int pw = page.getSize().width;
            int ph = page.getSize().height;
            g.enableScissor(px - 2, py - 2, px + pw + 2, py + ph + 2);
            int cx = px + 6;
            int cy = py + 5;
            int cw = pw - 12;
            int ch = ph - 8;
            if (this.reactor.meltdownTimerTicks <= 0 && (this.reactor.meltdownTimerMax <= 0 || !this.reactor.isScramActive())) {
               switch (this.activePanel) {
                  case 1:
                     this.drawFuelPanel(g, cx, cy, cw, ch);
                     break;
                  case 2:
                     this.drawModsPanel(g, cx, cy, cw, ch);
                     break;
                  case 3:
                     this.drawCoolPanel(g, cx, cy, cw, ch);
                     break;
                  case 4:
                     this.drawBlnkPanel(g, cx, cy, cw, ch);
                     break;
                  case 5:
                     this.drawHeatDetailPanel(g, cx, cy, cw, ch);
                     break;
                  default:
                     this.drawReactorHUD(g, cx, cy, cw);
               }
            } else {
               drawMeltdownScreen(g, Minecraft.getInstance().font, px, py, pw, ph, this.reactor);
            }

            g.disableScissor();
         }
      }
   }

   @OnlyIn(Dist.CLIENT)
   private void sampleHistoryIfDue() {
      if (this.reactor.isFormed()) {
         long now = System.currentTimeMillis();
         if (now - this.lastSampleMs >= 250L) {
            this.lastSampleMs = now;
            double netHeat = this.reactor.lastHeatGainedPerTick - this.reactor.lastHeatRemovedPerTick;
            double cooling = this.reactor.lastProvidedCooling;
            this.netHeatHistory[this.historyHead] = netHeat;
            this.coolingHistory[this.historyHead] = cooling;
            this.historyHead = (this.historyHead + 1) % 64;
            this.historyFilled = Math.min(64, this.historyFilled + 1);
            double sampleMag = Math.max(Math.abs(netHeat), 1.0);
            this.netHeatPeak = Math.max(sampleMag, this.netHeatPeak * 0.995);
            this.coolingPeak = Math.max(Math.max(cooling, 1.0), this.coolingPeak * 0.995);
         }
      }
   }

   @OnlyIn(Dist.CLIENT)
   private void drawReactorHUD(GuiGraphics g, int x, int y, int W) {
      y -= this.hudScroll;
      Font font = Minecraft.getInstance().font;
      boolean formed = this.reactor.isFormed();
      if (formed) {
         this.reactor.getRecipeLogic().isWorking();
      }

      y = this.drawHeader(g, font, x, y, W, formed);
      if (!formed) {
         g.drawString(font, "Structure not complete", x + 4, y + 6, -12951958, false);
      } else {
         y = this.drawHeatSection(g, font, x, y, W);
         y = this.drawTrendGraph(g, font, x, y, W);
         if (PhoenixFissionConfigs.INSTANCE.fission.enableDirectEUOutput) {
            y = this.drawStatsSection(g, font, x, y, W);
         } else {
            y = this.drawStatsNoEU(g, font, x, y, W);
         }

         y = this.drawTabBar(g, font, x, y, W);
         y = this.drawStabilityBar(g, font, x, y, W);
         this.drawStatusFooter(g, font, x, y + 2, W);
      }
   }

   @OnlyIn(Dist.CLIENT)
   private int drawHeader(GuiGraphics g, Font font, int x, int y, int W, boolean formed) {
      String title = this.isBreeder ? "BREEDER REACTOR" : "FISSION REACTOR";
      boolean scrammed = formed && this.reactor.isScramActive();
      boolean isCurrentlyRunning = formed && !scrammed && this.reactor.isRunningForHud();
      if (System.currentTimeMillis() % 1000L < 50L) {
         System.out
            .println(
               "[FISSION-UI]["
                  + this.reactor.getPos()
                  + "] formed="
                  + formed
                  + " scrammed="
                  + scrammed
                  + " runningForHud(client)="
                  + this.reactor.isRunningForHud()
                  + " isCurrentlyRunning="
                  + isCurrentlyRunning
            );
      }

      String badge;
      int badgeColor;
      if (!formed) {
         badge = "OFFLINE";
         badgeColor = -12951958;
      } else if (scrammed) {
         badge = "SCRAMMED";
         badgeColor = -52429;
      } else if (isCurrentlyRunning) {
         badge = "RUNNING";
         badgeColor = -13369464;
      } else {
         badge = "STANDBY";
         badgeColor = -15283;
      }

      int bw = font.width(badge) + 8;
      int bh = 10;
      int bx = x + W - bw;
      int by = y - 1;
      g.fill(bx, by, bx + bw, by + bh, 1140850688);
      DrawerHelper.drawBorder(g, bx, by, bw, bh, -2013265920 | badgeColor & 16777215, 1);
      if (scrammed) {
         drawHazardStripe(g, bx, by + bh - 2, bw);
      }

      g.drawString(font, badge, bx + 4, by + 1, badgeColor, false);
      int dotColor = !formed ? -12951958 : (scrammed ? -52429 : (isCurrentlyRunning ? pulsingColor(-13369464, -5570612, 0.006) : -15283));
      g.fill(x, y + 2, x + 5, y + 7, dotColor);
      int titleMaxW = bx - x - 12;
      g.drawString(font, truncate(font, title, titleMaxW), x + 9, y, -16718388, false);
      y += 12;
      g.fill(x, y, x + W, y + 1, -16733536);
      g.fill(x, y + 1, x + W, y + 2, 855696844);
      return y + 5;
   }

   @OnlyIn(Dist.CLIENT)
   private static void drawHazardStripe(GuiGraphics g, int x, int y, int w) {
      int stripeW = 3;
      boolean red = true;

      for (int sx = 0; sx < w; sx += stripeW) {
         int segW = Math.min(stripeW, w - sx);
         g.fill(x + sx, y, x + sx + segW, y + 2, red ? -52429 : -15066598);
         red = !red;
      }
   }

   @OnlyIn(Dist.CLIENT)
   private int drawHeatSection(GuiGraphics g, Font font, int x, int y, int W) {
      double meltdownHeat = this.reactor.getMaxSafeHeatHU();
      double heat = this.reactor.getHeat();
      double displayScale = meltdownHeat * 1.15;
      double pct = Math.min(1.0, heat / displayScale);
      double pctOfMeltdown = heat / meltdownHeat;
      double netDelta = this.reactor.lastHeatGainedPerTick - this.reactor.lastHeatRemovedPerTick;
      String deltaStr;
      int deltaColor;
      if (Math.abs(netDelta) < 0.05) {
         deltaStr = "~ stable";
         deltaColor = -9790550;
      } else if (netDelta > 0.0) {
         deltaStr = String.format("+%.1f/t", netDelta);
         deltaColor = netDelta > 5.0 ? -52429 : -30669;
      } else {
         deltaStr = String.format("%.1f/t", netDelta);
         deltaColor = -13369464;
      }

      g.drawString(font, "HEAT", x, y, -9790550, false);
      g.drawString(font, deltaStr, x + W - font.width(deltaStr), y, deltaColor, false);
      y += 10;
      int barH = 8;
      int fillW = (int)(pct * W);
      int half = W / 2;
      g.fill(x, y, x + W, y + barH, 587202559);
      g.fill(x, y, x + 1, y + barH, 1157627903);
      if (fillW > 0) {
         DrawerHelper.drawGradientRect(g, x, y, Math.min(fillW, half), barH, -13369464, -15283, true);
         if (fillW > half) {
            DrawerHelper.drawGradientRect(g, x + half, y, fillW - half, barH, -15283, -52429, true);
         }
      }

      int meltdownX = x + (int)(meltdownHeat / displayScale * W);
      g.fill(meltdownX, y - 1, meltdownX + 1, y + barH + 1, -1426063361);
      y += barH + 2;
      g.drawString(font, "meltdown", meltdownX - font.width("meltdown") / 2, y, 1442840575, false);
      y += 10;
      String pctStr = String.format("%.1f%%", pctOfMeltdown * 100.0);
      String absStr = String.format("%.0f K", this.reactor.getHeatKelvin());
      int pctColor = pctOfMeltdown > 0.85 ? -52429 : (pctOfMeltdown > 0.5 ? -30669 : -13369464);
      g.drawString(font, pctStr, x, y, pctColor, false);
      g.drawString(font, absStr, x + W - font.width(absStr), y, pctColor, false);
      y += 10;
      rule(g, x, W, y);
      return y + 4;
   }

   @OnlyIn(Dist.CLIENT)
   private int drawTrendGraph(GuiGraphics g, Font font, int x, int y, int W) {
      int regionStart = y;
      g.drawString(font, "NET HEAT / COOLANT", x, y, -9790550, false);
      String hint = "details >";
      g.drawString(font, hint, x + W - font.width(hint), y, -16733536, false);
      y += 10;
      int plotH = 22;
      int plotY = y;
      g.fill(x, plotY, x + W, plotY + plotH, 419430399);
      DrawerHelper.drawBorder(g, x, plotY, W, plotH, 855696844, 1);
      int midY = plotY + plotH / 2;
      g.fill(x, midY, x + W, midY + 1, 872415231);
      this.drawTrendLines(g, x, plotY, W, plotH);
      y = plotY + plotH + 3;
      rule(g, x, W, y);
      this.trendGraphBounds[0] = x;
      this.trendGraphBounds[1] = regionStart;
      this.trendGraphBounds[2] = W;
      this.trendGraphBounds[3] = y - regionStart;
      return y + 4;
   }

   @OnlyIn(Dist.CLIENT)
   private void drawTrendLines(GuiGraphics g, int x, int plotY, int W, int plotH) {
      if (this.historyFilled < 2) {
         Font font = Minecraft.getInstance().font;
         g.drawString(font, "Collecting data...", x + 4, plotY + plotH / 2 - 4, -12951958, false);
      } else {
         int n = this.historyFilled;
         int oldest = (this.historyHead - n + 64) % 64;
         int midY = plotY + plotH / 2;
         float stepX = W / 63.0F;
         Integer prevHx = null;
         Integer prevHy = null;
         Integer prevCx = null;
         Integer prevCy = null;

         for (int i = 0; i < n; i++) {
            int idx = (oldest + i) % 64;
            int slot = 64 - n + i;
            int px = x + (int)(slot * stepX);
            double netHeat = this.netHeatHistory[idx];
            double cooling = this.coolingHistory[idx];
            double heatNorm = clamp(netHeat / this.netHeatPeak, -1.0);
            int hy = midY - (int)(heatNorm * (plotH / 2.0F - 2.0F));
            double coolNorm = clamp(cooling / this.coolingPeak, 0.0);
            int cy = plotY + plotH - 2 - (int)(coolNorm * (plotH - 4));
            if (prevHx != null) {
               drawLine(g, prevHx, prevHy, px, hy, netHeat >= 0.0 ? -30669 : -13369464);
            }

            if (prevCx != null) {
               drawLine(g, prevCx, prevCy, px, cy, -12276993);
            }

            prevHx = px;
            prevHy = hy;
            prevCx = px;
            prevCy = cy;
         }

         g.fill(prevHx - 1, prevHy - 1, prevHx + 2, prevHy + 2, -1);
         g.fill(prevCx - 1, prevCy - 1, prevCx + 2, prevCy + 2, -1);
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

   private static double clamp(double v, double lo) {
      return Math.max(lo, Math.min(1.0, v));
   }

   @OnlyIn(Dist.CLIENT)
   private int drawPerTickBreakdown(GuiGraphics g, Font font, int x, int y, int W) {
      double gained = this.reactor.lastHeatGainedPerTick;
      double removed = this.reactor.lastHeatRemovedPerTick;
      int cooling = this.reactor.lastProvidedCooling;
      g.drawString(font, "PER TICK", x, y, -9790550, false);
      y += 11;
      y = drawStatRow(g, font, x, y, W, "Heat generated", String.format("+%.1f HU/t", gained), gained > 0.0 ? -35004 : -12951958);
      y = drawStatRow(g, font, x, y, W, "Heat removed", String.format("-%.1f HU/t", removed), removed > 0.0 ? -13369464 : -12951958);
      return drawStatRow(g, font, x, y, W, "Max cool @ cap", cooling + " HU/t", cooling > 0 ? -12276993 : -12951958);
   }

   @OnlyIn(Dist.CLIENT)
   private static int drawStatRow(GuiGraphics g, Font font, int x, int y, int W, String label, String value, int valueColor) {
      g.drawString(font, label, x, y, -9790550, false);
      g.drawString(font, value, x + W - font.width(value), y, valueColor, false);
      return y + 10;
   }

   @OnlyIn(Dist.CLIENT)
   private int drawStatsSection(GuiGraphics g, Font font, int x, int y, int W) {
      boolean hasCoolant = this.reactor.lastHasCoolant;
      int boostPct = this.reactor.getFuelManager().calcEUBoost();
      int discPct = this.reactor.getFuelManager().calcFuelDiscount();
      int boxH = 28;
      g.fill(x, y, x + W, y + boxH, 570469051);
      DrawerHelper.drawBorder(g, x, y, W, boxH, 1426122188, 1);
      String euStr = FormattingUtil.formatNumbers(this.reactor.lastGeneratedEUt) + " EU/t";
      String parStr = "x" + this.reactor.lastParallels + " par";
      int parW = font.width(parStr);
      int euMaxW = W - parW - 4 - 6 - 4;
      g.drawString(font, truncate(font, euStr, euMaxW), x + 4, y + 3, -2297612, false);
      g.drawString(font, parStr, x + W - parW - 4, y + 3, -9790550, false);
      String boostStr = "+" + boostPct + "% EU";
      String discStr = "-" + discPct + "% fuel";
      g.drawString(font, boostStr, x + 4, y + 15, boostPct > 0 ? -5570612 : -12951958, false);
      g.drawString(font, discStr, x + W - font.width(discStr) - 4, y + 15, discPct > 0 ? -15283 : -12951958, false);
      y += boxH + 3;
      if (this.reactor.isOverCooled) {
         g.fill(x, y + 1, x + 5, y + 6, pulsingColor(-12276993, -5579265, 0.014));
         g.drawString(font, "  OVER-COOLED  (90% coolant refund, no EU)", x, y, -12276993, false);
      } else {
         String coolantStr = hasCoolant ? "  Coolant OK" : "  NO COOLANT";
         g.fill(x, y + 1, x + 5, y + 6, hasCoolant ? -13369464 : pulsingColor(-52429, -26266, 0.012));
         g.drawString(font, coolantStr, x, y, hasCoolant ? -5570612 : -52429, false);
      }

      y += 11;
      rule(g, x, W, y);
      return y + 4;
   }

   @OnlyIn(Dist.CLIENT)
   private int drawStatsNoEU(GuiGraphics g, Font font, int x, int y, int W) {
      boolean hasCoolant = this.reactor.lastHasCoolant;
      int boostPct = this.reactor.getFuelManager().calcEUBoost();
      int discPct = this.reactor.getFuelManager().calcFuelDiscount();
      String parStr = "x" + this.reactor.lastParallels + " parallels";
      String boostStr = "+" + boostPct + "% heat";
      String discStr = "-" + discPct + "% fuel";
      g.drawString(font, parStr, x, y, -9790550, false);
      y += 10;
      g.drawString(font, boostStr, x + 4, y, boostPct > 0 ? -5570612 : -12951958, false);
      g.drawString(font, discStr, x + W / 2 - font.width(discStr) / 2, y, discPct > 0 ? -15283 : -12951958, false);
      y += 10;
      if (this.reactor.isOverCooled) {
         g.fill(x, y + 1, x + 5, y + 6, pulsingColor(-12276993, -5579265, 0.014));
         g.drawString(font, "  OVER-COOLED  (90% coolant refund, no EU)", x, y, -12276993, false);
      } else {
         String coolantStr = hasCoolant ? "  Coolant OK" : "  NO COOLANT";
         g.fill(x, y + 1, x + 5, y + 6, hasCoolant ? -13369464 : pulsingColor(-52429, -26266, 0.012));
         g.drawString(font, coolantStr, x, y, hasCoolant ? -5570612 : -52429, false);
      }

      y += 11;
      rule(g, x, W, y);
      return y + 4;
   }

   @OnlyIn(Dist.CLIENT)
   private int drawTabBar(GuiGraphics g, Font font, int x, int y, int W) {
      FissionComponentManager comp = this.reactor.getComponentManager();
      List<IFissionFuelRodType> fuels = comp.getActiveFuelRods();
      List<IFissionModeratorType> mods = comp.getActiveModerators();
      List<IFissionCoolerType> coolers = comp.getActiveCoolers();
      List<IFissionBlanketType> blankets = comp.getActiveBlankets();

      record Tab(String label, int accentColor, int count, boolean show) {
      }

      List<Tab> tabs = new ArrayList<>();
      tabs.add(new Tab("FUEL", -35004, fuels.size(), true));
      tabs.add(new Tab("MODS", -12255318, mods.size(), true));
      tabs.add(new Tab("COOL", -12276993, coolers.size(), true));
      tabs.add(new Tab("BLNK", -3381505, blankets.size(), this.isBreeder));
      List<Tab> shown = tabs.stream().filter(Tab::show).toList();
      this.tabCount = shown.size();
      int gap = 4;
      int btnH = 14;
      int totalGap = gap * (shown.size() - 1);
      int btnW = shown.isEmpty() ? W : (W - totalGap) / shown.size();
      g.drawString(font, "COMPONENTS", x, y, -9790550, false);
      y += 11;

      for (int i = 0; i < shown.size(); i++) {
         Tab tab = shown.get(i);
         int bx = x + i * (btnW + gap);
         boolean empty = tab.count() == 0;
         int accent = empty ? -12951958 : tab.accentColor();
         int bgCol = empty ? 570425344 : 855638016;
         g.fill(bx, y, bx + btnW, y + btnH, bgCol);
         g.fill(bx, y, bx + btnW, y + 2, empty ? 872415231 : -1157627904 | accent & 16777215);
         DrawerHelper.drawBorder(g, bx, y, btnW, btnH, 1711276032 | accent & 16777215, 1);
         String btnText = tab.label() + (empty ? "" : " " + tab.count());
         int tw = font.width(btnText);
         g.drawString(font, btnText, bx + (btnW - tw) / 2, y + 3, empty ? -12951958 : accent, false);
         this.tabBtnBounds[i][0] = bx;
         this.tabBtnBounds[i][1] = y;
         this.tabBtnBounds[i][2] = btnW;
         this.tabBtnBounds[i][3] = btnH;
      }

      for (int i = shown.size(); i < 4; i++) {
         Arrays.fill(this.tabBtnBounds[i], 0);
      }

      y += btnH + 5;
      rule(g, x, W, y);
      return y + 4;
   }

   @OnlyIn(Dist.CLIENT)
   private int drawStabilityBar(GuiGraphics g, Font font, int x, int y, int W) {
      List<IFissionStabilityHatchType> stabHatches = this.reactor.getComponentManager().getActiveStabilityHatches();
      List<IFissionSensorHatchType> sensorHatches = this.reactor.getComponentManager().getActiveSensorHatches();
      int totalStability = stabHatches.stream().mapToInt(IFissionStabilityHatchType::getStability).sum();
      int maxStability = 100;
      String stabLabel = "STAB";
      int stabCount = stabHatches.size();
      g.drawString(font, stabLabel, x, y, stabCount > 0 ? -13369464 : -12951958, false);
      int barX = x + font.width(stabLabel) + 4;
      int sensBarW = W - font.width(stabLabel) - 4 - font.width("x00 +000") - 2;
      int barH = 5;
      int barY = y + 1;
      g.fill(barX, barY, barX + sensBarW, barY + barH, 587202559);
      if (stabCount > 0) {
         double stabFrac = Math.min(1.0, (double)totalStability / maxStability);
         int fillW = (int)(stabFrac * sensBarW);
         if (fillW > 0) {
            int stabCol = stabFrac >= 1.0 ? -13369464 : (stabFrac > 0.5 ? -5570612 : -15283);
            g.fill(barX, barY, barX + fillW, barY + barH, stabCol);
         }
      }

      DrawerHelper.drawBorder(g, barX, barY, sensBarW, barH, 1140909516, 1);
      String stabRight = "x" + stabCount + " +" + totalStability;
      g.drawString(font, stabRight, x + W - font.width(stabRight), y, stabCount > 0 ? -9790550 : -12951958, false);
      y += 8;
      int sensorCount = sensorHatches.size();
      String sensLabel = "SENS";
      g.drawString(font, sensLabel, x, y, sensorCount > 0 ? -12276993 : -12951958, false);
      int sensBarX = x + font.width(sensLabel) + 4;
      g.fill(sensBarX, y + 1, sensBarX + sensBarW, y + 1 + barH, 587202559);
      if (sensorCount > 0) {
         int maxSens = 4;
         double sensFrac = Math.min(1.0, (double)sensorCount / maxSens);
         int sfillW = (int)(sensFrac * sensBarW);
         if (sfillW > 0) {
            g.fill(sensBarX, y + 1, sensBarX + sfillW, y + 1 + barH, -12276993);
         }
      }

      DrawerHelper.drawBorder(g, sensBarX, y + 1, sensBarW, barH, 1140909516, 1);
      String sensRight = "x" + sensorCount;
      g.drawString(font, sensRight, x + W - font.width(sensRight), y, sensorCount > 0 ? -9790550 : -12951958, false);
      y += 8;
      rule(g, x, W, y);
      return y + 4;
   }

   @OnlyIn(Dist.CLIENT)
   private void drawStatusFooter(GuiGraphics g, Font font, int x, int y, int W) {
      double maxHeat = this.reactor.getMaxSafeHeatHU();
      double heat = this.reactor.getHeat();
      int timerTicks = this.reactor.meltdownTimerTicks;
      int timerMax = this.reactor.meltdownTimerMax;
      boolean scrammed = this.reactor.isScramActive();
      if (timerTicks >= 0) {
         double frac = timerMax > 0 ? (double)timerTicks / timerMax : 1.0;
         int barH = 6;
         int fillW = (int)(frac * W);
         g.fill(x, y, x + W, y + barH, 1140850688);
         int fillCol = scrammed ? -5618688 : pulsingColor(-52429, -30652, 0.012);
         if (fillW > 0) {
            g.fill(x, y, x + fillW, y + barH, fillCol);
         }

         DrawerHelper.drawBorder(g, x, y, W, barH, scrammed ? -2002098688 : -1996541184, 1);
         String leftStr = scrammed ? "MELTDOWN" : "MELTDOWN  " + (int)Math.ceil(timerTicks / 20.0) + "s";
         String rightStr = scrammed ? "PAUSED - SCRAM" : String.format("%.0f%%", frac * 100.0);
         int rightColor = scrammed ? -21948 : -52429;
         g.drawString(font, leftStr, x, y - 9, scrammed ? -21948 : pulsingColor(-52429, -26266, 0.01), false);
         g.drawString(font, rightStr, x + W - font.width(rightStr), y - 9, rightColor, false);
         y += barH + 3;
      }

      if (timerTicks > 0 && !scrammed) {
         drawWrappedFooterLine(g, font, x, y, W, "!! EVACUATE -- meltdown imminent", pulsingColor(-52429, -26266, 0.01));
      } else if (scrammed) {
         g.fill(x, y + 2, x + 5, y + 7, -52429);
         drawWrappedFooterLine(g, font, x, y, W, "  SCRAMMED -- reset scram hatch to resume", -52429);
      } else if (heat > maxHeat) {
         drawWrappedFooterLine(g, font, x, y, W, "!! OVERHEAT -- reduce parallels or improve cooling", -30669);
      } else if (this.reactor.isOverCooled) {
         drawWrappedFooterLine(g, font, x, y, W, "OVER-COOLED -- reduce cooling or add fuel rods", pulsingColor(-12276993, -5579265, 0.012));
      } else if (!this.reactor.lastHasCoolant) {
         drawWrappedFooterLine(g, font, x, y, W, "!! COOLANT DEPLETED -- supply coolant fluid", -15283);
      } else if (this.isBreeder) {
         List<IFissionBlanketType> blankets = this.reactor.getComponentManager().getActiveBlankets();
         IFissionBlanketType pb = blankets.stream()
            .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
            .entrySet()
            .stream()
                 .max(Entry.<IFissionBlanketType, Long>comparingByValue().thenComparing(e -> e.getKey().getName()))
                 .map(Entry::getKey)
            .orElse(null);
         if (pb == null) {
            g.drawString(font, "  No blanket installed", x, y, -12951958, false);
         } else {
            g.fill(x, y + 2, x + 5, y + 7, -3381505);
            drawWrappedFooterLine(g, font, x, y, W, "  Breeding: " + pb.getName(), -3381505);
         }
      } else {
         g.fill(x, y + 2, x + 5, y + 7, -13369464);
         g.drawString(font, "  Nominal", x, y, -13369464, false);
      }
   }

   @OnlyIn(Dist.CLIENT)
   private static void drawWrappedFooterLine(GuiGraphics g, Font font, int x, int y, int W, String text, int color) {
      for (String line : wrapText(font, text, W)) {
         g.drawString(font, line, x, y, color, false);
         y += 10;
      }
   }

   @OnlyIn(Dist.CLIENT)
   private void drawFuelPanel(GuiGraphics g, int x, int y, int W, int H) {
      Font font = Minecraft.getInstance().font;
      List<IFissionFuelRodType> fuels = this.reactor.getComponentManager().getActiveFuelRods();
      y = this.drawSubHeader(g, font, x, y, W, "FUEL RODS", -35004);
      if (fuels.isEmpty()) {
         g.drawString(font, "No fuel rods installed.", x, y, -12951958, false);
      } else {
         LinkedHashMap<IFissionFuelRodType, Long> counts = groupBy(fuels);
         int textW = W - 10;

         record FuelCard(IFissionFuelRodType type, long count, List<String> cycleLines) {
         }

         List<FuelCard> cards = new ArrayList<>();
         int totalH = 0;

         for (Entry<IFissionFuelRodType, Long> e : counts.entrySet()) {
            String cycle = prettyName(e.getKey().getFuelKey()) + " ->" + prettyName(e.getKey().getOutputKey());
            List<String> lines = wrapText(font, cycle, textW);
            cards.add(new FuelCard(e.getKey(), e.getValue(), lines));
            totalH += 33 + lines.size() * 9;
         }

         int contentStart = y;
         int maxScroll = Math.max(0, totalH - (H - 4));
         this.panelScroll[0] = Math.min(this.panelScroll[0], maxScroll);
         int scroll = this.panelScroll[0];
         g.enableScissor(x, y, x + W - 5, y + H - 4);
         int iy = y - scroll;

         for (FuelCard card : cards) {
            IFissionFuelRodType f = card.type();
            int cardH = 33 + card.cycleLines().size() * 9;
            if (iy + cardH > contentStart && iy < contentStart + H - 4) {
               g.fill(x, iy, x + 2, iy + cardH - 2, f.getTintColor() | 0xFF000000);
               String right1 = "x" + card.count();
               int r1w = font.width(right1);
               g.drawString(font, truncate(font, f.getName(), W - r1w - 14), x + 5, iy + 2, -2297612, false);
               g.drawString(font, right1, x + W - r1w - 6, iy + 2, -15283, false);
               long cnt = card.count();
               String heatStr = f.getBaseHeatProduction() + " HU/rod";
               String totalStr = "= " + f.getBaseHeatProduction() * cnt + " HU/t";
               g.drawString(font, heatStr, x + 5, iy + 12, -35004, false);
               g.drawString(font, totalStr, x + W - font.width(totalStr) - 6, iy + 12, -17562, false);
               double durSec = f.getDurationTicks() / 20.0;
               String durStr = String.format(Locale.ROOT, "%.0fs cycle", durSec);
               String amtStr = "x" + f.getAmountPerCycle() + " per cycle";
               g.drawString(font, durStr, x + 5, iy + 21, -9790550, false);
               g.drawString(font, amtStr, x + W - font.width(amtStr) - 6, iy + 21, -12951958, false);
               int ly = iy + 30;

               for (String line : card.cycleLines()) {
                  g.drawString(font, line, x + 5, ly, -12951958, false);
                  ly += 9;
               }

               g.fill(x, iy + cardH - 2, x + W - 6, iy + cardH - 1, 587202559);
            }

            iy += cardH;
         }

         g.disableScissor();
         drawScrollbar(g, x + W - 4, contentStart, H - 4, scroll, totalH);
      }
   }

   @OnlyIn(Dist.CLIENT)
   private void drawModsPanel(GuiGraphics g, int x, int y, int W, int H) {
      Font font = Minecraft.getInstance().font;
      List<IFissionModeratorType> mods = this.reactor.getComponentManager().getActiveModerators();
      y = this.drawSubHeader(g, font, x, y, W, "MODERATORS", -12255318);
      if (mods.isEmpty()) {
         g.drawString(font, "No moderators installed.", x, y, -12951958, false);
      } else {
         LinkedHashMap<IFissionModeratorType, Long> counts = groupBy(mods);
         int CARD = 32;
         int contentStart = y;
         int contentH = counts.size() * CARD;
         int maxScroll = Math.max(0, contentH - (H - 4));
         this.panelScroll[1] = Math.min(this.panelScroll[1], maxScroll);
         int scroll = this.panelScroll[1];
         g.enableScissor(x, y, x + W - 5, y + H - 4);
         int iy = y - scroll;

         for (Entry<IFissionModeratorType, Long> e : counts.entrySet()) {
            IFissionModeratorType m = e.getKey();
            if (iy + CARD > contentStart && iy < contentStart + H - 4) {
               g.fill(x, iy, x + 2, iy + CARD - 2, m.getTintColor() | 0xFF000000);
               String right1 = "x" + e.getValue();
               int right1W = font.width(right1);
               g.drawString(font, truncate(font, m.getName(), W - right1W - 14), x + 5, iy + 2, -2297612, false);
               g.drawString(font, right1, x + W - right1W - 6, iy + 2, -15283, false);
               int eu = m.getEUBoost();
               int disc = m.getFuelDiscount();
               String euStr = "+" + eu + "% EU";
               String discStr = "-" + disc + "% fuel";
               g.drawString(font, euStr, x + 5, iy + 12, eu > 0 ? -5570612 : -12951958, false);
               g.drawString(font, discStr, x + W - font.width(discStr) - 6, iy + 12, disc > 0 ? -15283 : -12951958, false);
               int parB = m.getParallelBonus();
               double heatMulti = m.getHeatMultiplier();
               String parStr = parB > 0 ? "+" + parB + " parallel" : "no par bonus";
               String heatStr = String.format(Locale.ROOT, "x%.1f heat", heatMulti);
               g.drawString(font, parStr, x + 5, iy + 21, parB > 0 ? -12255318 : -12951958, false);
               g.drawString(font, heatStr, x + W - font.width(heatStr) - 6, iy + 21, heatMulti > 1.0 ? -30669 : -9790550, false);
               g.fill(x, iy + CARD - 2, x + W - 6, iy + CARD - 1, 587202559);
            }

            iy += CARD;
         }

         g.disableScissor();
         drawScrollbar(g, x + W - 4, contentStart, H - 4, scroll, contentH);
      }
   }

   @OnlyIn(Dist.CLIENT)
   private void drawCoolPanel(GuiGraphics g, int x, int y, int W, int H) {
      Font font = Minecraft.getInstance().font;
      List<IFissionCoolerType> coolers = this.reactor.getComponentManager().getActiveCoolers();
      y = this.drawSubHeader(g, font, x, y, W, "COOLERS", -12276993);
      if (coolers.isEmpty()) {
         g.drawString(font, "No cooler blocks installed.", x, y, -12951958, false);
         g.drawString(font, "Coolers reduce reactor temperature.", x, y + 11, -9790550, false);
      } else {
         LinkedHashMap<IFissionCoolerType, Long> counts = groupBy(coolers);
         int textW = W - 10;
         double currentHeat = this.reactor.getHeat();

         record CoolCard(IFissionCoolerType type, long count, List<String> extraLines, boolean passive) {
         }

         List<CoolCard> cards = new ArrayList<>();
         int totalH = 0;

         for (Entry<IFissionCoolerType, Long> e : counts.entrySet()) {
            IFissionCoolerType c = e.getKey();
            boolean passive = c.isPassive();
            List<String> extra;
            if (passive) {
               extra = List.of();
            } else {
               String fluid = prettyName(c.getInputCoolantFluidId()) + " ->" + prettyName(c.getOutputCoolantFluidId());
               extra = wrapText(font, fluid, textW);
            }

            cards.add(new CoolCard(c, e.getValue(), extra, passive));
            totalH += 33 + extra.size() * 9;
         }

         int contentStart = y;
         int maxScroll = Math.max(0, totalH - (H - 4));
         this.panelScroll[2] = Math.min(this.panelScroll[2], maxScroll);
         int scroll = this.panelScroll[2];
         g.enableScissor(x, y, x + W - 5, y + H - 4);
         int iy = y - scroll;

         for (CoolCard card : cards) {
            IFissionCoolerType c = card.type();
            int cardH = 33 + card.extraLines().size() * 9;
            if (iy + cardH > contentStart && iy < contentStart + H - 4) {
               g.fill(x, iy, x + 2, iy + cardH - 2, c.getTintColor() | 0xFF000000);
               if (card.passive()) {
                  String right1 = "PASSIVE  x" + card.count();
                  int r1w = font.width(right1);
                  g.drawString(font, truncate(font, c.getName(), W - r1w - 14), x + 5, iy + 2, -2297612, false);
                  g.drawString(font, right1, x + W - r1w - 6, iy + 2, -5570612, false);
                  double flat = c.getFlatCoolingHUt();
                  String flatStr = String.format(Locale.ROOT, "%.0f HU/t flat", flat);
                  String totalStr = String.format(Locale.ROOT, "= %.0f total", flat * card.count());
                  g.drawString(font, flatStr, x + 5, iy + 12, -12276993, false);
                  g.drawString(font, totalStr, x + W - font.width(totalStr) - 6, iy + 12, -9790550, false);
                  g.drawString(font, "Always active - no coolant needed", x + 5, iy + 21, -12951958, false);
               } else {
                  String right1 = " x" + card.count();
                  int r1w = font.width(right1);
                  g.drawString(font, truncate(font, c.getName(), W - r1w - 14), x + 5, iy + 2, -2297612, false);
                  g.drawString(font, right1, x + W - r1w - 6, iy + 2, -15283, false);
                  String tempStr = c.getCoolerTemperature() + " K threshold";
                  String mbStr = c.getCoolantUsagePerTick() + " mB/t";
                  g.drawString(font, tempStr, x + 5, iy + 12, -12276993, false);
                  g.drawString(font, mbStr, x + W - font.width(mbStr) - 6, iy + 12, -9790550, false);
                  boolean activeNow = currentHeat > c.getCoolerTemperature() * this.reactor.getHeatCapacity();
                  String activeStr = activeNow ? "Active now" : "Idle (heat < threshold)";
                  g.drawString(font, activeStr, x + 5, iy + 21, activeNow ? -13369464 : -12951958, false);
                  int ly = iy + 30;

                  for (String line : card.extraLines()) {
                     g.drawString(font, line, x + 5, ly, -12951958, false);
                     ly += 9;
                  }
               }

               g.fill(x, iy + cardH - 2, x + W - 6, iy + cardH - 1, 587202559);
            }

            iy += cardH;
         }

         g.disableScissor();
         drawScrollbar(g, x + W - 4, contentStart, H - 4, scroll, totalH);
      }
   }

   @OnlyIn(Dist.CLIENT)
   private void drawBlnkPanel(GuiGraphics g, int x, int y, int W, int H) {
      Font font = Minecraft.getInstance().font;
      y = this.drawSubHeader(g, font, x, y, W, "BREEDING DETAILS", -3381505);
      List<IFissionBlanketType> blankets = this.reactor.getComponentManager().getActiveBlankets();
      if (blankets.isEmpty()) {
         g.drawString(font, "No blanket blocks detected.", x, y, -12951958, false);
         y += 11;
         g.drawString(font, "Place blanket blocks inside the reactor", x, y, -9790550, false);
         y += 10;
         g.drawString(font, "casing to begin breeding materials.", x, y, -9790550, false);
      } else {
         LinkedHashMap<IFissionBlanketType, Long> blanketCounts = groupBy(blankets);
         int contentStart = y;
         int estimatedH = blanketCounts.keySet().stream().mapToInt(iFissionBlanketType -> {
            int h = 31;
            List<IFissionBlanketType.BlanketOutput> outs = iFissionBlanketType.getOutputs();
            h += 10 + (outs == null ? 10 : outs.size() * 9);
            return h + 8;
         }).sum();
         int maxScroll = Math.max(0, estimatedH - (H - 10));
         this.panelScroll[3] = Math.min(this.panelScroll[3], maxScroll);
         int scroll = this.panelScroll[3];
         g.enableScissor(x, contentStart, x + W, contentStart + H - 10);
         int iy = contentStart - scroll;

         for (Entry<IFissionBlanketType, Long> entry : blanketCounts.entrySet()) {
            IFissionBlanketType b = entry.getKey();
            long count = entry.getValue();
            int swCol = b.getTintColor() | 0xFF000000;
            g.fill(x + 2, iy, x + 9, iy + 7, swCol);
            g.fill(x + 2, iy, x + 9, iy + 1, 1442840575);
            String bName = prettyName(b.getName());
            String tierStr = " x" + count;
            g.drawString(font, bName, x + 12, iy, -3381505, false);
            g.drawString(font, tierStr, x + W - font.width(tierStr), iy, -9790550, false);
            iy += 11;
            String inputName = prettyName(b.getInputKey());
            int amt = b.getAmountPerCycle();
            int dur = Math.max(1, b.getDurationTicks());
            String rateStr = dur <= 20 ? "x" + amt + "/tick" : "x" + amt + " / " + String.format(Locale.ROOT, "%.1fs", dur / 20.0);
            g.drawString(font, "  Input: " + inputName, x, iy, -9790550, false);
            g.drawString(font, rateStr, x + W - font.width(rateStr), iy, -15283, false);
            iy += 10;
            String reqFuelKey = b.getRequiredFuelKey();
            String reqStr = reqFuelKey.isEmpty() ? "  Req. fuel: None" : "  Req. fuel: " + reqFuelKey;
            g.drawString(font, reqStr, x, iy, reqFuelKey.isEmpty() ? -12951958 : -2297612, false);
            iy += 10;
            List<IFissionBlanketType.BlanketOutput> outputs = b.getOutputs();
            if (outputs != null && !outputs.isEmpty()) {
               int totalW = outputs.stream().mapToInt(IFissionBlanketType.BlanketOutput::weight).sum();
               g.drawString(font, "  Outputs:", x, iy, -9790550, false);
               iy += 10;

               for (IFissionBlanketType.BlanketOutput out : outputs) {
                  String outName = prettyName(out.key());
                  double pct = totalW > 0 ? out.weight() * 100.0 / totalW : 0.0;
                  String instab = instabilityLabel(out.instability());
                  String right = String.format(Locale.ROOT, "%.0f%%  %s", pct, instab);
                  int rw = font.width(right);
                  g.drawString(font, truncate(font, "    " + outName, W - rw - 8), x, iy, instabilityColor(out.instability()), false);
                  g.drawString(font, right, x + W - rw - 6, iy, instabilityColor(out.instability()), false);
                  iy += 9;
               }
            } else {
               g.drawString(font, "  No outputs configured", x, iy, -12951958, false);
               iy += 10;
            }

            iy += 2;
            g.fill(x, iy, x + W, iy + 1, 869033727);
            iy += 6;
         }

         g.disableScissor();
         drawScrollbar(g, x + W - 3, contentStart, H - 10, scroll, estimatedH);
      }
   }

   @OnlyIn(Dist.CLIENT)
   private void drawHeatDetailPanel(GuiGraphics g, int x, int y, int W, int H) {
      Font font = Minecraft.getInstance().font;
      y = this.drawSubHeader(g, font, x, y, W, "HEAT & COOLING", -16718388);
      int contentStart = y;
      g.fill(x, y + 1, x + 5, y + 1 + 5, -30669);
      g.drawString(font, "heat (net)", x + 7, y, -12951958, false);
      int coolLabelX = x + 7 + font.width("heat (net)") + 10;
      g.fill(coolLabelX, y + 1, coolLabelX + 5, y + 1 + 5, -12276993);
      g.drawString(font, "cool (HU/t)", coolLabelX + 7, y, -12951958, false);
      y += 11;
      int plotH = 48;
      int plotY = y;
      g.fill(x, plotY, x + W, plotY + plotH, 419430399);
      DrawerHelper.drawBorder(g, x, plotY, W, plotH, 855696844, 1);
      g.fill(x, plotY + plotH / 2, x + W, plotY + plotH / 2 + 1, 872415231);
      this.drawTrendLines(g, x, plotY, W, plotH);
      y = plotY + plotH + 5;
      rule(g, x, W, y);
      y += 6;
      double maxHeat = this.reactor.getMaxSafeHeatHU();
      double heat = this.reactor.getHeat();
      double pct = Math.min(1.0, heat / maxHeat);
      int pctColor = pct > 0.85 ? -52429 : (pct > 0.5 ? -30669 : -13369464);
      y = drawStatRow(g, font, x, y, W, "Core temperature", String.format("%.0f K", this.reactor.getHeatKelvin()), pctColor);
      y = drawStatRow(g, font, x, y, W, "Current heat", String.format("%.0f / %.0f HU", Math.min(heat, 9999999.0), maxHeat), pctColor);
      y = drawStatRow(g, font, x, y, W, "Heat percentage", String.format("%.1f%%", pct * 100.0), pctColor);
      y += 2;
      rule(g, x, W, y);
      y += 6;
      y = this.drawPerTickBreakdown(g, font, x, y, W);
      int contentH = y - contentStart;
      int maxScroll = Math.max(0, contentH - H);
      this.panelScroll[4] = Math.min(this.panelScroll[4], maxScroll);
      drawScrollbar(g, x + W - 3, contentStart, H, this.panelScroll[4], contentH);
   }

   @OnlyIn(Dist.CLIENT)
   private int drawSubHeader(GuiGraphics g, Font font, int x, int y, int W, String title, int accentColor) {
      g.fill(x, y + 2, x + 5, y + 7, pulsingColor(accentColor, lerpRGB(accentColor, -1, 0.4), 0.005));
      g.drawString(font, title, x + 9, y, accentColor, false);
      String backLabel = "[< BACK]";
      int bw = font.width(backLabel) + 6;
      int bh = 10;
      int bx = x + W - bw;
      int by = y - 1;
      g.fill(bx, by, bx + bw, by + bh, 1140850688);
      DrawerHelper.drawBorder(g, bx, by, bw, bh, -2006279254, 1);
      g.drawString(font, backLabel, bx + 3, by + 1, -9790550, false);
      this.backBtnBounds[0] = bx;
      this.backBtnBounds[1] = by;
      this.backBtnBounds[2] = bw;
      this.backBtnBounds[3] = bh;
      y += 12;
      g.fill(x, y, x + W, y + 1, 1426063360 | accentColor & 16777215);
      g.fill(x, y + 1, x + W, y + 2, 570425344 | accentColor & 16777215);
      return y + 5;
   }

   private static void drawScrollbar(GuiGraphics g, int trackX, int trackY, int trackH, int scroll, int contentH) {
      if (contentH > trackH) {
         g.fill(trackX, trackY, trackX + 3, trackY + trackH, 587202559);
         int thumbH = Math.max(6, (int)((float)trackH / contentH * trackH));
         int maxScroll = contentH - trackH;
         int thumbY = trackY + (maxScroll > 0 ? (int)((float)scroll / maxScroll * (trackH - thumbH)) : 0);
         g.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, -1727994420);
      }
   }

   private static <T> LinkedHashMap<T, Long> groupBy(List<T> list) {
      return list.stream().collect(Collectors.groupingBy(t -> t, LinkedHashMap::new, Collectors.counting()));
   }

   private static String prettyName(String key) {
      if (key != null && !key.isEmpty()) {
         String path = key.contains(":") ? key.substring(key.indexOf(58) + 1) : key;
         String[] parts = path.split("[_\\s]+");
         StringBuilder sb = new StringBuilder();

         for (String p : parts) {
            if (!p.isEmpty()) {
               sb.append(Character.toUpperCase(p.charAt(0)));
               if (p.length() > 1) {
                  sb.append(p.substring(1));
               }

               sb.append(' ');
            }
         }

         return sb.toString().trim();
      } else {
         return "Unknown";
      }
   }

   private static String instabilityLabel(int instability) {
      if (instability <= 0) {
         return "(stable)";
      } else if (instability < 25) {
         return "(low)";
      } else {
         return instability < 50 ? "(moderate)" : "(high)";
      }
   }

   private static int instabilityColor(int instability) {
      if (instability <= 0) {
         return -13369464;
      } else if (instability < 25) {
         return -5570612;
      } else {
         return instability < 50 ? -15283 : -52429;
      }
   }

   private static void rule(GuiGraphics g, int x, int W, int y) {
      g.fill(x, y, x + W, y + 1, 855696844);
   }

   private static String truncate(Font font, String text, int maxW) {
      if (maxW <= 0) {
         return "";
      }

      if (font.width(text) <= maxW) {
         return text;
      }

      while (text.length() > 1 && font.width(text + "...") > maxW) {
         text = text.substring(0, text.length() - 1);
      }

      return text + "...";
   }

   private static List<String> wrapText(Font font, String text, int maxW) {
      if (font.width(text) <= maxW) {
         return List.of(text);
      }

      List<String> result = new ArrayList<>();
      String[] words = text.split(" ");
      StringBuilder line = new StringBuilder();

      for (String word : words) {
         String candidate = line.isEmpty() ? word : line + " " + word;
         if (font.width(candidate) <= maxW) {
            line = new StringBuilder(candidate);
         } else {
            if (!line.isEmpty()) {
               result.add(line.toString());
            }

            line = new StringBuilder(word);
         }
      }

      if (!line.isEmpty()) {
         result.add(line.toString());
      }

      return result.isEmpty() ? List.of(text) : result;
   }

   @OnlyIn(Dist.CLIENT)
   private void drawGrid(GuiGraphics g, int x, int y, int w, int h) {
      for (int gx = x + 18; gx < x + w; gx += 18) {
         g.fill(gx, y, gx + 1, y + h, 117499340);
      }

      for (int gy = y + 18; gy < y + h; gy += 18) {
         g.fill(x, gy, x + w, gy + 1, 117499340);
      }
   }

   @OnlyIn(Dist.CLIENT)
   private void drawScanlines(GuiGraphics g, int x, int y, int w, int h) {
      DrawerHelper.drawGradientRect(g, x, y, w, h / 2.0F, 268435456, 67108864, false);
      DrawerHelper.drawGradientRect(g, x, y + h / 2.0F, w, h / 2.0F, 67108864, 268435456, false);
   }

   @OnlyIn(Dist.CLIENT)
   private void drawMist(GuiGraphics g, int x, int y, int w, int h) {
      long t = System.currentTimeMillis();
      int blobH = h / 3;

      for (int i = 0; i < 6; i++) {
         double phase = t * 3.5E-4 + i * (Math.PI / 3);
         int alpha = (int)((Math.sin(phase) + 1.0) * 7.0);
         int col = alpha << 24 | 8435920;
         DrawerHelper.drawGradientRect(g, x, y + i * h / 6.0F, w, blobH, col, col & 16777215, false);
      }
   }

   @OnlyIn(Dist.CLIENT)
   private int borderColor() {
      if (!this.reactor.isFormed()) {
         return 1428172864;
      }

      int sec = this.reactor.meltdownTimerTicks / 20;
      if (sec > 0) {
         return pulsingColor(-1140907486, -1140881340, 0.012);
      }

      if (this.reactor.isScramActive()) {
         return -1426115789;
      }

      switch (this.activePanel) {
         case 1:
            return -1426098364;
         case 2:
            return -1438318678;
         case 3:
            return -1438340353;
         case 4:
            return -1429444865;
         case 5:
            return -1442781748;
         default:
            double pct = this.reactor.getHeat() / Math.max(1.0, this.reactor.getMaxSafeHeatHU());
            return pct > 0.85 ? -1426102750 : -1442781748;
      }
   }

   @OnlyIn(Dist.CLIENT)
   private static int pulsingColor(int a, int b, double freq) {
      return lerpRGB(a, b, (Math.sin(System.currentTimeMillis() * freq) + 1.0) * 0.5);
   }

   private static int lerpRGB(int a, int b, double f) {
      int aa = a >>> 24;
      int ar = a >> 16 & 0xFF;
      int ag = a >> 8 & 0xFF;
      int ab = a & 0xFF;
      int ba = b >>> 24;
      int br = b >> 16 & 0xFF;
      int bg = b >> 8 & 0xFF;
      int bb = b & 0xFF;
      return aa + (int)((ba - aa) * f) << 24 | ar + (int)((br - ar) * f) << 16 | ag + (int)((bg - ag) * f) << 8 | ab + (int)((bb - ab) * f);
   }

   @OnlyIn(Dist.CLIENT)
   static void drawMeltdownScreen(GuiGraphics g, Font font, int x, int y, int W, int H, FissionWorkableElectricMultiblockMachine machine) {
      int timerTicks = machine.meltdownTimerTicks;
      int timerMax = machine.meltdownTimerMax;
      boolean scrammed = machine.isScramActive();
      double heat = machine.getHeat();
      double maxSafe = Math.max(1.0, machine.getMaxSafeHeatHU());
      double heatPct = heat / maxSafe;
      double netRate = machine.lastHeatGainedPerTick - machine.lastHeatRemovedPerTick;
      boolean hasCoolant = machine.lastHasCoolant;
      long t = System.currentTimeMillis();
      g.fill(x, y, x + W, y + H, -585498624);
      DrawerHelper.drawGradientRect(g, x, y, W, H / 2.0F, 587137024, 16711680, false);
      DrawerHelper.drawGradientRect(g, x, y + H / 2.0F, W, H / 2.0F, 16711680, 587137024, false);

      for (int sy = y + 4; sy < y + H - 4; sy += 8) {
         g.fill(x, sy, x + W, sy + 1, 150938146);
      }

      int borderCol = scrammed ? -1146469376 : lerpRGB(-1140907486, -1140881340, (Math.sin(t * 0.012) + 1.0) * 0.5);
      DrawerHelper.drawBorder(g, x, y, W, H, borderCol, 1);
      DrawerHelper.drawBorder(g, x + 2, y + 2, W - 4, H - 4, borderCol & 16777215 | 1140850688, 1);
      int bx = x + 5;
      int barW = W - 10;
      int cy = y + 10;
      String header = scrammed ? "MELTDOWN  -  SCRAM ENGAGED" : "!! MELTDOWN IMMINENT !!";
      int headerCol = scrammed ? -21948 : lerpRGB(-56798, -26266, (Math.sin(t * 0.01) + 1.0) * 0.5);
      int hw = font.width(header);
      int hx = x + (W - hw) / 2;
      g.drawString(font, header, hx + 1, cy + 1, 1140850688, false);
      g.drawString(font, header, hx, cy, headerCol, false);
      cy += 9 + 4;
      g.fill(bx, cy, bx + barW, cy + 1, borderCol & 16777215 | -2013265920);
      cy += 6;
      String heatLabel = "CORE HEAT";
      String heatVal = String.format(Locale.ROOT, "%.0f%% of threshold", heatPct * 100.0);
      int heatValCol = heatPct > 1.5 ? lerpRGB(-56798, -26266, (Math.sin(t * 0.01) + 1.0) * 0.5) : (heatPct > 1.0 ? -39373 : -21948);
      g.drawString(font, heatLabel, bx, cy, -7838123, false);
      g.drawString(font, heatVal, bx + barW - font.width(heatVal), cy, heatValCol, false);
      cy += 9 + 2;
      int hbarH = 6;
      double heatBarScale = 1.5;
      int hfillW = (int)(Math.min(heatPct / heatBarScale, 1.0) * (barW - 2));
      g.fill(bx, cy, bx + barW, cy + hbarH, 1140850688);
      DrawerHelper.drawBorder(g, bx, cy, barW, hbarH, 1442788096, 1);
      if (hfillW > 0) {
         int safeX = (int)(1.0 / heatBarScale * (barW - 2));
         int f1 = Math.min(hfillW, safeX);
         if (f1 > 0) {
            DrawerHelper.drawGradientRect(g, bx + 1, cy + 1, f1, hbarH - 2, -13408717, -7838208, true);
         }

         if (hfillW > safeX) {
            DrawerHelper.drawGradientRect(g, bx + 1 + safeX, cy + 1, hfillW - safeX, hbarH - 2, -3390464, -61184, true);
         }
      }

      int safeTick = bx + (int)(1.0 / heatBarScale * barW);
      g.fill(safeTick, cy - 1, safeTick + 1, cy + hbarH + 1, -855638017);
      cy += hbarH + 2;
      g.drawString(font, "threshold", safeTick - font.width("threshold") / 2, cy, 1442840575, false);
      cy += 9 + 4;
      g.fill(bx, cy, bx + barW, cy + 1, 872358434);
      cy += 5;
      g.drawString(font, "COUNTDOWN", bx, cy, -7838123, false);
      String timeStr = scrammed
         ? String.format(Locale.ROOT, "%.1fs  PAUSED", timerTicks / 20.0)
         : String.format(Locale.ROOT, "%.1fs remaining", timerTicks / 20.0);
      g.drawString(font, timeStr, bx + barW - font.width(timeStr), cy, scrammed ? -21948 : headerCol, false);
      cy += 9 + 2;
      double frac = timerMax > 0 ? (double)timerTicks / timerMax : 1.0;
      int barH = 10;
      g.fill(bx, cy, bx + barW, cy + barH, 1140850688);
      DrawerHelper.drawBorder(g, bx, cy, barW, barH, 1727996450, 1);
      int fillW = (int)(frac * (barW - 2));
      if (fillW > 0) {
         int fillCol1 = scrammed ? -5618688 : lerpRGB(-56798, -39424, (Math.sin(t * 0.015) + 1.0) * 0.5);
         int fillCol2 = scrammed ? -10088192 : -5636096;
         DrawerHelper.drawGradientRect(g, bx + 1, cy + 1, fillW, barH - 2, fillCol1, fillCol2, true);
         if (!scrammed && fillW > 10) {
            int sw = 12;
            int sOff = (int)(t / 25L % (fillW + sw));
            int sx1 = Math.max(bx + 1 + sOff - sw, bx + 1);
            int sx2 = Math.min(bx + 1 + sOff, bx + 1 + fillW);
            if (sx2 > sx1) {
               int mid = (sx1 + sx2) / 2;
               DrawerHelper.drawGradientRect(g, sx1, cy + 1, mid - sx1, barH - 2, 16777215, 872415231, true);
               DrawerHelper.drawGradientRect(g, mid, cy + 1, sx2 - mid, barH - 2, 872415231, 16777215, true);
            }
         }
      }

      cy += barH + 6;
      g.fill(bx, cy, bx + barW, cy + 1, 872358434);
      cy += 5;
      String netLabel = netRate > 0.0
         ? String.format(Locale.ROOT, "+%.0f HU/t  (gaining heat)", netRate)
         : String.format(Locale.ROOT, "%.0f HU/t  (cooling down)", netRate);
      int netCol = netRate > 0.0 ? lerpRGB(-48060, -30652, (Math.sin(t * 0.008) + 1.0) * 0.5) : -12264056;
      g.drawString(font, "Net rate", bx, cy, -7838123, false);
      g.drawString(font, netLabel, bx + barW - font.width(netLabel), cy, netCol, false);
      cy += 9 + 3;
      g.drawString(font, "Coolant", bx, cy, -7838123, false);
      String coolStr = hasCoolant ? "OK" : "ABSENT";
      int coolCol = hasCoolant ? -12268408 : lerpRGB(-56798, -26266, (Math.sin(t * 0.014) + 1.0) * 0.5);
      g.drawString(font, coolStr, bx + barW - font.width(coolStr), cy, coolCol, false);
      cy += 9 + 5;
      g.fill(bx, cy, bx + barW, cy + 1, 872358434);
      cy += 5;
      if (scrammed) {
         String s1 = "SCRAM has paused the countdown.";
         String s2 = "Cool the core below critical threshold.";
         g.drawString(font, s1, x + (W - font.width(s1)) / 2, cy, -21948, false);
         g.drawString(font, s2, x + (W - font.width(s2)) / 2, cy + 11, -7838140, false);
      } else {
         int urgency = lerpRGB(-48060, -26266, (Math.sin(t * 0.008) + 1.0) * 0.5);
         String s1 = "Engage SCRAM to pause the countdown.";
         String s2 = "Structural failure imminent.";
         g.drawString(font, s1, x + (W - font.width(s1)) / 2, cy, -30652, false);
         g.drawString(font, s2, x + (W - font.width(s2)) / 2, cy + 11, urgency, false);
      }
   }
}

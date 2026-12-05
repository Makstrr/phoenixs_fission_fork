package net.phoenix.phoenix_fission.client.gui;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyUIProvider;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.util.DrawerHelper;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import java.util.Locale;
import javax.annotation.Nonnull;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.phoenix.phoenix_fission.api.machine.multiblock.ThermoelectricGeneratorMachine;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;

public class ThermoelectricGeneratorFancyUIWidget extends FancyMachineUIWidget {
   private final ThermoelectricGeneratorMachine machine;
   private static final int BG_TOP = -16512753;
   private static final int BG_BOT = -16710392;
   private static final int GRID_COL = 117499340;
   private static final int MIST_HUE = 8435920;
   private static final int C_TEAL = -16733536;
   private static final int C_DIM = -12951958;
   private static final int C_MID = -9790550;
   private static final int C_WHITE = -2297612;
   private static final int C_GOLD = -15283;
   private static final int C_ORANGE = -30669;
   private static final int C_RED = -52429;
   private static final int C_GREEN = -13369464;
   private static final int C_BLUE = -12276993;
   private static final int C_ICE = -5579265;
   private static final int C_CRYO = -11149825;
   private static final int COOLDOWN_MAX = 600;

   public ThermoelectricGeneratorFancyUIWidget(IFancyUIProvider provider, int width, int height) {
      super(provider, width, height);
      this.machine = (ThermoelectricGeneratorMachine)provider;
      this.setBackground(new IGuiTexture[]{(IGuiTexture)null});
   }

   public void initWidget() {
      super.initWidget();
      FissionReactorFancyUIWidget.applyTheme(this.sideTabsWidget);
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
            this.drawHUD(g, px + 6, py + 5, pw - 12);
            g.disableScissor();
         }
      }
   }

   @OnlyIn(Dist.CLIENT)
   private void drawHUD(GuiGraphics g, int x, int y, int W) {
      Font font = Minecraft.getInstance().font;
      boolean formed = this.machine.isFormed();
      boolean working = formed && this.machine.getRecipeLogic().isWorking();
      boolean burnt = formed && this.machine.getCooldownTicks() > 0;
      boolean helium = formed && this.machine.isHeliumActive();
      y = this.drawHeader(g, font, x, y, W, formed, working, burnt, helium);
      if (!formed) {
         g.drawString(font, "Structure not complete", x + 4, y + 6, -12951958, false);
      } else {
         y = this.drawHeatBar(g, font, x, y, W, burnt);
         if (burnt) {
            y = this.drawCooldownBar(g, font, x, y, W);
         }

         y = this.drawExchangeStats(g, font, x, y, W, helium);
         this.drawCoolantStatus(g, font, x, y, working, helium);
      }
   }

   @OnlyIn(Dist.CLIENT)
   private int drawHeader(GuiGraphics g, Font font, int x, int y, int W, boolean formed, boolean working, boolean burnt, boolean helium) {
      String badge;
      int badgeColor;
      if (!formed) {
         badge = "OFFLINE";
         badgeColor = -12951958;
      } else if (burnt) {
         badge = "BURNT OUT";
         badgeColor = -52429;
      } else if (helium) {
         badge = "CRYO-BOOST";
         badgeColor = -11149825;
      } else if (working) {
         badge = "ACTIVE";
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
      if (helium && !burnt) {
         g.fill(bx, by + bh - 2, bx + bw, by + bh, 1722473983);
      }

      g.drawString(font, badge, bx + 4, by + 1, badgeColor, false);
      int dotColor = !formed
         ? -12951958
         : (
            burnt
               ? pulsingColor(-52429, -30652, 0.012)
               : (helium ? pulsingColor(-11149825, -5579265, 0.006) : (working ? pulsingColor(-13369464, -5570612, 0.006) : -15283))
         );
      g.fill(x, y + 2, x + 5, y + 7, dotColor);
      y += 12;
      g.fill(x, y, x + W, y + 1, -16733536);
      g.fill(x, y + 1, x + W, y + 2, 855696844);
      return y + 5;
   }

   @OnlyIn(Dist.CLIENT)
   private int drawHeatBar(GuiGraphics g, Font font, int x, int y, int W, boolean burnt) {
      int heat = this.machine.getHeat();
      double pct = heat / 100.0;
      String label = burnt ? "CORE HEAT - BURNT OUT" : "CORE HEAT";
      g.drawString(font, label, x, y, burnt ? pulsingColor(-52429, -30652, 0.01) : -9790550, false);
      String pctStr = heat + "%";
      g.drawString(font, pctStr, x + W - font.width(pctStr), y, heat >= 75 ? -52429 : (heat >= 40 ? -30669 : -15283), false);
      y += 10;
      int barH = 7;
      int half = W / 2;
      int fillW = (int)(pct * W);
      g.fill(x, y, x + W, y + barH, 587202559);
      g.fill(x, y, x + 1, y + barH, 1157627903);
      if (fillW > 0) {
         DrawerHelper.drawGradientRect(g, x, y, Math.min(fillW, half), barH, -13369464, -15283, true);
         if (fillW > half) {
            DrawerHelper.drawGradientRect(g, x + half, y, fillW - half, barH, -15283, -52429, true);
         }
      }

      if (pct > 0.5 && fillW > 0) {
         long t = System.currentTimeMillis();
         int sw = 14;
         int sOff = (int)(t / 18L % (fillW + sw));
         int sx1 = Math.max(x + sOff - sw, x);
         int sx2 = Math.min(x + sOff, x + fillW);
         if (sx2 > sx1) {
            int mid = (sx1 + sx2) / 2;
            DrawerHelper.drawGradientRect(g, sx1, y, mid - sx1, barH, 16777215, 872415231, true);
            DrawerHelper.drawGradientRect(g, mid, y, sx2 - mid, barH, 872415231, 16777215, true);
         }
      }

      int dangerX = x + (int)(0.75 * W);
      g.fill(dangerX, y - 1, dangerX + 1, y + barH + 1, -1426063361);
      y += barH + 2;
      g.drawString(font, "danger", dangerX - font.width("danger") / 2, y, 1157627903, false);
      y += 10;
      rule(g, x, W, y);
      return y + 4;
   }

   @OnlyIn(Dist.CLIENT)
   private int drawCooldownBar(GuiGraphics g, Font font, int x, int y, int W) {
      int ticks = this.machine.getCooldownTicks();
      double frac = Math.min(1.0, ticks / 600.0);
      int fillW = (int)(frac * W);
      int secsLeft = (int)Math.ceil(ticks / 20.0);
      String leftStr = "COOLDOWN";
      String rightStr = secsLeft + "s remaining";
      g.drawString(font, leftStr, x, y, pulsingColor(-52429, -30652, 0.01), false);
      g.drawString(font, rightStr, x + W - font.width(rightStr), y, -30669, false);
      y += 10;
      int barH = 6;
      g.fill(x, y, x + W, y + barH, 1140850688);
      if (fillW > 0) {
         DrawerHelper.drawGradientRect(g, x, y, fillW, barH, pulsingColor(-52429, -39424, 0.012), -12320768, true);
      }

      DrawerHelper.drawBorder(g, x, y, W, barH, -1996541184, 1);
      y += barH + 3;
      rule(g, x, W, y);
      return y + 4;
   }

   @OnlyIn(Dist.CLIENT)
   private int drawExchangeStats(GuiGraphics g, Font font, int x, int y, int W, boolean helium) {
      int len = this.machine.getLength();
      double baseMulti = 1.5 + Math.max(0, len - 1) * 0.25;
      double fullMulti = helium ? baseMulti * 2.0 : baseMulti;
      double euMulti = fullMulti * fullMulti;
      int baseCoolant = Math.max(1, PhoenixFissionConfigs.INSTANCE.fission.thermoelectricGenerator.baseCoolantAmount);
      int coolantMb = (int)(baseCoolant * (1.0 + Math.max(0, len - 1) * 0.2));
      int heliumMb = (int)(25.0 * (1.0 + Math.max(0, len - 1) * 0.2));
      g.drawString(font, "EXCHANGE STATS", x, y, -9790550, false);
      y += 11;
      y = statRow(g, font, x, y, W, "Columns", len + " layers", len > 3 ? -13369464 : (len > 1 ? -15283 : -2297612));
      String euStr = String.format(Locale.ROOT, "x%.2f", euMulti) + (helium ? "  (cryo)" : "");
      y = statRow(g, font, x, y, W, "EU multiplier", euStr, helium ? -11149825 : (euMulti > 2.0 ? -13369464 : -9790550));
      String throughputStr = helium ? heliumMb + " mB/s helium  +  " + coolantMb + " mB/s coolant" : coolantMb + " mB/s coolant";
      y = statRow(g, font, x, y, W, "Throughput", throughputStr, -12276993);
      long maxOut = this.machine.getMaxHatchOutput();
      String outStr = maxOut > 0L ? GTValues.VNF[this.machine.getDynamoTier()] + "  (" + formatEU(maxOut) + ")" : "No dynamo hatches";
      y = statRow(g, font, x, y, W, "Dynamo output", outStr, maxOut > 0L ? -5579265 : -12951958);
      rule(g, x, W, y);
      return y + 4;
   }

   @OnlyIn(Dist.CLIENT)
   private void drawCoolantStatus(GuiGraphics g, Font font, int x, int y, boolean working, boolean helium) {
      if (!working) {
         g.fill(x, y + 2, x + 5, y + 7, -12951958);
         g.drawString(font, "  Idle - awaiting recipe", x, y, -12951958, false);
      } else {
         if (helium) {
            g.fill(x, y + 2, x + 5, y + 7, pulsingColor(-11149825, -5579265, 0.006));
            g.drawString(font, "  CRYO-BOOST ACTIVE - helium cooling", x, y, -11149825, false);
         } else {
            g.fill(x, y + 2, x + 5, y + 7, -12276993);
            g.drawString(font, "  Standard loop - configured coolant", x, y, -5579265, false);
         }
      }
   }

   @OnlyIn(Dist.CLIENT)
   private static int statRow(GuiGraphics g, Font font, int x, int y, int W, String label, String value, int valueColor) {
      g.drawString(font, label, x, y, -9790550, false);
      g.drawString(font, value, x + W - font.width(value), y, valueColor, false);
      return y + 10;
   }

   private static String formatEU(long eu) {
      if (eu >= 1000000L) {
         return String.format(Locale.ROOT, "%.1fM EU/t", eu / 1000000.0);
      } else {
         return eu >= 1000L ? String.format(Locale.ROOT, "%.1fk EU/t", eu / 1000.0) : eu + " EU/t";
      }
   }

   private static void rule(GuiGraphics g, int x, int W, int y) {
      g.fill(x, y, x + W, y + 1, 855696844);
   }

   @OnlyIn(Dist.CLIENT)
   private int borderColor() {
      if (!this.machine.isFormed()) {
         return 1428172864;
      }

      int cd = this.machine.getCooldownTicks();
      if (cd > 0) {
         return pulsingColor(-1140907486, -1140881340, 0.012);
      }

      if (this.machine.isHeliumActive()) {
         return pulsingColor(-1437213185, -1431642625, 0.005);
      }

      double heatPct = this.machine.getHeat() / 100.0;
      return heatPct > 0.75 ? -1426102750 : -1442781748;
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
      int hue = this.machine.isHeliumActive() ? 5614335 : 8435920;

      for (int i = 0; i < 6; i++) {
         double phase = t * 3.5E-4 + i * (Math.PI / 3);
         int alpha = (int)((Math.sin(phase) + 1.0) * 7.0);
         int col = alpha << 24 | hue;
         DrawerHelper.drawGradientRect(g, x, y + i * h / 6.0F, w, blobH, col, col & 16777215, false);
      }
   }
}

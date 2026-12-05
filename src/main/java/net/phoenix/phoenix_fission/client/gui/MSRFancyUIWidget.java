package net.phoenix.phoenix_fission.client.gui;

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
import net.phoenix.phoenix_fission.api.machine.multiblock.MoltenSaltReactorMultiblockMachine;

public class MSRFancyUIWidget extends FancyMachineUIWidget {
   private final MoltenSaltReactorMultiblockMachine msr;
   private static final int BG_TOP = -16512497;
   private static final int BG_BOT = -16644856;
   private static final int GRID_COL = 134203460;
   private static final int C_SALT = -14268;
   private static final int C_AMBER = -3373056;
   private static final int C_AMBER_D = -10075136;
   private static final int C_XENON = -4504321;
   private static final int C_CYAN = -16718388;
   private static final int C_DIM = -12951958;
   private static final int C_MID = -9790550;
   private static final int C_GREEN = -13369464;
   private static final int C_RED = -52429;
   private static final int C_ORANGE = -30669;
   private static final int C_BLUE = -12276993;

   public MSRFancyUIWidget(IFancyUIProvider provider, int width, int height) {
      super(provider, width, height);
      this.msr = (MoltenSaltReactorMultiblockMachine)provider;
      this.setBackground(new IGuiTexture[]{(IGuiTexture)null});
   }

   public void initWidget() {
      super.initWidget();
      FissionReactorFancyUIWidget.applyTheme(this.sideTabsWidget);
      FissionReactorFancyUIWidget.applySlotTheme(this);
   }

   @OnlyIn(Dist.CLIENT)
   public void drawInBackground(@Nonnull GuiGraphics g, int mouseX, int mouseY, float dt) {
      int x = this.getPosition().x;
      int y = this.getPosition().y;
      int w = this.getSize().width;
      int h = this.getSize().height;
      DrawerHelper.drawGradientRect(g, x, y, w, h, -16512497, -16644856, false);
      this.drawGrid(g, x, y, w, h);
      this.drawScanlines(g, x, y, w, h);
      this.drawMist(g, x, y, w, h);
      super.drawInBackground(g, mouseX, mouseY, dt);
      if (this.currentPage == this.mainPage) {
         this.drawTitleBar(g, x, y, w);
      }

      this.drawHudIfHome(g);
      DrawerHelper.drawBorder(g, x, y, w, h, this.borderColor(), 1);
      DrawerHelper.drawBorder(g, x + 2, y + 2, w - 4, h - 4, 587188292, 1);
   }

   @OnlyIn(Dist.CLIENT)
   private void drawTitleBar(GuiGraphics g, int x, int y, int w) {
      if (this.pageContainer != null) {
         int contentY = this.pageContainer.getPosition().y;
         int titleH = contentY - y;
         if (titleH > 4) {
            g.fill(x, y, x + w, contentY, -16512753);
            g.fill(x + 3, y + 3, x + 6, contentY - 3, -3373056);
            Font font = Minecraft.getInstance().font;
            String title = "MOLTEN SALT REACTOR";
            int titleY = y + (titleH - 9) / 2;
            g.drawString(font, title, x + 10, titleY, -14268, false);
            g.fill(x, contentY - 1, x + w, contentY, 1157613636);
         }
      }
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
            if (this.msr.meltdownTimerTicks <= 0 && (this.msr.meltdownTimerMax <= 0 || !this.msr.isScramActive())) {
               this.drawHUD(g, px + 6, py + 5, pw - 12);
            } else {
               FissionReactorFancyUIWidget.drawMeltdownScreen(g, Minecraft.getInstance().font, px, py, pw, ph, this.msr);
            }

            g.disableScissor();
         }
      }
   }

   @OnlyIn(Dist.CLIENT)
   private void drawHUD(GuiGraphics g, int x, int y, int W) {
      Font font = Minecraft.getInstance().font;
      boolean formed = this.msr.isFormed();
      boolean working = formed && this.msr.getRecipeLogic().isWorking();
      boolean scram = formed && this.msr.isScramActive();
      y = this.drawStatusHeader(g, font, x, y, W, formed, working, scram);
      if (!formed) {
         g.drawString(font, "Structure not complete", x + 4, y + 6, -12951958, false);
      } else {
         y = this.drawCoreHeat(g, font, x, y, W);
         y = this.drawXenonBar(g, font, x, y, W);
         y = this.drawSaltLoop(g, font, x, y, W);
         this.drawChemistryStatus(g, font, x, y);
      }
   }

   @OnlyIn(Dist.CLIENT)
   private int drawStatusHeader(GuiGraphics g, Font font, int x, int y, int W, boolean formed, boolean working, boolean scram) {
      String badge;
      int badgeColor;
      if (!formed) {
         badge = "OFFLINE";
         badgeColor = -12951958;
      } else if (scram) {
         badge = "SCRAM";
         badgeColor = -52429;
      } else if (working) {
         badge = "CRITICAL";
         badgeColor = -14268;
      } else {
         badge = "STANDBY";
         badgeColor = -3373056;
      }

      int bw = font.width(badge) + 8;
      int bh = 10;
      int bx = x + W - bw;
      int by = y - 1;
      g.fill(bx, by, bx + bw, by + bh, 1140850688);
      DrawerHelper.drawBorder(g, bx, by, bw, bh, -2013265920 | badgeColor & 16777215, 1);
      g.drawString(font, badge, bx + 4, by + 1, badgeColor, false);
      int dotColor = !formed ? -12951958 : (scram ? pulse(-52429, -30652, 0.012) : (working ? pulse(-14268, -30669, 0.006) : -3373056));
      g.fill(x, y + 2, x + 5, y + 7, dotColor);
      y += 12;
      g.fill(x, y, x + W, y + 1, -3373056);
      g.fill(x, y + 1, x + W, y + 2, 872400964);
      return y + 5;
   }

   @OnlyIn(Dist.CLIENT)
   private int drawCoreHeat(GuiGraphics g, Font font, int x, int y, int W) {
      double maxSafe = this.msr.getMaxSafeHeatHU();
      double heat = this.msr.getHeat();
      double heatPct = maxSafe > 0.0 ? heat / maxSafe : 0.0;
      double eff = 0.5 + Math.pow(heatPct, 2.0) * 2.0;
      String effStr = String.format(Locale.ROOT, "Eff: %.0f%%", eff * 100.0);
      int effColor = eff >= 2.0 ? -13369464 : (eff >= 1.0 ? -14268 : -3373056);
      g.drawString(font, "SALT CORE", x, y, -9790550, false);
      g.drawString(font, effStr, x + W - font.width(effStr), y, effColor, false);
      y += 10;
      int barH = 7;
      int fillW = (int)(heatPct * W);
      g.fill(x, y, x + W, y + barH, 587202559);
      if (fillW > 0) {
         int half = W / 2;
         DrawerHelper.drawGradientRect(g, x, y, Math.min(fillW, half), barH, -10075136, -3373056, true);
         if (fillW > half) {
            DrawerHelper.drawGradientRect(g, x + half, y, fillW - half, barH, -3373056, -52429, true);
         }
      }

      if (heatPct > 0.4 && fillW > 0) {
         long t = System.currentTimeMillis();
         int sw = 14;
         int sOff = (int)(t / 20L % (fillW + sw));
         int sx1 = Math.max(x + sOff - sw, x);
         int sx2 = Math.min(x + sOff, x + fillW);
         if (sx2 > sx1) {
            int mid = (sx1 + sx2) / 2;
            DrawerHelper.drawGradientRect(g, sx1, y, mid - sx1, barH, 16777215, 872415231, true);
            DrawerHelper.drawGradientRect(g, mid, y, sx2 - mid, barH, 872415231, 16777215, true);
         }
      }

      y += barH + 2;
      String heatStr = String.format(Locale.ROOT, "%.0f / %.0f HU", heat, maxSafe);
      g.drawString(font, heatStr, x, y, -12951958, false);
      y += 10;
      rule(g, x, W, y);
      return y + 4;
   }

   @OnlyIn(Dist.CLIENT)
   private int drawXenonBar(GuiGraphics g, Font font, int x, int y, int W) {
      double xenon = this.msr.xenonPoisonLevel;
      double xenonPct = xenon * 100.0;
      double barFrac = xenon / 0.5;
      int fillW = (int)(barFrac * W);
      int xenonColor = xenon < 0.05 ? -13369464 : (xenon < 0.2 ? -14268 : (xenon < 0.35 ? -30669 : -4504321));
      String xenonStr = String.format(Locale.ROOT, "%.1f%%", xenonPct);
      g.drawString(font, "XENON POISON", x, y, -9790550, false);
      g.drawString(font, xenonStr, x + W - font.width(xenonStr), y, xenonColor, false);
      y += 10;
      int barH = 6;
      g.fill(x, y, x + W, y + barH, 587202559);
      if (fillW > 0) {
         int seg1 = W / 10;
         int seg2 = W * 7 / 10;
         int f1 = Math.min(fillW, seg1);
         if (f1 > 0) {
            DrawerHelper.drawGradientRect(g, x, y, f1, barH, -13369464, -14268, true);
         }

         if (fillW > seg1) {
            int f2 = Math.min(fillW - seg1, seg2);
            DrawerHelper.drawGradientRect(g, x + seg1, y, f2, barH, -14268, -30669, true);
         }

         if (fillW > seg1 + seg2) {
            int f3 = fillW - seg1 - seg2;
            DrawerHelper.drawGradientRect(g, x + seg1 + seg2, y, f3, barH, -30669, -4504321, true);
         }
      }

      int dangerX = x + (int)(0.7 * W);
      g.fill(dangerX, y - 1, dangerX + 1, y + barH + 1, -1996488705);
      y += barH + 2;
      boolean purgeOk = this.msr.lastXenonPurgeSucceeded;
      boolean cleanCore = xenon < 0.05 && this.msr.lastGeneratedEUt > 0L;
      int pillY = y;
      pillY = drawPill(g, font, x, pillY, purgeOk ? "PURGE: OK" : "PURGE: BLOCKED", purgeOk ? -13369464 : -52429);
      if (cleanCore) {
         drawPill(g, font, x + W / 2, pillY - 10, "CLEAN CORE +50%", -13369464);
      }

      y = pillY + 2;
      rule(g, x, W, y);
      return y + 4;
   }

   @OnlyIn(Dist.CLIENT)
   private int drawSaltLoop(GuiGraphics g, Font font, int x, int y, int W) {
      g.drawString(font, "SALT LOOP", x, y, -9790550, false);
      y += 11;
      boolean hasLiner = this.msr.linerName != null && !this.msr.linerName.isEmpty();
      String linerLabel = hasLiner ? this.msr.linerName.toUpperCase() : "No liner";
      y = row(g, font, x, y, W, "Liner", linerLabel, hasLiner ? -16718388 : -12951958);
      int flowTotal = Math.max(1, this.msr.structuralLinerCount) * this.msr.linerFlowRate;
      y = row(g, font, x, y, W, "Flow", this.msr.linerFlowRate > 0 ? flowTotal + " mb/t" : "---", -12276993);
      y = row(g, font, x, y, W, "Parallels", String.valueOf(this.msr.lastParallels), -14268);
      long eu = this.msr.lastGeneratedEUt;
      String euStr = eu > 0L ? formatEU(eu) : "offline";
      y = row(g, font, x, y, W, "EU output", euStr, eu > 0L ? -13369464 : -12951958);
      rule(g, x, W, y);
      return y + 4;
   }

   @OnlyIn(Dist.CLIENT)
   private void drawChemistryStatus(GuiGraphics g, Font font, int x, int y) {
      g.drawString(font, "CHEMISTRY", x, y, -9790550, false);
      y += 11;
      if (this.msr.lastCatalystActive) {
         drawPill(g, font, x, y, "FLUORINE CATALYST  x3", -4504321);
      } else {
         g.fill(x, y + 3, x + 5, y + 7, -12951958);
         g.drawString(font, "  No catalyst", x, y, -12951958, false);
      }

      y += 12;
      if (this.msr.isScramActive()) {
         g.fill(x, y + 2, x + 5, y + 7, -52429);
         g.drawString(font, "  SCRAM ENGAGED", x, y, -52429, false);
      }
   }

   private static int drawPill(GuiGraphics g, Font font, int x, int y, String label, int color) {
      int pw = font.width(label) + 8;
      int ph = 10;
      g.fill(x, y, x + pw, y + ph, 1140850688);
      DrawerHelper.drawBorder(g, x, y, pw, ph, -2013265920 | color & 16777215, 1);
      g.drawString(font, label, x + 4, y + 1, color, false);
      return y + ph + 2;
   }

   private static int row(GuiGraphics g, Font font, int x, int y, int W, String label, String value, int valueColor) {
      g.drawString(font, label, x, y, -9790550, false);
      g.drawString(font, value, x + W - font.width(value), y, valueColor, false);
      return y + 10;
   }

   private static void rule(GuiGraphics g, int x, int W, int y) {
      g.fill(x, y, x + W, y + 1, 872400964);
   }

   private static String formatEU(long eu) {
      if (eu >= 1000000L) {
         return String.format(Locale.ROOT, "%.2fM EU/t", eu / 1000000.0);
      } else {
         return eu >= 1000L ? String.format(Locale.ROOT, "%.1fk EU/t", eu / 1000.0) : eu + " EU/t";
      }
   }

   @OnlyIn(Dist.CLIENT)
   private static int pulse(int a, int b, double freq) {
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
   private int borderColor() {
      if (!this.msr.isFormed()) {
         return 1428172864;
      } else if (this.msr.isScramActive()) {
         return pulse(-1140907486, -1140881340, 0.012);
      } else if (this.msr.meltdownTimerTicks > 0) {
         return pulse(-1140907486, -1140881340, 0.02);
      } else {
         double xenon = this.msr.xenonPoisonLevel;
         if (xenon > 0.35) {
            return pulse(-1430567681, -1436155768, 0.008);
         } else {
            return this.msr.getRecipeLogic().isWorking() ? -1426077628 : 1442826308;
         }
      }
   }

   @OnlyIn(Dist.CLIENT)
   private void drawGrid(GuiGraphics g, int x, int y, int w, int h) {
      for (int gx = x + 18; gx < x + w; gx += 18) {
         g.fill(gx, y, gx + 1, y + h, 134203460);
      }

      for (int gy = y + 18; gy < y + h; gy += 18) {
         g.fill(x, gy, x + w, gy + 1, 134203460);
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
      double xenon = this.msr.isFormed() ? this.msr.xenonPoisonLevel : 0.0;
      int hue = xenon > 0.3 ? lerpRGB(13404160, 6684808, Math.min(1.0, (xenon - 0.3) / 0.2)) & 16777215 : 13404160;

      for (int i = 0; i < 6; i++) {
         double phase = t * 3.0E-4 + i * (Math.PI / 3);
         int alpha = (int)((Math.sin(phase) + 1.0) * 6.0);
         int col = alpha << 24 | hue;
         DrawerHelper.drawGradientRect(g, x, y + i * h / 6.0F, w, blobH, col, col & 16777215, false);
      }
   }
}

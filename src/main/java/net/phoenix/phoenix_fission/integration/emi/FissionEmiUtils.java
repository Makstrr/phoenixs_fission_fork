package net.phoenix.phoenix_fission.integration.emi;

import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.TextWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.registries.ForgeRegistries;

final class FissionEmiUtils {
   static final int BG_FILL = 822083583;
   static final int BG_BORDER = -11184811;

   private FissionEmiUtils() {
   }

   static TextWidget text(WidgetHolder widgets, String text, int x, int y, int color) {
      return widgets.addText(Component.literal(text), x, y, color, true);
   }

   static String formatName(String raw) {
      if (raw != null && !raw.isEmpty()) {
         String name = raw.contains(":") ? raw.substring(raw.indexOf(58) + 1) : raw;
         String[] words = name.replace('_', ' ').trim().split("\\s+");
         StringBuilder sb = new StringBuilder();

         for (String w : words) {
            if (!w.isEmpty()) {
               if (sb.length() > 0) {
                  sb.append(' ');
               }

               sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1).toLowerCase(Locale.ROOT));
            }
         }

         return sb.toString();
      } else {
         return "";
      }
   }

   static void drawPanel(WidgetHolder widgets, int w, int h) {
      widgets.addDrawable(0, 0, w, h, (gg, mouseX, mouseY, delta) -> {
         gg.fill(1, 1, w - 1, h - 1, 822083583);
         gg.fill(0, 0, w, 1, -11184811);
         gg.fill(0, h - 1, w, h, -11184811);
         gg.fill(0, 0, 1, h, -11184811);
         gg.fill(w - 1, 0, w, h, -11184811);
      });
   }

   static int tierColor(int tier) {
      return switch (Math.max(1, Math.min(tier, 6))) {
         case 1 -> -5592406;
         case 2 -> -11141291;
         case 3 -> -11141121;
         case 4 -> -43521;
         case 5 -> -22016;
         default -> -43691;
      };
   }

   static EmiStack resolveItem(String id, int count) {
      if (id != null && !id.isEmpty() && !"none".equalsIgnoreCase(id)) {
         ResourceLocation rl = ResourceLocation.tryParse(id);
         if (rl == null) {
            return EmiStack.EMPTY;
         }

         Item item = (Item)ForgeRegistries.ITEMS.getValue(rl);
         return item != null && item != Items.AIR ? EmiStack.of(new ItemStack(item, Math.max(1, count))) : EmiStack.EMPTY;
      } else {
         return EmiStack.EMPTY;
      }
   }

   static EmiStack resolveFluid(String id, int mb) {
      if (id != null && !id.isEmpty() && !"none".equalsIgnoreCase(id)) {
         ResourceLocation rl = ResourceLocation.tryParse(id);
         if (rl == null) {
            return EmiStack.EMPTY;
         }

         Fluid fluid = (Fluid)ForgeRegistries.FLUIDS.getValue(rl);
         return fluid != null && fluid != Fluids.EMPTY ? EmiStack.of(fluid, Math.max(1, mb)) : EmiStack.EMPTY;
      } else {
         return EmiStack.EMPTY;
      }
   }
}

package net.phoenix.phoenix_fission.common.data.block;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class TooltipBlockItem extends BlockItem {
   private final String baseTooltipKey;
   private final ChatFormatting[] styles;

   public TooltipBlockItem(Block block, Properties properties, String baseTooltipKey, ChatFormatting... styles) {
      super(block, properties);
      this.baseTooltipKey = baseTooltipKey;
      this.styles = styles.length > 0 ? styles : new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC};
   }

   public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
      int i = 0;

      while (true) {
         String lineKey = this.baseTooltipKey + "." + i;
         if (!I18n.exists(lineKey)) {
            if (i == 0 && I18n.exists(this.baseTooltipKey)) {
               tooltip.add(Component.translatable(this.baseTooltipKey).withStyle(this.styles));
            }

            super.appendHoverText(stack, level, tooltip, flag);
            return;
         }

         tooltip.add(Component.translatable(lineKey).withStyle(this.styles));
         i++;
      }
   }
}

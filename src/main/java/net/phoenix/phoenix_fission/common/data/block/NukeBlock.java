package net.phoenix.phoenix_fission.common.data.block;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.phoenix.phoenix_fission.api.block.PhoenixFissionEntities;
import net.phoenix.phoenix_fission.common.data.block.entity.NukePrimedEntity;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class NukeBlock extends Block {
   public NukeBlock(Properties props) {
      super(props);
   }

   private void prime(Level level, BlockPos pos, @Nullable LivingEntity igniter) {
      if (!level.isClientSide) {
         PhoenixFissionConfigs.FissionConfigs cfg = PhoenixFissionConfigs.INSTANCE.fission;
         if (cfg.nukeEnabled) {
            int r = Math.max(1, Math.min(cfg.nukeCubeRadius, Math.max(1, cfg.nukeCubeRadiusCap)));
            int fuse = Math.max(1, cfg.nukeFuseTicks);
            NukePrimedEntity ent = new NukePrimedEntity((EntityType<? extends NukePrimedEntity>)PhoenixFissionEntities.NUKE_PRIMED.get(), level);
            ent.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            ent.setOwner(igniter);
            ent.setFuse(fuse);
            ent.setRadius(r);
            level.removeBlock(pos, false);
            level.addFreshEntity(ent);
            level.gameEvent(igniter, GameEvent.PRIME_FUSE, pos);
         }
      }
   }

   public void neighborChanged(@NotNull BlockState state, Level level, @NotNull BlockPos pos, @NotNull Block block, @NotNull BlockPos fromPos, boolean isMoving) {
      if (level.hasNeighborSignal(pos)) {
         this.prime(level, pos, null);
      }
   }

   public void appendHoverText(@NotNull ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, @NotNull TooltipFlag flag) {
      tooltip.add(Component.literal("Large scale nuclear explosive.").withStyle(ChatFormatting.DARK_GREEN));
      tooltip.add(Component.literal("Handle with caution!").withStyle(ChatFormatting.RED));
      tooltip.add(
         Component.translatable(
            "phoenix_fission.nuke_radius",
            new Object[]{Component.literal(String.valueOf(PhoenixFissionConfigs.INSTANCE.fission.nukeCubeRadius)).withStyle(ChatFormatting.RED)}
         )
      );
   }

   public void onCaughtFire(BlockState state, Level level, BlockPos pos, @Nullable Direction face, @Nullable LivingEntity igniter) {
      this.prime(level, pos, igniter);
   }

   @NotNull
   public InteractionResult use(
      @NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hit
   ) {
      ItemStack stack = player.getItemInHand(hand);
      if (!stack.is(Items.FLINT_AND_STEEL) && !stack.is(Items.FIRE_CHARGE)) {
         return InteractionResult.PASS;
      }

      this.prime(level, pos, player);
      if (!player.isCreative()) {
         if (stack.is(Items.FLINT_AND_STEEL)) {
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
         } else {
            stack.shrink(1);
         }
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }
}

package net.phoenix.phoenix_fission.common.data.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkHooks;
import net.phoenix.phoenix_fission.configs.PhoenixFissionConfigs;
import org.jetbrains.annotations.Nullable;

public class NukePrimedEntity extends Entity {
   private static final EntityDataAccessor<Integer> DATA_FUSE = SynchedEntityData.defineId(NukePrimedEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_RADIUS = SynchedEntityData.defineId(NukePrimedEntity.class, EntityDataSerializers.INT);
   @Nullable
   private LivingEntity owner;
   private boolean wiping = false;
   private int wipeIndex = 0;
   private BlockPos wipeCenter = BlockPos.ZERO;

   public NukePrimedEntity(EntityType<? extends NukePrimedEntity> type, Level level) {
      super(type, level);
      this.blocksBuilding = true;
   }

   protected void defineSynchedData() {
      this.entityData.define(DATA_FUSE, 80);
      this.entityData.define(DATA_RADIUS, 16);
   }

   public void setOwner(@Nullable LivingEntity owner) {
      this.owner = owner;
   }

   public void setFuse(int ticks) {
      this.entityData.set(DATA_FUSE, Math.max(1, ticks));
   }

   public void setRadius(int r) {
      PhoenixFissionConfigs.FissionConfigs cfg = PhoenixFissionConfigs.INSTANCE.fission;
      int cap = Math.max(1, cfg.nukeCubeRadiusCap);
      this.entityData.set(DATA_RADIUS, Mth.clamp(r, 1, cap));
   }

   public int getFuse() {
      return (Integer)this.entityData.get(DATA_FUSE);
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         PhoenixFissionConfigs.FissionConfigs cfg = PhoenixFissionConfigs.INSTANCE.fission;
         if (!cfg.nukeEnabled) {
            this.discard();
         } else {
            if (!this.wiping) {
               int fuse = (Integer)this.entityData.get(DATA_FUSE) - 1;
               this.entityData.set(DATA_FUSE, fuse);
               if (fuse <= 0) {
                  this.beginWipe();
               }
            } else {
               this.doWipeBatch();
            }
         }
      }
   }

   private void beginWipe() {
      this.wiping = true;
      this.wipeIndex = 0;
      this.wipeCenter = this.blockPosition();
   }

   private void doWipeBatch() {
      PhoenixFissionConfigs.FissionConfigs cfg = PhoenixFissionConfigs.INSTANCE.fission;
      int radius = (Integer)this.entityData.get(DATA_RADIUS);
      int side = 2 * radius + 1;
      int plane = side * side;
      int volume = plane * side;
      int batch = Math.max(1, cfg.nukeBatchPerTick);
      boolean skipBE = cfg.nukeSkipBlockEntities;
      boolean skipUnloaded = cfg.nukeSkipUnloadedChunks;
      boolean fire = cfg.nukeReplaceWithFire;
      MutableBlockPos mpos = new MutableBlockPos();
      int processed = 0;

      while (processed < batch && this.wipeIndex < volume) {
         int i = this.wipeIndex++;
         int dx = i % side - radius;
         int dy = i / side % side - radius;
         int dz = i / plane - radius;
         mpos.set(this.wipeCenter.getX() + dx, this.wipeCenter.getY() + dy, this.wipeCenter.getZ() + dz);
         if (this.level().isInWorldBounds(mpos) && (!skipUnloaded || this.level().hasChunkAt(mpos))) {
            BlockState st = this.level().getBlockState(mpos);
            if (!st.isAir() && !st.is(Blocks.BEDROCK) && !st.is(Blocks.END_PORTAL_FRAME) && (!skipBE || this.level().getBlockEntity(mpos) == null)) {
               this.level().setBlock(mpos, fire ? Blocks.FIRE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
               processed++;
            }
         }
      }

      if (this.wipeIndex >= volume) {
         this.discard();
      }
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.entityData.set(DATA_FUSE, tag.getInt("Fuse"));
      this.entityData.set(DATA_RADIUS, tag.getInt("Radius"));
      this.wiping = tag.getBoolean("Wiping");
      this.wipeIndex = tag.getInt("WipeIndex");
      this.wipeCenter = BlockPos.of(tag.getLong("WipeCenter"));
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putInt("Fuse", (Integer)this.entityData.get(DATA_FUSE));
      tag.putInt("Radius", (Integer)this.entityData.get(DATA_RADIUS));
      tag.putBoolean("Wiping", this.wiping);
      tag.putInt("WipeIndex", this.wipeIndex);
      tag.putLong("WipeCenter", this.wipeCenter.asLong());
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}

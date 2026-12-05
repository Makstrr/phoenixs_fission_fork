package net.phoenix.phoenix_fission.api.block;

import com.tterrag.registrate.util.entry.EntityEntry;
import net.minecraft.world.entity.MobCategory;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.client.NukePrimedRenderer;
import net.phoenix.phoenix_fission.common.data.block.entity.NukePrimedEntity;

public class PhoenixFissionEntities {
   public static final EntityEntry<NukePrimedEntity> NUKE_PRIMED = PhoenixFission.PHOENIX_REGISTRATE
      .entity("nuke_primed", NukePrimedEntity::new, MobCategory.MISC)
      .properties(b -> b.sized(0.98F, 0.98F).clientTrackingRange(10).updateInterval(10))
      .renderer(() -> NukePrimedRenderer::new)
      .register();

   public static void init() {
   }
}

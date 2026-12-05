package net.phoenix.phoenix_fission.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.common.data.block.PhoenixFissionBlocks;
import net.phoenix.phoenix_fission.common.data.block.entity.NukePrimedEntity;
import org.jetbrains.annotations.NotNull;

public class NukePrimedRenderer extends EntityRenderer<NukePrimedEntity> {
   private static final ResourceLocation GLOW = PhoenixFission.id("textures/misc/nuke_glow.png");
   private static final ResourceLocation RING = PhoenixFission.id("textures/misc/nuke_ring.png");
   private final BlockRenderDispatcher blockRenderer;

   public NukePrimedRenderer(Context ctx) {
      super(ctx);
      this.blockRenderer = ctx.getBlockRenderDispatcher();
      this.shadowRadius = 0.9F;
   }

   public void render(NukePrimedEntity e, float entityYaw, float partialTicks, @NotNull PoseStack ps, @NotNull MultiBufferSource buffer, int packedLight) {
      int fuse = e.getFuse();
      float fuseF = fuse - partialTicks;
      float danger = 1.0F - fuseF / 80.0F;
      danger = Mth.clamp(danger, 0.0F, 1.0F);
      float pulse = 0.5F + 0.5F * Mth.sin((e.tickCount + partialTicks) * (0.2F + danger * 1.2F));
      float pulseStrong = Mth.lerp(danger, 0.15F, 1.0F) * pulse;
      float baseScale = 1.4F;
      float swell = 1.0F;
      if (fuseF < 20.0F) {
         float t = 1.0F - fuseF / 20.0F;
         t = Mth.clamp(t, 0.0F, 1.0F);
         t *= t;
         swell = 1.0F + t * 0.8F;
      }

      boolean flash = fuseF < 60.0F && (int)(fuseF / 2.0F) % 2 == 0;
      ps.pushPose();
      ps.translate(0.0, 0.25, 0.0);
      ps.scale(baseScale * swell, baseScale * swell, baseScale * swell);
      float spin = (e.tickCount + partialTicks) * (1.2F + 8.0F * danger);
      ps.mulPose(Axis.YP.rotationDegrees(spin));
      ps.pushPose();
      ps.translate(-0.5, 0.0, -0.5);
      BlockState state = PhoenixFissionBlocks.NUKE_BLOCK.getDefaultState();
      this.blockRenderer.renderSingleBlock(state, ps, buffer, packedLight, flash ? OverlayTexture.pack(OverlayTexture.u(1.0F), 10) : OverlayTexture.NO_OVERLAY);
      ps.popPose();
      ps.popPose();
      this.renderBillboardGlow(ps, buffer, danger, pulseStrong, flash);
      this.renderShockwaveRing(ps, buffer, danger);
      super.render(e, entityYaw, partialTicks, ps, buffer, packedLight);
   }

   private void renderBillboardGlow(PoseStack ps, MultiBufferSource buffer, float danger, float pulseStrong, boolean flash) {
      float alpha = Mth.clamp(0.15F + danger * 0.65F + pulseStrong * 0.35F, 0.0F, 1.0F);
      if (flash) {
         alpha = 1.0F;
      }

      float size = 1.2F + danger * 2.0F + pulseStrong * 0.8F;
      ps.pushPose();
      ps.translate(0.0, 1.0, 0.0);
      Camera cam = Minecraft.getInstance().gameRenderer.getMainCamera();
      ps.mulPose(cam.rotation());
      ps.scale(size, size, size);
      VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(GLOW));
      Pose p = ps.last();
      addQuad(vc, p, alpha);
      ps.popPose();
   }

   private void renderShockwaveRing(PoseStack ps, MultiBufferSource buffer, float danger) {
      float t = Mth.clamp(danger, 0.0F, 1.0F);
      float radius = 0.5F + t * 10.0F;
      float alpha = (1.0F - t) * 0.25F + t * 0.55F;
      alpha = Mth.clamp(alpha, 0.0F, 0.8F);
      ps.pushPose();
      ps.translate(0.0, 0.05, 0.0);
      ps.mulPose(Axis.XP.rotationDegrees(90.0F));
      ps.scale(radius, radius, radius);
      VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(RING));
      Pose p = ps.last();
      addQuad(vc, p, alpha);
      ps.popPose();
   }

   private static void addQuad(VertexConsumer vc, Pose p, float a) {
      vc.vertex(p.pose(), -0.5F, -0.5F, 0.0F)
         .color(255, 255, 255, (int)(a * 255.0F))
         .uv(0.0F, 1.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(15728880)
         .normal(p.normal(), 0.0F, 0.0F, 1.0F)
         .endVertex();
      vc.vertex(p.pose(), 0.5F, -0.5F, 0.0F)
         .color(255, 255, 255, (int)(a * 255.0F))
         .uv(1.0F, 1.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(15728880)
         .normal(p.normal(), 0.0F, 0.0F, 1.0F)
         .endVertex();
      vc.vertex(p.pose(), 0.5F, 0.5F, 0.0F)
         .color(255, 255, 255, (int)(a * 255.0F))
         .uv(1.0F, 0.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(15728880)
         .normal(p.normal(), 0.0F, 0.0F, 1.0F)
         .endVertex();
      vc.vertex(p.pose(), -0.5F, 0.5F, 0.0F)
         .color(255, 255, 255, (int)(a * 255.0F))
         .uv(0.0F, 0.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(15728880)
         .normal(p.normal(), 0.0F, 0.0F, 1.0F)
         .endVertex();
   }

   @NotNull
   public ResourceLocation getTextureLocation(@NotNull NukePrimedEntity entity) {
      return GLOW;
   }
}

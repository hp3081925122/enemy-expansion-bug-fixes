package com.hp.enemyexpansionbugfix.mixin.client;

import com.hp.enemyexpansionbugfix.client.EeClientRenderHelper;
import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.enemyexpansion.entity.TrollEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * 在 GeoEntityRenderer#applyRenderLayers 统一优化全部 7 个 Enemy Expansion 发光渲染层（MCR-38）：
 * 1. 隐身实体跳过发光层绘制；
 * 2. 中毒皮肤的巨魔跳过普通发光层，消除 90/90 发光像素错色；
 * 3. 直接复用入参 bakedModel 并使用静态缓存的 RenderType.eyes，同时完整放行第三方模组附加层。
 */
@Mixin(value = GeoEntityRenderer.class, remap = false)
public abstract class GeoRenderLayersOptimizeMixin {

    @Unique
    private static final String EE_RENDERER_PREFIX = "net.mcreator.enemyexpansion.client.renderer.";

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(
            method = "applyRenderLayers",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void eeBugFix$optimizeGlowLayers(
            PoseStack poseStack,
            Entity animatable,
            BakedGeoModel bakedModel,
            RenderType renderType,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            float partialTick,
            int packedLight,
            int packedOverlay,
            CallbackInfo ci
    ) {
        if (!EeBugFixConfig.isClientRenderOptimizationEnabled()
                || !this.getClass().getName().startsWith(EE_RENDERER_PREFIX)) {
            return;
        }
        ci.cancel();
        if (animatable == null || animatable.isSpectator() || bufferSource == null) {
            return;
        }
        GeoEntityRenderer self = (GeoEntityRenderer) (Object) this;
        for (Object obj : self.getRenderLayers()) {
            if (!(obj instanceof GeoRenderLayer layer)) {
                continue;
            }
            RenderType glowRenderType = EeClientRenderHelper.getCachedGlowRenderType(layer.getClass());
            if (glowRenderType != null) {
                if (animatable.isInvisible()) {
                    continue;
                }
                if (animatable instanceof TrollEntity troll && "troll_poisoned".equals(troll.getTexture())) {
                    continue;
                }
                if (animatable instanceof GeoAnimatable geoAnimatable) {
                    BakedGeoModel targetModel = bakedModel != null ? bakedModel : layer.getDefaultBakedModel(geoAnimatable);
                    self.reRender(
                            targetModel,
                            poseStack,
                            bufferSource,
                            geoAnimatable,
                            glowRenderType,
                            bufferSource.getBuffer(glowRenderType),
                            partialTick,
                            packedLight,
                            OverlayTexture.NO_OVERLAY,
                            1.0F,
                            1.0F,
                            1.0F,
                            1.0F
                    );
                }
            } else if (animatable instanceof GeoAnimatable geoAnimatable) {
                layer.render(poseStack, geoAnimatable, bakedModel, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
            }
        }
    }
}

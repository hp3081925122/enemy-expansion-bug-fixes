package com.hp.enemyexpansionbugfix.mixin.client;

import com.hp.enemyexpansionbugfix.client.EeClientRenderHelper;
import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import net.mcreator.enemyexpansion.client.renderer.VampflyerRenderer;
import net.mcreator.enemyexpansion.entity.VampflyerEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 修复全部 25 个 Enemy Expansion GeoEntityRenderer 硬用 RenderType.entityTranslucent 与重复查询贴图（MCR-38），
 * 同时修复 VampflyerRenderer 因缺失 "death" 动画却将死亡倾倒角置为 0 导致的空中僵直问题。
 */
public final class GeoEntityRendererCutoutMixin {

    private GeoEntityRendererCutoutMixin() {
    }

    /**
     * 在 EntityRenderDispatcher#render 分发入口对全部 25 个 Enemy Expansion GeoEntityRenderer
     * 直接向 defaultRender 传入 RenderType.entityCutoutNoCull(texture)，零混淆告警且避免深度排序穿透与重复查图。
     */
    @Mixin(EntityRenderDispatcher.class)
    public static abstract class CutoutRenderTypeMixin {

        @Unique
        private static final String EE_RENDERER_PREFIX = "net.mcreator.enemyexpansion.client.renderer.";

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Redirect(
                method = "render",
                at = @At(
                        value = "INVOKE",
                        target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
                )
        )
        private void eeBugFix$useCutoutRenderType(
                EntityRenderer renderer,
                Entity entity,
                float entityYaw,
                float partialTick,
                PoseStack poseStack,
                MultiBufferSource bufferSource,
                int packedLight
        ) {
            if (EeBugFixConfig.isClientRenderOptimizationEnabled()
                    && renderer instanceof GeoEntityRenderer geoRenderer
                    && entity instanceof GeoAnimatable animatable
                    && renderer.getClass().getName().startsWith(EE_RENDERER_PREFIX)) {
                ResourceLocation texture = geoRenderer.getTextureLocation(entity);
                if (texture != null && EeClientRenderHelper.setGeoAnimatableField(geoRenderer, entity)) {
                    geoRenderer.defaultRender(
                            poseStack,
                            animatable,
                            bufferSource,
                            RenderType.entityCutoutNoCull(texture),
                            null,
                            entityYaw,
                            partialTick,
                            packedLight
                    );
                    return;
                }
            }
            renderer.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        }
    }

    /**
     * 恢复飞翔吸血鬼自然死亡倾倒角为 90.0F，修复 vampflyer.animation.json 缺少 "death" 动画导致的 20 tick 僵直。
     */
    @Mixin(value = VampflyerRenderer.class, remap = false)
    public static abstract class VampflyerRendererDeathMixin {

        @Inject(
                method = "getDeathMaxRotation(Lnet/mcreator/enemyexpansion/entity/VampflyerEntity;)F",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private void eeBugFix$restoreNaturalDeathRotation(
                VampflyerEntity entityLivingBaseIn,
                CallbackInfoReturnable<Float> cir
        ) {
            if (EeBugFixConfig.isClientRenderOptimizationEnabled()) {
                cir.setReturnValue(90.0F);
            }
        }
    }
}

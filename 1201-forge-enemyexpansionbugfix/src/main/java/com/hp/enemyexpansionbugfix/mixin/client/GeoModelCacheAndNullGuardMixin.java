package com.hp.enemyexpansionbugfix.mixin.client;

import com.hp.enemyexpansionbugfix.client.EeClientRenderHelper;
import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

/**
 * 在 GeckoLib GeoModel 基类热路径统一优化全部 25 个 Enemy Expansion 模型（MCR-38）：
 * 1. 缓存 getModelResource / getTextureResource / getAnimationResource，消除每帧 3 次 new ResourceLocation 堆分配；
 * 2. 在 handleAnimations 调用子类 setCustomAnimations 前校验 ENTITY_MODEL_DATA != null，根治 19 个模型的第三方展示 NPE。
 */
@Mixin(value = GeoModel.class, remap = false)
public abstract class GeoModelCacheAndNullGuardMixin {

    @Unique
    private static final String EE_MODEL_PREFIX = "net.mcreator.enemyexpansion.entity.model.";

    @Inject(
            method = "getModelResource(Lsoftware/bernie/geckolib/core/animatable/GeoAnimatable;Lsoftware/bernie/geckolib/renderer/GeoRenderer;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void eeBugFix$cacheModelResource(
            GeoAnimatable animatable,
            GeoRenderer<?> renderer,
            CallbackInfoReturnable<ResourceLocation> cir
    ) {
        if (!EeBugFixConfig.isClientRenderOptimizationEnabled()) {
            return;
        }
        ResourceLocation cached = EeClientRenderHelper.getCachedModelResource(this.getClass());
        if (cached != null) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(
            method = "getTextureResource(Lsoftware/bernie/geckolib/core/animatable/GeoAnimatable;Lsoftware/bernie/geckolib/renderer/GeoRenderer;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void eeBugFix$cacheTextureResource(
            GeoAnimatable animatable,
            GeoRenderer<?> renderer,
            CallbackInfoReturnable<ResourceLocation> cir
    ) {
        if (!EeBugFixConfig.isClientRenderOptimizationEnabled()) {
            return;
        }
        ResourceLocation cached = EeClientRenderHelper.getCachedTextureResource(this.getClass(), animatable);
        if (cached != null) {
            cir.setReturnValue(cached);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Redirect(
            method = "getAnimation(Lsoftware/bernie/geckolib/core/animatable/GeoAnimatable;Ljava/lang/String;)Lsoftware/bernie/geckolib/core/animation/Animation;",
            at = @At(
                    value = "INVOKE",
                    target = "Lsoftware/bernie/geckolib/model/GeoModel;getAnimationResource(Lsoftware/bernie/geckolib/core/animatable/GeoAnimatable;)Lnet/minecraft/resources/ResourceLocation;",
                    remap = false
            ),
            remap = false
    )
    private ResourceLocation eeBugFix$cacheAnimationResource(GeoModel instance, GeoAnimatable animatable) {
        if (EeBugFixConfig.isClientRenderOptimizationEnabled()) {
            ResourceLocation cached = EeClientRenderHelper.getCachedAnimationResource(instance.getClass());
            if (cached != null) {
                return cached;
            }
        }
        return instance.getAnimationResource(animatable);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Redirect(
            method = "handleAnimations(Lsoftware/bernie/geckolib/core/animatable/GeoAnimatable;JLsoftware/bernie/geckolib/core/animation/AnimationState;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lsoftware/bernie/geckolib/model/GeoModel;setCustomAnimations(Lsoftware/bernie/geckolib/core/animatable/GeoAnimatable;JLsoftware/bernie/geckolib/core/animation/AnimationState;)V",
                    remap = false
            ),
            remap = false
    )
    private void eeBugFix$guardMissingEntityModelData(
            GeoModel instance,
            GeoAnimatable animatable,
            long instanceId,
            AnimationState animationState
    ) {
        if (EeBugFixConfig.isClientRenderOptimizationEnabled()
                && instance.getClass().getName().startsWith(EE_MODEL_PREFIX)
                && (animationState == null || animationState.getData(DataTickets.ENTITY_MODEL_DATA) == null)) {
            return;
        }
        instance.setCustomAnimations(animatable, instanceId, animationState);
    }
}

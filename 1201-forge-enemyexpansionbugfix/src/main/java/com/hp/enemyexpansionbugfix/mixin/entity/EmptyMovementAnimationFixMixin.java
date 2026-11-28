package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.entity.DroneEntity;
import net.mcreator.enemyexpansion.entity.FlutterflyEntity;
import net.mcreator.enemyexpansion.entity.HouseflyEntity;
import net.mcreator.enemyexpansion.entity.WaspEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import software.bernie.geckolib.core.animation.RawAnimation;

/**
 * 修复 Drone、Flutterfly、Housefly、Wasp 在 movementPredicate 地面移动分支提交空动画名 "" 的缺陷，
 * 依据各自 animation.json 中实际存在的动画名安全回退（Drone -> idle，Housefly -> walk，Flutterfly/Wasp -> flying）。
 */
@Mixin(value = {
        DroneEntity.class,
        FlutterflyEntity.class,
        HouseflyEntity.class,
        WaspEntity.class
}, remap = false)
public abstract class EmptyMovementAnimationFixMixin {

    @Redirect(
            method = "movementPredicate",
            at = @At(
                    value = "INVOKE",
                    target = "Lsoftware/bernie/geckolib/core/animation/RawAnimation;thenLoop(Ljava/lang/String;)Lsoftware/bernie/geckolib/core/animation/RawAnimation;"
            )
    )
    private RawAnimation ee$replaceEmptyLoopAnimation(RawAnimation rawAnimation, String animationName) {
        if (EeBugFixConfig.isEntityAndAiFixesEnabled() && (animationName == null || animationName.isEmpty())) {
            Object self = this;
            if (self instanceof HouseflyEntity) {
                return rawAnimation.thenLoop("walk");
            }
            if (self instanceof DroneEntity) {
                return rawAnimation.thenLoop("idle");
            }
            return rawAnimation.thenLoop("flying");
        }
        return rawAnimation.thenLoop(animationName);
    }
}

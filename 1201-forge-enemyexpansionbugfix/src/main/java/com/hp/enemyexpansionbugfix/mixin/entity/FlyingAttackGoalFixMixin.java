package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.lang.reflect.Field;

/**
 * 修复 MCR-17①：为 4 个飞行怪（Flutterfly、Housefly、Vampflyer、Wasp）的匿名追击 Goal（$1）
 * 补充 start 与 tick 的目标判空及存活校验，根治奇数 tick 触发的 Ticking entity 空指针崩服，
 * 并在碰撞箱相交攻击分支增加 20 tick 攻击冷却，杜绝每 tick 连续啃咬。
 */
@Mixin(targets = {
        "net.mcreator.enemyexpansion.entity.FlutterflyEntity$1",
        "net.mcreator.enemyexpansion.entity.HouseflyEntity$1",
        "net.mcreator.enemyexpansion.entity.VampflyerEntity$1",
        "net.mcreator.enemyexpansion.entity.WaspEntity$1"
})
public abstract class FlyingAttackGoalFixMixin extends Goal {

    @Unique
    private Field ee$outerField;

    @Unique
    private int ee$attackCooldown;

    @Unique
    @Nullable
    private Mob ee$getOwnerMob() {
        try {
            if (this.ee$outerField == null) {
                Field field = this.getClass().getDeclaredField("this$0");
                field.setAccessible(true);
                this.ee$outerField = field;
            }
            Object outer = this.ee$outerField.get(this);
            if (outer instanceof Mob mob) {
                return mob;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    @Inject(method = "start", at = @At("HEAD"), cancellable = true)
    private void ee$guardStartNullTarget(CallbackInfo ci) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            return;
        }
        Mob mob = this.ee$getOwnerMob();
        if (mob == null) {
            return;
        }
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive()) {
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void ee$guardTickNullTargetAndCooldown(CallbackInfo ci) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            return;
        }
        if (this.ee$attackCooldown > 0) {
            this.ee$attackCooldown--;
        }
        Mob mob = this.ee$getOwnerMob();
        if (mob == null) {
            return;
        }
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive()) {
            ci.cancel();
            return;
        }
        // 当与目标碰撞箱相交进入攻击分支时，限制 20 tick 攻击间隔，避免每 tick 连咬
        if (mob.getBoundingBox().intersects(target.getBoundingBox())) {
            if (this.ee$attackCooldown > 0) {
                ci.cancel();
                return;
            }
            this.ee$attackCooldown = 20;
        }
    }
}

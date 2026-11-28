package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.procedures.RareAttackGoalProcedure;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-36（LadybugEntity$1）：反转罕见索敌僵尸 Goal 的短路顺序，
 * 先执行 0.5% 概率判定 RareAttackGoalProcedure.execute() 再执行 super.canUse()，
 * 省去 99.5% 的无效周围僵尸扫描开销并严格保持原版触发概率不变。
 */
@Mixin(targets = "net.mcreator.enemyexpansion.entity.LadybugEntity$1")
public abstract class LadybugAttackGoalShortCircuitMixin extends NearestAttackableTargetGoal<Zombie> {

    protected LadybugAttackGoalShortCircuitMixin(Mob mob, Class<Zombie> targetType, boolean mustSee, boolean mustReach) {
        super(mob, targetType, mustSee, mustReach);
    }

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void ee$shortCircuitRareZombieScan(CallbackInfoReturnable<Boolean> cir) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            return;
        }
        if (!RareAttackGoalProcedure.execute()) {
            cir.setReturnValue(false);
        } else {
            cir.setReturnValue(super.canUse());
        }
    }
}

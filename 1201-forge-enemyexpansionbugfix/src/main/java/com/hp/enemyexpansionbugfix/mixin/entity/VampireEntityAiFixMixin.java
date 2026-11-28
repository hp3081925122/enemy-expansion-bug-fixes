package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.entity.VampireEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 VampireEntity 重复注册目标选择器缺陷：移除优先级 5 的第二个重复 HurtByTargetGoal。
 */
@Mixin(VampireEntity.class)
public abstract class VampireEntityAiFixMixin extends Monster {

    protected VampireEntityAiFixMixin(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    @Redirect(
            method = "registerGoals",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/goal/GoalSelector;addGoal(ILnet/minecraft/world/entity/ai/goal/Goal;)V"
            )
    )
    private void ee$skipDuplicateHurtByTargetGoal(GoalSelector selector, int priority, Goal goal) {
        if (EeBugFixConfig.isEntityAndAiFixesEnabled()
                && selector == this.targetSelector
                && priority == 5
                && goal instanceof HurtByTargetGoal) {
            return;
        }
        selector.addGoal(priority, goal);
    }
}

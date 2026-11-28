package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.entity.DroneEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 DroneEntity 友军自相残杀缺陷：将索敌 Monster.class 的目标选择器过滤条件排除同类 DroneEntity。
 */
@Mixin(DroneEntity.class)
public abstract class DroneEntityAiFixMixin extends Monster {

    protected DroneEntityAiFixMixin(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    @Redirect(
            method = "registerGoals",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/goal/GoalSelector;addGoal(ILnet/minecraft/world/entity/ai/goal/Goal;)V"
            )
    )
    private void ee$excludeFriendlyDronesFromTargeting(GoalSelector selector, int priority, Goal goal) {
        if (EeBugFixConfig.isEntityAndAiFixesEnabled()
                && selector == this.targetSelector
                && priority == 4
                && goal instanceof NearestAttackableTargetGoal<?>) {
            selector.addGoal(priority, new NearestAttackableTargetGoal<>(
                    this,
                    Monster.class,
                    10,
                    false,
                    false,
                    target -> !(target instanceof DroneEntity)
            ));
            return;
        }
        selector.addGoal(priority, goal);
    }
}

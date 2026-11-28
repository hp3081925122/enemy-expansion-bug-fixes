package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.entity.MeatureEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ForgeEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-14③、MCR-17 与 CF Issue #45（MeatureEntity）：
 * 1. 覆写 removeWhenFarAway 允许野生未驯服且未持久化的肉团按原版距离规则自然消失；
 * 2. 修复 mobInteract 仅在驯服成功时设 setPersistenceRequired()，非主人交互正确委派 super.mobInteract；
 * 3. 将误加入 goalSelector 的 OwnerHurtByTargetGoal 移入 targetSelector，
 *    并限定索敌 Player 的 NearestAttackableTargetGoal 仅在未驯服时生效，杜绝驯服后反咬主人。
 */
@Mixin(MeatureEntity.class)
public abstract class MeatureEntityFixMixin extends TamableAnimal {

    protected MeatureEntityFixMixin(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            return super.removeWhenFarAway(distanceToClosestPlayer);
        }
        return !this.isTame() && !this.isPersistenceRequired();
    }

    @Redirect(
            method = "registerGoals",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/goal/GoalSelector;addGoal(ILnet/minecraft/world/entity/ai/goal/Goal;)V"
            )
    )
    private void ee$fixMeatureGoals(GoalSelector selector, int priority, Goal goal) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            selector.addGoal(priority, goal);
            return;
        }
        // 将误放入 goalSelector 的 OwnerHurtByTargetGoal 正确注册到 targetSelector
        if (selector == this.goalSelector && goal instanceof OwnerHurtByTargetGoal) {
            this.targetSelector.addGoal(priority, goal);
            return;
        }
        // 替换优先级 11 的玩家索敌目标，仅在未驯服时主动攻击玩家
        if (selector == this.targetSelector && priority == 11 && goal instanceof NearestAttackableTargetGoal<?>) {
            selector.addGoal(priority, new NearestAttackableTargetGoal<>(this, Player.class, false, false) {
                @Override
                public boolean canUse() {
                    return !MeatureEntityFixMixin.this.isTame() && super.canUse();
                }

                @Override
                public boolean canContinueToUse() {
                    return !MeatureEntityFixMixin.this.isTame() && super.canContinueToUse();
                }
            });
            return;
        }
        selector.addGoal(priority, goal);
    }

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void ee$fixMeatureMobInteract(Player sourceentity, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            return;
        }
        ItemStack itemstack = sourceentity.getItemInHand(hand);
        Item item = itemstack.getItem();
        InteractionResult retval;

        if (item instanceof SpawnEggItem) {
            retval = super.mobInteract(sourceentity, hand);
        } else if (this.level().isClientSide()) {
            retval = (!this.isTame() || !this.isOwnedBy(sourceentity)) && !this.isFood(itemstack)
                    ? InteractionResult.PASS
                    : InteractionResult.sidedSuccess(true);
        } else if (this.isTame()) {
            if (this.isOwnedBy(sourceentity)) {
                if (this.isFood(itemstack) && this.getHealth() < this.getMaxHealth()) {
                    this.usePlayerItem(sourceentity, hand, itemstack);
                    FoodProperties food = item.getFoodProperties(itemstack, this);
                    float healAmount = food != null ? (float) food.getNutrition() : 4.0F;
                    this.heal(healAmount);
                    retval = InteractionResult.sidedSuccess(false);
                } else {
                    retval = super.mobInteract(sourceentity, hand);
                }
            } else {
                // 非主人交互正常委派父类，避免吞掉其他模组或原版交互
                retval = super.mobInteract(sourceentity, hand);
            }
        } else if (this.isFood(itemstack)) {
            this.usePlayerItem(sourceentity, hand, itemstack);
            if (this.random.nextInt(3) == 0 && !ForgeEventFactory.onAnimalTame(this, sourceentity)) {
                this.tame(sourceentity);
                // 仅在真正驯服成功时才设为永久持久化，喂食失败保持野生可正常消失
                this.setPersistenceRequired();
                this.setTarget(null);
                this.level().broadcastEntityEvent(this, (byte) 7);
            } else {
                this.level().broadcastEntityEvent(this, (byte) 6);
            }
            retval = InteractionResult.sidedSuccess(false);
        } else {
            retval = super.mobInteract(sourceentity, hand);
        }

        cir.setReturnValue(retval);
    }
}

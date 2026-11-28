package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.entity.HealingEyeProjectileEntity;
import net.mcreator.enemyexpansion.entity.PhantomEyeProjectileEntity;
import net.mcreator.enemyexpansion.entity.WaspThoraxProjectileEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-18（通用端，覆盖全部 3 个 AbstractArrow 投射物）：
 * 1. getPickupItem() 返回副本，杜绝静态 PROJECTILE_ITEM 单例被消耗为空导致全服隐形与发射物品瘫痪；
 * 2. doPostHurtEffects() 钳制箭头计数不小于 0，防止 -1 下溢；
 * 3. 构造与 tick 阶段统一禁止生存拾取（Pickup.DISALLOWED），并强制 200 tick 存活超时销毁；
 * 4. 对 HealingEye 与 PhantomEye 禁用暴击箭标记（setCritArrow(false)），杜绝治疗眼 50% 反打队友 1 血；
 * 5. onHitEntity 尾部确保命中（含举盾/免疫目标）后在服务端销毁，彻底堵死无限反弹刷工蜂与弹药漏洞。
 */
@Mixin({
        HealingEyeProjectileEntity.class,
        PhantomEyeProjectileEntity.class,
        WaspThoraxProjectileEntity.class
})
public abstract class ProjectilesFixMixin extends AbstractArrow {

    protected ProjectilesFixMixin(EntityType<? extends AbstractArrow> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(
            method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;)V",
            at = @At("TAIL"),
            remap = false
    )
    private void ee$disallowSurvivalPickupOnShoot(EntityType<? extends AbstractArrow> type, LivingEntity shooter, Level world, CallbackInfo ci) {
        if (EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            this.pickup = AbstractArrow.Pickup.DISALLOWED;
        }
    }

    @Override
    public void setCritArrow(boolean crit) {
        if (EeBugFixConfig.isEntityAndAiFixesEnabled()
                && ((Object) this instanceof HealingEyeProjectileEntity || (Object) this instanceof PhantomEyeProjectileEntity)) {
            super.setCritArrow(false);
            return;
        }
        super.setCritArrow(crit);
    }

    @Inject(method = "getPickupItem", at = @At("RETURN"), cancellable = true)
    private void ee$copyPickupItem(CallbackInfoReturnable<ItemStack> cir) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            return;
        }
        ItemStack stack = cir.getReturnValue();
        if (stack != null && !stack.isEmpty()) {
            cir.setReturnValue(stack.copy());
        }
    }

    @Redirect(
            method = "doPostHurtEffects",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;setArrowCount(I)V"
            )
    )
    private void ee$clampArrowCount(LivingEntity entity, int arrowCount) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            entity.setArrowCount(arrowCount);
            return;
        }
        entity.setArrowCount(Math.max(0, arrowCount));
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void ee$enforceLifetimeAndPickupGuard(CallbackInfo ci) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled() || this.level().isClientSide()) {
            return;
        }
        if (this.pickup == AbstractArrow.Pickup.ALLOWED) {
            this.pickup = AbstractArrow.Pickup.DISALLOWED;
        }
        if (this.tickCount > 200) {
            this.discard();
            ci.cancel();
        }
    }

    @Inject(method = "onHitEntity", at = @At("TAIL"))
    private void ee$discardAfterEntityHit(EntityHitResult entityHitResult, CallbackInfo ci) {
        if (EeBugFixConfig.isEntityAndAiFixesEnabled() && !this.level().isClientSide() && !this.isRemoved()) {
            this.discard();
        }
    }
}

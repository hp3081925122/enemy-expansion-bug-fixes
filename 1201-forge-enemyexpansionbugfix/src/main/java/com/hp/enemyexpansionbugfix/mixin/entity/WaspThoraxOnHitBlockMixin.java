package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.entity.WaspThoraxProjectileEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-18（WaspThoraxProjectileEntity 方块命中销毁）：
 * 原模组命中方块后调用空过程 WaspThoraxExplodeProcedure 且未立即销毁，
 * 在服务端 onHitBlock 尾部立即 discard()，杜绝卡方块被拾取或反复滞留。
 */
@Mixin(WaspThoraxProjectileEntity.class)
public abstract class WaspThoraxOnHitBlockMixin extends AbstractArrow {

    protected WaspThoraxOnHitBlockMixin(EntityType<? extends AbstractArrow> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "onHitBlock", at = @At("TAIL"))
    private void ee$discardAfterBlockHit(BlockHitResult blockHitResult, CallbackInfo ci) {
        if (EeBugFixConfig.isEntityAndAiFixesEnabled() && !this.level().isClientSide() && !this.isRemoved()) {
            this.discard();
        }
    }
}

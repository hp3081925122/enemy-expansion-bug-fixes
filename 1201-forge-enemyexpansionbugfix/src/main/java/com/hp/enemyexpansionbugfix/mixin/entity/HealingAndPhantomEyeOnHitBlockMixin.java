package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.entity.HealingEyeProjectileEntity;
import net.mcreator.enemyexpansion.entity.PhantomEyeProjectileEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 修复 MCR-18（HealingEyeProjectileEntity 与 PhantomEyeProjectileEntity 方块命中即时销毁）：
 * 两类投射物未覆写 onHitBlock，覆写并在命中方块后于服务端立即 discard()，防止落地帧残留或被拾取。
 */
@Mixin({
        HealingEyeProjectileEntity.class,
        PhantomEyeProjectileEntity.class
})
public abstract class HealingAndPhantomEyeOnHitBlockMixin extends AbstractArrow {

    protected HealingAndPhantomEyeOnHitBlockMixin(EntityType<? extends AbstractArrow> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void onHitBlock(BlockHitResult blockHitResult) {
        super.onHitBlock(blockHitResult);
        if (EeBugFixConfig.isEntityAndAiFixesEnabled() && !this.level().isClientSide() && !this.isRemoved()) {
            this.discard();
        }
    }
}

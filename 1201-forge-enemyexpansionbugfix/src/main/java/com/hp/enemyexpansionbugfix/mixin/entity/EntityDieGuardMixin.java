package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.entity.FlutterflyEntity;
import net.mcreator.enemyexpansion.entity.LadybugEntity;
import net.mcreator.enemyexpansion.procedures.FlutterflyKilledProcedure;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-29②：为 FlutterflyEntity 与 LadybugEntity 的 die() 死亡回调确认死亡状态确实发生变化，
 * 避免死亡事件被其他模组取消时仍触发 FlutterflyKilledProcedure 免费清凋灵并给予生命恢复。
 */
@Mixin({
        FlutterflyEntity.class,
        LadybugEntity.class
})
public abstract class EntityDieGuardMixin extends Monster {

    protected EntityDieGuardMixin(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void ee$guardDeathProcedure(DamageSource source, CallbackInfo ci) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            return;
        }
        boolean wasDead = this.dead;
        super.die(source);
        if (!wasDead && this.dead && source != null) {
            FlutterflyKilledProcedure.execute(source.getEntity());
        }
        ci.cancel();
    }
}

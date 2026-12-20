package com.hp.enemyexpansionbugfix.mixin.core;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeCombatHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.CombatTracker;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 玩家和其他生物都会在盾牌、无敌帧、吸收和最后一次伤害事件结算后记录实际伤害。 */
@Mixin(CombatTracker.class)
public abstract class CombatTrackerMixin {

    @Shadow @Final private LivingEntity mob;

    @Inject(method = "recordDamage", at = @At("RETURN"))
    private void eeBugFix$onDamageRecorded(DamageSource source, float amount, CallbackInfo ci) {
        if (amount > 0.0F && this.mob.level() instanceof ServerLevel level && source.getEntity() != null
                && EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            EeCombatHelper.onDamage(level, this.mob, source.getEntity());
        }
    }
}

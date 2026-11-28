package com.hp.enemyexpansionbugfix.mixin.potion;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.potion.CardiacMobEffect;
import net.mcreator.enemyexpansion.potion.DespawnerMobEffect;
import net.mcreator.enemyexpansion.potion.MetamorphosisMobEffect;
import net.mcreator.enemyexpansion.potion.MorphlockedMobEffect;
import net.mcreator.enemyexpansion.potion.OvertimeMobEffect;
import net.mcreator.enemyexpansion.potion.TimerMobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 消除 6 个未覆写 applyEffectTick 的被动/计时药水效果每 tick 空转分派。
 */
@Mixin({
        CardiacMobEffect.class,
        DespawnerMobEffect.class,
        MetamorphosisMobEffect.class,
        MorphlockedMobEffect.class,
        OvertimeMobEffect.class,
        TimerMobEffect.class
})
public abstract class IdleMobEffectsNoTickMixin {

    @Inject(method = "isDurationEffectTick", at = @At("HEAD"), cancellable = true)
    private void eebugfix$disableEmptyEffectTick(int duration, int amplifier, CallbackInfoReturnable<Boolean> cir) {
        if (EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            cir.setReturnValue(false);
        }
    }
}

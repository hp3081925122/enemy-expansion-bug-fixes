package com.hp.enemyexpansionbugfix.mixin.potion;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import net.mcreator.enemyexpansion.potion.BittenMobEffect;
import net.mcreator.enemyexpansion.potion.CardiacMobEffect;
import net.mcreator.enemyexpansion.potion.DespawnerMobEffect;
import net.mcreator.enemyexpansion.potion.ExplosiveLaunchMobEffect;
import net.mcreator.enemyexpansion.potion.MetamorphosisMobEffect;
import net.mcreator.enemyexpansion.potion.OvertimeMobEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Map;

/**
 * 修复 MCR-25 与 Neruina #219（removeAllEffects -> CME 崩服）：
 * 1. 在 LivingEntity#tickEffects 自然到期调用链中标记 NATURAL_EXPIRY_CONTEXT 与 EXPIRING_EFFECT_AMPLIFIER；
 * 2. 在 onEffectUpdated（续期/升阶）中仅移除原版属性修饰符，绝不触发 6 个到期回调型药水的副作用；
 * 3. 在 onEffectRemoved 中仅当自然到期且实体存活未移除时放行回调，喝牛奶、不死图腾、/effect clear、
 *    死亡清理与 removeAllEffects() 均直接跳过回调。
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMobEffectsExpiryGuardMixin {

    @Shadow
    protected abstract void onEffectRemoved(MobEffectInstance effectInstance);

    @Redirect(
            method = "tickEffects",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;onEffectRemoved(Lnet/minecraft/world/effect/MobEffectInstance;)V"
            )
    )
    private void eebugfix$markNaturalExpiry(LivingEntity self, MobEffectInstance instance) {
        if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            eebugfix$invokeOnEffectRemoved(self, instance);
            return;
        }
        Boolean prevExpiry = EeBugFixHelper.NATURAL_EXPIRY_CONTEXT.get();
        Integer prevAmp = EeBugFixHelper.EXPIRING_EFFECT_AMPLIFIER.get();
        EeBugFixHelper.NATURAL_EXPIRY_CONTEXT.set(Boolean.TRUE);
        EeBugFixHelper.EXPIRING_EFFECT_AMPLIFIER.set(instance != null ? instance.getAmplifier() : -1);
        try {
            eebugfix$invokeOnEffectRemoved(self, instance);
        } finally {
            if (Boolean.TRUE.equals(prevExpiry)) {
                EeBugFixHelper.NATURAL_EXPIRY_CONTEXT.set(Boolean.TRUE);
            } else {
                EeBugFixHelper.NATURAL_EXPIRY_CONTEXT.remove();
            }
            if (prevAmp != null && prevAmp >= 0) {
                EeBugFixHelper.EXPIRING_EFFECT_AMPLIFIER.set(prevAmp);
            } else {
                EeBugFixHelper.EXPIRING_EFFECT_AMPLIFIER.remove();
            }
        }
    }

    @Unique
    private static void eebugfix$invokeOnEffectRemoved(LivingEntity self, MobEffectInstance instance) {
        ((LivingEntityMobEffectsExpiryGuardMixin) (Object) self).eebugfix$callOnEffectRemoved(instance);
    }

    @Unique
    private void eebugfix$callOnEffectRemoved(MobEffectInstance effectInstance) {
        this.onEffectRemoved(effectInstance);
    }

    @Redirect(
            method = "onEffectUpdated",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/effect/MobEffect;removeAttributeModifiers(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/ai/attributes/AttributeMap;I)V"
            )
    )
    private void eebugfix$skipExpiryCallbackOnRefresh(
            MobEffect effect, LivingEntity entity, AttributeMap attributes, int amplifier) {
        if (EeBugFixConfig.isCombatEffectsAndProceduresEnabled() && eebugfix$isExpiryCallbackEffect(effect)) {
            eebugfix$removeVanillaAttributeModifiersOnly(effect, attributes);
            return;
        }
        effect.removeAttributeModifiers(entity, attributes, amplifier);
    }

    @Redirect(
            method = "onEffectRemoved",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/effect/MobEffect;removeAttributeModifiers(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/ai/attributes/AttributeMap;I)V"
            )
    )
    private void eebugfix$guardNonNaturalExpiryCallback(
            MobEffect effect, LivingEntity entity, AttributeMap attributes, int amplifier) {
        if (EeBugFixConfig.isCombatEffectsAndProceduresEnabled() && eebugfix$isExpiryCallbackEffect(effect)) {
            boolean naturalExpiry = Boolean.TRUE.equals(EeBugFixHelper.NATURAL_EXPIRY_CONTEXT.get());
            if (!naturalExpiry || entity == null || !entity.isAlive() || entity.isRemoved()) {
                eebugfix$removeVanillaAttributeModifiersOnly(effect, attributes);
                return;
            }
        }
        effect.removeAttributeModifiers(entity, attributes, amplifier);
    }

    @Unique
    private static boolean eebugfix$isExpiryCallbackEffect(MobEffect effect) {
        return effect instanceof BittenMobEffect
                || effect instanceof CardiacMobEffect
                || effect instanceof DespawnerMobEffect
                || effect instanceof ExplosiveLaunchMobEffect
                || effect instanceof MetamorphosisMobEffect
                || effect instanceof OvertimeMobEffect;
    }

    @Unique
    private static void eebugfix$removeVanillaAttributeModifiersOnly(MobEffect effect, AttributeMap attributes) {
        for (Map.Entry<Attribute, AttributeModifier> entry : effect.getAttributeModifiers().entrySet()) {
            AttributeInstance inst = attributes.getInstance(entry.getKey());
            if (inst != null) {
                inst.removeModifier(entry.getValue());
            }
        }
    }
}

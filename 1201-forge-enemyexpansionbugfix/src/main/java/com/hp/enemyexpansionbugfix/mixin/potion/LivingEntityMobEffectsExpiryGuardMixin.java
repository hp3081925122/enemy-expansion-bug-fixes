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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 修复 MCR-25 与 Neruina #219（removeAllEffects -> CME 崩服）：
 * 1. 在效果遍历结束后、同步颜色之前处理六种自然到期回调及咬伤虚弱，保留原效果等级；
 * 2. 在 onEffectUpdated（续期/升阶）中仅移除原版属性修饰符，绝不触发 6 个到期回调型药水的副作用；
 * 3. 在 onEffectRemoved 中仅当自然到期且实体存活未移除时放行回调，喝牛奶、不死图腾、/effect clear、
 *    死亡清理与 removeAllEffects() 均直接跳过回调。
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMobEffectsExpiryGuardMixin implements EeBugFixHelper.EffectTick {

    @Unique
    private List<MobEffectInstance> eeBugFix$expired;

    @Unique
    private MobEffectInstance eeBugFix$currentExpiry;

    @Unique
    private boolean eeBugFix$pendingWeakness;

    @Override
    public void eeBugFix$deferWeakness() {
        this.eeBugFix$pendingWeakness = true;
    }

    @Override
    public int eeBugFix$expiringLaunchAmplifier() {
        MobEffectInstance current = this.eeBugFix$currentExpiry;
        return current != null && current.getEffect() instanceof ExplosiveLaunchMobEffect ? current.getAmplifier() : -1;
    }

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
        if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled() || !eebugfix$isExpiryCallbackEffect(instance.getEffect())) {
            this.onEffectRemoved(instance);
            return;
        }
        if (this.eeBugFix$expired == null) {
            this.eeBugFix$expired = new ArrayList<>(2);
        }
        this.eeBugFix$expired.add(instance);
    }

    @Inject(method = "tickEffects", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/entity/LivingEntity;effectsDirty:Z", ordinal = 0))
    private void eeBugFix$finishEffectTick(CallbackInfo ci) {
        if (this.eeBugFix$pendingWeakness) {
            this.eeBugFix$pendingWeakness = false;
            EeBugFixHelper.refreshEffectIfNeeded((LivingEntity) (Object) this, MobEffects.WEAKNESS, 60, 0, false, false, 20);
        }
        List<MobEffectInstance> expired = this.eeBugFix$expired;
        if (expired == null) {
            return;
        }
        this.eeBugFix$expired = null;
        MobEffectInstance previous = this.eeBugFix$currentExpiry;
        try {
            for (MobEffectInstance instance : expired) {
                this.eeBugFix$currentExpiry = instance;
                this.onEffectRemoved(instance);
            }
        } finally {
            this.eeBugFix$currentExpiry = previous;
        }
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
            MobEffect effect, LivingEntity entity, AttributeMap attributes, int amplifier, MobEffectInstance removed) {
        if (EeBugFixConfig.isCombatEffectsAndProceduresEnabled() && eebugfix$isExpiryCallbackEffect(effect)) {
            if (removed != this.eeBugFix$currentExpiry || entity == null || !entity.isAlive() || entity.isRemoved()) {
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

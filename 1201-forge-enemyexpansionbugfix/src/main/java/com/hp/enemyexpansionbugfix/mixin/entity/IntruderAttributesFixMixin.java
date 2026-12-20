package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.helper.EeEntityRegistrationHelper;
import net.mcreator.enemyexpansion.entity.IntruderEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 IntruderEntity 属性越界缺陷：将超出原版 1.0 上限的 KNOCKBACK_RESISTANCE（原值 2.0）钳位至 1.0。
 */
@Mixin(value = IntruderEntity.class, remap = false)
public abstract class IntruderAttributesFixMixin {

    @Inject(method = "createAttributes", at = @At("RETURN"))
    private static void ee$clampKnockbackResistance(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
        if (!EeEntityRegistrationHelper.ENTITY_FIXES_AT_STARTUP) {
            return;
        }
        AttributeSupplier.Builder builder = cir.getReturnValue();
        if (builder != null) {
            builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
        }
    }
}

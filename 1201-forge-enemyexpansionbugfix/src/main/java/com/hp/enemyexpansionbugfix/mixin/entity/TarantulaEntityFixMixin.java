package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import net.mcreator.enemyexpansion.entity.TarantulaEntity;
import net.mcreator.enemyexpansion.init.EnemyexpansionModItems;
import net.mcreator.enemyexpansion.procedures.TarantulaRideProcedure;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/**
 * 修复 TarantulaEntity 骑乘反咬与右键强骑缺陷：
 * 1. 索敌与近战攻击过滤排除自身乘客，彻底修复骑乘时被狼蛛反咬；
 * 2. mobInteract 中优先尊重父类交互结果，手持黄蜂胸甲时优先喂食不强骑，
 *    潜行或使用命名牌、拴绳时放行不强行骑乘。
 */
@Mixin(TarantulaEntity.class)
public abstract class TarantulaEntityFixMixin extends Spider {

    protected TarantulaEntityFixMixin(EntityType<? extends Spider> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (EeBugFixConfig.isEntityAndAiFixesEnabled() && target != null && this.hasPassenger(target)) {
            super.setTarget(null);
            return;
        }
        super.setTarget(target);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (EeBugFixConfig.isEntityAndAiFixesEnabled() && target != null && this.hasPassenger(target)) {
            return false;
        }
        return super.canAttack(target);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (EeBugFixConfig.isEntityAndAiFixesEnabled() && target != null && this.hasPassenger(target)) {
            return false;
        }
        return super.doHurtTarget(target);
    }

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void ee$fixTarantulaInteract(Player sourceentity, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            return;
        }
        ItemStack itemstack = sourceentity.getItemInHand(hand);
        InteractionResult superResult = super.mobInteract(sourceentity, hand);
        if (superResult.consumesAction()) {
            cir.setReturnValue(superResult);
            return;
        }
        // 潜行或手持命名牌、拴绳时放行交互，不强行骑乘
        if (sourceentity.isSecondaryUseActive()
                || itemstack.is(Items.NAME_TAG)
                || itemstack.is(Items.LEAD)) {
            cir.setReturnValue(InteractionResult.PASS);
            return;
        }
        if (itemstack.is(EnemyexpansionModItems.WASP_THORAX.get())) {
            TarantulaRideProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ(), this, sourceentity, itemstack);
        } else if (hand == InteractionHand.MAIN_HAND && sourceentity.getOffhandItem().is(EnemyexpansionModItems.WASP_THORAX.get())) {
            cir.setReturnValue(InteractionResult.PASS);
            return;
        } else if (!this.level().isClientSide()) {
            if (!sourceentity.startRiding(this)) {
                cir.setReturnValue(InteractionResult.PASS);
                return;
            }
            if (this.getTarget() == sourceentity) {
                this.setTarget(null);
            }
            EeBugFixHelper.grantAdvancementSafely(sourceentity, "enemyexpansion:tarancher");
        }
        cir.setReturnValue(InteractionResult.sidedSuccess(this.level().isClientSide()));
    }
}

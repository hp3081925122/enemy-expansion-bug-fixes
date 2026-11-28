package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.entity.HealingEyeProjectileEntity;
import net.mcreator.enemyexpansion.entity.PhantomEyeProjectileEntity;
import net.mcreator.enemyexpansion.entity.WaspThoraxProjectileEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-18（纯客户端，必须注册到 mixins.json 的 client 数组）：
 * 拦截被 @OnlyIn(Dist.CLIENT) 标注的 ItemSupplier#getItem()，返回静态 PROJECTILE_ITEM 的副本，
 * 防止客户端渲染链路读取或污染静态单例。
 */
@Mixin({
        HealingEyeProjectileEntity.class,
        PhantomEyeProjectileEntity.class,
        WaspThoraxProjectileEntity.class
})
public abstract class ProjectileClientItemCopyMixin {

    @Inject(method = "getItem", at = @At("RETURN"), cancellable = true)
    private void ee$copyClientRenderItem(CallbackInfoReturnable<ItemStack> cir) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            return;
        }
        ItemStack stack = cir.getReturnValue();
        if (stack != null && !stack.isEmpty()) {
            cir.setReturnValue(stack.copy());
        }
    }
}

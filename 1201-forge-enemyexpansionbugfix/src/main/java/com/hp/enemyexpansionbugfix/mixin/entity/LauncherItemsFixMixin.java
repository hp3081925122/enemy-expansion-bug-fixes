package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.item.HealingEyeItem;
import net.mcreator.enemyexpansion.item.PhantomEyeItem;
import net.mcreator.enemyexpansion.item.WaspThoraxItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-18 配套发射物挖掘速度缺陷：
 * HealingEyeItem、PhantomEyeItem 与 WaspThoraxItem 将 getDestroySpeed 写死为 0.0F，
 * 导致手持它们无法挖掘任何方块；恢复为原版非工具物品标准的 1.0F。
 */
@Mixin({
        HealingEyeItem.class,
        PhantomEyeItem.class,
        WaspThoraxItem.class
})
public abstract class LauncherItemsFixMixin {

    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void ee$restoreDefaultDestroySpeed(ItemStack stack, BlockState state, CallbackInfoReturnable<Float> cir) {
        if (EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            cir.setReturnValue(1.0F);
        }
    }
}

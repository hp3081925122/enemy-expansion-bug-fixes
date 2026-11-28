package com.hp.enemyexpansionbugfix.mixin.core;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.init.EnemyexpansionModItems;
import net.mcreator.enemyexpansion.recipes.brewing.HealingEyePotionRecipeBrewingRecipe;
import net.mcreator.enemyexpansion.recipes.brewing.NightVisionPotionBrewingRecipe;
import net.mcreator.enemyexpansion.recipes.brewing.ScorpionTailPotionBrewingRecipe;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复酿造配方热路径堆分配：消除 3 个酿造配方每次调用 isIngredient 时重复构造
 * Ingredient.of(new ItemStack[]{...}) 的开销，改为零分配物品匹配。
 */
@Mixin(value = {
        HealingEyePotionRecipeBrewingRecipe.class,
        NightVisionPotionBrewingRecipe.class,
        ScorpionTailPotionBrewingRecipe.class
}, remap = false)
public abstract class BrewingRecipesPerfMixin {

    @Inject(method = "isIngredient", at = @At("HEAD"), cancellable = true)
    private void eebugfix$fastIsIngredient(ItemStack ingredient, CallbackInfoReturnable<Boolean> cir) {
        if (!EeBugFixConfig.isCoreFixesEnabled()) {
            return;
        }
        if (ingredient == null || ingredient.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }
        Object self = this;
        if (self instanceof HealingEyePotionRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(EnemyexpansionModItems.HEALING_EYE.get()));
        } else if (self instanceof NightVisionPotionBrewingRecipe) {
            cir.setReturnValue(ingredient.is(EnemyexpansionModItems.PHANTOM_EYE.get()));
        } else if (self instanceof ScorpionTailPotionBrewingRecipe) {
            cir.setReturnValue(ingredient.is(EnemyexpansionModItems.SCORPION_TAIL.get()));
        }
    }
}

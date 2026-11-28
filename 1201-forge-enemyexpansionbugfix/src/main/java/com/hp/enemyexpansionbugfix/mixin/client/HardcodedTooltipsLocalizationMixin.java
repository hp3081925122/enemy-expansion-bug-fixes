package com.hp.enemyexpansionbugfix.mixin.client;

import com.hp.enemyexpansionbugfix.client.EeClientRenderHelper;
import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.item.HeadbiterItem;
import net.mcreator.enemyexpansion.item.HorseheadItem;
import net.mcreator.enemyexpansion.item.MeatheadItem;
import net.mcreator.enemyexpansion.item.PhantasmItem;
import net.mcreator.enemyexpansion.item.SilverheadItem;
import net.mcreator.enemyexpansion.item.TrollfaceItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 修复 9 处硬编码英文物品提示（4 件 3D 头盔、4 件幻翼护甲与鬼脸彩蛋道具），
 * 在启用客户端本地化配置时替换为可翻译的 tooltip.enemyexpansion.* 键（MCR-43）。
 */
@Mixin({
        HeadbiterItem.Helmet.class,
        HorseheadItem.Helmet.class,
        MeatheadItem.Helmet.class,
        SilverheadItem.Helmet.class,
        PhantasmItem.Boots.class,
        PhantasmItem.Chestplate.class,
        PhantasmItem.Helmet.class,
        PhantasmItem.Leggings.class,
        TrollfaceItem.class
})
public abstract class HardcodedTooltipsLocalizationMixin {

    @Inject(method = "appendHoverText", at = @At("RETURN"))
    private void eeBugFix$localizeHardcodedTooltip(
            ItemStack itemstack,
            Level level,
            List<Component> list,
            TooltipFlag flag,
            CallbackInfo ci
    ) {
        if (!EeBugFixConfig.isLocalizeHardcodedTooltipsEnabled() || list == null || list.isEmpty()) {
            return;
        }
        Object self = this;
        if (self instanceof HeadbiterItem.Helmet) {
            EeClientRenderHelper.replaceTrailingLiteralTooltip(list, "Gain HP on kill!", "tooltip.enemyexpansion.headbiter_helmet");
        } else if (self instanceof HorseheadItem.Helmet) {
            EeClientRenderHelper.replaceTrailingLiteralTooltip(list, "Gain Speed on kill!", "tooltip.enemyexpansion.horsehead_helmet");
        } else if (self instanceof MeatheadItem.Helmet) {
            EeClientRenderHelper.replaceTrailingLiteralTooltip(list, "Gain Strength on kill!", "tooltip.enemyexpansion.meathead_helmet");
        } else if (self instanceof SilverheadItem.Helmet) {
            EeClientRenderHelper.replaceTrailingLiteralTooltip(list, "Summon friendly Silverfish when hurt!", "tooltip.enemyexpansion.silverhead_helmet");
        } else if (self instanceof PhantasmItem.Boots) {
            EeClientRenderHelper.replaceTrailingLiteralTooltip(list, "Move faster in the dark!", "tooltip.enemyexpansion.phantasm_boots");
        } else if (self instanceof PhantasmItem.Chestplate) {
            EeClientRenderHelper.replaceTrailingLiteralTooltip(list, "Become stronger in the dark!", "tooltip.enemyexpansion.phantasm_chestplate");
        } else if (self instanceof PhantasmItem.Helmet) {
            EeClientRenderHelper.replaceTrailingLiteralTooltip(list, "See clearly in the dark!", "tooltip.enemyexpansion.phantasm_helmet");
        } else if (self instanceof PhantasmItem.Leggings) {
            EeClientRenderHelper.replaceTrailingLiteralTooltip(list, "Jump higher in the dark!", "tooltip.enemyexpansion.phantasm_leggings");
        } else if (self instanceof TrollfaceItem) {
            EeClientRenderHelper.replaceTrailingLiteralTooltip(list, "Problem?", "tooltip.enemyexpansion.trollface");
        }
    }
}

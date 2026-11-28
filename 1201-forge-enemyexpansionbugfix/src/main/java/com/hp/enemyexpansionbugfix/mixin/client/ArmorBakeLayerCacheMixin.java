package com.hp.enemyexpansionbugfix.mixin.client;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 缓存 4 件自定义 3D 头盔（HeadbiterItem、HorseheadItem、MeatheadItem、SilverheadItem）
 * 的烘焙 HumanoidModel，并随 EntityModelSet 资源重载自动刷新，彻底消除每帧 bakeLayer 重建网格（MCR-37）。
 */
@Mixin(targets = {
        "net.mcreator.enemyexpansion.item.HeadbiterItem$Helmet$1",
        "net.mcreator.enemyexpansion.item.HorseheadItem$Helmet$1",
        "net.mcreator.enemyexpansion.item.MeatheadItem$Helmet$1",
        "net.mcreator.enemyexpansion.item.SilverheadItem$Helmet$1"
})
public abstract class ArmorBakeLayerCacheMixin {

    @Unique
    private EntityModelSet eeBugFix$cachedModelSet;

    @Unique
    private HumanoidModel<?> eeBugFix$cachedArmorModel;

    @SuppressWarnings("rawtypes")
    @Inject(method = "getHumanoidArmorModel", at = @At("HEAD"), cancellable = true, remap = false)
    private void eeBugFix$returnCachedArmorModel(
            LivingEntity livingEntity,
            ItemStack itemStack,
            EquipmentSlot equipmentSlot,
            HumanoidModel original,
            CallbackInfoReturnable<HumanoidModel> cir
    ) {
        if (!EeBugFixConfig.isClientRenderOptimizationEnabled()) {
            return;
        }
        EntityModelSet currentSet = Minecraft.getInstance().getEntityModels();
        if (this.eeBugFix$cachedArmorModel != null && this.eeBugFix$cachedModelSet == currentSet) {
            HumanoidModel<?> cached = this.eeBugFix$cachedArmorModel;
            cached.crouching = livingEntity.isShiftKeyDown();
            cached.riding = original.riding;
            cached.young = livingEntity.isBaby();
            cir.setReturnValue(cached);
        }
    }

    @SuppressWarnings("rawtypes")
    @Inject(method = "getHumanoidArmorModel", at = @At("RETURN"), remap = false)
    private void eeBugFix$storeBakedArmorModel(
            LivingEntity livingEntity,
            ItemStack itemStack,
            EquipmentSlot equipmentSlot,
            HumanoidModel original,
            CallbackInfoReturnable<HumanoidModel> cir
    ) {
        if (!EeBugFixConfig.isClientRenderOptimizationEnabled()) {
            return;
        }
        HumanoidModel<?> built = cir.getReturnValue();
        if (built != null && built != this.eeBugFix$cachedArmorModel) {
            this.eeBugFix$cachedModelSet = Minecraft.getInstance().getEntityModels();
            this.eeBugFix$cachedArmorModel = built;
        }
    }
}

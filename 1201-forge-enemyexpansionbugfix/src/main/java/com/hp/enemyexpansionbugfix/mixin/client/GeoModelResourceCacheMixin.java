package com.hp.enemyexpansionbugfix.mixin.client;

import com.hp.enemyexpansionbugfix.client.EeClientRenderHelper;
import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.entity.model.CrawlerModel;
import net.mcreator.enemyexpansion.entity.model.DirewolfModel;
import net.mcreator.enemyexpansion.entity.model.DroneModel;
import net.mcreator.enemyexpansion.entity.model.EquestrianModel;
import net.mcreator.enemyexpansion.entity.model.FallerModel;
import net.mcreator.enemyexpansion.entity.model.FlutterflyModel;
import net.mcreator.enemyexpansion.entity.model.GoblinModel;
import net.mcreator.enemyexpansion.entity.model.HouseflyModel;
import net.mcreator.enemyexpansion.entity.model.HuntsmanModel;
import net.mcreator.enemyexpansion.entity.model.IntruderModel;
import net.mcreator.enemyexpansion.entity.model.LadybugModel;
import net.mcreator.enemyexpansion.entity.model.MeatureModel;
import net.mcreator.enemyexpansion.entity.model.ScorpionModel;
import net.mcreator.enemyexpansion.entity.model.SilverqueenattackingModel;
import net.mcreator.enemyexpansion.entity.model.SilverqueenbodilessModel;
import net.mcreator.enemyexpansion.entity.model.SluggerModel;
import net.mcreator.enemyexpansion.entity.model.SprinterModel;
import net.mcreator.enemyexpansion.entity.model.StarvedModel;
import net.mcreator.enemyexpansion.entity.model.TarantulaModel;
import net.mcreator.enemyexpansion.entity.model.TrollenragedModel;
import net.mcreator.enemyexpansion.entity.model.TrollModel;
import net.mcreator.enemyexpansion.entity.model.VampbiterModel;
import net.mcreator.enemyexpansion.entity.model.VampflyerModel;
import net.mcreator.enemyexpansion.entity.model.VampireModel;
import net.mcreator.enemyexpansion.entity.model.WaspModel;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.core.animatable.GeoAnimatable;

/**
 * 原模组的模型类都实现了单参桥接方法。旧版直接调用它们，新版的双参入口也会转入这里。
 * 保留严格注入校验，只缓存原模组的模型和动态贴图，避免影响其他模组。
 */
@Mixin(value = {
        CrawlerModel.class,
        DirewolfModel.class,
        DroneModel.class,
        EquestrianModel.class,
        FallerModel.class,
        FlutterflyModel.class,
        GoblinModel.class,
        HouseflyModel.class,
        HuntsmanModel.class,
        IntruderModel.class,
        LadybugModel.class,
        MeatureModel.class,
        ScorpionModel.class,
        SilverqueenattackingModel.class,
        SilverqueenbodilessModel.class,
        SluggerModel.class,
        SprinterModel.class,
        StarvedModel.class,
        TarantulaModel.class,
        TrollenragedModel.class,
        TrollModel.class,
        VampbiterModel.class,
        VampflyerModel.class,
        VampireModel.class,
        WaspModel.class
}, remap = false)
public abstract class GeoModelResourceCacheMixin {

    @Inject(
            method = "getModelResource(Lsoftware/bernie/geckolib/core/animatable/GeoAnimatable;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void eeBugFix$cacheModelResource(
            GeoAnimatable animatable,
            CallbackInfoReturnable<ResourceLocation> cir
    ) {
        if (!EeBugFixConfig.isClientRenderOptimizationEnabled()) {
            return;
        }
        ResourceLocation cached = EeClientRenderHelper.getCachedModelResource(this.getClass());
        if (cached != null) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(
            method = "getTextureResource(Lsoftware/bernie/geckolib/core/animatable/GeoAnimatable;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void eeBugFix$cacheTextureResource(
            GeoAnimatable animatable,
            CallbackInfoReturnable<ResourceLocation> cir
    ) {
        if (!EeBugFixConfig.isClientRenderOptimizationEnabled()) {
            return;
        }
        ResourceLocation cached = EeClientRenderHelper.getCachedTextureResource(this.getClass(), animatable);
        if (cached != null) {
            cir.setReturnValue(cached);
        }
    }
}

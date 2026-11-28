package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeEntityRegistrationHelper;
import net.mcreator.enemyexpansion.init.EnemyexpansionModEntities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.RegistryObject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-14：在 EnemyexpansionModEntities#register 注册入口统一收敛全部 30 个实体的追踪区块数，
 * 并将 goblin_fear、invisicreeper 与召唤友军 drone 修正为 MobCategory.MISC。
 */
@Mixin(value = EnemyexpansionModEntities.class, remap = false)
public abstract class EntityTypeRegistrationMixin {

    @Inject(method = "register", at = @At("HEAD"))
    private static <T extends Entity> void ee$fixEntityRegistration(
            String registryName,
            EntityType.Builder<T> entityTypeBuilder,
            CallbackInfoReturnable<RegistryObject<EntityType<T>>> cir
    ) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled() || registryName == null || entityTypeBuilder == null) {
            return;
        }
        EntityTypeBuilderAccessor accessor = (EntityTypeBuilderAccessor) entityTypeBuilder;

        MobCategory targetCategory = EeEntityRegistrationHelper.getCategoryOverride(registryName);
        if (targetCategory != null && accessor.ee$getCategory() != targetCategory) {
            accessor.ee$setCategory(targetCategory);
            // 与原版 EntityType.Builder 构造约定保持一致，确保 MISC 与 CREATURE 允许远距存在
            accessor.ee$setCanSpawnFarFromPlayer(targetCategory == MobCategory.CREATURE || targetCategory == MobCategory.MISC);
        }

        Integer targetTrackingChunks = EeEntityRegistrationHelper.getTrackingRangeOverride(registryName);
        if (targetTrackingChunks != null) {
            // 同步更新 Forge trackingRangeSupplier 与原版 clientTrackingRange 字段，确保双路径生效
            entityTypeBuilder.setTrackingRange(targetTrackingChunks);
            accessor.ee$setClientTrackingRange(targetTrackingChunks);
        }
    }
}
